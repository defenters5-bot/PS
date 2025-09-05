package com.pqencrypt.app.security

import android.util.Base64
import com.pqencrypt.app.data.repository.UserRepository
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import javax.crypto.KeyAgreement
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages cryptographic keys for end-to-end encryption
 */
@Singleton
class KeyManager @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val userRepository: UserRepository
) {
    
    companion object {
        private const val EC_CURVE = "secp256r1" // NIST P-256 curve
        private const val KEY_AGREEMENT_ALGORITHM = "ECDH"
        private const val KEY_DERIVATION_ALGORITHM = "AES"
        private const val KEY_SIZE = 256 // bits
    }
    
    private var keyPair: KeyPair? = null
    private var sharedSecret: ByteArray? = null
    
    /**
     * Generates a new ECDH key pair for key exchange
     */
    fun generateKeyPair(): KeyPair {
        val keyPairGenerator = KeyPairGenerator.getInstance("EC")
        val ecSpec = ECGenParameterSpec(EC_CURVE)
        keyPairGenerator.initialize(ecSpec, SecureRandom())
        
        val keyPair = keyPairGenerator.generateKeyPair()
        this.keyPair = keyPair
        
        // Save public key to user profile
        savePublicKey(keyPair.public)
        
        return keyPair
    }
    
    /**
     * Saves the public key to the user's profile
     */
    private fun savePublicKey(publicKey: PublicKey) {
        val publicKeyBytes = publicKey.encoded
        val publicKeyBase64 = Base64.encodeToString(publicKeyBytes, Base64.NO_WRAP)
        
        // Save to user profile in the repository
        userRepository.updatePublicKey(publicKeyBase64)
    }
    
    /**
     * Performs a key agreement with another user's public key
     * @param otherPublicKeyBase64 The other user's public key in Base64 format
     * @return The derived shared secret as a Base64 string
     */
    fun performKeyAgreement(otherPublicKeyBase64: String): String {
        val keyPair = keyPair ?: throw IllegalStateException("Key pair not generated")
        
        // Decode the other user's public key
        val otherPublicKeyBytes = Base64.decode(otherPublicKeyBase64, Base64.NO_WRAP)
        val otherPublicKey = KeyUtils.decodePublicKey(otherPublicKeyBytes, "EC")
        
        // Perform key agreement
        val keyAgreement = KeyAgreement.getInstance(KEY_AGREEMENT_ALGORITHM)
        keyAgreement.init(keyPair.private)
        keyAgreement.doPhase(otherPublicKey, true)
        
        // Generate shared secret
        val sharedSecret = keyAgreement.generateSecret()
        this.sharedSecret = sharedSecret
        
        // Derive an encryption key from the shared secret
        val derivedKey = deriveKey(sharedSecret)
        
        // Return the derived key as Base64
        return Base64.encodeToString(derivedKey, Base64.NO_WRAP)
    }
    
    /**
     * Derives a secure key from the shared secret using HKDF
     */
    private fun deriveKey(sharedSecret: ByteArray, salt: ByteArray? = null): ByteArray {
        // In a real implementation, you would use HKDF for key derivation
        // This is a simplified version for demonstration
        
        // For production, use a proper KDF like HKDF
        // Here we're just using SHA-256 for simplicity
        val messageDigest = java.security.MessageDigest.getInstance("SHA-256")
        
        // Include a salt if provided
        val input = if (salt != null) {
            sharedSecret + salt
        } else {
            sharedSecret
        }
        
        return messageDigest.digest(input)
    }
    
    /**
     * Gets the current user's public key in Base64 format
     */
    fun getMyPublicKey(): String? {
        return keyPair?.public?.encoded?.let {
            Base64.encodeToString(it, Base64.NO_WRAP)
        }
    }
    
    /**
     * Encrypts a message for a specific recipient
     * @param message The message to encrypt
     * @param recipientId The ID of the recipient
     * @return Encrypted message and key data
     */
    suspend fun encryptMessage(message: String, recipientId: String): EncryptedMessageData {
        // In a real implementation, you would:
        // 1. Get the recipient's public key
        // 2. Perform key agreement to get a shared secret
        // 3. Derive an encryption key
        // 4. Encrypt the message
        
        // For now, we'll use a simplified approach
        val messageKey = encryptionManager.generateSymmetricKey()
        val encryptedMessage = encryptionManager.encryptWithKey(message, messageKey)
        
        // In a real app, you would encrypt the message key with the recipient's public key
        // For now, we'll just return it as-is (not secure for production!)
        return EncryptedMessageData(
            encryptedMessage = encryptedMessage,
            encryptedKey = messageKey, // Insecure! Just for demonstration
            iv = null, // Not used in this simplified example
            keyAlgorithm = KEY_DERIVATION_ALGORITHM
        )
    }
    
    /**
     * Decrypts a message using the shared secret
     * @param encryptedData The encrypted message data
     * @return Decrypted message
     */
    fun decryptMessage(encryptedData: EncryptedMessageData): String {
        // In a real implementation, you would:
        // 1. Decrypt the message key with your private key
        // 2. Use the decrypted key to decrypt the message
        
        // For now, we'll just use the key directly (insecure!)
        return encryptionManager.decryptWithKey(
            encryptedData.encryptedMessage,
            encryptedData.encryptedKey
        )
    }
    
    /**
     * Data class for encrypted message information
     */
    data class EncryptedMessageData(
        val encryptedMessage: String,
        val encryptedKey: String,
        val iv: String?,
        val keyAlgorithm: String
    )
}

/**
 * Utility class for key operations
 */
object KeyUtils {
    
    /**
     * Decodes a public key from its encoded form
     */
    fun decodePublicKey(encodedKey: ByteArray, algorithm: String): PublicKey {
        val keyFactory = java.security.KeyFactory.getInstance(algorithm)
        val keySpec = java.security.spec.X509EncodedKeySpec(encodedKey)
        return keyFactory.generatePublic(keySpec)
    }
    
    /**
     * Converts a public key to a string representation
     */
    fun publicKeyToString(publicKey: PublicKey): String {
        return Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
    }
    
    /**
     * Converts a string back to a public key
     */
    fun stringToPublicKey(publicKeyString: String, algorithm: String = "EC"): PublicKey {
        val bytes = Base64.decode(publicKeyString, Base64.NO_WRAP)
        return decodePublicKey(bytes, algorithm)
    }
}
