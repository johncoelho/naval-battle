package br.com.navalbattle.data

import br.com.navalbattle.game.ReferralInvite
import br.com.navalbattle.game.ReferralRedeem
import br.com.navalbattle.game.ReferralSettle
import br.com.navalbattle.game.WelcomeGift
import br.com.navalbattle.game.WeeklyClaim
import br.com.navalbattle.game.WeeklyStatus
import br.com.navalbattle.game.LaunchNoticeStatus

/**
 * Endereço do projeto Supabase. A chave anônima é pública por natureza — quem
 * protege os dados são as políticas de RLS da tabela, não o segredo da chave.
 * Enquanto estiver em branco o jogo roda inteiro no aparelho, sem conta.
 */
object SupabaseConfig {
    const val URL = "https://cwtslesnthbenxswdcbv.supabase.co"
    const val ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9." +
        "eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImN3dHNsZXNudGhiZW54c3dkY2J2Iiwicm9sZSI6ImFub24i" +
        "LCJpYXQiOjE3ODkyNjc4MDksImV4cCI6MjEwNDg0MzgwOX0.nNN323ZRPocbcRVc4DPHNoWtgP2nVBjjojWIMNSZI_g"

    val isConfigured: Boolean get() = URL.isNotBlank() && ANON_KEY.isNotBlank()
}

/** Sessão autenticada devolvida pelo Supabase Auth. */
data class Session(
    val userId: String,
    val email: String,
    val username: String,
    val accessToken: String,
    val refreshToken: String
)

/** A carreira como ela viaja para a nuvem e volta. */
data class CloudProfile(
    val username: String,
    val insignia: String,
    val avatar: String,
    val langCode: String,
    val xp: Int,
    val credits: Int,
    val matches: Int,
    val wins: Int,
    val shots: Int,
    val hits: Int,
    val sunk: Int,
    val streak: Int,
    val bestStreak: Int,
    val owned: String,
    val equipped: String,
    val fleets: String,
    val fleet: String,
    /**
     * Bandeira (#124). Na ida: nulo = não manda o campo (nunca apaga a da nuvem), "" = "Prefiro não mostrar",
     * código = a bandeira. Na volta: o código gravado ou nulo.
     */
    val countryCode: String? = null
)

/** Resultado de uma chamada à nuvem, com a mensagem já pronta para a tela. */
sealed class CloudResult<out T> {
    data class Ok<T>(val value: T) : CloudResult<T>()

    /**
     * [expired] marca a falha por sessão vencida: é o sinal para renovar o token
     * com o refresh guardado e repetir a chamada, sem incomodar o comandante.
     * [usernameTaken] marca a recusa por nome de guerra repetido (`profiles.username` é único, #59).
     * [code] é o `error_code` do GoTrue quando o Auth recusou (ex.: `identity_already_exists`, #63).
     * [network] marca a falha de transporte (sem rede, tempo esgotado): o servidor nem respondeu (#73).
     */
    data class Fail(
        val message: String,
        val expired: Boolean = false,
        val usernameTaken: Boolean = false,
        val code: String? = null,
        val network: Boolean = false
    ) : CloudResult<Nothing>()
}

/**
 * Uma sala de partida online — de amigo (com código) ou de partida rápida.
 * `guestId` nulo quer dizer que ainda não entrou ninguém.
 */
data class OnlineMatch(
    val id: String,
    val hostId: String,
    val guestId: String?,
    val hostName: String,
    val guestName: String?,
    val mode: String,
    val status: String,
    val isQuickMatch: Boolean,
    val inviteCode: String?,
    // nulo: convite aberto (partida rápida ou código); preenchido: convite mirado
    // num amigo específico — só ele pode entrar, e é ele quem recebe o banner
    val invitedId: String?,
    // ranqueada só pareia com outra ranqueada; convite de amigo é sempre casual
    val ranked: Boolean
)

/** A folha de serviço pública de um amigo — sem e-mail; com o avatar que ele escolheu. */
data class FriendProfile(
    val username: String,
    val insignia: String,
    val xp: Int,
    val matches: Int,
    val wins: Int,
    val bestStreak: Int,
    val rankedRating: Int,
    val avatar: String = ""
)

/** Uma linha do placar — geral ou de temporada, a mesma forma para os dois. */
data class LeaderboardEntry(
    val userId: String,
    val username: String,
    val insignia: String,
    val avatar: String,
    val rating: Int,
    val matches: Int,
    val wins: Int,
    /** Bandeira (#124); nulo = sem bandeira (ou servidor sem a coluna). */
    val countryCode: String? = null
)

/** A temporada corrente — as 4 estações do ano, calculadas no servidor. */
data class SeasonInfo(val seasonKey: String, val name: String)

/** Posição e pontuação do próprio comandante no placar — geral ou de temporada. */
data class MyRank(val position: Long, val rating: Int)

/**
 * O que o servidor devolve ao fechar uma partida ranqueada (ver
 * `record_ranked_result` em `supabase/online.sql`) — já com o vencedor decidido
 * lá, não pelo aparelho. [pointsDelta] = [basePoints] (Elo) + [bonusPoints]
 * (bônus de desempenho na vitória, alívio na derrota). [accepted] falso quando
 * este lado já tinha relatado antes: nada mudou, só veio o estado atual.
 */
