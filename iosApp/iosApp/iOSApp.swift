import SwiftUI
import UIKit
import UserNotifications
import ComposeApp
#if QA_STOREKIT
import StoreKitTest
#endif

/// Push no iPhone (#14), sem SDK: o sistema entrega o token do APNs e o toque na notificação aqui.
/// O Kotlin pede o registro (`PushMessaging.ios.kt`) e recebe o resultado pelo `PushBridge`.
final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // antes de a abertura terminar: senão o toque que abriu o app fechado se perde
        UNUserNotificationCenter.current().delegate = self
        // compra de dobrões (#65): registra a ponte StoreKit 2 e já escuta Transaction.updates. A vitrine
        // só abre se a flag real_billing_ios_enabled estiver ligada no servidor.
        StoreKitBridge.shared.native = storeKit
        #if QA_STOREKIT
        QAStoreKit.start()
        #endif
        return true
    }

    private let storeKit = StoreKitDriver()

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        let hex = deviceToken.map { String(format: "%02x", $0) }.joined()
        PushBridge.shared.onToken(hex: hex)
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        PushBridge.shared.onError(message: error.localizedDescription)
    }

    /// App aberto: não mostra o aviso (o jogo já tem os balões), só manda reler o servidor, como no Android.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        if let kind = notification.request.content.userInfo["kind"] as? String {
            PushInbox.shared.post(kind: kind)
        }
        completionHandler([])
    }

    /// Toque no aviso: o Kotlin leva à mesma tela que no Android (`screenForPushKind`).
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if let kind = response.notification.request.content.userInfo["kind"] as? String {
            PushInbox.shared.open(kind: kind)
        }
        completionHandler()
    }
}

/// Ponte para o `UIViewController` que o Kotlin cria em
/// `composeApp/src/iosMain/kotlin/br/com/navalbattle/MainViewController.kt`.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea(.all)
                // desafio por link (#140): Universal Link (https://johncoelho.github.io/naval-battle/j/?c=) e
                // a reserva navalbattle://j?c=. O Kotlin confere o endereço (AsyncLink.parse) e ignora o resto.
                .onOpenURL { url in
                    _ = DeepLinkInbox.shared.offer(url: url.absoluteString)
                }
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    if let url = activity.webpageURL {
                        _ = DeepLinkInbox.shared.offer(url: url.absoluteString)
                    }
                }
        }
    }
}

#if QA_STOREKIT
/// Só no job de capturas de revisão (`ios-qa.yml`, modo `capturas-iap`, #65): compilado com
/// `SWIFT_ACTIVE_COMPILATION_CONDITIONS=QA_STOREKIT`, nunca no build da loja. Liga uma sessão do StoreKitTest
/// com os 4 produtos de `tools/ios-qa/NavalIAP.storekit` (copiado para dentro do .app pelo workflow), para a
/// vitrine do simulador mostrar preço e folha de compra reais do StoreKit, sem conta de sandbox.
enum QAStoreKit {
    private static var session: SKTestSession?

    static func start() {
        guard let url = Bundle.main.url(forResource: "NavalIAP", withExtension: "storekit") else { return }
        do {
            let s = try SKTestSession(contentsOf: url)
            s.resetToDefaultState()
            s.clearTransactions()
            s.disableDialogs = false
            session = s
        } catch {
            NSLog("QAStoreKit: sessao nao iniciou: \(error)")
        }
    }
}
#endif
