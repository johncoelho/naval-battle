import XCTest
import UIKit
import ImageIO

/// Capturas de iPhone da App Store em en-US e es-MX (#192). Roda só no CI (`ios-qa.yml`, modo `capturas-loja`), pelo
/// esquema `iosApp-Shots` e o plano `iosApp-Capturas.xctestplan`, num iPhone 16 Plus (1290x2796).
///
/// O app é o de sempre, como convidado e sem conta: o workflow só semeia o idioma (`lang`), `welcome_done`/`guided_done`
/// e as etapas do funil anônimo já "enviadas" (`tools/ios-qa/semear-capturas-loja.py`). Este teste nunca digita nada,
/// não entra em conta e não abre loja nem compra. São 4 telas reais do jogo, sem montagem:
/// 1. `1-sonar.png`: batalha tática contra a IA com o aviso da varredura de sonar;
/// 2. `2-tiro-duplo.png`: o aviso da barragem dupla com o botão 2x Tiro;
/// 3. `3-navio-afundado.png`: o aviso de navio afundado (navio da IA) com o navio revelado na grade;
/// 4. `4-relatorio.png`: relatório de uma partida de 2 jogadores no mesmo aparelho (Clássico), com a carta das duas
///    frotas e o botão de baixo (decisão do PO: opção A do desenho técnico, sem conta e sem banco).
///
/// A grade é um Canvas sem acessibilidade: o teste não usa pixel fixo. Parte de uma estimativa tirada dos rótulos da
/// tela e se calibra pelo próprio jogo: cada tiro devolve no aviso a coordenada atingida ("B4"), e o ajuste por mínimos
/// quadrados liga o ponto tocado à casa (vale também para o tabuleiro deitado do modo local).
/// PNG sem canal alfa; cada captura tem o texto da tela varrido contra `tools/ios-forbidden-terms.txt` e contra textos em
/// português que não podem aparecer em en/es. O resultado vai para o relatório que o portão do workflow lê.
final class AppStoreShotsUITests: XCTestCase {
    private var app: XCUIApplication!
    private var outDir = ""
    private var diagDir = ""
    private var relatorio = ""
    private var idioma = "en-US"
    private var L = Textos.en
    private var termos: [NSRegularExpression] = []
    private let portugues = ["Alvo inimigo", "Navio afundado", "Varredura de sonar", "Barragem dupla", "Sua frota", "Nova partida", "Convidado"]
    private var cacheRx: [String: NSRegularExpression] = [:]

    override func setUpWithError() throws {
        let env = ProcessInfo.processInfo.environment
        try XCTSkipUnless(env["CAPTURAS_LOJA"] == "1", "só roda no modo capturas-loja do ios-qa.yml")
        continueAfterFailure = true
        idioma = env["IDIOMA"] ?? "en-US"
        L = idioma.lowercased().hasPrefix("es") ? Textos.es : Textos.en
        outDir = env["SHOTS_DIR"] ?? (NSTemporaryDirectory() + "capturas-loja")
        diagDir = env["DIAG_DIR"] ?? (outDir + "-diag")
        relatorio = env["RELATORIO"] ?? (diagDir + "/varredura.txt")
        for d in [outDir, diagDir] { try? FileManager.default.createDirectory(atPath: d, withIntermediateDirectories: true) }
        if let caminho = env["TERMS_FILE"], let texto = try? String(contentsOfFile: caminho, encoding: .utf8) {
            for linha in texto.components(separatedBy: .newlines) {
                let l = linha.trimmingCharacters(in: .whitespaces)
                if l.isEmpty || l.hasPrefix("#") { continue }
                if let r = try? NSRegularExpression(pattern: l, options: [.caseInsensitive]) { termos.append(r) }
            }
        }
        XCTAssertFalse(termos.isEmpty, "lista de termos proibidos não carregada (TERMS_FILE)")
        addUIInterruptionMonitor(withDescription: "notificacoes") { alerta in
            let p = NSPredicate(format: "label MATCHES[c] %@", "(?s).*(Don.t Allow|No permitir|Não permitir).*")
            let b = alerta.buttons.matching(p).firstMatch
            if b.exists { b.tap(); return true }
            return false
        }
        print("CAPLOJA idioma=\(idioma) saida=\(outDir)")
    }

    // MARK: - telas 1 a 3: batalha tática contra a IA, sem conta

    func test1_BatalhaTaticaContraIA() throws {
        iniciarApp()
        guard abrirMenu() else { return falha("menu", "o menu do convidado não apareceu em \(idioma)") }
        var feitos = Set<String>()
        var partidas = 0
        let limite = Date().addingTimeInterval(13 * 60)
        while feitos.count < 3 && partidas < 3 && Date() < limite {
            partidas += 1
            guard entrarBatalhaIA(primeira: partidas == 1) else { return falha("batalha-ia", "não chegou à batalha tática (partida \(partidas))") }
            jogarContraIA(feitos: &feitos, limite: limite)
            print("CAPLOJA partida \(partidas) contra a IA terminou; capturas: \(feitos.sorted())")
        }
        for (nome, rotulo) in [("sonar", "1-sonar"), ("dupla", "2-tiro-duplo"), ("afundado", "3-navio-afundado")] where !feitos.contains(nome) {
            falha("captura-\(nome)", "não saiu \(rotulo).png")
        }
    }

    // MARK: - tela 4: relatório de 2 jogadores no mesmo aparelho (Clássico)

