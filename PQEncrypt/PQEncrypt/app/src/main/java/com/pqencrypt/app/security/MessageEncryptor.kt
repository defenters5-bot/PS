package com.pqencrypt.app.security

import android.util.Base64
import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.data.repository.ChatRepository
import com.pqencrypt.app.data.repository.UserRepository
import kotlinx.coroutines.flow.first
import java.security.PublicKey
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles end-to-end encryption of chat messages
 */
@Singleton
class MessageEncryptor @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val keyManager: KeyManager,
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository
) {
    
    companion object {
        private const val TAG = "MessageEncryptor"
    }
    
    /**
     * Encrypts a message for a specific chat
     * @param message The message to encrypt
     * @param chatId The ID of the chat
     * @return Encrypted message with metadata
     */
    suspend fun encryptMessage(message: String, chatId: String): EncryptedMessage {
        // In a real implementation, you would:
        // 1. Get or generate a message key
        // 2. Encrypt the message with the message key
        // 3. Encrypt the message key with each recipient's public key
        // 4. Store the encrypted message and keys
        
        // For this example, we'll use a simplified approach
        val messageKey = encryptionManager.generateSymmetricKey()
        val encryptedContent = encryptionManager.encryptWithKey(message, messageKey)
        
        // Get the chat to find participants
        val chat = when (val result = chatRepository.getChat(chatId)) {
            is com.pqencrypt.app.util.Result.Success -> result.data
            is com.pqencrypt.app.util.Result.Error -> throw Exception("Failed to get chat: ${result.message}")
        }
        
        // In a real app, you would encrypt the message key with each participant's public key
        // For now, we'll just store the key as-is (insecure for production!)
        val encryptedKeys = mutableMapOf<String, String>()
        
        // Add the current user's ID and key (in a real app, this would be encrypted)
        val currentUserId = userRepository.getCurrentUserId()
        encryptedKeys[currentUserId] = messageKey // Insecure! Just for demonstration
        
        return EncryptedMessage(
            chatId = chatId,
            encryptedContent = encryptedContent,
            encryptedKeys = encryptedKeys,
            algorithm = "AES/GCM/NoPadding",
            keyAlgorithm = "AES",
            iv = null // Not used in this simplified example
        )
    }
    
    /**
     * Decrypts a message using the current user's private key
     * @param encryptedMessage The encrypted message to decrypt
     * @return Decrypted message content
     */
    suspend fun decryptMessage(encryptedMessage: EncryptedMessage): String {
        val currentUserId = userRepository.getCurrentUserId()
        
        // Get the encrypted key for the current user
        val encryptedKey = encryptedMessage.encryptedKeys[currentUserId]
            ?: throw SecurityException("No encryption key found for current user")
        
        // In a real implementation, you would:
        // 1. Decrypt the message key with the user's private key
        // 2. Use the decrypted key to decrypt the message content
        
        // For this example, we'll just use the key directly (insecure!)
        return encryptionManager.decryptWithKey(encryptedMessage.encryptedContent, encryptedKey)
    }
    
    /**
     * Represents an encrypted message with its metadata
     */
    data class EncryptedMessage(
        val chatId: String,
        val encryptedContent: String,
        val encryptedKeys: Map<String, String>, // Map of user ID to encrypted message key
        val algorithm: String,
        val keyAlgorithm: String,
        val iv: String? = null
    )
}

/**
 * Extension function to encrypt a Message object
 */
suspend fun Message.encrypt(encryptor: MessageEncryptor): MessageEncryptor.EncryptedMessage {
    return encryptor.encryptMessage(this.text, this.chatId)
}

/**
 * Extension function to decrypt an encrypted message to a Message object
 */
suspend fun MessageEncryptor.EncryptedMessage.decryptToMessage(encryptor: MessageEncryptor): Message {
    val decryptedContent = encryptor.decryptMessage(this)
    
    return Message(
        id = "", // Will be set when saving to database
        chatId = this.chatId,
        senderId = "", // Should be set by the caller
        text = decryptedContent,
        timestamp = System.currentTimeMillis(),
        isRead = false,
        isDelivered = false,
        isSent = true,
        isMedia = false,
        encryptionKey = this.encryptedKeys.values.firstOrNull() // Store the encrypted key
    )
}
