package com.example.encryptor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.material3.ExperimentalMaterial3Api
import org.jetbrains.compose.resources.stringResource
import com.example.encryptor.generated.resources.Res
import com.example.encryptor.generated.resources.app_name
import com.example.encryptor.generated.resources.copy
import com.example.encryptor.generated.resources.decrypt
import com.example.encryptor.generated.resources.encrypt
import com.example.encryptor.generated.resources.error_invalid_key
import com.example.encryptor.generated.resources.generate_id
import com.example.encryptor.generated.resources.generate_rsa
import com.example.encryptor.generated.resources.image_hint
import com.example.encryptor.generated.resources.input
import com.example.encryptor.generated.resources.open_encrypted_file
import com.example.encryptor.generated.resources.mode_aes_decrypt
import com.example.encryptor.generated.resources.mode_aes_encrypt
import com.example.encryptor.generated.resources.mode_rsa_decrypt
import com.example.encryptor.generated.resources.mode_rsa_encrypt
import com.example.encryptor.generated.resources.output
import com.example.encryptor.generated.resources.pick_image
import com.example.encryptor.generated.resources.private_key
import com.example.encryptor.generated.resources.public_key
import com.example.encryptor.generated.resources.copy_public_key
import com.example.encryptor.generated.resources.compatibility_notice
import com.example.encryptor.generated.resources.shared_key
import com.example.encryptor.generated.resources.tab_image
import com.example.encryptor.generated.resources.tab_text
import com.example.encryptor.generated.resources.save_decrypted_image
import com.example.encryptor.generated.resources.save_encrypted_file
import com.example.encryptor.generated.resources.share_encrypted_file
import com.example.encryptor.generated.resources.share_public_key
import com.example.encryptor.generated.resources.image_selected
import com.example.encryptor.generated.resources.encrypted_file_selected
import com.example.encryptor.generated.resources.encrypted_file_ready
import com.example.encryptor.generated.resources.decrypted_image_ready

