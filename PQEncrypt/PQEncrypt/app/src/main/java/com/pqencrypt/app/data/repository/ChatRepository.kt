package com.pqencrypt.app.data.repository

import com.pqencrypt.app.data.model.Chat
import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.util.Result
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for chat-related operations
 */
interface ChatRepository {
    /**
     * Get a chat by ID
     */
    suspend fun getChat(chatId: String): Result<Chat>
    
    /**
     * Get messages for a chat with pagination
     * @param chatId ID of the chat
     * @param beforeTimestamp Optional timestamp to get messages before this time (for pagination)
     * @param limit Maximum number of messages to return
     */
    suspend fun getMessages(
        chatId: String,
        beforeTimestamp: Long? = null,
        limit: Int = 50
    ): Result<List<Message>>
    
    /**
     * Send a new message
     */
    suspend fun sendMessage(message: Message): Result<Message>
    
    /**
     * Delete messages
     */
    suspend fun deleteMessages(messageIds: List<String>): Result<Unit>
    
    /**
     * Mark messages as read
     */
    suspend fun markMessagesAsRead(messageIds: List<String>): Result<Unit>
    
    /**
     * Observe chat updates
     */
    fun observeChat(chatId: String): Flow<Chat?>
    
    /**
     * Observe message updates for a chat
     */
    fun observeMessages(chatId: String): Flow<List<Message>>
    
    /**
     * Create a new chat
     */
    suspend fun createChat(participantIds: List<String>, isGroup: Boolean = false, name: String? = null): Result<Chat>
    
    /**
     * Update chat information
     */
    suspend fun updateChat(chat: Chat): Result<Unit>
    
    /**
     * Delete a chat
     */
    suspend fun deleteChat(chatId: String): Result<Unit>
    
    /**
     * Upload media file and return the download URL
     */
    suspend fun uploadMedia(
        chatId: String,
        filePath: String,
        mediaType: String
    ): Result<String>
    
    /**
     * Download media file
     */
    suspend fun downloadMedia(
        chatId: String,
        mediaUrl: String,
        destinationPath: String
    ): Result<String>
    
    /**
     * Get unread message count for a chat
     */
    suspend fun getUnreadCount(chatId: String): Int
    
    /**
     * Get all chats for the current user
     */
    suspend fun getUserChats(): Result<List<Chat>>
    
    /**
     * Observe all chats for the current user
     */
    fun observeUserChats(): Flow<List<Chat>>
    
    /**
     * Search messages in a chat
     */
    suspend fun searchMessages(chatId: String, query: String): Result<List<Message>>
    
    /**
     * Forward messages to another chat
     */
    suspend fun forwardMessages(messageIds: List<String>, targetChatId: String): Result<Unit>
    
    /**
     * Report a message
     */
    suspend fun reportMessage(messageId: String, reason: String): Result<Unit>
}
