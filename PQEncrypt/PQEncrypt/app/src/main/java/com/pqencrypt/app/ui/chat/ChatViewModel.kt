package com.pqencrypt.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pqencrypt.app.data.model.Chat
import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.data.repository.ChatRepository
import com.pqencrypt.app.data.repository.UserRepository
import com.pqencrypt.app.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI state for the Chat screen
 */
data class ChatUiState(
    val chat: Chat? = null,
    val messages: List<Message> = emptyList(),
    val messageText: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isRecordingVoice: Boolean = false,
    val replyingToMessage: Message? = null,
    val selectedMessages: Set<String> = emptySet(),
    val isSelecting: Boolean = false
)

/**
 * ViewModel for the Chat screen
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState

    /**
     * Load chat by ID
     */
    fun loadChat(chatId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            when (val result = chatRepository.getChat(chatId)) {
                is Result.Success -> {
                    _uiState.update { state ->
                        state.copy(chat = result.data, isLoading = false)
                    }
                    
                    // Load participants' information
                    loadParticipants(result.data.participants)
                }
                is Result.Error -> {
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            error = result.message ?: "Failed to load chat"
                        )
                    }
                }
            }
        }
    }

    /**
     * Load messages for the current chat
     */
    fun loadMessages(chatId: String, beforeTimestamp: Long? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            when (val result = chatRepository.getMessages(chatId, beforeTimestamp)) {
                is Result.Success -> {
                    _uiState.update { state ->
                        val existingMessages = if (beforeTimestamp != null) state.messages else emptyList()
                        state.copy(
                            messages = existingMessages + result.data,
                            isLoading = false
                        )
                    }
                }
                is Result.Error -> {
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            error = result.message ?: "Failed to load messages"
                        )
                    }
                }
            }
        }
    }
    
    /**
     * Load older messages (for pagination)
     */
    fun loadOlderMessages(chatId: String, beforeTimestamp: Long) {
        loadMessages(chatId, beforeTimestamp)
    }

    /**
     * Update the message text input
     */
    fun updateMessageText(text: String) {
        _uiState.update { it.copy(messageText = text) }
    }

    /**
     * Send a new message
     */
    fun sendMessage() {
        val currentState = _uiState.value
        val chatId = currentState.chat?.id ?: return
        val text = currentState.messageText.trim()
        
        if (text.isEmpty()) return
        
        viewModelScope.launch {
            // Create a new message
            val message = Message(
                chatId = chatId,
                text = text,
                senderId = userRepository.getCurrentUserId(),
                isSent = true,
                isDelivered = false,
                isRead = false,
                timestamp = System.currentTimeMillis()
            )
            
            // Optimistically update UI
            _uiState.update { state ->
                state.copy(
                    messages = listOf(message) + state.messages,
                    messageText = ""
                )
            }
            
            // Send message to repository
            when (val result = chatRepository.sendMessage(message)) {
                is Result.Success -> {
                    // Message sent successfully, update the message with server ID
                    _uiState.update { state ->
                        val updatedMessages = state.messages.map {
                            if (it.id == message.id) result.data else it
                        }
                        state.copy(messages = updatedMessages)
                    }
                }
                is Result.Error -> {
                    // Show error and mark message as failed
                    _uiState.update { state ->
                        val failedMessage = message.copy(
                            isSent = false,
                            isDelivered = false
                        )
                        val updatedMessages = state.messages.map {
                            if (it.id == message.id) failedMessage else it
                        }
                        state.copy(
                            messages = updatedMessages,
                            error = result.message ?: "Failed to send message"
                        )
                    }
                }
            }
        }
    }

    /**
     * Start voice recording
     */
    fun startVoiceRecording() {
        _uiState.update { it.copy(isRecordingVoice = true) }
        // TODO: Implement actual voice recording
    }

    /**
     * Stop voice recording
     * @param send Whether to send the recorded voice message
     */
    fun stopVoiceRecording(send: Boolean) {
        _uiState.update { it.copy(isRecordingVoice = false) }
        
        if (send) {
            // TODO: Send the recorded voice message
        }
    }

    /**
     * Toggle message selection
     */
    fun toggleMessageSelection(messageId: String) {
        _uiState.update { state ->
            val newSelection = state.selectedMessages.toMutableSet()
            if (newSelection.contains(messageId)) {
                newSelection.remove(messageId)
            } else {
                newSelection.add(messageId)
            }
            state.copy(
                selectedMessages = newSelection,
                isSelecting = newSelection.isNotEmpty()
            )
        }
    }

    /**
     * Toggle select all messages
     */
    fun toggleSelectAllMessages() {
        _uiState.update { state ->
            if (state.selectedMessages.size == state.messages.size) {
                state.copy(selectedMessages = emptySet(), isSelecting = false)
            } else {
                state.copy(
                    selectedMessages = state.messages.map { it.id }.toSet(),
                    isSelecting = true
                )
            }
        }
    }

    /**
     * Clear message selection
     */
    fun clearSelection() {
        _uiState.update { it.copy(selectedMessages = emptySet(), isSelecting = false) }
    }

    /**
     * Delete selected messages
     */
    fun deleteSelectedMessages() {
        val messageIds = _uiState.value.selectedMessages.toList()
        if (messageIds.isEmpty()) return
        
        viewModelScope.launch {
            // Optimistically remove from UI
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.filterNot { it.id in messageIds },
                    selectedMessages = emptySet(),
                    isSelecting = false
                )
            }
            
            // Delete from repository
            chatRepository.deleteMessages(messageIds)
        }
    }
    
    /**
     * Set the message to reply to
     */
    fun setReplyingToMessage(message: Message?) {
        _uiState.update { it.copy(replyingToMessage = message) }
    }
    
    /**
     * Cancel the current reply
     */
    fun cancelReply() {
        _uiState.update { it.copy(replyingToMessage = null) }
    }
    
    /**
     * Load participants' information
     */
    private suspend fun loadParticipants(participantIds: List<String>) {
        // TODO: Load participants' information and update the UI
    }
}
