package com.pqencrypt.app.di

import android.content.Context
import com.pqencrypt.app.security.EncryptionManager
import com.pqencrypt.app.security.KeyExchangeManager
import com.pqencrypt.app.security.KeyManager
import com.pqencrypt.app.security.MessageEncryptor
import com.pqencrypt.app.data.repository.ChatRepository
import com.pqencrypt.app.data.repository.UserRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for providing security-related dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {

    @Provides
    @Singleton
    fun provideEncryptionManager(
        @ApplicationContext context: Context
    ): EncryptionManager {
        return EncryptionManager()
    }

    @Provides
    @Singleton
    fun provideKeyManager(
        encryptionManager: EncryptionManager,
        userRepository: UserRepository
    ): KeyManager {
        return KeyManager(encryptionManager, userRepository)
    }

    @Provides
    @Singleton
    fun provideMessageEncryptor(
        encryptionManager: EncryptionManager,
        keyManager: KeyManager,
        userRepository: UserRepository,
        chatRepository: ChatRepository
    ): MessageEncryptor {
        return MessageEncryptor(
            encryptionManager = encryptionManager,
            keyManager = keyManager,
            userRepository = userRepository,
            chatRepository = chatRepository
        )
    }
    
    @Provides
    @Singleton
    fun provideKeyExchangeManager(
        userRepository: UserRepository,
        chatRepository: ChatRepository,
        keyManager: KeyManager
    ): KeyExchangeManager {
        return KeyExchangeManager(
            userRepository = userRepository,
            chatRepository = chatRepository,
            keyManager = keyManager
        )
    }
}
