package com.pqencrypt.app.data.repository

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.ktx.storage
import com.pqencrypt.app.data.model.Chat
import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.security.EncryptionManager
import com.pqencrypt.app.security.MessageEncryptor
import com.pqencrypt.app.util.Result
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val userRepository: UserRepository,
    private val messageEncryptor: MessageEncryptor,
    private val encryptionManager: EncryptionManager
) : ChatRepository {

    private val db: FirebaseFirestore = Firebase.firestore
    private val storage = Firebase.storage
    
    private val chatsCollection = db.collection("chats")
    private val usersCollection = db.collection("users")
    
    override suspend fun getChat(chatId: String): Result<Chat> {
        return try {
            val document = chatsCollection.document(chatId).get().await()
            if (document.exists()) {
                val chat = document.toObject(Chat::class.java)?.copy(id = document.id)
                if (chat != null) {
                    Result.Success(chat)
                } else {
                    Result.Error("Failed to parse chat data")
                }
            } else {
                Result.Error("Chat not found")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to get chat")
        }
    }

    override suspend fun getMessages(
        chatId: String,
        beforeTimestamp: Long?,
        limit: Int
    ): Result<List<Message>> {
        return try {
            var query = chatsCollection
                .document(chatId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                
            if (beforeTimestamp != null) {
                query = query.whereLessThan("timestamp", beforeTimestamp)
            }
            
            val snapshot = query.get().await()
            val messages = snapshot.documents.mapNotNull { doc ->
                val message = doc.toObject(Message::class.java)?.copy(id = doc.id) ?: return@mapNotNull null
                
                // If message is encrypted, decrypt it
                if (message.isEncrypted) {
                    try {
                        val encryptedMessage = MessageEncryptor.EncryptedMessage(
                            chatId = message.chatId,
                            encryptedContent = message.text,
                            encryptedKeys = message.encryptionKey?.let { key ->
                                mapOf(userRepository.getCurrentUserId() to key)
                            } ?: emptyMap(),
                            algorithm = "AES/GCM/NoPadding",
                            keyAlgorithm = "AES"
                        )
                        
                        val decryptedContent = messageEncryptor.decryptMessage(encryptedMessage)
                        message.copy(text = decryptedContent, isEncrypted = false)
                    } catch (e: Exception) {
                        // If decryption fails, return the message as-is with an error flag
                        message.copy(text = "[Encrypted message - decryption failed]", isEncrypted = true)
                    }
                } else {
                    message
                }
            }
            
            Result.Success(messages)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to get messages")
        }
    }

    override suspend fun sendMessage(message: Message): Result<Message> {
        return try {
            val messageRef = chatsCollection
                .document(message.chatId)
                .collection("messages")
                .document()
            
            // Convert to map for Firestore
            val messageMap = hashMapOf(
                "chatId" to message.chatId,
                "senderId" to message.senderId,
                "text" to message.text,
                "mediaUrl" to message.mediaUrl,
                "mediaType" to message.mediaType,
                "timestamp" to message.timestamp,
                "isMedia" to message.isMedia,
                "isRead" to message.isRead,
                "isDelivered" to message.isDelivered,
                "isSent" to message.isSent,
                "isEdited" to message.isEdited,
                "isDeleted" to message.isDeleted,
                "encryptionKey" to message.encryptionKey,
                "signature" to message.signature
            )
            
            // Add message to Firestore
            messageRef.set(messageMap).await()
            
            // Update last message in chat
            updateChatLastMessage(message.chatId, message.text, message.timestamp)
            
            // Get the created message with ID
            val createdMessage = message.copy(id = messageRef.id)
            Result.Success(createdMessage)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to send message")
        }
    }

    private suspend fun updateChatLastMessage(chatId: String, lastMessage: String, timestamp: Long) {
        try {
            val updateMap = hashMapOf<String, Any>(
                "lastMessage" to lastMessage,
                "lastMessageTimestamp" to timestamp,
                "updatedAt" to Timestamp.now()
            )
            
            chatsCollection.document(chatId).update(updateMap).await()
        } catch (e: Exception) {
            // Log error but don't fail the message send
            e.printStackTrace()
        }
    }

    override suspend fun deleteMessages(messageIds: List<String>): Result<Unit> {
        return try {
            // In a real app, you might want to mark messages as deleted instead of actually deleting them
            // to maintain chat history
            val batch = db.batch()
            
            // For simplicity, we'll just delete the first message's chat reference
            // In a real app, you'd need to handle multiple chats
            if (messageIds.isNotEmpty()) {
                val messageRef = db.collection("messages").document(messageIds[0])
                batch.delete(messageRef)
            }
            
            batch.commit().await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to delete messages")
        }
    }

    override suspend fun markMessagesAsRead(messageIds: List<String>): Result<Unit> {
        return try {
            val batch = db.batch()
            
            // In a real app, you'd update the read status in the database
            // and also update the UI accordingly
            
            batch.commit().await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to mark messages as read")
        }
    }

    override fun observeChat(chatId: String): Flow<Chat?> = callbackFlow {
        val listener = chatsCollection.document(chatId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                val chat = snapshot?.toObject(Chat::class.java)?.copy(id = snapshot.id)
                trySend(chat)
            }
        
        awaitClose { listener.remove() }
    }

    override fun observeMessages(chatId: String): Flow<List<Message>> = callbackFlow {
        val listener = chatsCollection.document(chatId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                val messages = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Message::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                
                trySend(messages)
            }
        
        awaitClose { listener.remove() }
    }

    override suspend fun createChat(participantIds: List<String>, isGroup: Boolean, name: String?): Result<Chat> {
        return try {
            val currentUserId = auth.currentUser?.uid ?: return Result.Error("User not authenticated")
            
            // Create a sorted list of participant IDs for consistent chat IDs
            val allParticipants = (participantIds + currentUserId).distinct().sorted()
            
            // Create a unique chat ID based on participant IDs for 1:1 chats
            val chatId = if (!isGroup && allParticipants.size == 2) {
                "chat_${allParticipants[0]}_${allParticipants[1]}"
            } else {
                // For group chats, generate a random ID
                "group_${UUID.randomUUID()}"
            }
            
            // Check if chat already exists for 1:1
            if (!isGroup && allParticipants.size == 2) {
                val existingChat = chatsCollection.document(chatId).get().await()
                if (existingChat.exists()) {
                    return Result.Success(existingChat.toObject(Chat::class.java)!!.copy(id = existingChat.id))
                }
            }
            
            // Create chat data
            val chatData = hashMapOf(
                "id" to chatId,
                "participants" to allParticipants,
                "isGroup" to isGroup,
                "createdAt" to Timestamp.now(),
                "updatedAt" to Timestamp.now(),
                "lastMessage" to "",
                "lastMessageTimestamp" to 0L
            )
            
            // Set name if provided (for groups)
            if (isGroup && !name.isNullOrBlank()) {
                chatData["name"] = name
            } else if (!isGroup) {
                // For 1:1 chats, get the other user's name
                val otherUserId = allParticipants.firstOrNull { it != currentUserId }
                if (otherUserId != null) {
                    val user = userRepository.getUser(otherUserId)
                    if (user is Result.Success) {
                        chatData["name"] = user.data.name
                    }
                }
            }
            
            // Create chat document
            chatsCollection.document(chatId).set(chatData).await()
            
            // Add chat reference to participants
            val batch = db.batch()
            allParticipants.forEach { userId ->
                val userChatRef = usersCollection.document(userId)
                    .collection("chats").document(chatId)
                batch.set(userChatRef, mapOf("chatId" to chatId, "joinedAt" to Timestamp.now()))
            }
            batch.commit().await()
            
            val chat = Chat(
                id = chatId,
                participants = allParticipants,
                isGroup = isGroup,
                name = name ?: "",
                lastMessage = "",
                lastMessageTimestamp = 0L,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            
            Result.Success(chat)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to create chat")
        }
    }

    override suspend fun updateChat(chat: Chat): Result<Unit> {
        return try {
            val updateData = hashMapOf<String, Any>(
                "name" to chat.name,
                "updatedAt" to Timestamp.now()
            )
            
            // Add optional fields if they exist
            chat.avatarUrl?.let { updateData["avatarUrl"] = it }
            chat.encryptionKey?.let { updateData["encryptionKey"] = it }
            
            chatsCollection.document(chat.id).update(updateData).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to update chat")
        }
    }

    override suspend fun deleteChat(chatId: String): Result<Unit> {
        return try {
            // In a real app, you might want to soft delete or archive the chat
            // instead of actually deleting it
            chatsCollection.document(chatId).delete().await()
            
            // Remove chat reference from all participants
            val batch = db.batch()
            val chat = getChat(chatId)
            
            if (chat is Result.Success) {
                chat.data.participants.forEach { userId ->
                    val userChatRef = usersCollection.document(userId)
                        .collection("chats").document(chatId)
                    batch.delete(userChatRef)
                }
                batch.commit().await()
            }
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to delete chat")
        }
    }

    override suspend fun uploadMedia(
        chatId: String,
        filePath: String,
        mediaType: String
    ): Result<String> {
        return try {
            val file = File(filePath)
            val storageRef = storage.reference
            val fileRef = storageRef.child("chats/$chatId/media/${file.name}")
            
            val uploadTask = fileRef.putFile(Uri.fromFile(file)).await()
            if (uploadTask.task.isSuccessful) {
                val downloadUrl = fileRef.downloadUrl.await().toString()
                Result.Success(downloadUrl)
            } else {
                Result.Error("Failed to upload media")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to upload media")
        }
    }

    override suspend fun downloadMedia(
        chatId: String,
        mediaUrl: String,
        destinationPath: String
    ): Result<String> {
        return try {
            val storageRef = storage.getReferenceFromUrl(mediaUrl)
            val localFile = File(destinationPath)
            
            storageRef.getFile(localFile).await()
            Result.Success(destinationPath)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to download media")
        }
    }

    override suspend fun getUnreadCount(chatId: String): Int {
        // In a real app, you would query the database for unread messages
        return 0
    }

    override suspend fun getUserChats(): Result<List<Chat>> {
        return try {
            val currentUserId = auth.currentUser?.uid ?: return Result.Error("User not authenticated")
            
            val snapshot = usersCollection.document(currentUserId)
                .collection("chats")
                .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
                .get()
                .await()
            
            val chats = snapshot.documents.mapNotNull { doc ->
                val chatId = doc.getString("chatId") ?: return@mapNotNull null
                val chatDoc = chatsCollection.document(chatId).get().await()
                chatDoc.toObject(Chat::class.java)?.copy(id = chatDoc.id)
            }
            
            Result.Success(chats)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to get user chats")
        }
    }

    override fun observeUserChats(): Flow<List<Chat>> = callbackFlow {
        val currentUserId = auth.currentUser?.uid
        if (currentUserId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        val listener = usersCollection.document(currentUserId)
            .collection("chats")
            .orderBy("lastMessageTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                // Get all chat references
                val chatIds = snapshot?.documents?.mapNotNull { it.getString("chatId") } ?: emptyList()
                
                // Get chat details for each reference
                if (chatIds.isNotEmpty()) {
                    val chats = chatsCollection
                        .whereIn("__name__", chatIds)
                        .get()
                        .await()
                        .documents
                        .mapNotNull { doc ->
                            doc.toObject(Chat::class.java)?.copy(id = doc.id)
                        }
                        .sortedByDescending { it.lastMessageTimestamp }
                    
                    trySend(chats)
                } else {
                    trySend(emptyList())
                }
            }
        
        awaitClose { listener.remove() }
    }

    override suspend fun searchMessages(chatId: String, query: String): Result<List<Message>> {
        return try {
            val snapshot = chatsCollection.document(chatId)
                .collection("messages")
                .whereGreaterThanOrEqualTo("text", query)
                .whereLessThanOrEqualTo("text", query + "\uf8ff")
                .get()
                .await()
            
            val messages = snapshot.documents.mapNotNull { doc ->
                val message = doc.toObject(Message::class.java)?.copy(id = doc.id) ?: return@mapNotNull null
                
                // If message is encrypted, decrypt it
                if (message.isEncrypted) {
                    try {
                        val encryptedMessage = MessageEncryptor.EncryptedMessage(
                            chatId = message.chatId,
                            encryptedContent = message.text,
                            encryptedKeys = message.encryptionKey?.let { key ->
                                mapOf(userRepository.getCurrentUserId() to key)
                            } ?: emptyMap(),
                            algorithm = "AES/GCM/NoPadding",
                            keyAlgorithm = "AES"
                        )
                        
                        val decryptedContent = messageEncryptor.decryptMessage(encryptedMessage)
                        message.copy(text = decryptedContent, isEncrypted = false)
                    } catch (e: Exception) {
                        // If decryption fails, return the message as-is with an error flag
                        message.copy(text = "[Encrypted message - decryption failed]", isEncrypted = true)
                    }
                } else {
                    message
                }
            }
            
            Result.Success(messages)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to search messages")
        }
    }

    override suspend fun forwardMessages(messageIds: List<String>, targetChatId: String): Result<Unit> {
        return try {
            // In a real app, you would:
            // 1. Get the messages to forward
            // 2. Create new messages in the target chat
            // 3. Update the last message in the target chat
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to forward messages")
        }
    }

    override suspend fun reportMessage(messageId: String, reason: String): Result<Unit> {
        return try {
            // In a real app, you would:
            // 1. Create a report in a 'reports' collection
            // 2. Optionally notify admins
            
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e.message ?: "Failed to report message")
        }
    }
}