private enum class AppTab { Text, Image }
private enum class CryptoMode { AesEncrypt, AesDecrypt, RsaEncrypt, RsaDecrypt }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun EncryptorApp(
    engine: CryptoEngine,
    imageFiles: ImageFileActions,
    incomingText: String? = null,
) {
    var tab by remember { mutableStateOf(AppTab.Text) }
    var sharedKey by remember(engine) { mutableStateOf("") }
    var rsaKeyPair by remember(engine) { mutableStateOf<RsaKeyPair?>(null) }
    var storageError by remember(engine) { mutableStateOf("") }
    LaunchedEffect(engine) {
        try {
            sharedKey = engine.loadSharedKey().orEmpty()
            rsaKeyPair = engine.loadRsaKeyPair()
            storageError = ""
        } catch (failure: Exception) {
            storageError = failure.message ?: "Unable to load saved key"
        }
    }

    fun updateSharedKey(value: String) {
        sharedKey = value
        try {
            engine.saveSharedKey(value)
            storageError = ""
        } catch (failure: Exception) {
            storageError = failure.message ?: "Unable to save key"
        }
    }

    fun updateRsaKeyPair(value: RsaKeyPair) {
        rsaKeyPair = value
        try {
            engine.saveRsaKeyPair(value)
            storageError = ""
        } catch (failure: Exception) {
            storageError = failure.message ?: "Unable to save RSA keys"
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.app_name)) }) },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == AppTab.Text,
                    onClick = { tab = AppTab.Text },
                    label = { Text(stringResource(Res.string.tab_text)) },
                )
                FilterChip(
                    selected = tab == AppTab.Image,
                    onClick = { tab = AppTab.Image },
                    label = { Text(stringResource(Res.string.tab_image)) },
                )
            }
            if (storageError.isNotEmpty()) {
                Text(storageError, color = MaterialTheme.colorScheme.error)
            }
            when (tab) {
                AppTab.Text -> TextEncryptionScreen(
                    engine,
                    imageFiles,
                    sharedKey,
                    rsaKeyPair,
                    incomingText,
                    ::updateSharedKey,
                    ::updateRsaKeyPair,
                )
                AppTab.Image -> ImageEncryptionScreen(engine, imageFiles, sharedKey, ::updateSharedKey)
            }
            Text(
                stringResource(Res.string.compatibility_notice),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun TextEncryptionScreen(
    engine: CryptoEngine,
    platformActions: ImageFileActions,
    sharedKey: String,
    keyPair: RsaKeyPair?,
    incomingText: String?,
    onSharedKeyChanged: (String) -> Unit,
    onRsaKeyPairChanged: (RsaKeyPair) -> Unit,
) {
    var mode by remember { mutableStateOf(CryptoMode.AesEncrypt) }
    var publicKey by remember(keyPair) { mutableStateOf(keyPair?.publicKey.orEmpty()) }
    var privateKey by remember(keyPair) { mutableStateOf(keyPair?.privateKey.orEmpty()) }
    var input by remember(incomingText) { mutableStateOf(incomingText.orEmpty()) }
    var output by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val fallbackError = stringResource(Res.string.error_invalid_key)
    val modes = listOf(
        CryptoMode.AesEncrypt to stringResource(Res.string.mode_aes_encrypt),
        CryptoMode.AesDecrypt to stringResource(Res.string.mode_aes_decrypt),
        CryptoMode.RsaEncrypt to stringResource(Res.string.mode_rsa_encrypt),
        CryptoMode.RsaDecrypt to stringResource(Res.string.mode_rsa_decrypt),
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        modes.forEach { (candidate, label) ->
            FilterChip(
                selected = mode == candidate,
                onClick = { mode = candidate; output = ""; error = "" },
                label = { Text(label) },
            )
        }
    }

    when (mode) {
        CryptoMode.AesEncrypt, CryptoMode.AesDecrypt -> {
            OutlinedTextField(
                value = sharedKey,
                onValueChange = onSharedKeyChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.shared_key)) },
                singleLine = true,
            )
            TextButton(onClick = {
                try {
                    onSharedKeyChanged(engine.generateSharedKey())
                    error = ""
                } catch (failure: Exception) {
                    error = failure.message ?: fallbackError
                }
            }) {
                Text(stringResource(Res.string.generate_id))
            }
        }
        CryptoMode.RsaEncrypt -> {
            OutlinedTextField(
                value = publicKey,
                onValueChange = { publicKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.public_key)) },
                minLines = 2,
            )
            TextButton(onClick = {
                try {
                    val pair = engine.generateRsaKeyPair()
                    publicKey = pair.publicKey
                    privateKey = pair.privateKey
                    onRsaKeyPairChanged(pair)
                    error = ""
                } catch (failure: Exception) {
                    error = failure.message ?: fallbackError
                }
            }) {
                Text(stringResource(Res.string.generate_rsa))
            }
            TextButton(onClick = {
                if (publicKey.isNotEmpty()) clipboard.setText(AnnotatedString(publicKey))
            }) {
                Text(stringResource(Res.string.copy_public_key))
            }
            TextButton(onClick = {
                if (publicKey.isNotEmpty()) platformActions.shareText(publicKey) { error = it }
            }) {
                Text(stringResource(Res.string.share_public_key))
            }
        }
        CryptoMode.RsaDecrypt -> {
            OutlinedTextField(
                value = privateKey,
                onValueChange = {
                    privateKey = it
                    onRsaKeyPairChanged(RsaKeyPair(publicKey, it))
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.private_key)) },
                minLines = 2,
            )
        }
    }

    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.input)) },
        minLines = 5,
    )
    Button(
        onClick = {
            try {
                output = when (mode) {
                    CryptoMode.AesEncrypt -> engine.encryptAes(input, sharedKey)
                    CryptoMode.AesDecrypt -> engine.decryptAes(input, sharedKey)
                    CryptoMode.RsaEncrypt -> engine.encryptRsa(input, publicKey)
                    CryptoMode.RsaDecrypt -> engine.decryptRsa(input, privateKey)
                }
                if (mode == CryptoMode.RsaDecrypt && isSharedKey(output)) {
                    onSharedKeyChanged(output)
                }
                error = ""
            } catch (failure: Exception) {
                output = ""
                error = failure.message ?: fallbackError
            }

        },
    ) {
        Text(
            stringResource(
                if (mode == CryptoMode.AesEncrypt || mode == CryptoMode.RsaEncrypt) {
                    Res.string.encrypt
                } else {
                    Res.string.decrypt
                },
            ),
        )
    }
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
    OutlinedTextField(
        value = output,
        onValueChange = {},
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.output)) },
        minLines = 5,
        readOnly = true,
    )
    TextButton(onClick = { if (output.isNotEmpty()) clipboard.setText(AnnotatedString(output)) }) {
        Text(stringResource(Res.string.copy))
    }
    TextButton(onClick = {
        if (output.isNotEmpty()) {
            platformActions.shareText(output) { error = it }
        }
    }) { Text(stringResource(Res.string.share)) }
}

