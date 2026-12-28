package com.yangdai.encryptor

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
fun rememberAndroidImageFileActions(): ImageFileActions {
    val context = LocalContext.current
    var imageCallback by remember { mutableStateOf<((String?) -> Unit)?>(null) }
    var imageErrorCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var fileCallback by remember { mutableStateOf<((String?) -> Unit)?>(null) }
    var fileErrorCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var pendingText by remember { mutableStateOf("") }
    var pendingTextError by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val imagePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            readUri(context, uri, Base64.NO_WRAP).fold(
                onSuccess = { imageCallback?.invoke(it) },
                onFailure = { imageErrorCallback?.invoke(it.message ?: "Unable to read image") },
            )
        }
    val textPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            readUri(context, uri, 0, asText = true).fold(
                onSuccess = { fileCallback?.invoke(it) },
                onFailure = { fileErrorCallback?.invoke(it.message ?: "Unable to read file") },
            )
        }
    val textSaver =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) {
                writeUri(context, uri, pendingText.toByteArray()).onFailure {
                    pendingTextError?.invoke(it.message ?: "Unable to save encrypted file")
                }
            }
        }

    return remember(context, imagePicker, textPicker, textSaver) {
        object : ImageFileActions {
            override fun shareText(text: String, onFailure: (String) -> Unit) {
                try {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                } catch (failure: Exception) {
                    onFailure(failure.message ?: "Unable to share text")
                }
            }

            override fun shareEncryptedFile(content: String, onFailure: (String) -> Unit) {
                try {
                    val sharedDirectory = File(context.cacheDir, "shared").apply { mkdirs() }
                    val file = File.createTempFile("encrypted-image-", ".txt", sharedDirectory)
                        .apply { writeText(content) }
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newUri(context.contentResolver, file.name, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                } catch (failure: Exception) {
                    onFailure(failure.message ?: "Unable to share encrypted file")
                }
            }

            override fun pickImage(onSelected: (String?) -> Unit, onFailure: (String) -> Unit) {
                imageCallback = onSelected
                imageErrorCallback = onFailure
                imagePicker.launch(arrayOf("image/*"))
            }

            override fun pickEncryptedFile(
                onSelected: (String?) -> Unit,
                onFailure: (String) -> Unit
            ) {
                fileCallback = onSelected
                fileErrorCallback = onFailure
                textPicker.launch(arrayOf("text/plain"))
            }

            override fun saveEncryptedFile(content: String, onFailure: (String) -> Unit) {
                pendingText = content
                pendingTextError = onFailure
                textSaver.launch("encrypted-image.txt")
            }

            override fun saveDecryptedImage(base64Image: String, onFailure: (String) -> Unit) {
                try {
                    val bytes = Base64.decode(base64Image, Base64.DEFAULT)
                    saveImageToMediaStore(context, bytes)
                } catch (failure: Exception) {
                    onFailure(failure.message ?: "Unable to save decrypted image")
                }
            }
        }
    }
}

private fun readUri(
    context: Context,
    uri: Uri?,
    flags: Int,
    asText: Boolean = false
): Result<String?> =
    catchingException {
        if (uri == null) return@catchingException null
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open selected file")
        if (asText) String(bytes, Charsets.UTF_8) else Base64.encodeToString(bytes, flags)
    }

private fun writeUri(context: Context, uri: Uri?, bytes: ByteArray): Result<Unit> =
    catchingException {
        if (uri == null) error("No destination was selected")
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            ?: error("Unable to open destination")
    }

private fun saveImageToMediaStore(context: Context, bytes: ByteArray) {
    val extension = imageExtension(bytes)
    val mimeType = when (extension) {
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "jpg" -> "image/jpeg"
        else -> error("Unsupported decrypted image format")
    }
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "decrypted-image.$extension")
        put(MediaStore.Images.Media.MIME_TYPE, mimeType)
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Encryptor")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("Unable to create image in the photo library")
    try {
        writeUri(context, uri, bytes).getOrThrow()
    } catch (failure: Exception) {
        context.contentResolver.delete(uri, null, null)
        throw failure
    }
}
