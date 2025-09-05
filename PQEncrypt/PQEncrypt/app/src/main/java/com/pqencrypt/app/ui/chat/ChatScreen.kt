package com.pqencrypt.app.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pqencrypt.app.data.model.Chat
import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.data.model.User
import com.pqencrypt.app.ui.theme.PQEncryptTheme
import com.pqencrypt.app.util.formatTimeAgo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chatId: String,
    onBackClick: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val chat = uiState.chat
    val messages = uiState.messages
    val listState = rememberLazyListState()
    
    Scaffold(
        topBar = {
            ChatTopBar(
                chat = chat,
                onBackClick = onBackClick,
                onCallClick = { /* TODO: Implement call */ },
                onVideoCallClick = { /* TODO: Implement video call */ },
                onMoreClick = { /* TODO: Show chat options */ }
            )
        },
        bottomBar = {
            MessageInput(
                messageText = uiState.messageText,
                onMessageChange = { viewModel.updateMessageText(it) },
                onSendMessage = { viewModel.sendMessage() },
                onAttachClick = { /* TODO: Handle attachment */ }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            reverseLayout = true
        ) {
            items(messages) { message ->
                MessageBubble(
                    message = message,
                    isFromCurrentUser = message.senderId == "current_user_id", // TODO: Get current user ID
                    onMessageClick = { /* TODO: Handle message click */ },
                    onMessageLongClick = { /* TODO: Handle long click */ }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    chat: Chat?,
    onBackClick: () -> Unit,
    onCallClick: () -> Unit,
    onVideoCallClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = chat?.name ?: "Loading...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = chat?.lastMessage?.let { formatTimeAgo(it.timestamp) } ?: "",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(onClick = onCallClick) {
                Icon(Icons.Default.Call, contentDescription = "Call")
            }
            IconButton(onClick = onVideoCallClick) {
                Icon(Icons.Default.Videocam, contentDescription = "Video Call")
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Default.MoreVert, contentDescription = "More")
            }
        }
    )
}

@Composable
private fun MessageBubble(
    message: Message,
    isFromCurrentUser: Boolean,
    onMessageClick: () -> Unit,
    onMessageLongClick: () -> Unit,
) {
    val bubbleColor = if (isFromCurrentUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    
    val contentColor = if (isFromCurrentUser) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = bubbleColor,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .align(if (isFromCurrentUser) Alignment.CenterEnd else Alignment.CenterStart)
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = message.text,
                    color = contentColor,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatTimeAgo(message.timestamp, short = true),
                    color = contentColor.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageInput(
    messageText: String,
    onMessageChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onAttachClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onAttachClick) {
            Icon(
                imageVector = Icons.Default.AttachFile,
                contentDescription = "Attach"
            )
        }
        
        OutlinedTextField(
            value = messageText,
            onValueChange = onMessageChange,
            placeholder = { Text("Type a message") },
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            singleLine = false,
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
        
        IconButton(
            onClick = onSendMessage,
            enabled = messageText.isNotBlank()
        ) {
            Icon(
                imageVector = Icons.Default.Send,
                contentDescription = "Send"
            )
        }
    }
}

@Preview
get() = PQEncryptTheme {
    ChatScreen(
        chatId = "1",
        onBackClick = {},
        viewModel = object : ChatViewModel() {
            override val uiState = MutableStateFlow(
                ChatUiState(
                    chat = Chat(
                        id = "1",
                        name = "John Doe",
                        participants = listOf("1", "2"),
                        lastMessage = Message(
                            id = "1",
                            chatId = "1",
                            senderId = "2",
                            text = "Hey there!",
                            timestamp = System.currentTimeMillis() - 1000 * 60 * 5 // 5 minutes ago
                        )
                    ),
                    messages = listOf(
                        Message(
                            id = "1",
                            chatId = "1",
                            senderId = "2",
                            text = "Hey there!",
                            timestamp = System.currentTimeMillis() - 1000 * 60 * 5 // 5 minutes ago
                        ),
                        Message(
                            id = "2",
                            chatId = "1",
                            senderId = "1",
                            text = "Hi! How are you?",
                            timestamp = System.currentTimeMillis() - 1000 * 60 * 3 // 3 minutes ago
                        )
                    )
                )
            )
        }
    )
}
