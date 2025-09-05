package com.pqencrypt.app.util

import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.security.EncryptionManager
import com.pqencrypt.app.security.KeyExchangeManager
import com.pqencrypt.app.security.MessageEncryptor
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Utility class for handling chat message encryption and decryption
 */
@Singleton
class ChatEncryptionUtils @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val messageEncryptor: MessageEncryptor,
    private val keyExchangeManager: KeyExchangeManager
) {
    
    /**
     * Encrypts a message for a specific chat
     */
    suspend fun encryptMessage(chatId: String, content: String): Result<MessageEncryptor.EncryptedMessage> {
        return try {
            // Get or create shared secret for this chat
            val chat = keyExchangeManager.getChat(chatId)
            val sharedSecret = keyExchangeManager.getOrCreateSharedSecret(chat)
            
            if (sharedSecret is Result.Error) {
                return Result.failure(Exception(sharedSecret.message))
            }
            
            // Encrypt the message
            val encryptedMessage = messageEncryptor.encryptMessage(content, chatId)
            Result.success(encryptedMessage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Decrypts an encrypted message
     */
    suspend fun decryptMessage(encryptedMessage: MessageEncryptor.EncryptedMessage): Result<String> {
        return try {
            val decryptedContent = messageEncryptor.decryptMessage(encryptedMessage)
            Result.success(decryptedContent)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Processes a message for display, decrypting if necessary
     */
    suspend fun processMessageForDisplay(message: Message): Message {
        return if (message.isEncrypted) {
            try {
                val encryptedMessage = MessageEncryptor.EncryptedMessage(
                    chatId = message.chatId,
                    encryptedContent = message.text,
                    encryptedKeys = message.encryptionKey?.let { key ->
                        mapOf(message.senderId to key)
                    } ?: emptyMap(),
                    algorithm = "AES/GCM/NoPadding",
                    keyAlgorithm = "AES"
                )
                val decryptedText = messageEncryptor.decryptMessage(encryptedMessage)
                message.copy(text = decryptedText, isEncrypted = false)
            } catch (e: Exception) {
                // If decryption fails, return the message with an error indicator
                message.copy(text = "[Encrypted message - decryption failed]")
            }
        } else {
            message
        }
    }
    
    /**
     * Processes a list of messages for display, decrypting if necessary
     */
    suspend fun processMessagesForDisplay(messages: List<Message>): List<Message> {
        return messages.map { processMessageForDisplay(it) }
    }
    
    /**
     * Generates a secure random key for message encryption
     */
    fun generateMessageKey(): String {
        return encryptionManager.generateSymmetricKey()
    }
    
    /**
     * Encrypts a message with a specific key
     */
    fun encryptWithKey(message: String, key: String): String {
        return encryptionManager.encryptWithKey(message, key)
    }
    
    /**
     * Decrypts a message with a specific key
     */
    fun decryptWithKey(encryptedMessage: String, key: String): String {
        return encryptionManager.decryptWithKey(encryptedMessage, key)
    }
}
