package com.pqencrypt.app.util

object Constants {
    // Shared Preferences
    const val PREFS_NAME = "pqencrypt_prefs"
    const val KEY_USER_ID = "user_id"
    const val KEY_AUTH_TOKEN = "auth_token"
    const val KEY_DEVICE_ID = "device_id"
    const val KEY_IS_LOGGED_IN = "is_logged_in"
    const val KEY_FCM_TOKEN = "fcm_token"
    
    // Network
    const val BASE_URL = "https://api.pqencrypt.com/" // Replace with your actual API base URL
    const val CONNECTION_TIMEOUT = 30_000L // 30 seconds
    const val READ_TIMEOUT = 30_000L // 30 seconds
    const val WRITE_TIMEOUT = 30_000L // 30 seconds
    
    // Database
    const val DATABASE_NAME = "pqencrypt_db"
    const val MESSAGES_TABLE = "messages"
    const val USERS_TABLE = "users"
    const val CHATS_TABLE = "chats"
    
    // Encryption
    const val KEY_ALIAS = "pqencrypt_key_alias"
    const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    const val ENCRYPTION_ALGORITHM = "AES/GCM/NoPadding"
    const val KEY_SIZE = 256
    const val IV_SIZE = 12 // 96 bits for GCM
    const val GCM_TAG_LENGTH = 16 // 128 bits for GCM
    
    // WebRTC
    const val RTC_CONFIG = "{\"iceServers\":[{\"urls\":[\"stun:stun.l.google.com:19302\"]}]}"
    
    // File Upload
    const val MAX_UPLOAD_SIZE = 30 * 1024 * 1024 // 30MB
    const val IMAGE_COMPRESSION_QUALITY = 80
    
    // Notification
    const val MESSAGE_NOTIFICATION_ID = 1001
    const val CALL_NOTIFICATION_ID = 1002
    
    // Intent Extras
    const val EXTRA_CHAT_ID = "extra_chat_id"
    const val EXTRA_USER_ID = "extra_user_id"
    const val EXTRA_IS_VIDEO_CALL = "extra_is_video_call"
    const val EXTRA_CALL_ID = "extra_call_id"
    
    // Request Codes
    const val RC_SIGN_IN = 1001
    const val RC_PERMISSIONS = 1002
    const val RC_IMAGE_PICK = 1003
    const val RC_CAMERA = 1004
    const val RC_RECORD_AUDIO = 1005
    
    // Shared Preferences Keys
    object PrefKeys {
        const val THEME = "theme"
        const val LANGUAGE = "language"
        const val NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val READ_RECEIPTS = "read_receipts"
        const val TYPING_INDICATORS = "typing_indicators"
        const val MEDIA_DOWNLOAD = "media_download"
        const val AUTO_PLAY_GIFS = "auto_play_gifs"
        const val SAVE_TO_GALLERY = "save_to_gallery"
        const val FINGERPRINT_LOCK = "fingerprint_lock"
        const val AUTO_LOCK = "auto_lock"
    }
    
    // Error Messages
    object ErrorMessages {
        const val NETWORK_ERROR = "Network error. Please check your connection."
        const val SERVER_ERROR = "Server error. Please try again later."
        const val UNKNOWN_ERROR = "An unknown error occurred."
        const val INVALID_CREDENTIALS = "Invalid email or password."
        const val USER_NOT_FOUND = "User not found."
        const val WEAK_PASSWORD = "Password is too weak."
        const val EMAIL_IN_USE = "Email is already in use."
        const val INVALID_EMAIL = "Please enter a valid email address."
        const val EMPTY_FIELDS = "Please fill in all fields."
        const val PASSWORD_MISMATCH = "Passwords do not match."
        const val INVALID_OTP = "Invalid OTP. Please try again."
        const val OTP_EXPIRED = "OTP has expired. Please request a new one."
    }
}
