package com.pqencrypt.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pqencrypt.app.security.EncryptionManager
import com.pqencrypt.app.security.KeyExchangeManager
import com.pqencrypt.app.security.KeyManager
import com.pqencrypt.app.security.MessageEncryptor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeyExchangeManagerTest {

    private lateinit var aliceKeyManager: KeyManager
    private lateinit var bobKeyManager: KeyManager
    private lateinit var aliceEncryptionManager: EncryptionManager
    private lateinit var bobEncryptionManager: EncryptionManager
    private lateinit var aliceMessageEncryptor: MessageEncryptor
    private lateinit var bobMessageEncryptor: MessageEncryptor
    private lateinit var aliceKeyExchange: KeyExchangeManager
    private lateinit var bobKeyExchange: KeyExchangeManager

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        
        // Initialize Alice's components
        aliceKeyManager = KeyManager(context)
        aliceEncryptionManager = EncryptionManager(aliceKeyManager)
        aliceMessageEncryptor = MessageEncryptor(
            aliceEncryptionManager,
            aliceKeyManager,
            mockUserRepository("alice"),
            mockChatRepository()
        )
        aliceKeyExchange = KeyExchangeManager(
            mockUserRepository("alice"),
            mockChatRepository(),
            aliceKeyManager
        )
        
        // Initialize Bob's components
        bobKeyManager = KeyManager(context)
        bobEncryptionManager = EncryptionManager(bobKeyManager)
        bobMessageEncryptor = MessageEncryptor(
            bobEncryptionManager,
            bobKeyManager,
            mockUserRepository("bob"),
            mockChatRepository()
        )
        bobKeyExchange = KeyExchangeManager(
            mockUserRepository("bob"),
            mockChatRepository(),
            bobKeyManager
        )
    }

    @Test
    fun keyExchangeBetweenAliceAndBob_shouldGenerateSameSharedSecret() = runBlocking {
        // Given
        val chatId = "test_chat_1"
        
        // When Alice generates a shared secret with Bob
        val aliceResult = aliceKeyExchange.generateSharedSecret(chatId, "bob")
        assertTrue(aliceResult is Result.Success)
        val aliceSharedSecret = (aliceResult as Result.Success).data
        
        // When Bob generates a shared secret with Alice
        val bobResult = bobKeyExchange.generateSharedSecret(chatId, "alice")
        assertTrue(bobResult is Result.Success)
        val bobSharedSecret = (bobResult as Result.Success).data
        
        // Then both shared secrets should be the same
        assertArrayEquals(aliceSharedSecret.encoded, bobSharedSecret.encoded)
    }

    @Test
    fun encryptDecryptMessageBetweenAliceAndBob_shouldWork() = runBlocking {
        // Given
        val chatId = "test_chat_2"
        val message = "Hello Bob, this is a secret message from Alice"
        
        // Generate shared secrets
        aliceKeyExchange.generateSharedSecret(chatId, "bob")
        bobKeyExchange.generateSharedSecret(chatId, "alice")
        
        // When Alice encrypts a message for Bob
        val encryptedMessage = aliceMessageEncryptor.encryptMessage(
            message = message,
            chatId = chatId,
            recipientId = "bob"
        )
        
        // Then Bob should be able to decrypt it
        val decryptedMessage = bobMessageEncryptor.decryptMessage(
            encryptedMessage = encryptedMessage,
            recipientId = "bob"
        )
        
        assertEquals(message, decryptedMessage)
    }

    @Test
    fun manInTheMiddleAttack_shouldFail() = runBlocking {
        // Given - Mallory tries to intercept the communication
        val chatId = "test_chat_3"
        val message = "This should be secure"
        
        // Alice and Bob generate their shared secrets
        aliceKeyExchange.generateSharedSecret(chatId, "bob")
        bobKeyExchange.generateSharedSecret(chatId, "alice")
        
        // When Alice encrypts a message for Bob
        val encryptedMessage = aliceMessageEncryptor.encryptMessage(
            message = message,
            chatId = chatId,
            recipientId = "bob"
        )
        
        // Mallory tries to decrypt the message with her own key
        val malloryKeyManager = KeyManager(InstrumentationRegistry.getInstrumentation().targetContext)
        val malloryEncryptionManager = EncryptionManager(malloryKeyManager)
        
        // Then decryption should fail
        assertThrows(SecurityException::class.java) {
            runBlocking {
                malloryEncryptionManager.decrypt(
                    encryptedMessage.encryptedContent,
                    malloryKeyManager.getSymmetricKey("shared_secret_$chatId")!!
                )
            }
        }
    }

    // Helper functions for testing
    private fun mockUserRepository(userId: String): com.pqencrypt.app.data.repository.UserRepository {
        return object : com.pqencrypt.app.data.repository.UserRepository {
            override suspend fun getUserPublicKey(userId: String): String? {
                return when (userId) {
                    "alice" -> aliceKeyManager.exportPublicKeyAsString("alice_key")
                    "bob" -> bobKeyManager.exportPublicKeyAsString("bob_key")
                    else -> null
                }
            }
            
            // Implement other required methods with default behavior
            override suspend fun getCurrentUser() = TODO()
            override suspend fun updateUserPublicKey(publicKey: String) = TODO()
            override suspend fun searchUsers(query: String) = TODO()
            override suspend fun getUserById(userId: String) = TODO()
        }
    }
    
    private fun mockChatRepository(): com.pqencrypt.app.data.repository.ChatRepository {
        return object : com.pqencrypt.app.data.repository.ChatRepository {
            private val chats = mutableMapOf<String, String>()
            
            override suspend fun getChatEncryptionKey(chatId: String): String? {
                return chats[chatId]
            }
            
            override suspend fun updateChatEncryptionKey(chatId: String, key: String) {
                chats[chatId] = key
            }
            
            // Implement other required methods with default behavior
            override suspend fun getChats() = TODO()
            override suspend fun getChat(chatId: String) = TODO()
            override suspend fun createChat(participants: List<String>) = TODO()
            override suspend fun sendMessage(chatId: String, message: String) = TODO()
            override suspend fun getMessages(chatId: String) = TODO()
        }
    }
}
