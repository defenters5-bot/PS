package com.pqencrypt.app.util

import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.security.MessageEncryptor
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Utility class for message-related operations
 */
@Singleton
class MessageUtils @Inject constructor(
    private val messageEncryptor: MessageEncryptor
) {
    
    companion object {
        private const val TIME_FORMAT = "HH:mm"
        private const val DATE_FORMAT = "MMM d, yyyy"
        private const val DATE_TIME_FORMAT = "MMM d, yyyy HH:mm"
    }
    
    private val timeFormatter = SimpleDateFormat(TIME_FORMAT, Locale.getDefault())
    private val dateFormatter = SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
    private val dateTimeFormatter = SimpleDateFormat(DATE_TIME_FORMAT, Locale.getDefault())
    
    /**
     * Formats a timestamp into a user-friendly time string
     */
    fun formatTime(timestamp: Long): String {
        return timeFormatter.format(Date(timestamp))
    }
    
    /**
     * Formats a timestamp into a user-friendly date string
     */
    fun formatDate(timestamp: Long): String {
        return dateFormatter.format(Date(timestamp))
    }
    
    /**
     * Formats a timestamp into a user-friendly date and time string
     */
    fun formatDateTime(timestamp: Long): String {
        return dateTimeFormatter.format(Date(timestamp))
    }
    
    /**
     * Checks if two messages were sent close to each other in time
     * @param message1 First message
     * @param message2 Second message
     * @param timeThreshold Time threshold in milliseconds (default: 5 minutes)
     */
    fun areMessagesCloseInTime(
        message1: Message,
        message2: Message,
        timeThreshold: Long = 5 * 60 * 1000 // 5 minutes
    ): Boolean {
        return Math.abs(message1.timestamp - message2.timestamp) <= timeThreshold
    }
    
    /**
     * Checks if two messages were sent by the same user
     */
    fun areMessagesFromSameUser(message1: Message, message2: Message): Boolean {
        return message1.senderId == message2.senderId
    }
    
    /**
     * Gets the display name for a message sender
     */
    fun getSenderDisplayName(
        message: Message,
        currentUserId: String,
        userNameMap: Map<String, String> = emptyMap()
    ): String {
        return if (message.senderId == currentUserId) {
            "You"
        } else {
            userNameMap[message.senderId] ?: "Unknown User"
        }
    }
    
    /**
     * Gets the appropriate timestamp format for a message
     */
    fun getFormattedTimestamp(
        message: Message,
        previousMessage: Message? = null,
        nextMessage: Message? = null
    ): String? {
        val calendar = Calendar.getInstance()
        val messageCalendar = Calendar.getInstance().apply { timeInMillis = message.timestamp }
        
        // Show full date if it's a different day
        val today = calendar.apply { 
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        val messageDay = messageCalendar.apply { 
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        
        return when {
            // Show full date if it's a different day
            messageDay.before(today) -> formatDate(message.timestamp)
            // Show time for today's messages
            else -> formatTime(message.timestamp)
        }.takeIf { 
            // Only show timestamp if it's the first message in a group or has a significant time gap
            previousMessage == null || 
            !areMessagesFromSameUser(message, previousMessage) ||
            !areMessagesCloseInTime(message, previousMessage)
        }
    }
    
    /**
     * Encrypts a message
     */
    suspend fun encryptMessage(message: String, chatId: String): MessageEncryptor.EncryptedMessage {
        return messageEncryptor.encryptMessage(message, chatId)
    }
    
    /**
     * Decrypts a message
     */
    suspend fun decryptMessage(encryptedMessage: MessageEncryptor.EncryptedMessage): String {
        return messageEncryptor.decryptMessage(encryptedMessage)
    }
    
    /**
     * Processes a message for display, decrypting if necessary
     */
    suspend fun processMessageForDisplay(message: Message): Message {
        return if (message.isEncrypted && message.encryptionKey != null) {
            try {
                val encryptedMessage = MessageEncryptor.EncryptedMessage(
                    chatId = message.chatId,
                    encryptedContent = message.text,
                    encryptedKeys = mapOf(message.senderId to message.encryptionKey),
                    algorithm = "AES/GCM/NoPadding",
                    keyAlgorithm = "AES"
                )
                val decryptedText = messageEncryptor.decryptMessage(encryptedMessage)
                message.copy(text = decryptedText, isEncrypted = false)
            } catch (e: Exception) {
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
}