    func test2_RelatorioDoisJogadores() throws {
        iniciarApp()
        guard abrirMenu() else { return falha("menu-local", "o menu do convidado não apareceu em \(idioma)") }
        guard tocarTexto("^\\s*" + q(L.tileLocal) + "\\b", 20) else { return falha("local", "botão \(L.tileLocal) não achado") }
        guard tocarTexto("^\\s*" + q(L.classico) + "\\b", 15) else { return falha("local", "modo \(L.classico) não achado") }
        guard tocarTexto("^\\s*" + q(L.comecar) + "\\s*$", 20) else { return falha("local", "botão \(L.comecar) da tela de nomes não achado") }
        guard posicionar() else { return falha("local", "posicionamento do comandante 1") }
        guard tocarTexto("^\\s*" + q(L.tenhoAparelho) + "\\s*$", 20) else { return falha("local", "botão \(L.tenhoAparelho) não achado") }
        guard posicionar() else { return falha("local", "posicionamento do comandante 2") }
        guard let ns = esperar(25, { ns in self.achar(ns, "^\\s*(⇄\\s*)?" + self.q(self.L.inverter) + "\\s*$") != nil ? ns : nil }) else {
            return falha("local", "a batalha de 2 jogadores não abriu (sem o botão \(L.inverter))")
        }
        sleep(2)
        guard jogarLocal(ns) else { return }
        guard let fim = esperar(30, { ns in
            (self.achar(ns, "^\\s*" + self.q(self.L.relatorio)) != nil && self.achar(ns, "^\\s*" + self.q(self.L.novaPartida) + "\\s*$") != nil) ? ns : nil
        }) else { return falha("relatorio", "o relatório não abriu depois da partida") }
        _ = fim
        fecharAvisos(ciclos: 4, soSeguros: true)
        sleep(3)
        let antes = nos()
        guard let carta = achar(antes, "^\\s*" + q(L.carta) + "\\s*$"), app.frame.contains(CGPoint(x: carta.quadro.midX, y: carta.quadro.midY)) else {
            return falha("relatorio", "carta da batalha fora da tela")
        }
        let shot = XCUIScreen.main.screenshot()
        let depois = nos()
        guard achar(depois, "^\\s*" + q(L.novaPartida) + "\\s*$") != nil else { return falha("relatorio", "botão \(L.novaPartida) sumiu na captura") }
        salvar(shot, "4-relatorio", nos: depois)
    }

    // MARK: - fluxo contra a IA

    private func entrarBatalhaIA(primeira: Bool) -> Bool {
        if primeira || achar(nos(), "^\\s*" + q(L.tileIA)) != nil {
            guard tocarTexto("^\\s*" + q(L.tileIA), 20) else { return false }
            guard tocarTexto("^\\s*" + q(L.tatico) + "\\b", 15) else { return false }
        } else {
            // fim de partida: o relatório oferece "Nova partida" no mesmo modo
            guard tocarTexto("^\\s*" + q(L.novaPartida) + "\\s*$", 30) else { return false }
        }
        guard posicionar() else { return false }
        return esperarMinhaVez(40) != nil
    }

    /// Aleatório e Confirmar no posicionamento (o aleatório garante frota completa).
    private func posicionar() -> Bool {
        guard tocarTexto("^\\s*" + q(L.aleatorio) + "\\s*$", 25) else { return false }
        sleep(1)
        guard tocarTexto("^\\s*" + q(L.confirmar) + "\\s*$", 10) else { return false }
        sleep(2)
        return true
    }

    private func jogarContraIA(feitos: inout Set<String>, limite: Date) {
        let mar = Mar()
        var grade: Grade?
        var ultimaDupla = -10, ultimaSonar = -10
        var tentDupla = 0, tentSonar = 0
        var falhas = 0
        var tiros = 0
        // vezes do jogador contadas aqui, para quando o "TURN 03" do topo não for legível
        var minhasVezes = 1
        while feitos.count < 3 && Date() < limite {
            guard let ns = esperarMinhaVez(90) else {
                print("CAPLOJA sem a minha vez (fim de partida?)")
                shotDiag("ia-sem-vez")
                return
            }
            if grade == nil {
                grade = gradeIA(ns)
                print("CAPLOJA grade IA inicial: \(grade!.descricao)")
            }
            guard let g = grade else { return }
            let lidoTopo = turnoAtual(ns)
            let turno = lidoTopo > 0 ? lidoTopo : minhasVezes

            if !feitos.contains("dupla") && tiros >= 3 && turno >= ultimaDupla + 3 && tentDupla < 6 {
                tentDupla += 1
                ultimaDupla = turno
                if capturarDupla() { feitos.insert("dupla") }
                continue
            }
            if !feitos.contains("sonar") && tiros >= 4 && turno >= ultimaSonar + 2 && tentSonar < 10 {
                tentSonar += 1
                ultimaSonar = turno
                if capturarSonar(mar: mar, grade: g) { feitos.insert("sonar") }
                if achar(nos(), "^\\s*" + q(L.suaVez) + "\\s*$") == nil { minhasVezes += 1 }
                continue
            }

            let alvo = mar.proximo()
            let p = g.ponto(alvo)
            let t0 = Date()
            tocar(p)
            tiros += 1
            let leitura = esperar(2.2, passo: 0.12) { ns in self.lerTiroIA(ns, mar: mar) }
            guard let lido = leitura else {
                falhas += 1
                print("CAPLOJA tiro em \(alvo.nome) (\(Int(p.x)),\(Int(p.y))) sem aviso legível (falha \(falhas))")
                if g.amostras.count >= 4 { mar.evitar.insert(alvo) }
                if falhas >= 8 { shotDiag("ia-tiros-sem-aviso"); despejar(nos(), "ia-tiros-sem-aviso"); return }
                continue
            }
            falhas = 0
            let cel = lido.0, res = lido.1, tam = lido.2
            g.registrar(p, cel)
            mar.registrar(cel, res, tamanho: tam)
            if res == .agua { minhasVezes += 1 }
            let dt = Date().timeIntervalSince(t0)
            print("CAPLOJA tiro alvo=\(alvo.nome) casa=\(cel.nome) res=\(res) em \(String(format: "%.2f", dt))s grade=\(g.descricao)")
            if res == .afundou && !feitos.contains("afundado") {
                // a explosão começa ~0,4 s depois do toque; o aviso fica ~1,9 s
                let espera = 0.9 - Date().timeIntervalSince(t0)
                if espera > 0 { usleep(useconds_t(espera * 1_000_000)) }
                let shot = XCUIScreen.main.screenshot()
                let depois = nos()
                if achar(depois, q(L.afundouAviso)) != nil && lerAvisoAfundado(depois, cel) {
                    if salvar(shot, "3-navio-afundado", nos: depois) { feitos.insert("afundado") }
                } else {
                    print("CAPLOJA aviso de navio afundado sumiu antes de confirmar a captura (\(String(format: "%.2f", Date().timeIntervalSince(t0)))s)")
                }
            }
        }
    }

    /// Botão 2x Tiro: a vez continua e o aviso "Barragem dupla" fica ~2,8 s.
    private func capturarDupla() -> Bool {
        let ns = nos()
        guard let b = achar(ns, "^\\s*" + q(L.duplaBotao) + "\\s*$") else {
            print("CAPLOJA botão \(L.duplaBotao) não achado"); despejar(ns, "sem-botao-dupla"); return false
        }
        tocar(CGPoint(x: b.quadro.midX, y: b.quadro.minY - 27))
        guard esperar(1.6, passo: 0.12, { ns in self.achar(ns, self.q(self.L.duplaAviso)) }) != nil else {
            print("CAPLOJA barragem dupla não ativou (recarga?)"); return false
        }
        usleep(450_000)
        let shot = XCUIScreen.main.screenshot()
        let depois = nos()
        guard achar(depois, q(L.duplaAviso)) != nil else { print("CAPLOJA aviso da barragem sumiu antes de confirmar"); return false }
        return salvar(shot, "2-tiro-duplo", nos: depois)
    }

