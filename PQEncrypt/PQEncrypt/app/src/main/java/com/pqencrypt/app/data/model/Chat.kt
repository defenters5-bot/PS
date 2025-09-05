package com.pqencrypt.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date
import java.util.UUID

/**
 * Represents a chat conversation between users
 * @property id Unique identifier for the chat
 * @property name Display name of the chat (for groups) or the other participant's name (for 1:1)
 * @property participants List of user IDs participating in this chat
 * @property lastMessage The most recent message in the chat
 * @property unreadCount Number of unread messages in the chat
 * @property isGroup Whether this is a group chat
 * @property isArchived Whether the chat is archived
 * @property isMuted Whether notifications are muted for this chat
 * @property createdAt When the chat was created
 * @property updatedAt When the chat was last updated
 * @property avatarUrl URL or local path to the chat's avatar image
 * @property encryptionKey Key used for end-to-end encryption in this chat
 */
@Entity(tableName = "chats")
data class Chat(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val participants: List<String>,
    val lastMessage: Message,
    val unreadCount: Int = 0,
    val isGroup: Boolean = false,
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val avatarUrl: String? = null,
    val encryptionKey: String? = null,
    val isOnline: Boolean = false // For 1:1 chats, indicates if the other user is online
) {
    /**
     * Get the display name for the chat
     * @param currentUserId ID of the current user (to exclude from group member names)
     * @param userMap Map of user IDs to User objects for name resolution
     */
    fun getDisplayName(currentUserId: String, userMap: Map<String, User> = emptyMap()): String {
        return if (isGroup) {
            name
        } else {
            // For 1:1 chats, find the other participant's name
            participants.firstOrNull { it != currentUserId }?.let { otherUserId ->
                userMap[otherUserId]?.name ?: name
            } ?: name
        }
    }
    
    /**
     * Get the avatar URL or a placeholder based on the chat type
     */
    fun getAvatarUrl(currentUserId: String, userMap: Map<String, User> = emptyMap()): String? {
        return if (avatarUrl != null) {
            avatarUrl
        } else if (!isGroup && participants.size == 2) {
            // For 1:1 chats, use the other participant's avatar
            participants.firstOrNull { it != currentUserId }?.let { otherUserId ->
                userMap[otherUserId]?.avatarUrl
            }
        } else {
            null
        }
    }
    
    /**
     * Check if this is a valid chat (has at least 2 participants)
     */
    fun isValid(): Boolean {
        return participants.size >= 2
    }
    
    companion object {
        /**
         * Create a new 1:1 chat
         */
        fun createDirectChat(
            currentUserId: String,
            otherUser: User,
            lastMessage: Message = Message(
                id = UUID.randomUUID().toString(),
                chatId = UUID.randomUUID().toString(),
                senderId = "",
                text = "",
                timestamp = 0,
                isMedia = false,
                isRead = true
            ),
            isOnline: Boolean = false
        ): Chat {
            return Chat(
                id = UUID.randomUUID().toString(),
                name = otherUser.name,
                participants = listOf(currentUserId, otherUser.id),
                lastMessage = lastMessage,
                isGroup = false,
                avatarUrl = otherUser.avatarUrl,
                isOnline = isOnline
            )
        }
        
        /**
         * Create a new group chat
         */
        fun createGroupChat(
            name: String,
            creatorId: String,
            participants: List<String>,
            avatarUrl: String? = null,
            encryptionKey: String? = null
        ): Chat {
            val allParticipants = (participants + creatorId).distinct()
            return Chat(
                id = UUID.randomUUID().toString(),
                name = name,
                participants = allParticipants,
                lastMessage = Message(
                    id = UUID.randomUUID().toString(),
                    chatId = UUID.randomUUID().toString(),
                    senderId = creatorId,
                    text = "Group created",
                    timestamp = System.currentTimeMillis(),
                    isMedia = false,
                    isRead = true
                ),
                isGroup = true,
                avatarUrl = avatarUrl,
                encryptionKey = encryptionKey
            )
        }
    }
}

