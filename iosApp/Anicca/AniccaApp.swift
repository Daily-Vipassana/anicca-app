import Shared
import SwiftUI
import WidgetKit

@main
struct AniccaApp: App {
    init() {
        IosWidgetKt.reloadWidgets = { WidgetCenter.shared.reloadAllTimelines() }
        IosAppContainerKt.startFirebase()
    }

    var body: some Scene {
        WindowGroup {
            SharedScreens()
                .ignoresSafeArea()
                // Google sends the person back here after sign-in.
                .onOpenURL { url in _ = IosGoogleAuthKt.handleSignInUrl(url: url) }
        }
    }
}

/// The shared Compose screens from the Gradle module :shared.
struct SharedScreens: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        IosAppContainerKt.appViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