    /// Sonar encerra a vez e a IA responde em ~1,5 s, trocando o aviso: captura logo e confere o aviso depois.
    private func capturarSonar(mar: Mar, grade g: Grade) -> Bool {
        let ns = nos()
        guard let b = achar(ns, "^\\s*SONAR\\s*$") else { print("CAPLOJA botão SONAR não achado"); despejar(ns, "sem-botao-sonar"); return false }
        tocar(CGPoint(x: b.quadro.midX, y: b.quadro.minY - 27))
        guard esperar(1.6, passo: 0.12, { ns in self.achar(ns, self.q(self.L.sonarArmado)) }) != nil else {
            print("CAPLOJA sonar não armou (recarga?)"); return false
        }
        for tentativa in 1...2 {
            let alvo = mar.alvoSonar()
            let p = g.ponto(alvo)
            let t0 = Date()
            tocar(p)
            usleep(420_000)
            let shot = XCUIScreen.main.screenshot()
            let t1 = Date().timeIntervalSince(t0)
            let depois = nos()
            let t2 = Date().timeIntervalSince(t0)
            if achar(depois, q(L.sonarAviso)) != nil {
                print(String(format: "CAPLOJA sonar em %@: captura em %.2fs, conferido em %.2fs", alvo.nome, t1, t2))
                return salvar(shot, "1-sonar", nos: depois)
            }
            print(String(format: "CAPLOJA sonar em %@ sem o aviso na conferência (%.2fs)", alvo.nome, t2))
            // toque fora da grade: o sonar continua armado, tenta de novo no centro
            if tentativa == 1 && achar(depois, q(L.sonarArmado)) != nil { continue }
            break
        }
        return false
    }

    /// Estimativa da grade contra a IA: o alvo fica 10 pt abaixo do rótulo da vez e o aviso (56 pt) entre o alvo e a faixa
    /// de habilidades. O que vale depois é a calibração pelos tiros.
    private func gradeIA(_ ns: [No]) -> Grade {
        let tela = app.frame
        var topo = tela.minY + 200
        if let s = achar(ns, "^\\s*(" + q(L.suaVez) + "|" + q(L.espere) + ")\\s*$") { topo = s.quadro.maxY + 10 }
        var lado: CGFloat = 300
        var abaixo: [CGFloat] = []
        for n in ns where n.quadro.minY > topo + 150 {
            if casa(n.rotulo, "^\\s*" + q(L.habilidades) + "\\s*$") { abaixo.append(n.quadro.minY - 56) }
            if casa(n.rotulo, "^\\s*" + q(L.suaFrota) + "\\s*$") { abaixo.append(n.quadro.minY - 62) }
        }
        if let b = abaixo.min() {
            let l = b - topo
            if l > 180 && l < 440 { lado = l }
        }
        lado = min(lado, tela.width - 32)
        let cel = (lado - 6) / 10
        let o = CGPoint(x: tela.midX - lado / 2 + 3, y: topo + 3)
        let limite = CGRect(x: tela.midX - lado / 2, y: topo, width: lado, height: lado).insetBy(dx: -lado * 0.08, dy: -lado * 0.08)
        return Grade(o: o, u: CGVector(dx: cel, dy: 0), v: CGVector(dx: 0, dy: cel), limite: limite)
    }

    /// Espera a vez do jogador contra a IA. Nil se a partida acabou ou travou.
    private func esperarMinhaVez(_ seg: TimeInterval) -> [No]? {
        let fim = Date().addingTimeInterval(seg)
        while Date() < fim {
            let ns = nos()
            if achar(ns, "^\\s*" + q(L.suaVez) + "\\s*$") != nil { return ns }
            if achar(ns, "^\\s*(" + L.fimIA.map { q($0) }.joined(separator: "|") + ")") != nil || achar(ns, "^\\s*" + q(L.relatorio)) != nil {
                print("CAPLOJA partida contra a IA terminou")
                // espera o relatório para poder pedir nova partida
                _ = esperar(15, { ns in self.achar(ns, "^\\s*" + self.q(self.L.novaPartida) + "\\s*$") })
                return nil
            }
            if let k = achar(ns, "^\\s*" + q(L.continuarJogando) + "\\s*$") { tocar(centro(k)) }
            _ = negarNotificacao()
            usleep(300_000)
        }
        despejar(nos(), "sem-vez")
        return nil
    }

    private func turnoAtual(_ ns: [No]) -> Int {
        for n in ns {
            if let g = grupos(n.rotulo, "^\\s*(?:TURN|TURNO)\\s+(\\d+)\\s*$"), let v = Int(g[0]) { return v }
        }
        return 0
    }

    /// Último tiro do jogador contra a IA, lido do aviso (o da IA leva "Enemy · " / "Sweep at"). Casa já atirada = aviso velho.
    private func lerTiroIA(_ ns: [No], mar: Mar) -> (Cel, Res, Int)? {
        for n in ns where !n.rotulo.isEmpty {
            let r = n.rotulo
            if casa(r, q(L.inimigo)) || casa(r, "\\b" + q(L.varreduraInimiga) + "\\b") { continue }
            guard let g = grupos(r, "(?:^|[\\s,·])([A-J](?:10|[1-9]))\\s*$"), let cel = celula(g[0]) else { continue }
            if mar.tiros[cel] != nil { continue }
            var antes = ""
            if let faixa = r.range(of: g[0], options: .backwards) {
                antes = String(r[..<faixa.lowerBound]).trimmingCharacters(in: .whitespacesAndNewlines)
            }
            if casa(r, "\\b" + q(L.afundouPalavra) + " · " + g[0] + "\\s*$") { return (cel, .afundou, tamanhoNavio(r)) }
            if casa(r, "\\b" + q(L.acertoPalavra) + " · " + g[0] + "\\s*$") { return (cel, .acerto, 0) }
            if antes.hasSuffix("·") { continue }
            return (cel, .agua, 0)
        }
        return nil
    }

    private func lerAvisoAfundado(_ ns: [No], _ cel: Cel) -> Bool {
        ns.contains { casa($0.rotulo, "\\b" + q(L.afundouPalavra) + " · " + cel.nome + "\\s*$") && !casa($0.rotulo, q(L.inimigo)) }
    }

