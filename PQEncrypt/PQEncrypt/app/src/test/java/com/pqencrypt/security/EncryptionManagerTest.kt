package com.pqencrypt.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pqencrypt.app.security.EncryptionManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptionManagerTest {

    private lateinit var encryptionManager: EncryptionManager

    @Before
    fun setup() {
        encryptionManager = EncryptionManager()
    }

    @Test
    fun encryptDecrypt_shouldReturnOriginalText() {
        // Given
        val originalText = "This is a test message for encryption"
        
        // When
        val encrypted = encryptionManager.encrypt(originalText)
        val decrypted = encryptionManager.decrypt(encrypted)
        
        // Then
        assertNotEquals(originalText, encrypted)
        assertEquals(originalText, decrypted)
    }

    @Test
    fun encryptWithKeyDecryptWithKey_shouldReturnOriginalText() {
        // Given
        val originalText = "This is a test message for encryption with key"
        val key = encryptionManager.generateSymmetricKey()
        
        // When
        val encrypted = encryptionManager.encryptWithKey(originalText, key)
        val decrypted = encryptionManager.decryptWithKey(encrypted, key)
        
        // Then
        assertNotEquals(originalText, encrypted)
        assertEquals(originalText, decrypted)
    }

    @Test
    fun encryptWithDifferentKeys_shouldProduceDifferentResults() {
        // Given
        val text = "This is a test message"
        val key1 = encryptionManager.generateSymmetricKey()
        val key2 = encryptionManager.generateSymmetricKey()
        
        // When
        val encrypted1 = encryptionManager.encryptWithKey(text, key1)
        val encrypted2 = encryptionManager.encryptWithKey(text, key2)
        
        // Then
        assertNotEquals(encrypted1, encrypted2)
    }

    @Test
    fun decryptWithWrongKey_shouldThrowException() {
        // Given
        val text = "This is a test message"
        val key1 = encryptionManager.generateSymmetricKey()
        val key2 = encryptionManager.generateSymmetricKey()
        
        // When
        val encrypted = encryptionManager.encryptWithKey(text, key1)
        
        // Then
        assertThrows(SecurityException::class.java) {
            encryptionManager.decryptWithKey(encrypted, key2)
        }
    }

    @Test
    fun generateSymmetricKey_shouldGenerateUniqueKeys() {
        // When
        val key1 = encryptionManager.generateSymmetricKey()
        val key2 = encryptionManager.generateSymmetricKey()
        
        // Then
        assertNotEquals(key1, key2)
        assertTrue(key1.isNotBlank())
        assertTrue(key2.isNotBlank())
    }
}
