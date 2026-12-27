package com.yangdai.encryptor

import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

class JvmCryptoEngine(
    private val sharedKeyStore: SharedKeyStore = MemorySharedKeyStore(),
) : CryptoEngine {
    private val random = SecureRandom()

    override fun loadSharedKey() = sharedKeyStore.load(SHARED_KEY)

    override fun saveSharedKey(sharedKey: String) = sharedKeyStore.save(SHARED_KEY, sharedKey)

    override fun loadRsaKeyPair(): RsaKeyPair? {
        val privateKey = sharedKeyStore.load(RSA_PRIVATE_KEY) ?: return null
        val publicKey = sharedKeyStore.load(RSA_PUBLIC_KEY).orEmpty()
        return RsaKeyPair(publicKey, privateKey)
    }

    override fun saveRsaKeyPair(keyPair: RsaKeyPair) {
        sharedKeyStore.save(RSA_PUBLIC_KEY, keyPair.publicKey)
        sharedKeyStore.save(RSA_PRIVATE_KEY, keyPair.privateKey)
    }

    override fun generateSharedKey(): String {
        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return buildString(32) {
            repeat(32) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    override fun generateRsaKeyPair(): RsaKeyPair {
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(2048, random)
        val pair = generator.generateKeyPair()
        return RsaKeyPair(
            publicKey = encode(pair.public.encoded),
            privateKey = encode(pair.private.encoded),
        )
    }

    override fun encryptAes(plainText: String, sharedKey: String): String {
        return encryptBytes(plainText.toByteArray(StandardCharsets.UTF_8), sharedKey)
    }

    override fun decryptAes(cipherText: String, sharedKey: String): String =
        String(decryptBytes(cipherText, sharedKey), StandardCharsets.UTF_8)

    override fun encryptImageData(base64Image: String, sharedKey: String): String =
        encryptBytes(decode(base64Image), sharedKey)

    override fun decryptImageData(cipherText: String, sharedKey: String): String =
        encode(decryptBytes(cipherText, sharedKey))

    private fun encryptBytes(plainText: ByteArray, sharedKey: String): String {
        val key = aesKey(sharedKey)
        val nonce = ByteArray(GCM_NONCE_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, nonce), random)
        val encrypted = cipher.doFinal(plainText)
        return "$AES_GCM_PREFIX${encode(nonce)}.${encode(encrypted)}"
    }

    private fun decryptBytes(cipherText: String, sharedKey: String): ByteArray {
        val key = aesKey(sharedKey)
        if (cipherText.startsWith(AES_GCM_PREFIX)) {
            val fields = cipherText.removePrefix(AES_GCM_PREFIX).split('.', limit = 2)
            require(fields.size == 2) { "Malformed AES-GCM envelope" }
            val nonce = decode(fields[0])
            require(nonce.size == GCM_NONCE_BYTES) { "Invalid AES-GCM nonce" }
            val encrypted = decode(fields[1])
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, nonce))
            return cipher.doFinal(encrypted)
        }

        val iv = sharedKey.toByteArray(StandardCharsets.UTF_8).copyOfRange(0, CBC_IV_BYTES)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv))
        return cipher.doFinal(decode(cipherText))
    }

    override fun encryptRsa(plainText: String, publicKey: String): String {
        val decodedKey = decodePem(publicKey)
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(decodedKey))
        require(key is RSAPublicKey && key.modulus.bitLength() >= 2048) {
            "New RSA encryption requires an RSA-2048 (or stronger) public key"
        }
        val cipher = Cipher.getInstance("RSA/ECB/OAEPPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, oaepParameters(), random)
        return "$RSA_OAEP_PREFIX${encode(cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8)))}"
    }

    override fun decryptRsa(cipherText: String, privateKey: String): String {
        val keyBytes = decodePem(privateKey)
        val key = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyBytes))
        require(key is RSAPrivateKey) { "Invalid RSA private key" }
        val modern = cipherText.startsWith(RSA_OAEP_PREFIX)
        val encrypted = decode(if (modern) cipherText.removePrefix(RSA_OAEP_PREFIX) else cipherText)
        val cipher = if (modern) {
            Cipher.getInstance("RSA/ECB/OAEPPadding").apply {
                init(Cipher.DECRYPT_MODE, key, oaepParameters())
            }
        } else {
            Cipher.getInstance("RSA/ECB/PKCS1Padding").apply {
                init(Cipher.DECRYPT_MODE, key)
            }
        }
        return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
    }

    private fun aesKey(sharedKey: String): SecretKeySpec {
        val key = sharedKey.toByteArray(StandardCharsets.UTF_8)
        require(key.size == AES_KEY_BYTES) { "Shared key must be exactly 32 UTF-8 bytes" }
        return SecretKeySpec(key, "AES")
    }

    private fun oaepParameters() = OAEPParameterSpec(
        "SHA-256",
        "MGF1",
        MGF1ParameterSpec.SHA256,
        PSource.PSpecified.DEFAULT,
    )

    private fun encode(bytes: ByteArray) = java.util.Base64.getEncoder().encodeToString(bytes)

    private fun decode(value: String): ByteArray =
        java.util.Base64.getDecoder().decode(value.filterNot { it.isWhitespace() })

    private fun decodePem(value: String): ByteArray =
        decode(value.substringAfter("-----BEGIN", value).let {
            if (it == value) value else it.substringAfter('\n', it).substringBefore("-----END")
        })

    private companion object {
        const val SHARED_KEY = "shared_key"
        const val RSA_PUBLIC_KEY = "rsa_public_key"
        const val RSA_PRIVATE_KEY = "rsa_private_key"
        const val RSA_OAEP_PREFIX = "RSA2.OAEP."
        const val AES_GCM_PREFIX = "ENC1.AESGCM."
        const val AES_KEY_BYTES = 32
        const val CBC_IV_BYTES = 16
        const val GCM_NONCE_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}
