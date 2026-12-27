import UIKit
import SwiftUI
import Shared

struct ContentView: UIViewControllerRepresentable {
    let crypto: IOSCryptoEngine
    let imageFiles: IOSImageFileActions

    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController(engine: crypto, imageFiles: imageFiles)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}
