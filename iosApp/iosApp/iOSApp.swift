import SwiftUI

@main
struct EncryptorIOSApp: App {
    private let crypto = IOSCryptoEngine()
    private let imageFiles = IOSImageFileActions()

    var body: some Scene {
        WindowGroup {
            ContentView(crypto: crypto, imageFiles: imageFiles)
        }
    }
}
