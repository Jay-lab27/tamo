import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        IosStudioBridge.shared.host = NativeStudioHost()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
