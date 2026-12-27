package com.yangdai.encryptor

import java.nio.charset.StandardCharsets
import java.security.KeyPairGenerator
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

class JvmCryptoEngineTest {
    private val engine = JvmCryptoEngine()

    @Test
    fun encryptsNewAesDataAndAuthenticatesIt() {
        val key = "12345678901234567890123456789012"
        val encrypted = engine.encryptAes("hello", key)

        assertTrue(encrypted.startsWith("ENC1.AESGCM."))
        assertEquals("hello", engine.decryptAes(encrypted, key))
        val parts = encrypted.removePrefix("ENC1.AESGCM.").split('.', limit = 2)
        val damaged = Base64.getDecoder().decode(parts[1]).also {
            it[it.lastIndex] = (it.last().toInt() xor 1).toByte()
        }
        val tampered = "ENC1.AESGCM.${parts[0]}.${Base64.getEncoder().encodeToString(damaged)}"
        assertFails { engine.decryptAes(tampered, key) }
        assertFails { engine.decryptAes(encrypted, "abcdefghijklmnopqrstuvwxyz123456") }
    }

    @Test
    fun decryptsLegacyAesCbcData() {
        val keyText = "0123456789abcdef0123456789abcdef"
        val keyBytes = keyText.toByteArray(StandardCharsets.UTF_8)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            IvParameterSpec(keyBytes.copyOfRange(0, 16)),
        )
        val oldCipherText = Base64.getEncoder().encodeToString(
            cipher.doFinal("legacy message".toByteArray(StandardCharsets.UTF_8)),
        )

        assertEquals(
            "legacy message",
            engine.decryptAes(oldCipherText.chunked(8).joinToString("\n"), keyText),
        )
    }

    @Test
    fun imageEncryptionPreservesBinaryDataAndLegacyJpegBytes() {
        val keyText = "0123456789abcdef0123456789abcdef"
        val image = byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0x00, 0x81.toByte(), 0x7f, 0xff.toByte())
        val encodedImage = Base64.getEncoder().encodeToString(image)
        val current = engine.encryptImageData(encodedImage, keyText)
        assertEquals(encodedImage, engine.decryptImageData(current, keyText))

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        val keyBytes = keyText.toByteArray(StandardCharsets.UTF_8)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            IvParameterSpec(keyBytes.copyOfRange(0, 16)),
        )
        val legacy = Base64.getEncoder().encodeToString(cipher.doFinal(image))
        assertEquals(encodedImage, engine.decryptImageData(legacy, keyText))
    }

    @Test
    fun decryptsLegacyRsaPkcs1Messages() {
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(1024)
        val pair = generator.generateKeyPair()
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, pair.public)
        val encrypted = Base64.getEncoder().encodeToString(
            cipher.doFinal("shared id".toByteArray(StandardCharsets.UTF_8)),
        )

        assertEquals(
            "shared id",
            engine.decryptRsa(encrypted, Base64.getEncoder().encodeToString(pair.private.encoded)),
        )
    }

    @Test
    fun generatesRsaKeysForNewOaepMessages() {
        val pair = engine.generateRsaKeyPair()
        val encrypted = engine.encryptRsa("shared id", pair.publicKey)

        assertTrue(encrypted.startsWith("RSA2.OAEP."))
        assertEquals("shared id", engine.decryptRsa(encrypted, pair.privateKey))
    }

    @Test
    fun persistsSharedAndRsaKeysThroughTheConfiguredStore() {
        val store = MemorySharedKeyStore()
        val storedEngine = JvmCryptoEngine(store)
        val sharedKey = storedEngine.generateSharedKey()
        val pair = storedEngine.generateRsaKeyPair()
        storedEngine.saveSharedKey(sharedKey)
        storedEngine.saveRsaKeyPair(pair)

        assertEquals(sharedKey, storedEngine.loadSharedKey())
        assertEquals(pair, storedEngine.loadRsaKeyPair())

        storedEngine.saveSharedKey("")
        assertEquals(null, storedEngine.loadSharedKey())
    }
}