    private func tamanhoNavio(_ texto: String) -> Int {
        for (nome, t) in L.navios where casa(texto, "\\b" + q(nome) + "\\b") { return t }
        return 2
    }

    // MARK: - fluxo de 2 jogadores (tabuleiros deitados)

    /// Joga a partida local até o fim: cada comandante caça e mira pelos avisos ("Miss · Commander 1 · B4").
    private func jogarLocal(_ inicial: [No]) -> Bool {
        let tela = app.frame
        // o conteúdo deitado gira em volta do centro da área segura (iPhone 16 Plus: 59 pt em cima, 34 embaixo)
        let c = CGPoint(x: tela.midX, y: tela.midY + 12)
        if let r = achar(inicial, "^\\s*(⇄\\s*)?" + q(L.inverter) + "\\s*$") {
            print("CAPLOJA botão \(L.inverter) em \(r.quadro) (alto > largo = quadro girado: \(r.quadro.height > r.quadro.width))")
        }
        // conta do layout deitado (LocalBattle.kt): metade de cada comandante acima/abaixo do trilho, tabuleiro ~340 pt,
        // eixo das letras para baixo e o dos números para a esquerda. A calibração pelos tiros corrige o que errar.
        let s: CGFloat = 33.4
        func prior(_ centroTab: CGPoint) -> Grade {
            let u = CGVector(dx: 0, dy: s), v = CGVector(dx: -s, dy: 0)
            let o = CGPoint(x: centroTab.x - 5 * u.dx - 5 * v.dx, y: centroTab.y - 5 * u.dy - 5 * v.dy)
            let lado = 10 * s + 6 + 24
            let lim = CGRect(x: centroTab.x - lado / 2, y: centroTab.y - lado / 2, width: lado, height: lado)
                .intersection(tela.insetBy(dx: 4, dy: 4))
            return Grade(o: o, u: u, v: v, limite: lim)
        }
        var grades = [prior(CGPoint(x: c.x - 14, y: c.y - 229)), prior(CGPoint(x: c.x - 14, y: c.y + 229))]
        let mares = [Mar(), Mar()]
        var vistos = Set<String>()
        var lado = 0
        var falhas = 0
        var trocouPrior = false
        var tiros = 0
        let limite = Date().addingTimeInterval(14 * 60)
        enum Leitura { case fim; case tiro(Int, Cel, Res, Int, String) }
        while Date() < limite && tiros < 400 {
            let alvo = mares[lado].proximo()
            let p = grades[lado].ponto(alvo)
            tocar(p)
            tiros += 1
            let leitura: Leitura? = esperar(3.0, passo: 0.15) { ns in
                if self.fimLocal(ns) { return .fim }
                for n in ns where !n.rotulo.isEmpty && !vistos.contains(n.rotulo) {
                    if let t = self.lerTiroLocal(n.rotulo) { return .tiro(t.0, t.1, t.2, t.3, n.rotulo) }
                }
                return nil
            }
            switch leitura {
            case .some(.fim):
                print("CAPLOJA partida local terminou depois de \(tiros) toques")
                return true
            case .some(.tiro(let quem, let cel, let res, let tam, let texto)):
                vistos.insert(texto)
                if quem != lado { print("CAPLOJA o tiro veio do comandante \(quem + 1), esperado \(lado + 1)") }
                grades[quem].registrar(p, cel)
                mares[quem].registrar(cel, res, tamanho: tam)
                falhas = 0
                if tiros <= 12 || tiros % 10 == 0 { print("CAPLOJA local c\(quem + 1) alvo=\(alvo.nome) casa=\(cel.nome) res=\(res) grade=\(grades[quem].descricao)") }
                if res == .agua {
                    lado = 1 - quem
                    // a vez só troca de quadro depois que o tiro termina de tocar (1,7 s)
                    usleep(2_300_000)
                } else {
                    lado = quem
                }
            case .none:
                falhas += 1
                print("CAPLOJA local c\(lado + 1) toque em \(alvo.nome) (\(Int(p.x)),\(Int(p.y))) sem aviso (falha \(falhas))")
                if let k = achar(nos(), "^\\s*" + q(L.continuarJogando) + "\\s*$") { tocar(centro(k)) }
                if falhas == 2 && !trocouPrior && grades[0].amostras.isEmpty && grades[1].amostras.isEmpty {
                    // o comandante 1 pode estar embaixo: troca as estimativas dos dois quadros
                    print("CAPLOJA trocando as estimativas dos quadros")
                    grades.swapAt(0, 1)
                    trocouPrior = true
                } else if falhas % 3 == 0 {
                    lado = 1 - lado
                } else if grades[lado].amostras.count >= 4 {
                    mares[lado].evitar.insert(alvo)
                }
                if falhas >= 9 {
                    shotDiag("local-sem-aviso"); despejar(nos(), "local-sem-aviso")
                    falha("local", "toques no tabuleiro deitado sem resposta")
                    return false
                }
            }
        }
        shotDiag("local-limite")
        falha("local", "a partida de 2 jogadores não terminou no limite (\(tiros) toques)")
        return false
    }

    private func fimLocal(_ ns: [No]) -> Bool {
        let nomes = "(" + q(L.nome1) + "|" + q(L.nome2) + ")"
        for n in ns where !n.rotulo.isEmpty {
            if casa(n.rotulo, "^\\s*" + nomes + q(L.venceu) + "\\b") { return true }
            if casa(n.rotulo, "^\\s*" + L.vitoriaCartao.replacingOccurrences(of: "%s", with: nomes) + "\\s*$") { return true }
            if casa(n.rotulo, "^\\s*" + q(L.relatorio)) { return true }
        }
        return false
    }

    /// "Miss · Commander 1 · B4", "Direct hit! · Commander 2 · Destroyer hit · C7", "Ship sunk · Commander 1 · Cruiser destroyed · E5".
    private func lerTiroLocal(_ texto: String) -> (Int, Cel, Res, Int)? {
        let principais = "(" + [L.agua, L.acertoMain, L.afundouAviso].map { q($0) }.joined(separator: "|") + ")"
        let nomes = "(" + q(L.nome1) + "|" + q(L.nome2) + ")"
        let palavras = "(?:" + q(L.acertoPalavra) + "|" + q(L.afundouPalavra) + ")"
        let padrao = "^\\s*" + principais + " · " + nomes + " · (?:(.+?) " + palavras + " · )?([A-J](?:10|[1-9]))\\s*$"
        guard let g = grupos(texto, padrao), let cel = celula(g[3]) else { return nil }
        let quem = g[1].lowercased() == L.nome1.lowercased() ? 0 : 1
        let res: Res
        if g[0].lowercased() == L.agua.lowercased() { res = .agua }
        else if g[0].lowercased() == L.afundouAviso.lowercased() { res = .afundou }
        else { res = .acerto }
        return (quem, cel, res, res == .afundou ? tamanhoNavio(g[2]) : 0)
    }

