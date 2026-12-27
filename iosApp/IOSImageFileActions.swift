import Foundation
import UniformTypeIdentifiers
import UIKit
import ComposeApp

final class IOSImageFileActions: NSObject, ImageFileActions {
    private var pickerDelegate: IOSDocumentPickerDelegate?

    func shareText(text: String, onFailure: @escaping (String) -> KotlinUnit) {
        guard let root = Self.rootViewController() else {
            _ = onFailure("Unable to open the share sheet")
            return
        }
        let controller = UIActivityViewController(activityItems: [text], applicationActivities: nil)
        if let popover = controller.popoverPresentationController {
            popover.sourceView = root.view
            popover.sourceRect = CGRect(
                x: root.view.bounds.midX,
                y: root.view.bounds.midY,
                width: 0,
                height: 0
            )
            popover.permittedArrowDirections = []
        }
        root.present(controller, animated: true)
    }

    func shareEncryptedFile(content: String, onFailure: @escaping (String) -> KotlinUnit) {
        guard let root = Self.rootViewController() else {
            _ = onFailure("Unable to open the share sheet")
            return
        }
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("encrypted-image.txt")
        do {
            try Data(content.utf8).write(to: url)
            let controller = UIActivityViewController(activityItems: [url], applicationActivities: nil)
            if let popover = controller.popoverPresentationController {
                popover.sourceView = root.view
                popover.sourceRect = CGRect(
                    x: root.view.bounds.midX,
                    y: root.view.bounds.midY,
                    width: 0,
                    height: 0
                )
                popover.permittedArrowDirections = []
            }
            root.present(controller, animated: true)
        } catch {
            _ = onFailure(error.localizedDescription)
        }
    }

    func pickImage(
        onSelected: @escaping (String?) -> KotlinUnit,
        onFailure: @escaping (String) -> KotlinUnit
    ) {
        pick(contentTypes: [.image], read: { url in
            try Data(contentsOf: url).base64EncodedString()
        }, onSelected: onSelected, onFailure: onFailure)
    }

    func pickEncryptedFile(
        onSelected: @escaping (String?) -> KotlinUnit,
        onFailure: @escaping (String) -> KotlinUnit
    ) {
        pick(contentTypes: [.plainText], read: { url in
            guard let text = String(data: try Data(contentsOf: url), encoding: .utf8) else {
                throw Self.fileError("Encrypted file is not UTF-8 text")
            }
            return text
        }, onSelected: onSelected, onFailure: onFailure)
    }

    func saveEncryptedFile(content: String, onFailure: @escaping (String) -> KotlinUnit) {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("encrypted-image.txt")
        do {
            try Data(content.utf8).write(to: url)
            export(url, onFailure: onFailure)
        } catch {
            _ = onFailure(error.localizedDescription)
        }
    }

    func saveDecryptedImage(base64Image: String, onFailure: @escaping (String) -> KotlinUnit) {
        guard let data = Data(base64Encoded: base64Image, options: .ignoreUnknownCharacters) else {
            _ = onFailure("Decrypted image data is not valid Base64")
            return
        }
        let ext = Self.imageExtension(data)
        guard ext != "bin" else {
            _ = onFailure("Unsupported decrypted image format")
            return
        }
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("decrypted-image.\(ext)")
        do {
            try data.write(to: url)
            export(url, onFailure: onFailure)
        } catch {
            _ = onFailure(error.localizedDescription)
        }
    }

    private func pick(
        contentTypes: [UTType],
        read: @escaping (URL) throws -> String,
        onSelected: @escaping (String?) -> KotlinUnit,
        onFailure: @escaping (String) -> KotlinUnit
    ) {
        guard let root = Self.rootViewController() else {
            _ = onFailure("Unable to open the file picker")
            return
        }
        let picker = UIDocumentPickerViewController(forOpeningContentTypes: contentTypes)
        picker.allowsMultipleSelection = false
        let delegate = IOSDocumentPickerDelegate(
            onPick: { url in
                let hasAccess = url.startAccessingSecurityScopedResource()
                defer {
                    if hasAccess { url.stopAccessingSecurityScopedResource() }
                }
                do {
                    _ = onSelected(try read(url))
                } catch {
                    _ = onFailure(error.localizedDescription)
                }
            },
            onCancel: { _ = onSelected(nil) }
        )
        picker.delegate = delegate
        pickerDelegate = delegate
        root.present(picker, animated: true)
    }

    private func export(_ url: URL, onFailure: @escaping (String) -> KotlinUnit) {
        guard let root = Self.rootViewController() else {
            _ = onFailure("Unable to open the save dialog")
            return
        }
        let picker = UIDocumentPickerViewController(forExporting: [url], asCopy: true)
        let delegate = IOSDocumentPickerDelegate(onPick: { _ in }, onCancel: {})
        picker.delegate = delegate
        pickerDelegate = delegate
        root.present(picker, animated: true)
    }

    private static func rootViewController() -> UIViewController? {
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)?
            .rootViewController
    }

    private static func imageExtension(_ data: Data) -> String {
        let bytes = [UInt8](data.prefix(12))
        if bytes.count >= 8 && bytes[0...3].elementsEqual([0x89, 0x50, 0x4e, 0x47]) { return "png" }
        if bytes.count >= 3 && bytes[0...2].elementsEqual([0xff, 0xd8, 0xff]) { return "jpg" }
        if bytes.count >= 3 && String(bytes: bytes[0...2], encoding: .ascii) == "GIF" { return "gif" }
        if bytes.count >= 12 && String(bytes: bytes[0...3], encoding: .ascii) == "RIFF" &&
            String(bytes: bytes[8...11], encoding: .ascii) == "WEBP" { return "webp" }
        return "bin"
    }

    private static func fileError(_ message: String) -> NSError {
        NSError(domain: "EncryptorFiles", code: 1, userInfo: [NSLocalizedDescriptionKey: message])
    }
}

private final class IOSDocumentPickerDelegate: NSObject, UIDocumentPickerDelegate {
    private let onPick: (URL) -> Void
    private let onCancel: () -> Void

    init(onPick: @escaping (URL) -> Void, onCancel: @escaping () -> Void) {
        self.onPick = onPick
        self.onCancel = onCancel
    }

    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        guard let url = urls.first else {
            onCancel()
            return
        }
        onPick(url)
    }

    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) {
        onCancel()
    }
}