private fun isSharedKey(value: String): Boolean =
    value.length == 32 && value.all { it in "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789" }

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ImageEncryptionScreen(
    engine: CryptoEngine,
    imageFiles: ImageFileActions,
    sharedKey: String,
    onSharedKeyChanged: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var inputIsImage by remember { mutableStateOf(false) }
    var inputIsEncryptedFile by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf("") }
    var outputIsEncrypted by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val fallbackError = stringResource(Res.string.error_invalid_key)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TextButton(onClick = {
            imageFiles.pickImage(
                onSelected = {
                    if (it != null) {
                        input = it
                        inputIsImage = true
                        inputIsEncryptedFile = false
                        output = ""
                        outputIsEncrypted = false
                    }
                },
                onFailure = { error = it },
            )
        }) { Text(stringResource(Res.string.pick_image)) }
        TextButton(onClick = {
            imageFiles.pickEncryptedFile(
                onSelected = {
                    if (it != null) {
                        input = it
                        inputIsImage = false
                        inputIsEncryptedFile = true
                        output = ""
                        outputIsEncrypted = false
                    }
                },
                onFailure = { error = it },
            )
        }) { Text(stringResource(Res.string.open_encrypted_file)) }
    }
    OutlinedTextField(
        value = sharedKey,
        onValueChange = onSharedKeyChanged,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.shared_key)) },
        singleLine = true,
    )
    TextButton(onClick = {
        try {
            onSharedKeyChanged(engine.generateSharedKey())
        } catch (failure: Exception) {
            error = failure.message ?: fallbackError
        }
    }) {
        Text(stringResource(Res.string.generate_id))
    }
    Text(stringResource(Res.string.image_hint), style = MaterialTheme.typography.bodyMedium)
    when {
        inputIsImage -> Text(
            stringResource(Res.string.image_selected),
            style = MaterialTheme.typography.bodyMedium,
        )
        inputIsEncryptedFile -> Text(
            stringResource(Res.string.encrypted_file_selected),
            style = MaterialTheme.typography.bodyMedium,
        )
        else -> {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    inputIsImage = false
                    inputIsEncryptedFile = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.input)) },
                minLines = 5,
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Button(onClick = {
            try {
                output = engine.encryptImageData(input, sharedKey)
                outputIsEncrypted = true
                error = ""
            } catch (failure: Exception) {
                output = ""
                outputIsEncrypted = false
                error = failure.message ?: fallbackError
            }
        }) { Text(stringResource(Res.string.encrypt)) }
        Button(onClick = {
            try {
                output = engine.decryptImageData(input, sharedKey)
                outputIsEncrypted = false
                error = ""
            } catch (failure: Exception) {
                output = ""
                outputIsEncrypted = false
                error = failure.message ?: fallbackError
            }
        }) { Text(stringResource(Res.string.decrypt)) }
        if (output.isNotEmpty() && outputIsEncrypted) {
            TextButton(onClick = {
                imageFiles.saveEncryptedFile(output) { error = it }
            }) { Text(stringResource(Res.string.save_encrypted_file)) }
            TextButton(onClick = {
                imageFiles.shareEncryptedFile(output) { error = it }
            }) { Text(stringResource(Res.string.share_encrypted_file)) }
        } else if (output.isNotEmpty()) {
            TextButton(onClick = {
                imageFiles.saveDecryptedImage(output) { error = it }
            }) { Text(stringResource(Res.string.save_decrypted_image)) }
        }
    }
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
    if (output.isNotEmpty()) {
        Text(
            stringResource(if (outputIsEncrypted) Res.string.encrypted_file_ready else Res.string.decrypted_image_ready),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