    // MARK: - abertura e avisos

    private func iniciarApp() {
        app = XCUIApplication()
        app.launch()
        sleep(3)
    }

    /// Menu do convidado no idioma da pasta, com os avisos que cobrem a tela fechados.
    private func abrirMenu() -> Bool {
        let fim = Date().addingTimeInterval(120)
        while Date() < fim {
            _ = negarNotificacao()
            let ns = nos()
            if achar(ns, "^\\s*" + q(L.tileLocal) + "\\b") != nil && achar(ns, "^\\s*" + q(L.tileIA)) != nil {
                fecharAvisos(ciclos: 8, soSeguros: false)
                if achar(nos(), "^\\s*" + q(L.tileIA)) != nil { return true }
            }
            if achar(ns, "^\\s*" + q(L.outroIdiomaTile) + "\\b") != nil || achar(ns, "^\\s*2 jogadores\\b") != nil {
                print("CAPLOJA o menu abriu em outro idioma")
                shotDiag("idioma-errado")
                return false
            }
            fecharAvisos(ciclos: 2, soSeguros: false)
            sleep(2)
        }
        shotDiag("sem-menu")
        despejar(nos(), "sem-menu")
        return false
    }

    /// Fecha avisos por prioridade (só botões que dispensam). `soSeguros` = sem PULAR/OK, para o relatório.
    private func fecharAvisos(ciclos: Int, soSeguros: Bool) {
        var prioridade = [
            "FECHAR|Close|Cerrar",
            "VALEU|Thanks|Gracias",
            "AGORA NÃO|Not now|Ahora no",
            "ENTENDI|Got it|Entendido",
            "DEPOIS|Later|Después",
        ]
        if !soSeguros { prioridade += ["PULAR|Skip|Saltar", "OK"] }
        var vazios = 0
        for _ in 0..<ciclos {
            if negarNotificacao() { vazios = 0; sleep(1); continue }
            let ns = nos()
            var feito = false
            for p in prioridade {
                let padrao = "^\\s*(" + p + ")[ !.]*(\\n.*)?$"
                if let n = ns.first(where: { $0.tipo == .button && self.casa($0.rotulo, padrao) && self.visivel($0) }) ?? ns.first(where: { self.casa($0.rotulo, padrao) && self.visivel($0) }) {
                    print("CAPLOJA aviso: tocando \(n.rotulo.prefix(20))")
                    tocar(centro(n))
                    feito = true
                    break
                }
            }
            if feito { vazios = 0; sleep(2) } else { vazios += 1; if vazios >= 2 { break }; sleep(1) }
        }
    }

    /// Alerta de notificações do sistema: sempre negado.
    private func negarNotificacao() -> Bool {
        let sb = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let p = NSPredicate(format: "label MATCHES[c] %@", "(?s).*(Don.t Allow|No permitir|Não permitir).*")
        let b = sb.buttons.matching(p).firstMatch
        if b.exists { b.tap(); print("CAPLOJA alerta de notificações negado"); return true }
        return false
    }

    // MARK: - captura e varredura

    /// Grava o PNG sem canal alfa e varre o texto da tela. Achado = falha e o PNG vai para o diagnóstico.
    @discardableResult
    private func salvar(_ shot: XCUIScreenshot, _ nome: String, nos ns: [No]) -> Bool {
        let rotulos = ns.map { $0.rotulo }.filter { !$0.isEmpty }
        var achados: [String] = []
        for r in rotulos {
            let faixa = NSRange(r.startIndex..., in: r)
            for t in termos where t.firstMatch(in: r, range: faixa) != nil { achados.append("termo /\(t.pattern)/ em \"\(r.prefix(50))\"") }
            for pt in portugues where r.range(of: pt, options: [.caseInsensitive, .diacriticInsensitive]) != nil {
                achados.append("português \"\(pt)\" em \"\(r.prefix(50))\"")
            }
        }
        if rotulos.count < 8 { achados.append("só \(rotulos.count) rótulos na tela (árvore vazia?)") }
        let ok = achados.isEmpty
        let destino = ok ? outDir : diagDir
        let url = URL(fileURLWithPath: destino).appendingPathComponent("\(nome).png")
        do { try semAlfa(shot.image).write(to: url) } catch { XCTFail("Não gravou \(url.path): \(error)"); return false }
        anotar("VARREDURA \(idioma) \(nome).png \(ok ? "OK" : "FALHA") rotulos=\(rotulos.count)\(ok ? "" : " " + achados.joined(separator: "; "))")
        if !ok { XCTFail("\(nome): \(achados.joined(separator: "; "))") }
        print("CAPLOJA captura \(nome) \(ok ? "OK" : "FALHA")")
        return ok
    }

