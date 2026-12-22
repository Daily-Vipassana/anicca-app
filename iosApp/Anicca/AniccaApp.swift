import SwiftUI

@main
struct AniccaApp: App {
    var body: some Scene {
        WindowGroup {
            // The shared Compose screens go here, from the Kotlin framework built by the Gradle module :shared.
            // Until that is wired in, the app shows only its name.
            Text("Anicca")
        }
    }
}
