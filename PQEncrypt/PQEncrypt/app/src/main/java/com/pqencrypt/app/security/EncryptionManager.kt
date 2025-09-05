package com.pqencrypt.app.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages encryption and decryption of messages using AES-GCM
 * with keys stored in Android Keystore for security.
 */
@Singleton
class EncryptionManager @Inject constructor() {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "PQEncryptMessageKey"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12 // 96 bits for GCM
        private const val TAG_LENGTH = 128 // 128 bits for GCM
    }

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
        load(null)
    }

    /**
     * Encrypts the given plaintext using AES-GCM
     * @param plaintext The text to encrypt
     * @return Encrypted data as Base64 string
     */
    fun encrypt(plaintext: String): String {
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        
        // Generate a secure random IV
        val iv = ByteArray(IV_LENGTH).also {
            SecureRandom().nextBytes(it)
        }
        
        // Initialize cipher in encryption mode
        val gcmSpec = GCMParameterSpec(TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)
        
        // Encrypt the plaintext
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        
        // Combine IV and ciphertext
        val encryptedData = iv + ciphertext
        
        // Return as Base64 string
        return Base64.encodeToString(encryptedData, Base64.NO_WRAP)
    }
    
    /**
     * Decrypts the given ciphertext using AES-GCM
     * @param ciphertext The encrypted text as Base64 string
     * @return Decrypted plaintext
     */
    fun decrypt(encryptedData: String): String {
        try {
            val secretKey = getSecretKey()
            val encryptedBytes = Base64.decode(encryptedData, Base64.NO_WRAP)
            
            // Extract IV and ciphertext
            val iv = encryptedBytes.copyOfRange(0, IV_LENGTH)
            val ciphertext = encryptedBytes.copyOfRange(IV_LENGTH, encryptedBytes.size)
            
            // Initialize cipher in decryption mode
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val gcmSpec = GCMParameterSpec(TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)
            
            // Decrypt the ciphertext
            val plaintext = cipher.doFinal(ciphertext)
            
            return String(plaintext, Charsets.UTF_8)
        } catch (e: Exception) {
            throw SecurityException("Failed to decrypt message", e)
        }
    }
    
    /**
     * Gets the secret key from Android Keystore or creates a new one if it doesn't exist
     */
    private fun getOrCreateSecretKey(): SecretKey {
        return try {
            getSecretKey()
        } catch (e: Exception) {
            // Key doesn't exist, create a new one
            createSecretKey()
        }
    }
    
    /**
     * Gets the secret key from Android Keystore
     * @throws Exception if the key doesn't exist
     */
    @Throws(Exception::class)
    private fun getSecretKey(): SecretKey {
        val entry = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            ?: throw Exception("No key found under alias: $KEY_ALIAS")
        
        return entry.secretKey
    }
    
    /**
     * Creates a new secret key in Android Keystore
     */
    private fun createSecretKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, 
            ANDROID_KEYSTORE
        )
        
        val keyGenParameterSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(false) // For deterministic encryption if needed
            .build()
        
        keyGenerator.init(keyGenParameterSpec)
        return keyGenerator.generateKey()
    }
    
    /**
     * Generates a secure random key for symmetric encryption
     * @return Base64 encoded key
     */
    fun generateSymmetricKey(): String {
        val key = ByteArray(32) // 256 bits
        SecureRandom().nextBytes(key)
        return Base64.encodeToString(key, Base64.NO_WRAP)
    }
    
    /**
     * Encrypts data with a provided symmetric key
     */
    fun encryptWithKey(plaintext: String, key: String): String {
        val secretKey = SecretKeySpec(
            Base64.decode(key, Base64.NO_WRAP), 
            KeyProperties.KEY_ALGORITHM_AES
        )
        
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = ByteArray(IV_LENGTH).also { SecureRandom().nextBytes(it) }
        
        val gcmSpec = GCMParameterSpec(TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)
        
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val encryptedData = iv + ciphertext
        
        return Base64.encodeToString(encryptedData, Base64.NO_WRAP)
    }
    
    /**
     * Decrypts data with a provided symmetric key
     */
    fun decryptWithKey(encryptedData: String, key: String): String {
        val secretKey = SecretKeySpec(
            Base64.decode(key, Base64.NO_WRAP), 
            KeyProperties.KEY_ALGORITHM_AES
        )
        
        val encryptedBytes = Base64.decode(encryptedData, Base64.NO_WRAP)
        val iv = encryptedBytes.copyOfRange(0, IV_LENGTH)
        val ciphertext = encryptedBytes.copyOfRange(IV_LENGTH, encryptedBytes.size)
        
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val gcmSpec = GCMParameterSpec(TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)
        
        val plaintext = cipher.doFinal(ciphertext)
        return String(plaintext, Charsets.UTF_8)
    }
}
