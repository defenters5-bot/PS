package com.pqencrypt.app.security

import android.util.Base64
import com.pqencrypt.app.data.model.Chat
import com.pqencrypt.app.data.model.User
import com.pqencrypt.app.data.repository.ChatRepository
import com.pqencrypt.app.data.repository.UserRepository
import com.pqencrypt.app.util.Result
import kotlinx.coroutines.flow.first
import java.security.KeyPairGenerator
import java.security.PublicKey
import java.security.spec.ECGenParameterSpec
import javax.crypto.KeyAgreement
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages key exchange and shared secret generation for end-to-end encryption
 */
@Singleton
class KeyExchangeManager @Inject constructor(
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val keyManager: KeyManager
) {
    
    companion object {
        private const val EC_CURVE = "secp256r1" // NIST P-256 curve
        private const val KEY_AGREEMENT_ALGORITHM = "ECDH"
        private const val KEY_DERIVATION_ALGORITHM = "AES"
        private const val KEY_SIZE = 256 // bits
    }
    
    private val keyPairGenerator: KeyPairGenerator by lazy {
        KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec(EC_CURVE))
        }
    }
    
    /**
     * Generates a new key pair for the current user if one doesn't exist
     */
    suspend fun generateKeyPairIfNeeded() {
        val currentUser = userRepository.getCurrentUser()
        if (currentUser is Result.Success && currentUser.data.publicKey == null) {
            val keyPair = keyPairGenerator.generateKeyPair()
            val publicKeyBytes = keyPair.public.encoded
            val publicKeyBase64 = Base64.encodeToString(publicKeyBytes, Base64.NO_WRAP)
            
            // Save the public key to the user's profile
            userRepository.updateUserPublicKey(publicKeyBase64)
            
            // Save the private key to secure storage
            keyManager.savePrivateKey(keyPair.private)
        }
    }
    
    /**
     * Generates a shared secret for a chat with the given participants
     */
    suspend fun generateSharedSecret(chat: Chat): Result<SecretKey> {
        return try {
            // Get the current user's private key
            val privateKey = keyManager.getPrivateKey()
                ?: return Result.Error("Private key not found")
            
            // Get the other participant's public key
            val otherParticipantId = chat.participants.first { it != userRepository.getCurrentUserId() }
            val otherUser = when (val result = userRepository.getUserById(otherParticipantId)) {
                is Result.Success -> result.data
                is Result.Error -> return Result.Error("Failed to get user: ${result.message}")
            }
            
            val otherPublicKey = decodePublicKey(otherUser.publicKey ?: "")
                ?: return Result.Error("Invalid public key for user ${otherUser.id}")
            
            // Perform key agreement
            val keyAgreement = KeyAgreement.getInstance(KEY_AGREEMENT_ALGORITHM)
            keyAgreement.init(privateKey)
            keyAgreement.doPhase(otherPublicKey, true)
            
            // Generate shared secret
            val sharedSecret = keyAgreement.generateSecret()
            
            // Derive a key from the shared secret
            val derivedKey = deriveKey(sharedSecret)
            
            Result.Success(derivedKey)
        } catch (e: Exception) {
            Result.Error("Failed to generate shared secret: ${e.message}")
        }
    }
    
    /**
     * Derives a secure key from a shared secret using HKDF
     */
    private fun deriveKey(sharedSecret: ByteArray, salt: ByteArray? = null): SecretKey {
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
        
        val hash = messageDigest.digest(input)
        
        // Use the first 32 bytes as the key
        val keyBytes = hash.copyOf(32)
        
        return SecretKeySpec(keyBytes, KEY_DERIVATION_ALGORITHM)
    }
    
    /**
     * Decodes a base64-encoded public key
     */
    private fun decodePublicKey(publicKeyBase64: String): PublicKey? {
        return try {
            val publicKeyBytes = Base64.decode(publicKeyBase64, Base64.NO_WRAP)
            val keyFactory = java.security.KeyFactory.getInstance("EC")
            val keySpec = java.security.spec.X509EncodedKeySpec(publicKeyBytes)
            keyFactory.generatePublic(keySpec)
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Gets the current user's public key
     */
    suspend fun getMyPublicKey(): String? {
        val currentUser = userRepository.getCurrentUser()
        return if (currentUser is Result.Success) {
            currentUser.data.publicKey
        } else {
            null
        }
    }
    
    /**
     * Gets the shared secret key for a chat, generating it if necessary
     */
    suspend fun getOrCreateSharedSecret(chat: Chat): Result<SecretKey> {
        // First, try to get an existing shared secret
        val existingSecret = chat.encryptionKey?.let { key ->
            try {
                val keyBytes = Base64.decode(key, Base64.NO_WRAP)
                SecretKeySpec(keyBytes, KEY_DERIVATION_ALGORITHM)
            } catch (e: Exception) {
                null
            }
        }
        
        if (existingSecret != null) {
            return Result.Success(existingSecret)
        }
        
        // If no existing secret, generate a new one
        return when (val result = generateSharedSecret(chat)) {
            is Result.Success -> {
                // Save the shared secret to the chat
                val keyBase64 = Base64.encodeToString(result.data.encoded, Base64.NO_WRAP)
                when (chatRepository.updateChatEncryptionKey(chat.id, keyBase64)) {
                    is Result.Success -> Result.Success(result.data)
                    is Result.Error -> Result.Error("Failed to save encryption key: ${result.message}")
                }
            }
            is Result.Error -> result
        }
    }
}
