package com.yangdai.encryptor

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.nio.file.Files
import java.util.Base64
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

class DesktopImageFileActions : ImageFileActions {
    override fun shareText(text: String, onFailure: (String) -> Unit) {
        try {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        } catch (failure: Exception) {
            onFailure(failure.message ?: "Unable to copy text for sharing")
        }
    }

    override fun shareEncryptedFile(content: String, onFailure: (String) -> Unit) {
        saveEncryptedFile(content, onFailure)
    }

    override fun pickImage(onSelected: (String?) -> Unit, onFailure: (String) -> Unit) {
        chooseFile(
            "Select an image",
            FileNameExtensionFilter("Images", "png", "jpg", "jpeg", "gif", "webp")
        )
            .fold(
                onSuccess = { file ->
                    onSelected(
                        file?.readBytes()?.let(Base64.getEncoder()::encodeToString)
                    )
                },
                onFailure = { onFailure(it.message ?: "Unable to read image") },
            )
    }

    override fun pickEncryptedFile(onSelected: (String?) -> Unit, onFailure: (String) -> Unit) {
        chooseFile("Open encrypted image file", FileNameExtensionFilter("Text files", "txt"))
            .fold(
                onSuccess = { file -> onSelected(file?.readText()) },
                onFailure = { onFailure(it.message ?: "Unable to read file") },
            )
    }

    override fun saveEncryptedFile(content: String, onFailure: (String) -> Unit) {
        chooseSaveFile("Save encrypted image", "encrypted-image.txt")
            .fold(
                onSuccess = { file -> file?.writeText(content) },
                onFailure = { onFailure(it.message ?: "Unable to save encrypted file") },
            )
    }

    override fun saveDecryptedImage(base64Image: String, onFailure: (String) -> Unit) {
        try {
            val bytes = Base64.getMimeDecoder().decode(base64Image)
            require(imageExtension(bytes) != "bin") { "Unsupported decrypted image format" }
            val file =
                chooseSaveFile("Save decrypted image", "decrypted-image.${imageExtension(bytes)}")
                    .getOrElse { throw it }
                    ?: return
            Files.write(file.toPath(), bytes)
        } catch (failure: Exception) {
            onFailure(failure.message ?: "Unable to save decrypted image")
        }
    }

    private fun chooseFile(title: String, filter: FileNameExtensionFilter) =
        catchingException {
            val chooser = JFileChooser().apply {
                dialogTitle = title
                fileFilter = filter
            }
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
        }

    private fun chooseSaveFile(title: String, defaultName: String) =
        catchingException {
            val chooser = JFileChooser().apply {
                dialogTitle = title
                selectedFile = java.io.File(defaultName)
            }
            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
        }
}
