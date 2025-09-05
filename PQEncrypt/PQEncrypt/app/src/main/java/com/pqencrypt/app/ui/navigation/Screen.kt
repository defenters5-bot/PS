package com.pqencrypt.app.ui.navigation

sealed class Screen(val route: String) {
    // Auth Screens
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object Login : Screen("login")
    object Register : Screen("register")
    object OtpVerification : Screen("otp_verification/{phoneNumber}") {
        fun createRoute(phoneNumber: String) = "otp_verification/$phoneNumber"
    }
    
    // Main Screens
    object Home : Screen("home")
    object Chats : Screen("chats")
    object Chat : Screen("chat/{chatId}") {
        fun createRoute(chatId: String) = "chat/$chatId"
    }
    object NewChat : Screen("new_chat")
    object NewGroup : Screen("new_group")
    object Calls : Screen("calls")
    object Contacts : Screen("contacts")
    object Profile : Screen("profile")
    
    // Settings & Others
    object Settings : Screen("settings")
    object EditProfile : Screen("edit_profile")
    object Account : Screen("account")
    object Privacy : Screen("privacy")
    object Notifications : Screen("notifications")
    object DataUsage : Screen("data_usage")
    object Help : Screen("help")
    object About : Screen("about")
    
    // Call Screens
    object Call : Screen("call/{callId}") {
        fun createRoute(callId: String) = "call/$callId"
    }
    object CallIncoming : Screen("call_incoming/{callId}") {
        fun createRoute(callId: String) = "call_incoming/$callId"
    }
    object CallOutgoing : Screen("call_outgoing/{userId}") {
        fun createRoute(userId: String) = "call_outgoing/$userId"
    }
    object CallEnded : Screen("call_ended/{callId}") {
        fun createRoute(callId: String) = "call_ended/$callId"
    }
    
    // Media Viewer
    object MediaViewer : Screen("media_viewer/{mediaUrl}") {
        fun createRoute(mediaUrl: String) = "media_viewer/${android.net.Uri.encode(mediaUrl, "-_.!~*'()" )}"
    }
}
