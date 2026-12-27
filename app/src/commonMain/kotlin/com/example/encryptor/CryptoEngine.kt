package com.example.encryptor

interface CryptoEngine {
    @Throws(Exception::class)
    fun loadSharedKey(): String?

    @Throws(Exception::class)
    fun saveSharedKey(sharedKey: String)

    @Throws(Exception::class)
    fun loadRsaKeyPair(): RsaKeyPair?

    @Throws(Exception::class)
    fun saveRsaKeyPair(keyPair: RsaKeyPair)

    @Throws(Exception::class)
    fun generateSharedKey(): String

    @Throws(Exception::class)
    fun generateRsaKeyPair(): RsaKeyPair

    @Throws(Exception::class)
    fun encryptAes(plainText: String, sharedKey: String): String

    @Throws(Exception::class)
    fun decryptAes(cipherText: String, sharedKey: String): String

    @Throws(Exception::class)
    fun encryptImageData(base64Image: String, sharedKey: String): String

    @Throws(Exception::class)
    fun decryptImageData(cipherText: String, sharedKey: String): String

    @Throws(Exception::class)
    fun encryptRsa(plainText: String, publicKey: String): String

    @Throws(Exception::class)
    fun decryptRsa(cipherText: String, privateKey: String): String
}

data class RsaKeyPair(val publicKey: String, val privateKey: String)

interface ImageFileActions {
    fun shareText(text: String, onFailure: (String) -> Unit)
    fun shareEncryptedFile(content: String, onFailure: (String) -> Unit)
    fun pickImage(onSelected: (String?) -> Unit, onFailure: (String) -> Unit)
    fun pickEncryptedFile(onSelected: (String?) -> Unit, onFailure: (String) -> Unit)
    fun saveEncryptedFile(content: String, onFailure: (String) -> Unit)
    fun saveDecryptedImage(base64Image: String, onFailure: (String) -> Unit)
}

interface SharedKeyStore {
    fun load(key: String): String?
    fun save(key: String, value: String)
}

internal class MemorySharedKeyStore : SharedKeyStore {
    private val values = mutableMapOf<String, String>()

    override fun load(key: String) = values[key]

    override fun save(key: String, value: String) {
        if (value.isEmpty()) values.remove(key) else values[key] = value
    }
}

internal inline fun <T> catchingException(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (failure: Exception) {
        Result.failure(failure)
    }

internal fun imageExtension(bytes: ByteArray): String = when {
    bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4e.toByte() && bytes[3] == 0x47.toByte() -> "png"
    bytes.size >= 3 && bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() &&
        bytes[2] == 0xff.toByte() -> "jpg"
    bytes.size >= 6 && String(bytes.copyOfRange(0, 3), Charsets.US_ASCII) == "GIF" -> "gif"
    bytes.size >= 12 && String(bytes.copyOfRange(0, 4), Charsets.US_ASCII) == "RIFF" &&
        String(bytes.copyOfRange(8, 12), Charsets.US_ASCII) == "WEBP" -> "webp"
    else -> "bin"
}