data class RankedOutcome(
    val pointsDelta: Int,
    val seasonPoints: Int,
    val seasonPosition: Int,
    val seasonName: String,
    val seasonMatches: Int,
    val seasonWins: Int,
    val accepted: Boolean,
    val basePoints: Int,
    val bonusPoints: Int
)

/**
 * Esperas e cotas do adversario virtual (#105, `bot_wait_info`): [on] so com a chave ligada para esta conta;
 * [casualOk] e [rankedOk] ja descontam as cotas do dia e da vida. Nulo/erro = sem bot (treino de hoje).
 */
data class BotWaitInfo(
    val on: Boolean,
    val waitCasualSeconds: Int,
    val waitRankedSeconds: Int,
    val casualOk: Boolean,
    val rankedOk: Boolean
)

/** Partida emitida pelo servidor (`bot_match_start`): so [outcome] = "ok" traz [id], [rating] do bot e [level]. */
data class BotStart(val outcome: String, val id: String?, val rating: Int, val level: String, val ranked: Boolean)

/** Resposta de `record_ranked_bot_result`: [outcome] ok | repeat | too_short | no_points | invalid; [ranked] os pontos. */
data class BotRankedResult(val outcome: String, val ranked: RankedOutcome?)

/**
 * Resposta de `resolve_walkover` (vitória por ausência, #85). [outcome]: resolved | already | too_early |
 * signal | no_self_signal | waiting | closed | unsupported. [winnerId] só em resolved/already.
 * [ranked] traz os pontos do comandante que chamou quando a sala é ranqueada (em resolved/already).
 */
data class WalkoverOutcome(
    val outcome: String,
    val winnerId: String?,
    val wasRanked: Boolean,
    val ranked: RankedOutcome?,
    val milesRefunded: Boolean
) {
    /** O servidor fechou a partida por ausência (agora ou antes). */
    val settled: Boolean get() = outcome == "resolved" || outcome == "already"
}

/**
 * Passe da temporada corrente (ver `season_pass_status` em `supabase/season.sql`).
 * [tier] nulo = ainda não aderiu — e sem adesão não há ranqueada.
 */
data class SeasonPassStatus(
    val seasonKey: String,
    val seasonName: String,
    val tier: String?,
    val entryPrice: Int,
    val upgradePrice: Int,
    val passDoubloons: Int,
    val passMiles: Int
) {
    val joined: Boolean get() = tier != null
    val premium: Boolean get() = tier == "premium"
}

/** Resultado da adesão ou do upgrade: tier final, milhas bônus que entraram e o saldo de milhas. */
data class SeasonJoin(val tier: String, val milesBonus: Int, val price: Int, val miles: Int)

/** Fechamento de uma temporada encerrada para este comandante (ver `claim_season_end`). */
data class SeasonEnd(
    val seasonKey: String,
    val seasonName: String,
    val position: Int,
    val totalPlayers: Int,
    val points: Int,
    val matches: Int,
    val wins: Int,
    val doubloons: Int,
    val miles: Int
)

/**
 * Situação da loja de dobrões (ver `dobroes_store_status` em `supabase/dobroes.sql`): se a conta
 * é de testador, quais vitrines estão ligadas, se o Prêmio Beta de hoje já foi pego (o dia vira em
 * [premioResetsInSeconds]) e se a vitrine paga beta está ligada para esta conta ([vitrineBeta]).
 */
data class DobroesStoreStatus(
    val tester: Boolean,
    val realEnabled: Boolean,
    val premioEnabled: Boolean,
    val premioClaimed: Boolean,
    val premioResetsInSeconds: Int,
    val vitrineBeta: Boolean,
    /** `real_billing_ios_enabled` (#65): a vitrine do iPhone só abre com ela ligada. Servidor antigo não manda: falso. */
    val realIosEnabled: Boolean = false
)

/**
 * Resposta de `dobroes-verify` (Play) e `dobroes-verify-ios` (App Store): o status do servidor e os
 * dobrões que a compra vale. [finish] (só iPhone, #65): o servidor já tratou a transação e o app pode
 * finalizá-la; sem isso a App Store devolve a compra no próximo lançamento.
 */
data class DobroesVerifyResult(val status: String, val doubloons: Int, val finish: Boolean = false)

/**
 * Anúncio premiado hoje (#29, `ads_status` em `supabase/ads.sql`): o que cada lugar ainda pode.
 * [enabled] falso (interruptor desligado, iPhone ou servidor fora) esconde todos os botões.
 * [testAds]: conta QA ou do John, usa a unidade de teste do Google. [mileLimit]: saldo zero e o
 * limite de anúncio de milha do dia acabou.
 */
data class AdsStatus(
    val enabled: Boolean,
    val testAds: Boolean,
    val winCan: Boolean,
    val winCap: Int,
    val checkinCan: Boolean,
    val checkinAmount: Int,
    val challengeCan: Boolean,
    val challengeAmount: Int,
    val mileCan: Boolean,
    val mileAmount: Int,
    val mileLimit: Boolean
)