    /// Redesenha num bitmap RGB sem alfa (`noneSkipLast`) e grava PNG pelo ImageIO: o `pngData()` do
    /// `UIGraphicsImageRenderer` opaco ainda saía RGBA (run 47404853867). Tamanho em pixels da tela.
    private func semAlfa(_ img: UIImage) -> Data {
        guard let cg = img.cgImage else { return img.pngData() ?? Data() }
        let w = cg.width, h = cg.height
        let cor = CGColorSpace(name: CGColorSpace.sRGB) ?? CGColorSpaceCreateDeviceRGB()
        guard let ctx = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: 0, space: cor,
                                  bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue) else { return img.pngData() ?? Data() }
        ctx.setFillColor(UIColor.black.cgColor)
        ctx.fill(CGRect(x: 0, y: 0, width: w, height: h))
        ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
        guard let opaca = ctx.makeImage() else { return img.pngData() ?? Data() }
        let dados = NSMutableData()
        guard let destino = CGImageDestinationCreateWithData(dados as CFMutableData, "public.png" as CFString, 1, nil) else {
            return img.pngData() ?? Data()
        }
        CGImageDestinationAddImage(destino, opaca, nil)
        guard CGImageDestinationFinalize(destino) else { return img.pngData() ?? Data() }
        print("CAPLOJA png \(w)x\(h) alfa=\(opaca.alphaInfo.rawValue)")
        return dados as Data
    }

    private func anotar(_ linha: String) {
        let dados = (linha + "\n").data(using: .utf8)!
        if let h = FileHandle(forWritingAtPath: relatorio) {
            h.seekToEndOfFile(); h.write(dados); h.closeFile()
        } else {
            FileManager.default.createFile(atPath: relatorio, contents: dados)
        }
    }

    private func shotDiag(_ nome: String) {
        let url = URL(fileURLWithPath: diagDir).appendingPathComponent("diagnostico-\(nome).png")
        try? semAlfa(XCUIScreen.main.screenshot().image).write(to: url)
    }

    private func despejar(_ ns: [No], _ onde: String) {
        let linhas = ns.filter { !$0.rotulo.isEmpty }.prefix(120).map { "\($0.tipo.rawValue) \(Int($0.quadro.minX)),\(Int($0.quadro.minY)) \(Int($0.quadro.width))x\(Int($0.quadro.height)) \"\($0.rotulo.replacingOccurrences(of: "\n", with: "⏎").prefix(70))\"" }
        print("CAPLOJA ARVORE[\(onde)] \(linhas.count) rótulos:\n" + linhas.joined(separator: "\n"))
    }

    private func falha(_ etapa: String, _ msg: String) {
        anotar("FALHA \(idioma) \(etapa): \(msg)")
        shotDiag(etapa)
        despejar(nos(), etapa)
        XCTFail("\(etapa): \(msg)")
    }

    // MARK: - árvore de acessibilidade

    private struct No {
        let tipo: XCUIElement.ElementType
        let rotulo: String
        let quadro: CGRect
    }

    /// Uma leitura só da árvore (snapshot): rótulo, tipo e quadro de cada elemento.
    private func nos() -> [No] {
        guard let raiz = try? app.snapshot() else { return [] }
        var out: [No] = []
        var pilha: [XCUIElementSnapshot] = [raiz]
        while let n = pilha.popLast() {
            out.append(No(tipo: n.elementType, rotulo: n.label, quadro: n.frame))
            pilha.append(contentsOf: n.children)
        }
        return out
    }

    private func visivel(_ n: No) -> Bool {
        n.quadro.width > 1 && n.quadro.height > 1 && app.frame.contains(CGPoint(x: n.quadro.midX, y: n.quadro.midY))
    }

    /// Primeiro elemento visível cujo rótulo casa (busca, sem diferenciar maiúsculas); botões primeiro.
    private func achar(_ ns: [No], _ padrao: String) -> No? {
        let c = ns.filter { !$0.rotulo.isEmpty && visivel($0) && casa($0.rotulo, padrao) }
        return c.first(where: { $0.tipo == .button }) ?? c.sorted(by: { $0.quadro.minY < $1.quadro.minY }).first
    }

    private func esperar<T>(_ seg: TimeInterval, passo: TimeInterval = 0.4, _ f: ([No]) -> T?) -> T? {
        let fim = Date().addingTimeInterval(seg)
        repeat {
            if let v = f(nos()) { return v }
            usleep(useconds_t(passo * 1_000_000))
        } while Date() < fim
        return nil
    }

    @discardableResult
    private func tocarTexto(_ padrao: String, _ seg: TimeInterval) -> Bool {
        guard let n = esperar(seg, { ns in self.achar(ns, padrao) }) else {
            print("CAPLOJA não achei /\(padrao)/")
            despejar(nos(), "sem-\(padrao.prefix(20))")
            return false
        }
        tocar(centro(n))
        sleep(1)
        return true
    }

    private func centro(_ n: No) -> CGPoint { CGPoint(x: n.quadro.midX, y: n.quadro.midY) }

    private func tocar(_ p: CGPoint) {
        app.coordinate(withNormalizedOffset: .zero).withOffset(CGVector(dx: p.x, dy: p.y)).tap()
    }

    // MARK: - texto

    private func q(_ s: String) -> String { NSRegularExpression.escapedPattern(for: s) }

    private func rx(_ p: String) -> NSRegularExpression? {
        if let r = cacheRx[p] { return r }
        guard let r = try? NSRegularExpression(pattern: p, options: [.caseInsensitive, .dotMatchesLineSeparators]) else {
            print("CAPLOJA regex inválida: \(p)"); return nil
        }
        cacheRx[p] = r
        return r
    }

    private func casa(_ s: String, _ p: String) -> Bool {
        guard let r = rx(p) else { return false }
        return r.firstMatch(in: s, range: NSRange(s.startIndex..., in: s)) != nil
    }

    /// Grupos de captura do primeiro casamento ("" para grupo ausente).
    private func grupos(_ s: String, _ p: String) -> [String]? {
        guard let r = rx(p), let m = r.firstMatch(in: s, range: NSRange(s.startIndex..., in: s)) else { return nil }
        var out: [String] = []
        if m.numberOfRanges > 1 {
            for i in 1..<m.numberOfRanges {
                if let rr = Range(m.range(at: i), in: s) { out.append(String(s[rr])) } else { out.append("") }
            }
        }
        return out
    }
}

// MARK: - modelo do tabuleiro

private struct Cel: Hashable {
    let x: Int
    let y: Int
    var nome: String { String(Character(UnicodeScalar(UInt8(65 + x)))) + String(y + 1) }
}

private func celula(_ s: String) -> Cel? {
    guard let f = s.unicodeScalars.first, f.value >= 65, f.value <= 74, let n = Int(s.dropFirst()), n >= 1, n <= 10 else { return nil }
    return Cel(x: Int(f.value) - 65, y: n - 1)
}

private enum Res: Equatable { case agua, acerto, afundou }

/// Ponto da tela de cada casa: p = o + (x + 0,5)·u + (y + 0,5)·v. Começa pela estimativa e se ajusta pelos tiros.
private final class Grade {
    private let o0: CGPoint
    private let u0: CGVector
    private let v0: CGVector
    private(set) var o: CGPoint
    private(set) var u: CGVector
    private(set) var v: CGVector
    let limite: CGRect
    private(set) var amostras: [(CGPoint, Cel)] = []

    init(o: CGPoint, u: CGVector, v: CGVector, limite: CGRect) {
        o0 = o; u0 = u; v0 = v
        self.o = o; self.u = u; self.v = v
        self.limite = limite
    }

    var descricao: String {
        String(format: "o=(%.0f,%.0f) u=(%.1f,%.1f) v=(%.1f,%.1f) n=%d", o.x, o.y, u.dx, u.dy, v.dx, v.dy, amostras.count)
    }

    func bruto(_ c: Cel) -> CGPoint {
        let a = CGFloat(c.x) + 0.5, b = CGFloat(c.y) + 0.5
        return CGPoint(x: o.x + a * u.dx + b * v.dx, y: o.y + a * u.dy + b * v.dy)
    }

