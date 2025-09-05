package com.pqencrypt.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pqencrypt.app.security.EncryptionManager
import com.pqencrypt.app.security.KeyManager
import com.pqencrypt.app.security.MessageEncryptor
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MessageEncryptorTest {

    private lateinit var messageEncryptor: MessageEncryptor
    private lateinit var encryptionManager: EncryptionManager
    private lateinit var keyManager: KeyManager

    @Before
    fun setup() {
        encryptionManager = EncryptionManager()
        keyManager = KeyManager()
        messageEncryptor = MessageEncryptor(encryptionManager, keyManager)
    }

    @Test
    fun encryptDecryptMessage_shouldReturnOriginalMessage() {
        // Given
        val chatId = "test_chat_123"
        val userId = "user_123"
        val originalMessage = "This is a test message for encryption"

        // When
        val encryptedMessage = messageEncryptor.encryptMessage(originalMessage, chatId, userId)
        val decryptedMessage = messageEncryptor.decryptMessage(encryptedMessage, userId)

        // Then
        assertNotEquals(originalMessage, encryptedMessage.encryptedContent)
        assertEquals(originalMessage, decryptedMessage)
    }

    @Test
    fun encryptMessageWithDifferentUsers_shouldProduceDifferentResults() {
        // Given
        val chatId = "test_chat_123"
        val user1 = "user_1"
        val user2 = "user_2"
        val message = "Same message, different users"

        // When
        val encrypted1 = messageEncryptor.encryptMessage(message, chatId, user1)
        val encrypted2 = messageEncryptor.encryptMessage(message, chatId, user2)

        // Then
        assertNotEquals(encrypted1.encryptedContent, encrypted2.encryptedContent)
        assertNotEquals(encrypted1.encryptionKeys[user1], encrypted2.encryptionKeys[user2])
    }

    @Test
    fun decryptWithWrongUser_shouldFail() {
        // Given
        val chatId = "test_chat_123"
        val senderId = "user_1"
        val wrongUserId = "user_2"
        val message = "This message should not be decryptable by another user"

        // When
        val encrypted = messageEncryptor.encryptMessage(message, chatId, senderId)
        
        // Then
        assertThrows(SecurityException::class.java) {
            messageEncryptor.decryptMessage(encrypted, wrongUserId)
        }
    }

    @Test
    fun tamperedMessage_shouldFailDecryption() {
        // Given
        val chatId = "test_chat_123"
        val userId = "user_1"
        val message = "This is a test message"
        
        // When
        val encrypted = messageEncryptor.encryptMessage(message, chatId, userId)
        val tampered = encrypted.copy(encryptedContent = "tampered_${encrypted.encryptedContent}")
        
        // Then
        assertThrows(SecurityException::class.java) {
            messageEncryptor.decryptMessage(tampered, userId)
        }
    }

    @Test
    fun encryptLargeMessage_shouldSucceed() {
        // Given
        val chatId = "test_chat_123"
        val userId = "user_1"
        val largeMessage = "A".repeat(10000) // 10KB message

        // When/Then (should not throw)
        val encrypted = messageEncryptor.encryptMessage(largeMessage, chatId, userId)
        val decrypted = messageEncryptor.decryptMessage(encrypted, userId)
        
        // Then
        assertEquals(largeMessage, decrypted)
    }
}