/** Vale de `ad_reward_start`: status (ok | off | limit | not_eligible | already), id e valor. */
data class AdStart(val status: String, val vale: String?, val amount: Int)

/** Situação do vale (applied | pending | expired | unknown) e o valor creditado de fato. */
data class AdValeStatus(val status: String, val amount: Int)

/**
 * Carteira de dobrões no servidor (#34, `supabase/dobroes_saldo.sql`). [wallet] falso = conta ainda no
 * legado (o app abre a carteira); [owned] e [fleets] são os itens que o servidor guarda.
 */
data class WalletState(val balance: Int, val wallet: Boolean, val owned: String, val fleets: String)

/** Resposta de `dobroes_buy`: ok | owned | insufficient | not_found | no_wallet, com o saldo e os itens. */
data class WalletBuy(val status: String, val balance: Int, val owned: String, val fleets: String)

/**
 * Resposta de `award_online_match`: ok | already | no_wallet | not_eligible | no_result | limit | capped,
 * os dobrões pagos e o saldo.
 */
data class OnlineAwardResult(val status: String, val amount: Int, val balance: Int)

/** Compra conferida pelo servidor que ainda não foi somada no saldo deste aparelho. */
data class DobroesPending(val purchaseToken: String, val doubloons: Int, val premio: Boolean)

/**
 * Saldo de milhas náuticas e as regras vigentes (ver `miles_status` em
 * `supabase/economy.sql`) — os números vêm do servidor, ajustáveis sem versão nova.
 */
/**
 * Diário de bordo do dia (ver `supabase/daily.sql`): trilha de 7 dias de check-in e
 * o desafio do dia. [today] é a data de Brasília vinda do servidor — é a chave do
 * progresso do desafio guardado no aparelho.
 */
data class DailyStatus(
    val today: String,
    val streak: Int,
    val checkedIn: Boolean,
    val checkinReward: Int,
    val weekBonus: Int,
    val mission: String,
    val missionTarget: Int,
    val challengeClaimed: Boolean,
    val challengeReward: Int,
    val resetsInSeconds: Int,
    /** Prêmio de retorno (#42): disponível no check-in de hoje, e o valor (servidor antigo: 0/false). */
    val returnReady: Boolean = false,
    val returnDoubloons: Int = 0,
    val returnMiles: Int = 0
)

/**
 * Resultado do check-in: dia da trilha e dobrões a creditar (0 se já tinha feito). O prêmio de
 * retorno (#42) vem à parte, em [returnDoubloons] e [returnMiles] (0 quando não houve, ou servidor antigo).
 */
data class DailyCheckin(
    val streak: Int,
    val doubloons: Int,
    val weekCompleted: Boolean,
    val returnDoubloons: Int = 0,
    val returnMiles: Int = 0
)

/** Novidades de uma versão publicada (tabela `app_releases`, ver `supabase/releases.sql`). */
data class AppRelease(
    val versionName: String,
    val versionCode: Int,
    val notesPt: String,
    val notesEn: String,
    val notesEs: String
)

data class MilesStatus(
    val miles: Int,
    val daily: Int,
    val cap: Int,
    val resetsInSeconds: Int,
    val packSize: Int,
    val packPrice: Int,
    val rankedWin: Int,
    val casualWin: Int
)

/**
 * Retrato e patente públicos de um comandante qualquer — mostrado quando a
 * partida rápida encontra alguém e como nome do adversário durante o combate.
 * Não exige amizade, ao contrário de [FriendProfile].
 */
data class OpponentProfile(
    val username: String,
    val insignia: String,
    val avatar: String,
    val xp: Int,
    val rankedRating: Int,
    /** Bandeira (#124); nulo = sem bandeira (ou servidor sem a coluna). */
    val countryCode: String? = null
)

/**
 * Uma linha do ranking de troféus de uma temporada já encerrada — [tier] é
 * "ouro", "prata", "bronze" ou nulo (sem medalha), calculado no servidor a
 * partir da colocação final.
 */
data class SeasonTrophy(
    val userId: String,
    val username: String,
    val insignia: String,
    val avatar: String,
    val points: Int,
    val position: Long,
    val tier: String?
)

/** Uma jogada trocada na sala — o corpo é sempre uma linha do [Protocol]. */
data class OnlineMessage(val id: Long, val senderId: String, val body: String)

/**
 * Um feedback (bug ou melhoria) já avaliado no servidor. A recompensa só vem
 * preenchida quando [status] é "approved": créditos (bug) ou [rewardCharges]
 * cargas de [rewardAbilityCode] (melhoria). Ver `supabase/feedback.sql`.
 */
data class FeedbackUpdate(
    val id: String,
    val kind: String,
    val status: String,
    val rewardCredits: Int,
    val rewardAbilityCode: String?,
    val rewardCharges: Int,
    val reviewNote: String?
)

/** Um badge conquistado — o rótulo/ícone vêm do catálogo local, ver `game/Badge.kt`. */
data class UserBadge(val code: String, val earnedAt: String)

/** Resultado de uma busca por nome de comandante, para mandar pedido de amizade. */
data class CommanderHit(val id: String, val username: String, val avatar: String = "")

/** Jogador que a conta bloqueou (RPC `my_blocks`, #58). */
data class BlockedPlayer(val userId: String, val username: String, val avatar: String = "")

