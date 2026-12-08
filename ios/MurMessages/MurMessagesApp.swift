import SwiftUI
import SwiftData

@main
struct MurMessagesApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }.modelContainer(for: MobileMessage.self)
    }
}