    func ponto(_ c: Cel) -> CGPoint {
        let p = bruto(c)
        return CGPoint(x: min(max(p.x, limite.minX + 3), limite.maxX - 3), y: min(max(p.y, limite.minY + 3), limite.maxY - 3))
    }

    func registrar(_ p: CGPoint, _ c: Cel) {
        amostras.append((p, c))
        ajustar()
    }

    private func ajustar() {
        if naoColineares(amostras), let f = minimos(amostras), sensato(f.1, f.2) {
            let no = f.0, nu = f.1, nv = f.2
            // segunda passada sem as amostras que destoam mais de uma casa (toque automático do relógio, por exemplo)
            let s = (hypot(nu.dx, nu.dy) + hypot(nv.dx, nv.dy)) / 2
            let filtradas = amostras.filter { item in
                let a = CGFloat(item.1.x) + 0.5, b = CGFloat(item.1.y) + 0.5
                return hypot(item.0.x - (no.x + a * nu.dx + b * nv.dx), item.0.y - (no.y + a * nu.dy + b * nv.dy)) <= s
            }
            o = no; u = nu; v = nv
            if filtradas.count >= 4 && filtradas.count < amostras.count && naoColineares(filtradas),
               let f2 = minimos(filtradas), sensato(f2.1, f2.2) {
                o = f2.0; u = f2.1; v = f2.2
            }
            return
        }
        // poucas amostras: só desloca a estimativa (no máximo 1,5 casa)
        var dx: CGFloat = 0, dy: CGFloat = 0
        for (p, c) in amostras {
            let a = CGFloat(c.x) + 0.5, b = CGFloat(c.y) + 0.5
            dx += p.x - (o0.x + a * u0.dx + b * v0.dx)
            dy += p.y - (o0.y + a * u0.dy + b * v0.dy)
        }
        let n = CGFloat(amostras.count)
        let teto = 1.5 * (hypot(u0.dx, u0.dy) + hypot(v0.dx, v0.dy)) / 2
        dx = min(max(dx / n, -teto), teto)
        dy = min(max(dy / n, -teto), teto)
        o = CGPoint(x: o0.x + dx, y: o0.y + dy); u = u0; v = v0
    }

    private func naoColineares(_ a: [(CGPoint, Cel)]) -> Bool {
        let cs = Array(Set(a.map { $0.1 }))
        guard cs.count >= 3 else { return false }
        for i in 0..<cs.count { for j in (i + 1)..<cs.count { for k in (j + 1)..<cs.count {
            let cross = (cs[j].x - cs[i].x) * (cs[k].y - cs[i].y) - (cs[j].y - cs[i].y) * (cs[k].x - cs[i].x)
            if cross != 0 { return true }
        } } }
        return false
    }

    private func sensato(_ a: CGVector, _ b: CGVector) -> Bool {
        let la = hypot(a.dx, a.dy), lb = hypot(b.dx, b.dy)
        guard la > 12, la < 70, lb > 12, lb < 70, la / lb > 0.7, la / lb < 1.4 else { return false }
        return abs(a.dx * b.dx + a.dy * b.dy) / (la * lb) < 0.35
    }

    private func minimos(_ a: [(CGPoint, Cel)]) -> (CGPoint, CGVector, CGVector)? {
        var m = [[Double]](repeating: [0, 0, 0], count: 3)
        var bx = [0.0, 0.0, 0.0], by = [0.0, 0.0, 0.0]
        for (p, c) in a {
            let r = [1.0, Double(c.x) + 0.5, Double(c.y) + 0.5]
            for i in 0..<3 {
                for j in 0..<3 { m[i][j] += r[i] * r[j] }
                bx[i] += r[i] * Double(p.x)
                by[i] += r[i] * Double(p.y)
            }
        }
        guard let sx = resolver(m, bx), let sy = resolver(m, by) else { return nil }
        return (CGPoint(x: sx[0], y: sy[0]), CGVector(dx: sx[1], dy: sy[1]), CGVector(dx: sx[2], dy: sy[2]))
    }

    private func resolver(_ m: [[Double]], _ b: [Double]) -> [Double]? {
        func det(_ m: [[Double]]) -> Double {
            let a = m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1])
            let c = m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0])
            let d = m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0])
            return a - c + d
        }
        let d = det(m)
        if abs(d) < 1e-3 { return nil }
        var out: [Double] = []
        for k in 0..<3 {
            var mk = m
            for i in 0..<3 { mk[i][k] = b[i] }
            out.append(det(mk) / d)
        }
        return out
    }
}

/// O que um comandante sabe do mar que ataca: tiros, acertos abertos e navios afundados. Caça em xadrez e mira nos vizinhos.
private final class Mar {
    var tiros: [Cel: Res] = [:]
    var afundadas = Set<Cel>()
    var evitar = Set<Cel>()
    /// Primeiros alvos perto do centro e fora de linha: a calibração precisa de casas espalhadas.
    private var inicio = [Cel(x: 3, y: 3), Cel(x: 6, y: 6), Cel(x: 3, y: 6), Cel(x: 6, y: 3)]
    private let caca: [Cel]
    private let todas: [Cel]

    init() {
        var t: [Cel] = []
        for y in 0..<10 { for x in 0..<10 { t.append(Cel(x: x, y: y)) } }
        todas = t
        caca = t.filter { ($0.x + $0.y) % 2 == 0 }.sorted { ($0.x * 37 + $0.y * 11) % 50 < ($1.x * 37 + $1.y * 11) % 50 }
    }

    private var abertos: Set<Cel> {
        Set(tiros.filter { $0.value != .agua && !afundadas.contains($0.key) }.map { $0.key })
    }

    func livre(_ c: Cel) -> Bool {
        c.x >= 0 && c.x < 10 && c.y >= 0 && c.y < 10 && tiros[c] == nil && !evitar.contains(c)
    }

    func proximo() -> Cel {
        let ab = abertos
        if !ab.isEmpty {
            var candidatos: [Cel] = []
            for h in ab {
                for (dx, dy) in [(1, 0), (0, 1)] where ab.contains(Cel(x: h.x + dx, y: h.y + dy)) || ab.contains(Cel(x: h.x - dx, y: h.y - dy)) {
                    var a = h
                    while ab.contains(Cel(x: a.x + dx, y: a.y + dy)) { a = Cel(x: a.x + dx, y: a.y + dy) }
                    var b = h
                    while ab.contains(Cel(x: b.x - dx, y: b.y - dy)) { b = Cel(x: b.x - dx, y: b.y - dy) }
                    candidatos.append(Cel(x: a.x + dx, y: a.y + dy))
                    candidatos.append(Cel(x: b.x - dx, y: b.y - dy))
                }
            }
            if let c = candidatos.first(where: { livre($0) }) { return c }
            for h in ab {
                for (dx, dy) in [(1, 0), (-1, 0), (0, 1), (0, -1)] where livre(Cel(x: h.x + dx, y: h.y + dy)) { return Cel(x: h.x + dx, y: h.y + dy) }
            }
        }
        while let c = inicio.first {
            if livre(c) { return c }
            inicio.removeFirst()
        }
        if let c = caca.first(where: { livre($0) }) { return c }
        if let c = todas.first(where: { livre($0) }) { return c }
        evitar.removeAll()
        return todas.first(where: { livre($0) }) ?? Cel(x: 0, y: 0)
    }

