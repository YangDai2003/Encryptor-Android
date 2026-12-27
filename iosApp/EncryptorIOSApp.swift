import SwiftUI
import ComposeApp

@main
struct EncryptorIOSApp: App {
    private let crypto = IOSCryptoEngine()
    private let imageFiles = IOSImageFileActions()

    var body: some Scene {
        WindowGroup {
            EncryptorContentView(crypto: crypto, imageFiles: imageFiles)
        }
    }
}

private struct EncryptorContentView: UIViewControllerRepresentable {
    let crypto: IOSCryptoEngine
    let imageFiles: IOSImageFileActions

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(engine: crypto, imageFiles: imageFiles)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
