package com.pqencrypt.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pqencrypt.app.security.KeyManager
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

@RunWith(AndroidJUnit4::class)
class KeyManagerTest {

    private lateinit var keyManager: KeyManager
    private lateinit var context: Context
    private lateinit var masterKey: MasterKey
    private lateinit var encryptedPrefs: EncryptedSharedPreferences

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        
        // Initialize MasterKey for testing
        masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        // Initialize EncryptedSharedPreferences for testing
        encryptedPrefs = EncryptedSharedPreferences.create(
            context,
            "test_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        ) as EncryptedSharedPreferences

        keyManager = KeyManager(encryptedPrefs)
    }

    @After
    fun tearDown() {
        // Clear any test data
        encryptedPrefs.edit().clear().apply()
    }

    @Test
    fun generateAndRetrieveKeyPair_shouldWork() {
        // When
        val alias = "test_key_pair"
        keyManager.generateKeyPair(alias)
        val publicKey = keyManager.getPublicKey(alias)
        val privateKey = keyManager.getPrivateKey(alias)

        // Then
        assertNotNull(publicKey)
        assertNotNull(privateKey)
    }

    @Test
    fun storeAndRetrieveSymmetricKey_shouldWork() {
        // Given
        val alias = "test_symmetric_key"
        val keyGenerator = KeyGenerator.getInstance("AES")
        keyGenerator.init(256)
        val testKey = keyGenerator.generateKey()

        // When
        keyManager.storeSymmetricKey(alias, testKey)
        val retrievedKey = keyManager.getSymmetricKey(alias)

        // Then
        assertNotNull(retrievedKey)
        assertArrayEquals(testKey.encoded, retrievedKey?.encoded)
    }

    @Test
    fun removeKey_shouldRemoveKey() {
        // Given
        val alias = "key_to_remove"
        keyManager.generateKeyPair(alias)
        
        // When
        val beforeRemoval = keyManager.getPublicKey(alias)
        keyManager.removeKey(alias)
        val afterRemoval = keyManager.getPublicKey(alias)

        // Then
        assertNotNull(beforeRemoval)
        assertNull(afterRemoval)
    }

    @Test
    fun keyExists_shouldReturnCorrectStatus() {
        // Given
        val alias = "test_key_exists"
        
        // When
        val beforeCreation = keyManager.keyExists(alias)
        keyManager.generateKeyPair(alias)
        val afterCreation = keyManager.keyExists(alias)

        // Then
        assertFalse(beforeCreation)
        assertTrue(afterCreation)
    }

    @Test
    fun importAndExportPublicKey_shouldWork() {
        // Given
        val alias = "import_export_test"
        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048)
        val keyPair = keyPairGenerator.generateKeyPair()
        
        // When
        keyManager.importPublicKey(alias, keyPair.public)
        val exportedKey = keyManager.exportPublicKey(alias)
        
        // Then
        assertNotNull(exportedKey)
        assertArrayEquals(keyPair.public.encoded, exportedKey?.encoded)
    }

    @Test
    fun clearAllKeys_shouldRemoveAllKeys() {
        // Given
        keyManager.generateKeyPair("key1")
        keyManager.generateKeyPair("key2")
        
        // When
        keyManager.clearAllKeys()
        
        // Then
        assertFalse(keyManager.keyExists("key1"))
        assertFalse(keyManager.keyExists("key2"))
    }
}
