package com.yangdai.encryptor

import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController(engine: CryptoEngine, imageFiles: ImageFileActions) =
    ComposeUIViewController {
        EncryptorApp(engine, imageFiles)
    }
