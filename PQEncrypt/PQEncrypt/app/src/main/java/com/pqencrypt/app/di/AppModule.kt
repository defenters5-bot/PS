package com.pqencrypt.app.di

import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import androidx.room.Room
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.ktx.storage
import com.pqencrypt.app.PQEncryptApp
import com.pqencrypt.app.data.local.db.AppDatabase
import com.pqencrypt.app.data.remote.api.MessageApi
import com.pqencrypt.app.data.remote.api.UserApi
import com.pqencrypt.app.data.repository.AuthRepositoryImpl
import com.pqencrypt.app.data.repository.ChatRepositoryImpl
import com.pqencrypt.app.data.repository.UserRepositoryImpl
import com.pqencrypt.app.domain.repository.AuthRepository
import com.pqencrypt.app.domain.repository.ChatRepository
import com.pqencrypt.app.domain.repository.UserRepository
import com.pqencrypt.app.domain.usecase.auth.*
import com.pqencrypt.app.domain.usecase.chat.*
import com.pqencrypt.app.domain.usecase.user.*
import com.pqencrypt.app.security.EncryptionManager
import com.pqencrypt.app.security.KeyManager
import com.pqencrypt.app.security.MessageEncryptor
import com.pqencrypt.app.service.MessagingService
import com.pqencrypt.app.util.Constants
import com.pqencrypt.app.util.MessageUtils
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = Firebase.auth

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = Firebase.firestore

    @Provides
    @Singleton
    fun provideFirebaseStorage(): FirebaseStorage = Firebase.storage

    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences {
        return context.getSharedPreferences(
            Constants.PREFS_NAME,
            Context.MODE_PRIVATE
        )
    }

    @Provides
    @Singleton
    fun provideNotificationManager(@ApplicationContext context: Context): NotificationManager {
        return context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "pqencrypt_db"
        ).build()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BODY
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            })
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): UserApi {
        return retrofit.create(UserApi::class.java)
    }

    @Provides
    @Singleton
    fun provideMessageApi(retrofit: Retrofit): MessageApi {
        return retrofit.create(MessageApi::class.java)
    }

    @Provides
    @Singleton
    fun provideKeyManager(@ApplicationContext context: Context): KeyManager {
        return KeyManager(context)
    }

    @Provides
    @Singleton
    fun provideEncryptionManager(keyManager: KeyManager): EncryptionManager {
        return EncryptionManager(keyManager)
    }
    
    @Provides
    @Singleton
    fun provideMessageUtils(encryptionManager: EncryptionManager, messageEncryptor: MessageEncryptor): MessageUtils {
        return MessageUtils(messageEncryptor)
    }
    
    @Provides
    @Singleton
    fun provideChatEncryptionUtils(
        encryptionManager: EncryptionManager,
        messageEncryptor: MessageEncryptor,
        keyExchangeManager: KeyExchangeManager
    ): ChatEncryptionUtils {
        return ChatEncryptionUtils(
            encryptionManager = encryptionManager,
            messageEncryptor = messageEncryptor,
            keyExchangeManager = keyExchangeManager
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userRepositoryImpl: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindChatRepository(
        chatRepositoryImpl: ChatRepositoryImpl
    ): ChatRepository
}

@Module
@InstallIn(SingletonComponent::class)
abstract class UseCaseModule {
    // Auth use cases
    @Binds
    @Singleton
    abstract fun bindSignInUseCase(
        signInUseCase: SignInUseCase
    ): SignInUseCase

    @Binds
    @Singleton
    abstract fun bindSignUpUseCase(
        signUpUseCase: SignUpUseCase
    ): SignUpUseCase

    @Binds
    @Singleton
    abstract fun bindSignOutUseCase(
        signOutUseCase: SignOutUseCase
    ): SignOutUseCase

    @Binds
    @Singleton
    abstract fun bindSendOtpUseCase(
        sendOtpUseCase: SendOtpUseCase
    ): SendOtpUseCase

    @Binds
    @Singleton
    abstract fun bindVerifyOtpUseCase(
        verifyOtpUseCase: VerifyOtpUseCase
    ): VerifyOtpUseCase

    // Chat use cases
    @Binds
    @Singleton
    abstract fun bindSendMessageUseCase(
        sendMessageUseCase: SendMessageUseCase
    ): SendMessageUseCase

    @Binds
    @Singleton
    abstract fun bindGetMessagesUseCase(
        getMessagesUseCase: GetMessagesUseCase
    ): GetMessagesUseCase

    @Binds
    @Singleton
    abstract fun bindStartCallUseCase(
        startCallUseCase: StartCallUseCase
    ): StartCallUseCase

    @Binds
    @Singleton
    abstract fun bindEndCallUseCase(
        endCallUseCase: EndCallUseCase
    ): EndCallUseCase

    // User use cases
    @Binds
    @Singleton
    abstract fun bindGetUserProfileUseCase(
        getUserProfileUseCase: GetUserProfileUseCase
    ): GetUserProfileUseCase

    @Binds
    @Singleton
    abstract fun bindUpdateUserProfileUseCase(
        updateUserProfileUseCase: UpdateUserProfileUseCase
    ): UpdateUserProfileUseCase

    @Binds
    @Singleton
    abstract fun bindSearchUsersUseCase(
        searchUsersUseCase: SearchUsersUseCase
    ): SearchUsersUseCase
}
