package com.yangdai.encryptor

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidSharedKeyStore(context: Context) : SharedKeyStore {
    private val preferences = context.getSharedPreferences("user", Context.MODE_PRIVATE)

    override fun load(key: String): String? {
        val encrypted = preferences.getString(encryptedPreferenceKey(key), null)
        if (encrypted != null) {
            val bytes = Base64.decode(encrypted, Base64.NO_WRAP)
            require(bytes.size > NONCE_LENGTH) { "Stored shared key is corrupted" }
            val nonce = bytes.copyOfRange(0, NONCE_LENGTH)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(key.toByteArray(StandardCharsets.UTF_8))
            return String(
                cipher.doFinal(bytes.copyOfRange(NONCE_LENGTH, bytes.size)),
                StandardCharsets.UTF_8
            )
        }

        if (key != SHARED_KEY) return null
        val legacy =
            preferences.getString(LEGACY_KEY, null)?.takeIf(String::isNotEmpty) ?: return null
        save(key, legacy)
        return legacy
    }

    override fun save(key: String, value: String) {
        val preferenceKey = encryptedPreferenceKey(key)
        if (value.isEmpty()) {
            val editor = preferences.edit().remove(preferenceKey)
            if (key == SHARED_KEY) editor.remove(LEGACY_KEY)
            editor.apply()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        cipher.updateAAD(key.toByteArray(StandardCharsets.UTF_8))
        val nonce = cipher.iv
        require(nonce.size == NONCE_LENGTH) { "Unexpected AES-GCM nonce length" }
        val encrypted = nonce + cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val editor = preferences.edit()
            .putString(preferenceKey, Base64.encodeToString(encrypted, Base64.NO_WRAP))
        if (key == SHARED_KEY) editor.remove(LEGACY_KEY)
        editor.apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val LEGACY_KEY = "id"
        const val SHARED_KEY = "shared_key"
        const val KEY_ALIAS = "confidant_shared_key"
        const val NONCE_LENGTH = 12
        const val TAG_BITS = 128
    }

    private fun encryptedPreferenceKey(key: String) = "encrypted_$key"
}
