package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private val Context.cryptoDataStore by preferencesDataStore(name = "abotalal_keystore_vault")

/**
 * Provides hardware-backed AES-256-GCM encryption via Android Keystore for:
 * 1. Wrapping the SQLCipher database passphrase so the local SQLite database is AES-256 encrypted.
 * 2. Encrypting/decrypting portable `.abotalal` backup archives (PBKDF2 + AES-256-GCM or Keystore).
 * 3. Salted SHA-256 PIN hashing for app lock security.
 */
object CryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "abotalal_soft_master_aes_key_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val PBKDF2_SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 100_000
    private val BACKUP_MAGIC = "ABOTALAL_ENC_V1".toByteArray(Charsets.UTF_8)

    private val KEY_WRAPPED_DB_PASS = stringPreferencesKey("wrapped_db_passphrase")
    private val KEY_WRAPPED_DB_IV = stringPreferencesKey("wrapped_db_iv")

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    suspend fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
        val prefs = context.cryptoDataStore.data.first()
        val wrappedB64 = prefs[KEY_WRAPPED_DB_PASS]
        val ivB64 = prefs[KEY_WRAPPED_DB_IV]

        if (!wrappedB64.isNullOrBlank() && !ivB64.isNullOrBlank()) {
            return runCatching {
                val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                val iv = Base64.decode(ivB64, Base64.NO_WRAP)
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.doFinal(Base64.decode(wrappedB64, Base64.NO_WRAP))
            }.getOrElse {
                generateAndStorePassphrase(context)
            }
        }
        return generateAndStorePassphrase(context)
    }

    private suspend fun generateAndStorePassphrase(context: Context): ByteArray {
        val rawPassphrase = ByteArray(32)
        SecureRandom().nextBytes(rawPassphrase)
        val hexPassphrase = rawPassphrase.joinToString("") { "%02x".format(it) }.toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val encrypted = cipher.doFinal(hexPassphrase)
        val iv = cipher.iv

        context.cryptoDataStore.edit { prefs ->
            prefs[KEY_WRAPPED_DB_PASS] = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            prefs[KEY_WRAPPED_DB_IV] = Base64.encodeToString(iv, Base64.NO_WRAP)
        }
        return hexPassphrase
    }

    fun encryptBackup(plainBytes: ByteArray, password: String): ByteArray {
        val salt = ByteArray(PBKDF2_SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val secretKey = deriveKey(password, salt)

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainBytes)

        val buffer = ByteBuffer.allocate(BACKUP_MAGIC.size + salt.size + iv.size + cipherBytes.size)
        buffer.put(BACKUP_MAGIC)
        buffer.put(salt)
        buffer.put(iv)
        buffer.put(cipherBytes)
        return buffer.array()
    }

    fun decryptBackup(encryptedBytes: ByteArray, password: String): ByteArray {
        val minSize = BACKUP_MAGIC.size + PBKDF2_SALT_BYTES + GCM_IV_BYTES + 16
        require(encryptedBytes.size >= minSize) { "ملف النسخة الاحتياطية تالف أو غير صالح" }

        val magic = encryptedBytes.copyOfRange(0, BACKUP_MAGIC.size)
        require(magic.contentEquals(BACKUP_MAGIC)) { "تنسيق الملف غير مدعوم" }

        var offset = BACKUP_MAGIC.size
        val salt = encryptedBytes.copyOfRange(offset, offset + PBKDF2_SALT_BYTES)
        offset += PBKDF2_SALT_BYTES
        val iv = encryptedBytes.copyOfRange(offset, offset + GCM_IV_BYTES)
        offset += GCM_IV_BYTES
        val cipherBytes = encryptedBytes.copyOfRange(offset, encryptedBytes.size)

        val secretKey = deriveKey(password, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherBytes)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    fun hashPin(pin: String): String {
        val salt = "ABOTALAL_SOFT_PIN_SALT_2026"
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
