package com.pqencrypt.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.pqencrypt.app.security.MessageEncryptor
import java.util.*

/**
 * Represents a message in a chat
 * @property id Unique identifier for the message
 * @property chatId ID of the chat this message belongs to
 * @property senderId ID of the user who sent the message
 * @property text Message content (empty if it's a media message)
 * @property mediaUrl URL or local path to the media file (image, video, document, etc.)
 * @property mediaType Type of media (image, video, document, etc.)
 * @property timestamp When the message was sent
 * @property isMedia Whether this message contains media
 * @property isRead Whether the message has been read by the recipient(s)
 * @property isDelivered Whether the message has been delivered to the server
 * @property isSent Whether the message has been sent to the server
 * @property isEdited Whether the message has been edited
 * @property isDeleted Whether the message has been deleted
 * @property isEncrypted Whether the message content is encrypted
 * @property encryptionKey Key used to encrypt/decrypt the message content
 * @property signature Digital signature to verify message integrity
 */
@Entity(tableName = "messages")
data class Message(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val chatId: String,
    val senderId: String,
    val text: String = "",
    val mediaUrl: String? = null,
    val mediaType: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isMedia: Boolean = false,
    val isRead: Boolean = false,
    val isDelivered: Boolean = false,
    val isSent: Boolean = false,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val isEncrypted: Boolean = false,
    val encryptionKey: String? = null,
    val signature: String? = null,
    val replyToMessageId: String? = null
) {
    /**
     * Check if the message was sent by the current user
     * @param currentUserId ID of the current user
     */
    fun isFromCurrentUser(currentUserId: String): Boolean {
        return senderId == currentUserId
    }
    
    /**
     * Creates a copy of the message with the given text, marking it as edited
     */
    fun withEditedText(newText: String): Message {
        return copy(
            text = newText,
            isEdited = true,
            timestamp = System.currentTimeMillis()
        )
    }
    
    /**
     * Creates a copy of the message marked as read
     */
    fun markAsRead(): Message {
        return if (!isRead) {
            copy(isRead = true)
        } else {
            this
        }
    }
    
    /**
     * Creates a copy of the message marked as delivered
     */
    fun markAsDelivered(): Message {
        return if (!isDelivered) {
            copy(isDelivered = true)
        } else {
            this
        }
    }
    
    /**
     * Creates a copy of the message marked as sent
     */
    fun markAsSent(): Message {
        return if (!isSent) {
            copy(isSent = true)
        } else {
            this
        }
    }
    
    /**
     * Creates a copy of the message marked as deleted
     */
    fun markAsDeleted(): Message {
        return if (!isDeleted) {
            copy(
                text = "[This message was deleted]",
                mediaUrl = null,
                mediaType = null,
                isMedia = false,
                isDeleted = true
            )
        } else {
            this
        }
    }
    
    /**
     * Creates a reply to this message
     */
    fun createReply(
        replyText: String,
        replySenderId: String,
        chatId: String = this.chatId
    ): Message {
        return Message(
            chatId = chatId,
            senderId = replySenderId,
            text = replyText,
            replyToMessageId = this.id,
            timestamp = System.currentTimeMillis(),
            isSent = true,
            isDelivered = false,
            isRead = false
        )
    }
    
    /**
     * Creates a forward of this message
     */
    fun createForward(
        targetChatId: String,
        senderId: String,
        timestamp: Long = System.currentTimeMillis()
    ): Message {
        return copy(
            id = UUID.randomUUID().toString(),
            chatId = targetChatId,
            senderId = senderId,
            timestamp = timestamp,
            isRead = false,
            isDelivered = false,
            isSent = true,
            isEncrypted = false, // Will be encrypted when sent
            replyToMessageId = null
        )
    }
    
    /**
     * Get the status icon based on message state
     */
    fun getStatusIcon(): String {
        return when {
            !isSent -> "🕒" // Clock icon for pending
            !isDelivered -> "✓" // Single check for sent
            !isRead -> "✓✓" // Double check for delivered
            else -> "✓✓✓" // Filled check for read
        }
    }
    
    /**
     * Get a preview of the message content
     */
    fun getPreview(): String {
        return when {
            isMedia -> when (mediaType?.lowercase()) {
                "image" -> "📷 Photo"
                "video" -> "🎥 Video"
                "document" -> "📄 Document"
                "audio" -> "🎵 Audio"
                else -> "📎 Media"
            }
            text.isNotBlank() -> text
            else -> ""
        }
    }
    
    companion object {
        /**
         * Create a new text message
         */
        fun createTextMessage(
            chatId: String,
            senderId: String,
            text: String,
            encryptionKey: String? = null,
            signature: String? = null
        ): Message {
            return Message(
                chatId = chatId,
                senderId = senderId,
                text = text,
                isMedia = false,
                isSent = true, // Assume sent immediately in this example
                encryptionKey = encryptionKey,
                signature = signature
            )
        }
        
        /**
         * Create a new media message
         */
        fun createMediaMessage(
            chatId: String,
            senderId: String,
            mediaUrl: String,
            mediaType: String,
            text: String = "",
            encryptionKey: String? = null,
            signature: String? = null
        ): Message {
            return Message(
                chatId = chatId,
                senderId = senderId,
                text = text,
                mediaUrl = mediaUrl,
                mediaType = mediaType,
                isMedia = true,
                isSent = true, // Assume sent immediately in this example
                encryptionKey = encryptionKey,
                signature = signature
            )
        }
    }
}
