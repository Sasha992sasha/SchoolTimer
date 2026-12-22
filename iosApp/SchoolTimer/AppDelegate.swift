import UIKit
import SharedApp
#if WIDGET
import WidgetKit
#endif

@main
class AppDelegate: UIResponder, UIApplicationDelegate {
    func application(_ application: UIApplication,
                     configurationForConnecting session: UISceneSession,
                     options: UIScene.ConnectionOptions) -> UISceneConfiguration {
        let configuration = UISceneConfiguration(name: nil, sessionRole: session.role)
        configuration.delegateClass = SceneDelegate.self
        return configuration
    }
}

class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(_ scene: UIScene, willConnectTo session: UISceneSession,
               options connectionOptions: UIScene.ConnectionOptions) {
        guard let scene = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: scene)
        window.rootViewController = PlatformKt.mainViewController { json in
            #if WIDGET
            guard let directory = FileManager.default.containerURL(
                forSecurityApplicationGroupIdentifier: "group.com.schooltimer.app"
            ) else { return }
            do {
                try Data(json.utf8).write(to: directory.appendingPathComponent("timeline.json"), options: .atomic)
                WidgetCenter.shared.reloadTimelines(ofKind: "SchoolTimer")
            } catch {
                NSLog("SchoolTimer could not update the widget snapshot.")
            }
            #endif
        }
        self.window = window
        window.makeKeyAndVisible()
    }
}
