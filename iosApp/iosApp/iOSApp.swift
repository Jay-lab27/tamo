import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        IosStudioBridge.shared.host = NativeStudioHost()
        IosFormBridge.shared.host = NativeFormHost()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
