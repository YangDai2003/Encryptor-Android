package com.yangdai.encryptor

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Encryptor",
    ) {
        EncryptorApp(
            JvmCryptoEngine(DesktopSharedKeyStore()),
            DesktopImageFileActions(),
        )
    }
}