/**
 * Represents a user in the application
 * @property id Unique identifier for the user
 * @property name Display name of the user
 * @property email User's email address
 * @property phone User's phone number
 * @property avatarUrl URL or local path to the user's avatar image
 * @property status User's status message
 * @property lastSeen Timestamp of when the user was last seen online
 * @property isOnline Whether the user is currently online
 * @property publicKey User's public key for end-to-end encryption
 * @property isContact Whether this user is in the current user's contacts
 * @property isBlocked Whether this user is blocked by the current user
 */
data class User(
    val id: String,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val avatarUrl: String? = null,
    val status: String? = null,
    val lastSeen: Long = 0,
    val isOnline: Boolean = false,
    val publicKey: String? = null,
    val isContact: Boolean = true,
    val isBlocked: Boolean = false
) {
    /**
     * Get the user's initials for avatar placeholders
     */
    fun getInitials(): String {
        return name.split(" ").take(2).joinToString("") { it.firstOrNull()?.toString() ?: "" }.uppercase()
    }
    
    /**
     * Get a display string for when the user was last seen
     */
    fun getLastSeenString(): String {
        return if (isOnline) {
            "Online"
        } else if (lastSeen <= 0) {
            "Last seen a long time ago"
        } else {
            val diff = System.currentTimeMillis() - lastSeen
            when {
                diff < 60 * 1000 -> "Last seen just now"
                diff < 60 * 60 * 1000 -> "Last seen ${(diff / (60 * 1000)).toInt()}m ago"
                diff < 24 * 60 * 60 * 1000 -> "Last seen ${(diff / (60 * 60 * 1000)).toInt()}h ago"
                diff < 7 * 24 * 60 * 60 * 1000 -> "Last seen ${(diff / (24 * 60 * 60 * 1000)).toInt()}d ago"
                else -> "Last seen at ${Date(lastSeen).toString().substring(0, 10)}"
            }
        }
    }
}

/**
 * Represents a call between users
 * @property id Unique identifier for the call
 * @property chatId ID of the chat associated with this call
 * @property callerId ID of the user who initiated the call
 * @property participants List of user IDs participating in the call
 * @property startTime When the call started
 * @property endTime When the call ended (0 if still ongoing)
 * @property isVideo Whether this is a video call
 * @property isMissed Whether the call was missed
 * @property isIncoming Whether this was an incoming call
 * @property callDuration Duration of the call in seconds (0 if still ongoing)
 */
data class Call(
    val id: String = UUID.randomUUID().toString(),
    val chatId: String,
    val callerId: String,
    val participants: List<String>,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long = 0,
    val isVideo: Boolean = false,
    val isMissed: Boolean = false,
    val isIncoming: Boolean = true,
    val callDuration: Int = 0
) {
    /**
     * Check if the call is ongoing
     */
    val isOngoing: Boolean
        get() = endTime == 0L
        
    /**
     * Get the call duration in a human-readable format
     */
    fun getFormattedDuration(): String {
        val duration = if (isOngoing && callDuration == 0) {
            ((System.currentTimeMillis() - startTime) / 1000).toInt()
        } else {
            callDuration
        }
        
        val hours = duration / 3600
        val minutes = (duration % 3600) / 60
        val seconds = duration % 60
        
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%d:%02d", minutes, seconds)
        }
    }
    
    /**
     * Get a description of the call for display in the UI
     * @param currentUserId ID of the current user
     * @param userMap Map of user IDs to User objects for name resolution
     */
    fun getCallDescription(currentUserId: String, userMap: Map<String, User>): String {
        return if (callerId == currentUserId) {
            if (isMissed) "Outgoing call (missed)" else "Outgoing call"
        } else {
            if (isMissed) "Missed call" else "Incoming call"
        }
    }
}
