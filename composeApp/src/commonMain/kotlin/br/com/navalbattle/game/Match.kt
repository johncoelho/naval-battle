package br.com.navalbattle.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.t
import br.com.navalbattle.i18n.tReconContacts
import br.com.navalbattle.i18n.tSonarContacts

enum class Phase { PLACEMENT, BATTLE, RESULT }

enum class Side {
    PLAYER, ENEMY;

    fun other(): Side = if (this == PLAYER) ENEMY else PLAYER
}

enum class Tone { HIT, SUNK, MISS, SCAN, INFO }

/**
 * Aviso de combate. [sticky] = fica na tela até o próximo aviso ou um toque nele —
 * usado no "Frota a postos", que traz instrução e não pode sumir antes de ser lida.
 */
data class Callout(val main: String, val sub: String, val tone: Tone, val id: Long, val sticky: Boolean = false)

data class Impact(val coord: Coord, val tone: Tone, val id: Long, val sunkShip: Ship? = null)

enum class ScanKind { RECON, SONAR }

/**
 * Varredura de reconhecimento aéreo ou sonar — só decoração visual (a resolução real
 * já aconteceu em [Board.revealRow]/[Board.sonarPing]). [targetSide] é de quem é o
 * tabuleiro varrido, para a tela saber em qual das duas cartas desenhar o efeito.
 */
data class ScanEvent(
    val kind: ScanKind,
    val targetSide: Side,
    val row: Int? = null,
    val coord: Coord? = null,
    val found: Int,
    val id: Long
)

/** Emoji ou grito de guerra mandado por um lado — decoração, não mexe na partida. */
data class Taunt(val from: Side, val code: String, val id: Long)

/**
 * Estado completo de uma partida. Os dois lados são simétricos: contra a IA o lado
 * ENEMY é jogado pela máquina, no modo local é a segunda pessoa no mesmo aparelho.
 */