    /// Centro do sonar: casa do miolo com mais vizinhos ainda não atirados.
    func alvoSonar() -> Cel {
        var melhor = Cel(x: 4, y: 4), nota = -1
        for y in 1...8 { for x in 1...8 {
            var n = 0
            for dy in -1...1 { for dx in -1...1 where tiros[Cel(x: x + dx, y: y + dy)] == nil { n += 1 } }
            let centro = 10 - abs(x - 4) - abs(y - 4)
            if n * 20 + centro > nota { nota = n * 20 + centro; melhor = Cel(x: x, y: y) }
        } }
        return melhor
    }

    func registrar(_ c: Cel, _ r: Res, tamanho: Int) {
        tiros[c] = r
        evitar.remove(c)
        if let i = inicio.firstIndex(of: c) { inicio.remove(at: i) }
        if r == .afundou { marcarAfundado(c, max(tamanho, 2)) }
    }

    /// O navio afundado é a linha de acertos abertos que passa pela casa, do tamanho dele.
    private func marcarAfundado(_ c: Cel, _ k: Int) {
        let ab = abertos
        afundadas.insert(c)
        var melhor: [Cel] = [c]
        for (dx, dy) in [(1, 0), (0, 1)] {
            var linha = [c]
            var a = Cel(x: c.x + dx, y: c.y + dy)
            while ab.contains(a) { linha.append(a); a = Cel(x: a.x + dx, y: a.y + dy) }
            var b = Cel(x: c.x - dx, y: c.y - dy)
            while ab.contains(b) { linha.append(b); b = Cel(x: b.x - dx, y: b.y - dy) }
            if linha.count >= k && (melhor.count < k || linha.count < melhor.count) { melhor = linha }
            else if melhor.count < k && linha.count > melhor.count { melhor = linha }
        }
        let ordem = melhor.sorted { abs($0.x - c.x) + abs($0.y - c.y) < abs($1.x - c.x) + abs($1.y - c.y) }
        for x in ordem.prefix(k) { afundadas.insert(x) }
    }
}

// MARK: - textos do app (composeApp/.../i18n/Strings.kt), sem regex: o teste escapa

private struct Textos {
    let tileIA: String
    let tileLocal: String
    let outroIdiomaTile: String
    let tatico: String
    let classico: String
    let aleatorio: String
    let confirmar: String
    let comecar: String
    let tenhoAparelho: String
    let suaVez: String
    let espere: String
    let habilidades: String
    let suaFrota: String
    let duplaBotao: String
    let sonarArmado: String
    let sonarAviso: String
    let duplaAviso: String
    let afundouAviso: String
    let acertoMain: String
    let agua: String
    let acertoPalavra: String
    let afundouPalavra: String
    let inimigo: String
    let varreduraInimiga: String
    let venceu: String
    /// Regex com %s no lugar do nome.
    let vitoriaCartao: String
    let relatorio: String
    let carta: String
    let novaPartida: String
    let inverter: String
    let continuarJogando: String
    let nome1: String
    let nome2: String
    let fimIA: [String]
    let navios: [(String, Int)]

    static let en = Textos(
        tileIA: "vs. AI", tileLocal: "2 players", outroIdiomaTile: "2 jugadores",
        tatico: "TACTICAL", classico: "CLASSIC", aleatorio: "Random", confirmar: "Confirm", comecar: "Start",
        tenhoAparelho: "I have the device",
        suaVez: "Your turn · awaiting coordinates", espere: "Stand by", habilidades: "Tactical abilities", suaFrota: "Your fleet",
        duplaBotao: "2X SHOT", sonarArmado: "Sonar ping: tap the target",
        sonarAviso: "Sonar sweep", duplaAviso: "Double barrage", afundouAviso: "Ship sunk", acertoMain: "Direct hit!", agua: "Miss",
        acertoPalavra: "hit", afundouPalavra: "destroyed", inimigo: "Enemy · ", varreduraInimiga: "Sweep at",
        venceu: " won", vitoriaCartao: "%s wins",
        relatorio: "Battle report", carta: "Battle chart", novaPartida: "New match", inverter: "Swap", continuarJogando: "Keep playing",
        nome1: "Commander 1", nome2: "Commander 2",
        fimIA: ["Enemy fleet neutralized", "We lost contact"],
        navios: [("Carrier", 5), ("Battleship", 4), ("Cruiser", 3), ("Submarine", 3), ("Destroyer", 2)]
    )

    static let es = Textos(
        tileIA: "vs. IA", tileLocal: "2 jugadores", outroIdiomaTile: "2 players",
        tatico: "TÁCTICO", classico: "CLÁSICO", aleatorio: "Aleatorio", confirmar: "Confirmar", comecar: "Empezar",
        tenhoAparelho: "Tengo el aparato",
        suaVez: "Tu turno · esperando coordenadas", espere: "Espere", habilidades: "Habilidades tácticas", suaFrota: "Tu flota",
        duplaBotao: "2X TIRO", sonarArmado: "Ping de sonar: toca el objetivo",
        sonarAviso: "Barrido de sonar", duplaAviso: "Doble andanada", afundouAviso: "Barco hundido", acertoMain: "¡Impacto directo!", agua: "Al agua",
        acertoPalavra: "alcanzado", afundouPalavra: "abatido", inimigo: "Enemigo · ", varreduraInimiga: "Barrido en",
        venceu: " ganó", vitoriaCartao: "Victoria de %s",
        relatorio: "Informe de combate", carta: "Carta de la batalla", novaPartida: "Nueva partida", inverter: "Invertir", continuarJogando: "Seguir jugando",
        nome1: "Comandante 1", nome2: "Comandante 2",
        fimIA: ["Flota enemiga neutralizada", "Perdimos el contacto"],
        navios: [("Portaaviones", 5), ("Acorazado", 4), ("Crucero", 3), ("Submarino", 3), ("Destructor", 2)]
    )
}