/** Pedido de amizade — pendente, aceito ou recusado. */
data class Friendship(
    val id: String,
    val requesterId: String,
    val addresseeId: String,
    val requesterUsername: String,
    val addresseeUsername: String,
    val status: String
)

/**
 * Conversa com o Supabase: contas, sincronização da carreira e o modo online
 * (salas de partida e amizades). Implementação nativa por plataforma — no
 * Android e no iOS via HTTP simples, sem biblioteca extra.
 */
expect class CloudApi() {
    suspend fun signUp(email: String, password: String, username: String): CloudResult<Session>
    suspend fun signIn(email: String, password: String): CloudResult<Session>

    /** Troca o token de identidade do Google (ver [GoogleAuth]) por uma sessão do jogo. */
    suspend fun signInWithGoogle(idToken: String): CloudResult<Session>

    /**
     * Troca o token da Apple (ver [AppleAuth]) por uma sessão. [nonce] é o CRU: o GoTrue
     * confere o sha256 dele com o `nonce` do token. No Android fica inerte (só para compilar).
     */
    suspend fun signInWithApple(idToken: String, nonce: String): CloudResult<Session>

    /**
     * Vincula um login (Apple ou Google) à conta da [session] atual (#63): `POST /auth/v1/token?grant_type=id_token`
     * com a sessão no cabeçalho e `link_identity: true`. Duas provas: a sessão e um token novo do provedor.
     * Devolve a sessão (a mesma conta: usuário diferente é falha, `code = "different_user"`). Só o iPhone usa.
     */
    suspend fun linkIdentity(session: Session, provider: String, idToken: String, nonce: String?): CloudResult<Session>

    /** Provedores de login da conta (`app_metadata.providers` do `GET /auth/v1/user`). */
    suspend fun authProviders(session: Session): CloudResult<List<String>>

    /**
     * Revoga o token da Apple na exclusão de conta (Edge `apple-revoke`). Devolve verdadeiro só
     * se a Apple revogou; sem os secrets da Edge ou com falha devolve falso, e a exclusão segue.
     */
    suspend fun revokeApple(session: Session, authorizationCode: String): CloudResult<Boolean>
    suspend fun refresh(refreshToken: String): CloudResult<Session>
    suspend fun loadProfile(session: Session): CloudResult<CloudProfile?>
    suspend fun saveProfile(session: Session, profile: CloudProfile): CloudResult<Unit>

    /**
     * Troca a senha de quem já está logado. O Supabase aceita a troca com só o token
     * de sessão válido, mas exigimos a senha atual antes de chamar isto — reautenticando
     * com [signIn] — para ninguém trocar a senha de uma sessão esquecida aberta.
     */
    suspend fun updatePassword(session: Session, newPassword: String): CloudResult<Unit>

    /**
     * Se a conta tem senha (RPC `account_has_password`). Conta que entrou só com o
     * Google não tem, e o Perfil oferece "Criar senha" em vez de "Trocar senha".
     * Sem linha na resposta conta como "tem senha" (o comportamento de antes).
     */
    suspend fun accountHasPassword(session: Session): CloudResult<Boolean>

    /** Manda o e-mail de "esqueci minha senha" — link de recuperação do Supabase Auth. */
    suspend fun sendPasswordReset(email: String): CloudResult<Unit>

    // ---------------- modo online ----------------

    /**
     * Cria uma sala — de amigo (com [inviteCode]), de partida rápida, ou um convite
     * mirado num amigo específico ([invitedId]) que só ele pode aceitar.
     */
    suspend fun createOnlineMatch(
        session: Session,
        mode: String,
        quick: Boolean,
        inviteCode: String?,
        hostName: String,
        invitedId: String? = null,
        ranked: Boolean = false
    ): CloudResult<OnlineMatch>

    /** Procura uma sala de partida rápida aberta por outra pessoa — do mesmo tipo (ranqueada ou não). */
    suspend fun findQuickMatch(session: Session, mode: String, ranked: Boolean): CloudResult<OnlineMatch?>

    /**
     * Sala de partida rápida esperando adversário, de QUALQUER modo, para o balão
     * "aceitar partida rápida" fora da tela Online — [casual] e [ranked] dizem que
     * tipos o comandante aceita (os dois juntos = "Ambas"). Nunca devolve a própria
     * sala nem convite mirado num amigo; [ignored] são as salas que ele já
     * dispensou com "Agora não" nesta sessão. Via `find_quick_offer` no banco,
     * que também descarta sala parada há mais de 10 minutos pelo relógio do servidor.
     */
    suspend fun findQuickOffer(
        session: Session,
        casual: Boolean,
        ranked: Boolean,
        ignored: Set<String>
    ): CloudResult<OnlineMatch?>

    /** "Agora não" no balão de partida rápida: a sala passa para outro comandante disponível. */
    suspend fun declineQuickOffer(session: Session, matchId: String): CloudResult<Unit>

    /** Procura a sala de um código de convite, se ainda estiver esperando alguém. */
    suspend fun findMatchByCode(session: Session, code: String): CloudResult<OnlineMatch?>

    /**
     * Convite mirado ainda esperando resposta, se algum amigo mandou um pra este
     * comandante — usado pelo banner "fulano te convidou" fora da tela Online.
     */
    suspend fun findPendingInvite(session: Session): CloudResult<OnlineMatch?>

    /**
     * Guarda o token de push deste aparelho (supabase/push.sql). Sem sessão o aparelho
     * fica anônimo e recebe só os avisos gerais; com sessão, também os da conta.
     */
    suspend fun registerPushToken(session: Session?, token: String, platform: String): CloudResult<Unit>

    /**
     * Relata se este aparelho é dos testes automáticos do Google (supabase/test_accounts.sql,
     * #23): grava o diagnóstico da conta nesta versão e, se for, o servidor marca a conta
     * como de teste (fora do ranking e da partida rápida com jogador real).
     */
    suspend fun reportDeviceCheck(session: Session, testLab: Boolean, appVersion: String, platform: String): CloudResult<Unit>

    /** Apaga a conta e tudo dela no servidor (supabase/account.sql). Não tem volta. */
    suspend fun deleteAccount(session: Session): CloudResult<Unit>

    /** Tira o token deste aparelho da conta (ao sair dela). */
    suspend fun unregisterPushToken(session: Session, token: String): CloudResult<Unit>

    /** Recusa um convite mirado sem entrar na sala — o anfitrião para de esperar. */
    suspend fun declineOnlineInvite(session: Session, matchId: String): CloudResult<Unit>

    /**
     * Tenta entrar numa sala como convidado. Devolve nulo quando outra pessoa
     * entrou primeiro (a escrita só grava se a sala ainda estiver vazia).
     */
    suspend fun joinOnlineMatch(session: Session, matchId: String, guestName: String): CloudResult<OnlineMatch?>

    /** Consulta o estado atual da sala — usado para saber se o convidado já entrou. */
    suspend fun getOnlineMatch(session: Session, matchId: String): CloudResult<OnlineMatch?>

    /** Marca a sala como encerrada (partida terminou ou alguém abandonou). */
    suspend fun closeOnlineMatch(session: Session, matchId: String, status: String): CloudResult<Unit>

    /**
     * Grava uma jogada na sala — o corpo é uma linha do [Protocol]. [clientSeq] numera
     * as jogadas deste lado: reenviar a mesma não duplica (índice único no banco).
     */
    suspend fun sendOnlineMessage(session: Session, matchId: String, body: String, clientSeq: Int): CloudResult<Unit>

    /**
     * Bate o ponto de presença na sala e devolve há quantos segundos o adversário
     * bateu o dele (nulo: ele ainda não bateu nenhuma vez — app sem presença).
     */
    suspend fun onlineHeartbeat(session: Session, matchId: String): CloudResult<Int?>

    /** Traz as jogadas novas da sala, mais recentes que [afterId]. */
    suspend fun pollOnlineMessages(session: Session, matchId: String, afterId: Long): CloudResult<List<OnlineMessage>>

    // ---------------- amigos ----------------

    /** Procura comandantes pelo início do nome, para mandar pedido de amizade. */
    suspend fun searchCommander(session: Session, query: String): CloudResult<List<CommanderHit>>

    suspend fun sendFriendRequest(
        session: Session,
        addresseeId: String,
        myUsername: String,
        theirUsername: String
    ): CloudResult<Unit>

    suspend fun respondFriendRequest(session: Session, friendshipId: String, accept: Boolean): CloudResult<Unit>

    suspend fun removeFriendship(session: Session, friendshipId: String): CloudResult<Unit>

    /** Todas as amizades do comandante — pendentes e aceitas, dos dois lados. */
    suspend fun listFriendships(session: Session): CloudResult<List<Friendship>>

    /** Folha de serviço pública de um amigo (exige amizade aceita) — para a tela de perfil dele. */
    /** Avatar de cada pessoa da lista de amigos (aceitos e pedidos), por id. */
    suspend fun friendAvatars(session: Session): CloudResult<Map<String, String>>

    /**
     * Bate o ponto de presença (supabase/presence.sql): [state] é "online" (jogo aberto),
     * "in_match" (em partida — não recebe convite) ou "away" (fechou/minimizou o jogo).
     */
    suspend fun touchPresence(session: Session, state: String, acceptInvites: Boolean, friendOnlinePush: Boolean): CloudResult<Unit>

    /** Presença de cada amigo, por id. */
    suspend fun friendPresence(session: Session): CloudResult<Map<String, FriendPresence>>

    /** Ranqueada entre amigos liberada (chave do servidor, ligada no teste fechado). */
    suspend fun friendRankedAllowed(session: Session): CloudResult<Boolean>

    suspend fun friendProfile(session: Session, friendId: String): CloudResult<FriendProfile?>

    /** Retrato e patente públicos de qualquer comandante — não exige amizade. */
    suspend fun opponentProfile(session: Session, userId: String): CloudResult<OpponentProfile?>

    // ---------------- ranqueada e temporadas ----------------

    /** A temporada corrente (uma das 4 estações do ano), calculada no servidor. */
    suspend fun currentSeason(session: Session): CloudResult<SeasonInfo>

    /** Placar geral (histórico completo, nunca zera). */
    suspend fun leaderboardOverall(session: Session, limit: Int = 50): CloudResult<List<LeaderboardEntry>>

    /** Placar da temporada corrente (reinicia sozinho a cada nova estação). */
    suspend fun leaderboardSeason(session: Session, limit: Int = 50): CloudResult<List<LeaderboardEntry>>

    /** Posição e pontos do próprio comandante — geral (season=false) ou da temporada (season=true). */
    suspend fun myRank(session: Session, season: Boolean): CloudResult<MyRank?>

    /**
     * Ranking de troféus de uma temporada já encerrada. [seasonKey] nulo pega a
     * última temporada fechada automaticamente.
     */
    suspend fun seasonTrophies(session: Session, seasonKey: String? = null): CloudResult<List<SeasonTrophy>>

    /**
     * Fecha o resultado de uma partida ranqueada — idempotente por lado. [accuracy]
     * (0–100) e [shipsLeft] (navios da própria frota ainda de pé) pesam no bônus do
     * vencedor; abandono vai como [won] falso e [accuracy] 0. Nulo quando a sala
     * não é ranqueada ou o comandante não está nela (o servidor não devolve linha).
     */
    suspend fun recordRankedResult(
        session: Session,
        matchId: String,
        won: Boolean,
        accuracy: Int,
        shipsLeft: Int
    ): CloudResult<RankedOutcome?>

    /**
     * Pede a vitória por ausência (RPC `resolve_walkover`, ver `supabase/walkover.sql`): o servidor
     * confere os 60 s sem sinal do adversário desde a entrada e, se valer, grava o WO (e os pontos da
     * ranqueada). Nulo quando a sala não existe ou o comandante não está nela.
     */
    suspend fun resolveWalkover(session: Session, matchId: String): CloudResult<WalkoverOutcome?>

    // ---------------- adversario virtual (#105, supabase/bots.sql) ----------------

    /** Esperas e cotas do bot para a busca atual; nulo se o servidor nao tem a funcao (servidor antigo). */
    suspend fun botWaitInfo(session: Session): CloudResult<BotWaitInfo?>

    /** Fecha a sala rapida do anfitriao sem corrida com quem entra: "cancelled", "joined" ou "invalid". */
    suspend fun cancelQuickRoom(session: Session, matchId: String): CloudResult<String>

    /** O servidor emite a partida contra bot (depois de `cancelQuickRoom` = cancelled). Nulo se a funcao nao existe. */
    suspend fun botMatchStart(session: Session, mode: String, roomId: String, persona: String, appVersion: String): CloudResult<BotStart?>

    /** Os numeros da partida contra o adversario virtual (`bot_match_stats`), gravados antes do relato; o servidor confere. */
    suspend fun botMatchStats(session: Session, botId: String, shots: Int, hits: Int, sunk: Int, turns: Int): CloudResult<Unit>

    /** Revanche contra o adversario virtual (`bot_rematch_start`): mesma modalidade, mesmas cotas e 1 milha. Nulo se a funcao nao existe. */
    suspend fun botRematchStart(session: Session, prevBotId: String, persona: String, appVersion: String): CloudResult<BotStart?>

    /** Fecha a partida casual contra bot. */
    suspend fun botMatchReport(session: Session, botId: String, won: Boolean): CloudResult<Unit>

    /**
     * Conta uma acao do funil (`log_funnel_event`, supabase/funnel.sql, #137): so um contador diario por evento,
     * origem e plataforma, sem identificador de pessoa. Evento fora do catalogo e descartado no servidor; servidor
     * sem a funcao (404) e erro de rede sao ignorados por quem chama (`Funnel.log`).
     */
    suspend fun logFunnelEvent(session: Session, event: String, origin: String, platform: String): CloudResult<Unit>

    /**
     * Conta um evento anonimo da abertura (`log_funnel_open`, supabase/funnel_open.sql, #186). Sem sessao vai com a
     * chave publica (convidado); com sessao o servidor so olha se a conta e de teste ou interna, e nao guarda. Devolve
     * o `interno` efetivo. [backlog] (`evento/origem@dia`) so vale no `login_ok`. 404 (servidor sem a funcao) e erro de
     * rede voltam como falha: o evento fica pendente no aparelho.
     */
    suspend fun logFunnelOpen(
        session: Session?, event: String, origin: String, platform: String, interno: Boolean, backlog: List<String>
    ): CloudResult<Boolean>

    /** Relata a ranqueada contra bot; o servidor decide os pontos (tetos, duracao minima, cotas). */
    suspend fun recordRankedBotResult(session: Session, botId: String, won: Boolean): CloudResult<BotRankedResult?>

    // ---------------- feedback e badges ----------------

    /**
     * Manda um bug ou sugestão — cai numa fila revisada manualmente, nunca creditada
     * na hora. Falha com "feedback_limit" na mensagem quando já há 5 pendentes.
     */
    suspend fun submitFeedback(
        session: Session,
        kind: String,
        message: String,
        appVersion: String,
        platform: String,
        lang: String
    ): CloudResult<Unit>

    /** Feedbacks já avaliados que ainda não foram reivindicados, os mais antigos primeiro. */
    suspend fun pendingFeedbackUpdates(session: Session): CloudResult<List<FeedbackUpdate>>

    /**
     * Reivindica um feedback avaliado e devolve a recompensa — nulo quando já foi
     * reivindicado (por este ou outro aparelho). Só o que volta daqui é aplicado.
     */
    suspend fun claimFeedback(session: Session, feedbackId: String): CloudResult<FeedbackUpdate?>

    /** Badges conquistados pelo comandante — concedidos só pelo servidor. */
    suspend fun myBadges(session: Session): CloudResult<List<UserBadge>>

    /** Loja de dobrões pela Google Play: se a conta é de testador e o que está ligado. */
    suspend fun dobroesStoreStatus(session: Session): CloudResult<DobroesStoreStatus>

    /**
     * Prêmio Beta (#28): pede o resgate do dia ao servidor (RPC `claim_premio_beta`), sem a Play.
     * Devolve o status (premio | already | off | not_beta). O saldo entra pelo [dobroesPending].
     */
    suspend fun dobroesClaimPremio(session: Session): CloudResult<String>

    /**
     * Aviso de lançamento (#36): RPC `launch_notice_status`. [session] nulo = sem login (convidado,
     * chamada anônima). No iPhone nunca pergunta: o aviso é só do Android e devolve falha (= esconde).
     */
    suspend fun launchNoticeStatus(session: Session?, platform: String): CloudResult<LaunchNoticeStatus>

    /** "Entendi": RPC `launch_notice_ack`, a variante é calculada no servidor. */
    suspend fun launchNoticeAck(session: Session): CloudResult<Unit>

    /**
     * Confere uma compra com a Play (Edge `dobroes-verify`): o servidor credita uma
     * vez por token e consome a compra. O saldo entra pelo [dobroesPending]. [origem] =
     * "vitrine" para pacote da vitrine (app 0.33.3+); null mantém o caminho antigo do Prêmio.
     */
    suspend fun dobroesVerify(session: Session, productId: String, purchaseToken: String, origem: String?): CloudResult<DobroesVerifyResult>

    /** Créditos conferidos pelo servidor que este aparelho ainda não somou. */
    suspend fun dobroesPending(session: Session): CloudResult<List<DobroesPending>>

    /** Marca um token como somado no aparelho: o servidor para de devolvê-lo. */
    suspend fun dobroesAck(session: Session, purchaseToken: String): CloudResult<Unit>

    /**
     * Abre a carteira de dobrões da conta (RPC `dobroes_open`, uma vez; repetir só devolve o saldo).
     * [local] é o saldo do aparelho e [delivered] os tokens de compra que ele já somou: o servidor
     * fica com o maior saldo e não soma de novo o que já foi somado.
     */
    suspend fun dobroesOpen(session: Session, local: Int, delivered: List<String>): CloudResult<WalletState>

    /** Saldo e itens do servidor (RPC `dobroes_balance`). */
    suspend fun dobroesBalance(session: Session): CloudResult<WalletState>

    /**
     * Compra no servidor (RPC `dobroes_buy`): [kind] paint | fleet | charge, [item] o id ou o código da
     * habilidade. [request] (só cartucho) é o id de idempotência gerado no aparelho: repetir o mesmo não cobra de novo.
     */
    suspend fun dobroesBuy(session: Session, kind: String, item: String, request: String? = null): CloudResult<WalletBuy>

    /** Recompensa de dobrões de uma partida online ou contra o adversário virtual (RPC `award_match_any`); o servidor confere e paga uma vez por partida. */
    suspend fun awardOnlineMatch(
        session: Session, matchId: String, shots: Int, hits: Int, sunk: Int, turns: Int, victory: Boolean
    ): CloudResult<OnlineAwardResult>

    /** Anúncio premiado (#29): o que cada lugar ainda pode hoje, para [platform] ("android"/"ios"). */
    suspend fun adsStatus(session: Session, platform: String): CloudResult<AdsStatus>

    /** Pede o vale de um anúncio: [ref] e [amount] só no lugar "win" (o servidor corta no teto). */
    suspend fun adRewardStart(session: Session, place: String, ref: String?, amount: Int?): CloudResult<AdStart>

    /**
     * Relata o desfecho que o aparelho viu no anúncio (earned | closed_early | unavailable), só para
     * medição (#95). Melhor esforço: o resultado não muda nada no fluxo; o servidor ignora vale alheio,
     * já aplicado ou já relatado.
     */
    suspend fun adRewardReport(session: Session, vale: String, outcome: String): CloudResult<Unit>

    /** Situação do vale depois do anúncio (applied | pending | expired | unknown) e o valor creditado. */
    suspend fun adRewardStatus(session: Session, vale: String): CloudResult<AdValeStatus>

    /** Saldo de milhas (já com a recarga do dia aplicada) e as regras. */
    suspend fun milesStatus(session: Session): CloudResult<MilesStatus>

    /**
     * Últimas versões publicadas para [platform] ("android"/"ios"), da mais nova para a
     * mais antiga. Leitura pública — funciona também sem conta.
     */
    suspend fun recentReleases(platform: String): CloudResult<List<AppRelease>>

    /** Diário de bordo de hoje: trilha de check-in e desafio do dia. */
    suspend fun dailyStatus(session: Session): CloudResult<DailyStatus>

    /** Faz o check-in do dia (uma vez por dia, travado no servidor). */
    suspend fun dailyCheckin(session: Session): CloudResult<DailyCheckin>

    /** Resgata o desafio do dia — devolve os dobrões (0 se já tinha resgatado). */
    suspend fun claimDailyChallenge(session: Session, mission: String, progress: Int): CloudResult<Int>

    /** Presente de boas-vindas da conta nova (#43): o servidor decide e paga; status ok | already | not_eligible | no_wallet. */
    suspend fun claimWelcomeGift(session: Session): CloudResult<WelcomeGift>

    /** Código de convite da conta (#44, RPC `referral_my_code`); o servidor cria na primeira chamada. */
    suspend fun referralMyCode(session: Session): CloudResult<String>

    /** Digita o código de um amigo (RPC `referral_redeem`): cria a amizade na hora; o prêmio vem na 1ª partida online. */
    suspend fun referralRedeem(session: Session, code: String): CloudResult<ReferralRedeem>

    /** Depois de uma partida online: o servidor paga o convite se a sala valer (RPC `referral_settle`). */
    suspend fun referralSettle(session: Session, matchId: String): CloudResult<ReferralSettle>

    /** Convites que a conta fez e o que já rendeu (RPC `referral_status`). */
    suspend fun referralStatus(session: Session): CloudResult<List<ReferralInvite>>

    /** Marca os prêmios de convite como vistos (RPC `referral_ack`). */
    suspend fun referralAck(session: Session): CloudResult<Unit>

    /** Desafio da semana (#47): missão, progresso e prêmio vindos do servidor; null quando o servidor não o oferece. */
    suspend fun weeklyStatus(session: Session): CloudResult<WeeklyStatus?>

    /** Resgata o prêmio da semana: o servidor confere o progresso, paga e devolve ok, already, not_done, no_wallet ou not_eligible. */
    suspend fun claimWeekly(session: Session): CloudResult<WeeklyClaim>

    /** Gasta 1 milha ao começar a partida online [matchId] — uma vez por sala. Devolve o saldo. */
    suspend fun spendMile(session: Session, matchId: String): CloudResult<Int>

    /** Milhas da vitória na partida [matchId] (ranqueada só se o servidor registrou a vitória). */
    suspend fun awardWinMiles(session: Session, matchId: String): CloudResult<Int>

    /** Soma [packs] pacotes de milhas; conta com carteira é debitada no servidor (sem saldo: falha), no legado o aparelho já descontou. */
    suspend fun buyMiles(session: Session, packs: Int): CloudResult<Int>

    /** Passe da temporada corrente e os preços vigentes. */
    suspend fun seasonPassStatus(session: Session): CloudResult<SeasonPassStatus>

    /** Adere à temporada ('free' ou 'premium') ou faz upgrade de free para premium. */
    suspend fun joinSeason(session: Session, tier: String): CloudResult<SeasonJoin>

    /** Resgata o resultado da última temporada encerrada ainda não vista — nulo se não houver. */
    suspend fun claimSeasonEnd(session: Session): CloudResult<SeasonEnd?>

    /** Troca o nome de guerra pelo servidor, que aplica o filtro (#58): ok, invalid, offensive ou taken. */
    suspend fun setUsername(session: Session, name: String): CloudResult<String>

    /** Bloqueia o jogador (RPC `block_player`): ok, self ou invalid. Desfaz a amizade e vale nos dois sentidos. */
    suspend fun blockPlayer(session: Session, userId: String): CloudResult<String>

    /** Desbloqueia o jogador (RPC `unblock_player`). */
    suspend fun unblockPlayer(session: Session, userId: String): CloudResult<String>

    /** Jogadores que a conta bloqueou, do mais recente ao mais antigo. */
    suspend fun myBlocks(session: Session): CloudResult<List<BlockedPlayer>>

    /** Denuncia o jogador (RPC `report_player`): ok, already, limit, self ou invalid. [reason] e [context] são os códigos de `PlayerSafety.kt`. */
    suspend fun reportPlayer(session: Session, userId: String, reason: String, context: String, matchId: String?): CloudResult<String>

    /** O nome foi trocado à força e a conta ainda não viu o aviso? (RPC `my_name_reset`) */
    suspend fun myNameReset(session: Session): CloudResult<Boolean>

    /** Marca o aviso de nome trocado como visto (RPC `name_reset_ack`). */
    suspend fun nameResetAck(session: Session): CloudResult<Unit>

    /**
     * Chamada genérica a uma RPC que devolve tabela (partida por turnos, #140): cada linha vira um mapa com
     * texto, número, booleano, nulo, lista ou mapa. A leitura dos campos é comum aos dois aparelhos
     * (`AsyncCodec`), para a regra de interpretar a resposta não ficar duplicada em Kotlin e Swift.
     */
    suspend fun rpcRows(session: Session, fn: String, body: Map<String, Any?>): CloudResult<List<Map<String, Any?>>>
}

/** Segundos desde a última batida de ponto (-1 = nunca) e se estava em partida. */
data class FriendPresence(val seenSecs: Int, val inMatch: Boolean, val acceptsInvites: Boolean = true, val xp: Int = -1)