class Match(
    val mode: GameMode,
    val opponent: Opponent = Opponent.AI,
    /**
     * Que lado este aparelho comanda. Só muda em rede: quem hospeda joga como PLAYER e
     * abre a partida, quem entra joga como ENEMY. Os dois aparelhos rodam a mesma
     * partida, e a resolução do tiro é idêntica dos dois lados.
     */
    val mySide: Side = Side.PLAYER,
    private val random: Random = Random.Default,
    /** IA no nível mais fácil: só a partida guiada da primeira vez usa (#43). */
    easyAi: Boolean = false,
    /**
     * Adversario virtual da partida rapida (#105): persona e nivel. Nulo = a IA de sempre (treino, guiada). Com perfil,
     * o lado ENEMY aparece com o nome da persona, joga num ritmo humano e pode mandar uma provocacao da lista fechada.
     */
    val bot: BotProfile? = null,
    /**
     * Id desta partida no aparelho: referência do "dobrar dobrões" contra a IA (cada vitória
     * dobra uma vez). Usa o sorteio padrão, nunca o [random] da partida (não muda o jogo).
     * A partida reconstruída pelo log da sala (#67) herda o id da que ela substitui.
     */
    val localId: String = buildString { repeat(32) { append("0123456789abcdef"[Random.Default.nextInt(16)]) } }
) {

    val playerBoard = Board()
    val enemyBoard = Board()

    /** Em rede, cada aparelho só posiciona a própria frota e espera a do adversário. */
    private val remote: Boolean get() = opponent == Opponent.LAN || opponent == Opponent.ONLINE
    var fleetsReady by mutableStateOf(0)
        private set

    fun board(side: Side): Board = if (side == Side.PLAYER) playerBoard else enemyBoard

    /**
     * Algum lado está com um navio só — a trilha passa para a variante intensa. Lê as
     * marcações (observáveis) para a UI reavaliar a cada tiro; os acertos em si não são.
     */
    val lastStand: Boolean
        get() {
            playerBoard.marks.size
            enemyBoard.marks.size
            return phase == Phase.BATTLE &&
                (playerBoard.remainingShips().size == 1 || enemyBoard.remainingShips().size == 1)
        }

    private val _aiShotLog = mutableListOf<ShotOutcome>()

    /** Tiros da IA em ordem, com o resultado de cada um (#139). Vazio fora da partida contra a IA. */
    val aiShotLog: List<ShotOutcome> get() = _aiShotLog

    private val ai = Ai(random, easyAi, bot?.level?.errorChance ?: 0.0)

    /** O ultimo tiro do bot acertou (a proxima jogada dele demora um pouco mais). */
    private var botLastScored = false

    /** Espera ate a jogada do adversario controlado pelo jogo: 1,5 s fixo na IA de sempre, ritmo humano no bot. */
    fun enemyThinkMillis(): Long = bot?.let { BotRules.thinkMillis(it.level, botLastScored, random) } ?: 1500L

    var phase by mutableStateOf(Phase.PLACEMENT)
        private set
    var turnOwner by mutableStateOf(Side.PLAYER)
        private set

    /** Quem está posicionando a frota agora (no modo local os dois posicionam, em sequência). */
    var placingSide by mutableStateOf(Side.PLAYER)
        private set

    var turnCount by mutableStateOf(1)
        private set
    var callout by mutableStateOf<Callout?>(null)
        private set

    /** Impacto causado PELO lado PLAYER (cai no tabuleiro adversário). */
    var playerImpact by mutableStateOf<Impact?>(null)
        private set

    /** Impacto causado PELO lado ENEMY. */
    var enemyImpact by mutableStateOf<Impact?>(null)
        private set

    /** Id do disparo mais recente — a tela só anima o impacto que acabou de acontecer. */
    var lastImpactId by mutableStateOf(0L)
        private set

    /** Última varredura de reconhecimento aéreo ou sonar — mesma ideia do impacto. */
    var lastScan by mutableStateOf<ScanEvent?>(null)
        private set

    var winner by mutableStateOf<Side?>(null)
        private set

    /** Último emoji/grito recebido — só o mais recente fica na tela. */
    var lastTaunt by mutableStateOf<Taunt?>(null)
        private set

    fun sendTaunt(from: Side, code: String) {
        lastTaunt = Taunt(from, code, nextId())
    }

    var pendingAbility by mutableStateOf<Ability?>(null)
        private set
    private var extraShots by mutableStateOf(0)
    private val cooldowns = mutableMapOf<Side, MutableMap<Ability, Int>>()
    private val abilitiesUsed = mutableMapOf<Side, Int>()

    /** Habilidades que [side] usou na partida — conta para o desafio do dia. */
    fun abilitiesUsedBy(side: Side): Int = abilitiesUsed[side] ?: 0

    /**
     * [side] venceu sem combate: o adversário saiu antes de [side] dar um tiro ou usar
     * uma habilidade (#6). A vitória conta, mas não paga XP, dobrões, milha nem desafio
     * do dia — mesma definição do servidor em `award_win_miles`.
     */
    fun wonWithoutCombat(side: Side): Boolean =
        winner == side && shotsOf(side) == 0 && abilitiesUsedBy(side) == 0

    private fun countAbility(side: Side) {
        abilitiesUsed[side] = abilitiesUsedBy(side) + 1
    }

    var playerShots by mutableStateOf(0)
        private set
    var playerHits by mutableStateOf(0)
        private set
    var enemyShots by mutableStateOf(0)
        private set
    var enemyHits by mutableStateOf(0)
        private set

    /**
     * Resultado de cada tiro do lado PLAYER, na ordem jogada (só MISS, HIT e SUNK; tiro repetido não entra). Serve à
     * sequência de emoji da Batalha do Dia (#169). Lista comum, sem estado do Compose: ninguém desenha a partir dela.
     */
    private val playerShotResults = mutableListOf<ShotResult>()
    val playerShotLog: List<ShotResult> get() = playerShotResults

    private var calloutSeq = 0L

    /** Nomes escolhidos pelos dois jogadores no modo local (vazio = nome padrão). */
    var nameOne by mutableStateOf("")
        private set
    var nameTwo by mutableStateOf("")
        private set

    init {
        playerBoard.randomize(random)
        enemyBoard.randomize(random)
        // em rede cada aparelho posiciona só a própria frota
        if (remote) placingSide = mySide
    }

    fun setName(side: Side, name: String) {
        val clean = name.trim().take(16)
        if (side == Side.PLAYER) nameOne = clean else nameTwo = clean
    }

    fun sideName(side: Side): String = when (opponent) {
        Opponent.AI -> if (side == Side.PLAYER) t(K.YOU) else bot?.name ?: t(K.ENEMY)
        Opponent.LOCAL, Opponent.LAN, Opponent.ONLINE ->
            if (side == Side.PLAYER) nameOne.ifBlank { t(K.NAMES_ONE) }
            else nameTwo.ifBlank { t(K.NAMES_TWO) }
    }

    /**
     * Rótulo da frota de [side] ("Frota de X"). Contra a IA o lado local não tem apelido, então
     * leva "Sua frota" em vez de "Frota de Você" (#189); apelido real segue "Frota de X".
     */
    fun fleetLabel(side: Side): String =
        if (opponent == Opponent.AI && side == Side.PLAYER) t(K.RESULT_FLEET_YOURS)
        else t(K.RESULT_FLEET_OF, sideName(side))

    // ---------------- posicionamento ----------------

    fun placementBoard(): Board = board(placingSide)

    fun randomizePlacingFleet() = placementBoard().randomize(random)

    fun placementReady(): Boolean = placementBoard().ships.size == ShipClass.fleet.size

    /**
     * Confirma a frota de quem está posicionando. No modo local passa a vez para o
     * segundo comandante; quando os dois terminam, a batalha começa.
     */
    fun confirmPlacement() {
        if (!placementReady()) return
        when {
            // em rede a batalha só abre quando as duas frotas estiverem a bordo
            remote -> markFleetReady()
            opponent == Opponent.LOCAL && placingSide == Side.PLAYER -> placingSide = Side.ENEMY
            else -> startBattle()
        }
    }

    /** Uma frota ficou pronta; com as duas, a batalha começa nos dois aparelhos. */
    private fun markFleetReady() {
        fleetsReady += 1
        if (fleetsReady >= 2) startBattle()
    }

    /**
     * Recebe a frota do adversário pela rede e a coloca no tabuleiro dele. Os dois
     * aparelhos passam a ter a mesma partida e resolvem cada tiro igual.
     */
    fun applyRemoteFleet(ships: List<Ship>) {
        if (!remote) return
        val board = board(mySide.other())
        board.clear()
        ships.forEach { board.place(it) }
        markFleetReady()
    }

    /**
     * Põe a frota de [side] no tabuleiro dele (reconstrução da partida pelo log da sala, #67).
     * Uma frota por lado e só antes da batalha; devolve se foi aplicada.
     */
    fun applyFleetOf(side: Side, ships: List<Ship>): Boolean {
        if (!remote || phase != Phase.PLACEMENT || side in fleetsApplied) return false
        fleetsApplied += side
        val board = board(side)
        board.clear()
        ships.forEach { board.place(it) }
        markFleetReady()
        return true
    }

    private val fleetsApplied = mutableSetOf<Side>()

    /** Coordenada sorteada para o disparo automático — quem escolhe é o dono do turno. */
    fun pickTarget(): Coord? {
        val target = board(turnOwner.other())
        val open = mutableListOf<Coord>()
        for (y in 0 until BOARD_SIZE) for (x in 0 until BOARD_SIZE) {
            val c = Coord(x, y)
            val mark = target.marks[c]
            if (mark != Mark.MISS && mark != Mark.HIT && mark != Mark.SUNK) open += c
        }
        return if (open.isEmpty()) null else open[random.nextInt(open.size)]
    }

    /** Botão voltar do modo local: devolve o posicionamento ao primeiro comandante. */
    fun backPlacement(): Boolean {
        if (phase != Phase.PLACEMENT || placingSide != Side.ENEMY) return false
        placingSide = Side.PLAYER
        return true
    }

    /**
     * Vitória por ausência do outro (#29): ele saiu, caiu ou ficou fora além do prazo. A vitória
     * conta, mas não dá o botão de dobrar dobrões por anúncio.
     */
    var wonByAbsence by mutableStateOf(false)
        private set

    /**
     * Terminou por vitória por ausência no posicionamento (#85): o adversário aceitou a sala e não
     * entrou a tempo. Vale para os dois lados (quem ficou e quem faltou); o resultado mostra o texto
     * próprio em vez do "saiu antes do primeiro tiro".
     */
    var endedByWalkover by mutableStateOf(false)
        private set

    /**
     * O adversário deixou a partida: quem ficou leva a vitória. [walkover] marca a vitória por
     * ausência (WO) do posicionamento: o mesmo caminho do abandono (sem tiro, não rende XP, dobrões,
     * milha nem desafio), só com o texto do WO.
     */
    fun abandon(winnerSide: Side, walkover: Boolean = false) {
        if (phase == Phase.RESULT) return
        if (winnerSide == mySide) wonByAbsence = true
        if (walkover) endedByWalkover = true
        finish(winnerSide)
    }

    /**
     * Marcado quando ESTE aparelho ficou 60s em segundo plano numa partida online
     * sem voltar — ver [AppState.onForegroundChanged]. Desde a 0.14.0 conta como
     * abandono, e abandono na ranqueada é derrota cheia (acerto 0, sem alívio); o
     * que quem estourou o prazo não leva é recompensa de carreira (XP, créditos).
     */
    var forfeitedBySelf by mutableStateOf(false)
        private set

    fun forfeitByTimeout() {
        if (phase == Phase.RESULT) return
        forfeitedBySelf = true
        finish(mySide.other())
        say(t(K.CALL_PAUSE_TIMEOUT), t(K.CALL_PAUSE_TIMEOUT_SUB), Tone.MISS)
    }

    /**
     * O adversário esperou este aparelho reconectar até o fim do prazo e levou a
     * vitória (linha DROP do protocolo, lida quando a conexão voltou).
     */
    fun lostByDisconnect() {
        if (phase == Phase.RESULT) return
        forfeitedBySelf = true
        finish(mySide.other())
        say(t(K.CALL_DROPPED), t(K.CALL_DROPPED_SUB), Tone.MISS)
    }

    /**
     * Este aparelho não entrou a tempo (#85): o adversário esperou os 60 s no posicionamento e levou
     * a vitória por ausência (linha DROP|WO do servidor, lida ao voltar). Derrota sem recompensa de
     * carreira, como [lostByDisconnect], com texto próprio (não foi queda de conexão).
     */
    fun lostByAbsence() {
        if (phase == Phase.RESULT) return
        forfeitedBySelf = true
        endedByWalkover = true
        finish(mySide.other())
        say(t(K.WO_LOST), t(K.WO_LOST_SUB), Tone.MISS)
    }

    private fun startBattle() {
        phase = Phase.BATTLE
        turnOwner = Side.PLAYER
        if (mode == GameMode.TACTICAL) {
            say(t(K.CALL_FLEET_READY), t(K.CALL_FLEET_READY_TACTICAL), Tone.INFO, sticky = true)
        } else {
            say(t(K.CALL_FLEET_READY), t(K.CALL_FLEET_READY_CLASSIC), Tone.INFO, sticky = true)
        }
    }

    // ---------------- habilidades ----------------

    private fun cooldownsOf(side: Side): MutableMap<Ability, Int> =
        cooldowns.getOrPut(side) { mutableMapOf() }

    fun abilityCooldown(ability: Ability): Int = cooldownsOf(turnOwner)[ability] ?: 0

    /**
     * [ignoreCooldown] deixa passar mesmo com a habilidade ainda recarregando — é o
     * cartucho avulso comprado na loja, que a tela consulta antes de habilitar o botão.
     */
    fun abilityAvailable(ability: Ability, ignoreCooldown: Boolean = false, fromRemote: Boolean = false): Boolean {
        if (mode != GameMode.TACTICAL || !ability.active) return false
        if (phase != Phase.BATTLE) return false
        // contra a IA as habilidades só ficam ativas na vez do humano
        if (opponent == Opponent.AI && turnOwner != Side.PLAYER) return false
        // em rede, o botão só acende na minha vez; a habilidade que o adversário usou
        // chega pela rede na vez DELE e tem que ser aplicada aqui também — antes este
        // aparelho recusava, os dois lados discordavam de quem jogava e a partida travava
        if (remote && turnOwner != (if (fromRemote) mySide.other() else mySide)) return false
        val owner = ShipClass.fleet.firstOrNull { it.ability == ability } ?: return false
        val myBoard = board(turnOwner)
        val ship = myBoard.ships.firstOrNull { it.type == owner } ?: return false
        if (myBoard.isSunk(ship)) return false
        return ignoreCooldown || abilityCooldown(ability) == 0
    }

    /**
     * [ignoreCooldown] precisa viajar para o outro aparelho em rede (ver
     * `Protocol.ability`) — senão o lado que recebe recusa aplicar o efeito porque,
     * do ponto de vista dele, a habilidade ainda está recarregando.
     */
    fun selectAbility(ability: Ability, ignoreCooldown: Boolean = false, fromRemote: Boolean = false) {
        if (!abilityAvailable(ability, ignoreCooldown, fromRemote)) return
        dismissSticky()
        when (ability) {
            Ability.SMOKE -> {
                countAbility(turnOwner)
                board(turnOwner).smokeActive = true
                cooldownsOf(turnOwner)[ability] = ability.cooldown
                say(t(K.CALL_SMOKE), t(K.CALL_SMOKE_SUB), Tone.SCAN)
                endTurn()
            }

            Ability.DOUBLE_BARRAGE -> {
                countAbility(turnOwner)
                cooldownsOf(turnOwner)[ability] = ability.cooldown
                extraShots = 1
                pendingAbility = null
                say(t(K.CALL_DOUBLE), t(K.CALL_DOUBLE_SUB), Tone.INFO)
            }

            else -> {
                pendingAbility = if (pendingAbility == ability) null else ability
            }
        }
    }

    // ---------------- ação de turno ----------------

    /**
     * [side] pode jogar [coord] agora? Fase de batalha, a vez é dele e, sem habilidade
     * armada, a casa ainda não foi atirada. Em rede só a jogada que passa por aqui sai
     * para o outro aparelho (#67).
     */
    fun canAct(side: Side, coord: Coord): Boolean {
        if (phase != Phase.BATTLE || turnOwner != side) return false
        if (pendingAbility != null) return true
        val mark = board(side.other()).marks[coord]
        return mark == null || mark == Mark.SCAN_HOT || mark == Mark.SCAN_COLD
    }

    /**
     * Dispara (ou usa a habilidade selecionada) contra o tabuleiro adversário de quem tem a vez.
     * [by] é quem mandou a jogada (em rede): se não for o dono da vez, a jogada é ignorada e
     * nada muda. Antes ela era aplicada como tiro do outro lado, e os dois aparelhos passavam
     * a discordar de quem jogava (#67). IA e modo local passam nulo.
     */
    fun act(coord: Coord, by: Side? = null): ShotOutcome? {
        if (phase != Phase.BATTLE) return null
        if (by != null && by != turnOwner) return null
        dismissSticky()
        val attacker = turnOwner
        val target = board(attacker.other())

        when (val ability = pendingAbility) {
            Ability.AIR_RECON -> {
                countAbility(attacker)
                val worked = target.revealRow(coord.y)
                cooldownsOf(attacker)[ability] = ability.cooldown
                pendingAbility = null
                if (worked) {
                    val found = (0 until BOARD_SIZE).count { x -> target.marks[Coord(x, coord.y)] == Mark.SCAN_HOT }
                    lastScan = ScanEvent(ScanKind.RECON, attacker.other(), row = coord.y, found = found, id = nextId())
                    if (found > 0) say(t(K.CALL_RECON), tReconContacts(found), Tone.SCAN)
                    else say(t(K.CALL_RECON), t(K.CALL_RECON_NONE), Tone.SCAN)
                } else say(t(K.CALL_SCAN_FAIL), t(K.CALL_SCAN_FAIL_SUB), Tone.MISS)
                endTurn()
                return null
            }

            Ability.SONAR_PING -> {
                countAbility(attacker)
                val worked = target.sonarPing(coord)
                cooldownsOf(attacker)[ability] = ability.cooldown
                pendingAbility = null
                if (worked) {
                    val found = (-1..1).sumOf { dy ->
                        (-1..1).count { dx -> target.marks[Coord(coord.x + dx, coord.y + dy)] == Mark.SCAN_HOT }
                    }
                    lastScan = ScanEvent(ScanKind.SONAR, attacker.other(), coord = coord, found = found, id = nextId())
                    if (found > 0) say(t(K.CALL_SONAR), tSonarContacts(found), Tone.SCAN)
                    else say(t(K.CALL_SONAR), t(K.CALL_SONAR_NONE), Tone.SCAN)
                } else say(t(K.CALL_SCAN_FAIL), t(K.CALL_SCAN_FAIL_SUB), Tone.MISS)
                endTurn()
                return null
            }

            else -> Unit
        }

        val outcome = target.fireAt(coord)
        if (outcome.result == ShotResult.ALREADY_FIRED) return null

        val sunkShip = if (outcome.result == ShotResult.SUNK) {
            target.ships.firstOrNull { it.type == outcome.ship }
        } else null
        val impact = Impact(coord, outcome.tone(), nextId(), sunkShip)
        lastImpactId = impact.id

        val scored = outcome.result == ShotResult.HIT || outcome.result == ShotResult.SUNK
        if (attacker == Side.PLAYER) {
            playerImpact = impact
            playerShots++
            playerShotResults += outcome.result
            if (scored) playerHits++
        } else {
            enemyImpact = impact
            enemyShots++
            if (scored) enemyHits++
            // replay da mira do adversario virtual (#139): so o que a IA atirou, na ordem
            if (opponent == Opponent.AI) _aiShotLog += outcome
        }

        announce(outcome, attacker)

        if (target.allSunk()) {
            finish(attacker)
            return outcome
        }

        // regra clássica da batalha naval: quem acerta joga de novo; só passa a vez no erro.
        // A barragem dupla só é gasta num erro — acerto já dá outro tiro, então
        // consumi-la ali desperdiçava a habilidade sem efeito nenhum.
        if (!scored) {
            if (extraShots > 0) {
                extraShots--
                return outcome
            }
            endTurn()
        }
        return outcome
    }

    /** Disparo automático quando o tempo do turno acaba. */
    fun fireRandom() {
        if (phase != Phase.BATTLE) return
        pendingAbility = null
        val target = board(turnOwner.other())
        val open = mutableListOf<Coord>()
        for (y in 0 until BOARD_SIZE) for (x in 0 until BOARD_SIZE) {
            val c = Coord(x, y)
            val mark = target.marks[c]
            if (mark != Mark.MISS && mark != Mark.HIT && mark != Mark.SUNK) open += c
        }
        // sem célula disponível o turno tem que passar mesmo assim, senão a partida congela
        if (open.isEmpty()) {
            endTurn()
            return
        }
        act(open[random.nextInt(open.size)])
    }

    private fun endTurn() {
        extraShots = 0
        pendingAbility = null
        val map = cooldownsOf(turnOwner)
        map.keys.toList().forEach { key ->
            val left = (map[key] ?: 0) - 1
            if (left <= 0) map.remove(key) else map[key] = left
        }
        turnOwner = turnOwner.other()
        if (turnOwner == Side.PLAYER) turnCount++
    }

    // ---------------- turno da IA ----------------

    fun enemyTurn() {
        if (opponent != Opponent.AI) return
        if (phase != Phase.BATTLE || turnOwner != Side.ENEMY) return

        if (ai.shouldUseSonar(mode, turnCount)) {
            val center = ai.sonarTarget(playerBoard)
            val worked = playerBoard.sonarPing(center)
            if (worked) {
                val hot = playerBoard.marks.filter { it.value == Mark.SCAN_HOT }.keys.toList()
                ai.addTargets(hot)
                say(t(K.CALL_ENEMY_SONAR), t(K.CALL_ENEMY_SONAR_SUB, center.label), Tone.SCAN)
            } else {
                say(t(K.CALL_SMOKE_HELD), t(K.CALL_SMOKE_HELD_SUB), Tone.SCAN)
            }
            endTurn()
            return
        }

        val extra = if (bot != null) BotRules.catchUpError(enemyBoard.remainingShips().size, playerBoard.remainingShips().size) else 0.0
        val shot = ai.nextShot(playerBoard, extra)
        val outcome = act(shot)
        if (outcome != null) ai.registerOutcome(outcome, playerBoard)
        if (bot != null) {
            botLastScored = outcome?.result == ShotResult.HIT || outcome?.result == ShotResult.SUNK
            if (phase == Phase.BATTLE) BotRules.tauntAfterShot(random)?.let { sendTaunt(Side.ENEMY, it) }
        }
    }

    // ---------------- utilidades ----------------

    private fun finish(side: Side) {
        winner = side
        phase = Phase.RESULT
        if (bot != null) BotRules.tauntOnFinish(random)?.let { sendTaunt(Side.ENEMY, it) }
        if (opponent == Opponent.LOCAL) {
            say(t(K.CALL_WON, sideName(side)), t(K.CALL_WON_SUB), Tone.SUNK)
        } else if (side == Side.PLAYER) {
            say(t(K.CALL_VICTORY), t(K.CALL_VICTORY_SUB), Tone.SUNK)
        } else {
            say(t(K.CALL_DEFEAT), t(K.CALL_DEFEAT_SUB), Tone.SUNK)
        }
    }

    private fun announce(outcome: ShotOutcome, attacker: Side) {
        val who = when {
            opponent != Opponent.AI || bot != null -> "${sideName(attacker)} · "
            attacker == Side.ENEMY -> "${t(K.ENEMY)} · "
            else -> ""
        }
        val alvo = outcome.ship?.label ?: t(K.CALL_TARGET)
        when (outcome.result) {
            ShotResult.HIT ->
                say(t(K.CALL_HIT), who + t(K.CALL_HIT_SUB, alvo, outcome.coord.label), Tone.HIT)
            ShotResult.SUNK ->
                say(t(K.CALL_SUNK), who + t(K.CALL_SUNK_SUB, alvo, outcome.coord.label), Tone.SUNK)
            ShotResult.MISS -> say(t(K.CALL_MISS), "$who${outcome.coord.label}", Tone.MISS)
            ShotResult.ALREADY_FIRED -> Unit
        }
    }

    private fun say(main: String, sub: String, tone: Tone, sticky: Boolean = false) {
        callout = Callout(main, sub, tone, nextId(), sticky)
    }

    private fun nextId(): Long = ++calloutSeq

    /** O primeiro toque do comandante (tiro ou habilidade) encerra o aviso de abertura. */
    private fun dismissSticky() {
        if (callout?.sticky == true) callout = null
    }

    /** Tiros e acertos de um lado — em rede, o "eu" é sempre [mySide], nunca o PLAYER fixo. */
    fun shotsOf(side: Side): Int = if (side == Side.PLAYER) playerShots else enemyShots

    fun hitsOf(side: Side): Int = if (side == Side.PLAYER) playerHits else enemyHits

    /** Navios que [side] pôs no fundo — a frota inteira do outro lado menos o que sobrou dela. */
    fun sunkBy(side: Side): Int = ShipClass.fleet.size - board(side.other()).remainingShips().size

    fun accuracyOf(side: Side): Int {
        val shots = shotsOf(side)
        val hits = hitsOf(side)
        return if (shots == 0) 0 else (hits * 100) / shots
    }

    val accuracy: Int get() = accuracyOf(Side.PLAYER)
}

private fun ShotOutcome.tone(): Tone = when (result) {
    ShotResult.HIT -> Tone.HIT
    ShotResult.SUNK -> Tone.SUNK
    else -> Tone.MISS
}
