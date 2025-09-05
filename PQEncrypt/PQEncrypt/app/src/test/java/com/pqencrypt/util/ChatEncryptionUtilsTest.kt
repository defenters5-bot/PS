package com.pqencrypt.util

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pqencrypt.app.data.model.Message
import com.pqencrypt.app.security.EncryptionManager
import com.pqencrypt.app.security.KeyExchangeManager
import com.pqencrypt.app.security.MessageEncryptor
import com.pqencrypt.app.util.ChatEncryptionUtils
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.*

@RunWith(AndroidJUnit4::class)
class ChatEncryptionUtilsTest {

    private lateinit var chatEncryptionUtils: ChatEncryptionUtils
    private lateinit var mockEncryptionManager: EncryptionManager
    private lateinit var mockMessageEncryptor: MessageEncryptor
    private lateinit var mockKeyExchangeManager: KeyExchangeManager

    @Before
    fun setup() {
        mockEncryptionManager = mockk(relaxed = true)
        mockMessageEncryptor = mockk(relaxed = true)
        mockKeyExchangeManager = mockk(relaxed = true)
        
        chatEncryptionUtils = ChatEncryptionUtils(
            encryptionManager = mockEncryptionManager,
            messageEncryptor = mockMessageEncryptor,
            keyExchangeManager = mockKeyExchangeManager
        )
    }

    @Test
    fun `encryptMessage should return encrypted message`() = runBlocking {
        // Given
        val chatId = "test_chat_1"
        val content = "Hello, this is a test"
        val encryptedContent = "encrypted_$content"
        
        coEvery { 
            mockMessageEncryptor.encryptMessage(
                content = content,
                chatId = chatId,
                userId = any()
            )
        } returns MessageEncryptor.EncryptedMessage(
            chatId = chatId,
            encryptedContent = encryptedContent,
            encryptionKeys = emptyMap(),
            algorithm = "AES/GCM/NoPadding",
            keyAlgorithm = "AES"
        )
        
        // When
        val result = chatEncryptionUtils.encryptMessage(chatId, content)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(encryptedContent, result.getOrNull()?.encryptedContent)
    }

    @Test
    fun `decryptMessage should return decrypted content`() = runBlocking {
        // Given
        val encryptedMessage = MessageEncryptor.EncryptedMessage(
            chatId = "test_chat_1",
            encryptedContent = "encrypted_content",
            encryptionKeys = emptyMap(),
            algorithm = "AES/GCM/NoPadding",
            keyAlgorithm = "AES"
        )
        val decryptedContent = "Hello, this is decrypted"
        
        coEvery { 
            mockMessageEncryptor.decryptMessage(
                encryptedMessage = encryptedMessage,
                recipientId = any()
            )
        } returns decryptedContent
        
        // When
        val result = chatEncryptionUtils.decryptMessage(encryptedMessage)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(decryptedContent, result.getOrNull())
    }

    @Test
    fun `processMessageForDisplay should decrypt encrypted message`() = runBlocking {
        // Given
        val encryptedMessage = Message(
            id = "msg_1",
            chatId = "chat_1",
            senderId = "user_1",
            text = "encrypted_content",
            isEncrypted = true,
            encryptionKey = "key_123"
        )
        
        coEvery { 
            mockMessageEncryptor.decryptMessage(
                match { it.encryptedContent == "encrypted_content" },
                any()
            )
        } returns "Hello, decrypted!"
        
        // When
        val result = chatEncryptionUtils.processMessageForDisplay(encryptedMessage)
        
        // Then
        assertFalse(result.isEncrypted)
        assertEquals("Hello, decrypted!", result.text)
    }

    @Test
    fun `processMessageForDisplay should not modify non-encrypted message`() = runBlocking {
        // Given
        val plainMessage = Message(
            id = "msg_2",
            chatId = "chat_1",
            senderId = "user_1",
            text = "Hello, plain text!",
            isEncrypted = false
        )
        
        // When
        val result = chatEncryptionUtils.processMessageForDisplay(plainMessage)
        
        // Then
        assertFalse(result.isEncrypted)
        assertEquals(plainMessage.text, result.text)
    }

    @Test
    fun `processMessagesForDisplay should process all messages`() = runBlocking {
        // Given
        val messages = listOf(
            Message(
                id = "msg_1",
                chatId = "chat_1",
                senderId = "user_1",
                text = "encrypted_1",
                isEncrypted = true,
                encryptionKey = "key_1"
            ),
            Message(
                id = "msg_2",
                chatId = "chat_1",
                senderId = "user_2",
                text = "plain text",
                isEncrypted = false
            ),
            Message(
                id = "msg_3",
                chatId = "chat_1",
                senderId = "user_1",
                text = "encrypted_2",
                isEncrypted = true,
                encryptionKey = "key_2"
            )
        )
        
        coEvery { 
            mockMessageEncryptor.decryptMessage(
                match { it.encryptedContent == "encrypted_1" },
                any()
            )
        } returns "Decrypted 1"
        
        coEvery { 
            mockMessageEncryptor.decryptMessage(
                match { it.encryptedContent == "encrypted_2" },
                any()
            )
        } returns "Decrypted 2"
        
        // When
        val result = chatEncryptionUtils.processMessagesForDisplay(messages)
        
        // Then
        assertEquals(3, result.size)
        assertEquals("Decrypted 1", result[0].text)
        assertEquals("plain text", result[1].text)
        assertEquals("Decrypted 2", result[2].text)
        assertFalse(result[0].isEncrypted)
        assertFalse(result[1].isEncrypted)
        assertFalse(result[2].isEncrypted)
    }
}
