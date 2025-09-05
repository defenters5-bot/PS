package com.pqencrypt.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pqencrypt.app.ui.auth.LoginScreen
import com.pqencrypt.app.ui.auth.OtpVerificationScreen
import com.pqencrypt.app.ui.auth.RegisterScreen
import com.pqencrypt.app.ui.auth.WelcomeScreen
import com.pqencrypt.app.ui.chat.ChatScreen
import com.pqencrypt.app.ui.chat.NewChatScreen
import com.pqencrypt.app.ui.chat.NewGroupScreen
import com.pqencrypt.app.ui.home.HomeScreen
import com.pqencrypt.app.ui.media.MediaViewerScreen
import com.pqencrypt.app.ui.profile.ProfileScreen
import com.pqencrypt.app.ui.settings.SettingsScreen
import com.pqencrypt.app.ui.splash.SplashScreen
import com.pqencrypt.app.viewmodel.AuthViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    
    // Track if we've handled the initial navigation
    var initialNavigationHandled by remember { mutableStateOf(false) }
    
    // Handle initial navigation based on auth state
    LaunchedEffect(authState.isAuthenticated, initialNavigationHandled) {
        if (!initialNavigationHandled) {
            initialNavigationHandled = true
            when {
                authState.isLoading -> {
                    // Show splash screen while checking auth state
                    navController.navigate(Screen.Splash.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
                authState.isAuthenticated -> {
                    // Navigate to home if authenticated
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
                else -> {
                    // Navigate to welcome screen if not authenticated
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            }
        }
    }
    
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // Splash Screen
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToAuth = {
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }
        
        // Auth Flow
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onLoginClick = { navController.navigate(Screen.Login.route) },
                onRegisterClick = { navController.navigate(Screen.Register.route) }
            )
        }
        
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onRegisterClick = { navController.navigate(Screen.Register.route) },
                onBackClick = { navController.navigateUp() }
            )
        }
        
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = { phoneNumber ->
                    navController.navigate(Screen.OtpVerification.createRoute(phoneNumber))
                },
                onLoginClick = { navController.navigate(Screen.Login.route) },
                onBackClick = { navController.navigateUp() }
            )
        }
        
        composable(
            route = Screen.OtpVerification.route,
            arguments = listOf(navArgument("phoneNumber") { type = NavType.StringType })
        ) { backStackEntry ->
            val phoneNumber = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            OtpVerificationScreen(
                phoneNumber = phoneNumber,
                onVerificationSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onBackClick = { navController.navigateUp() }
            )
        }
        
        // Main App Flow
        composable(Screen.Home.route) {
            HomeScreen(
                onChatClick = { chatId ->
                    navController.navigate(Screen.Chat.createRoute(chatId))
                },
                onNewChatClick = {
                    navController.navigate(Screen.NewChat.route)
                },
                onProfileClick = {
                    navController.navigate(Screen.Profile.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        
        // Chat Flow
        composable(Screen.NewChat.route) {
            NewChatScreen(
                onChatSelected = { chatId ->
                    navController.navigate(Screen.Chat.createRoute(chatId)) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                    }
                },
                onNewGroupClick = {
                    navController.navigate(Screen.NewGroup.route)
                },
                onBackClick = { navController.navigateUp() }
            )
        }
        
        composable(Screen.NewGroup.route) {
            NewGroupScreen(
                onGroupCreated = { chatId ->
                    navController.navigate(Screen.Chat.createRoute(chatId)) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                    }
                },
                onBackClick = { navController.navigateUp() }
            )
        }
        
        composable(
            route = Screen.Chat.route,
            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
            ChatScreen(
                chatId = chatId,
                onBackClick = { navController.navigateUp() },
                onMediaClick = { mediaUrl ->
                    navController.navigate(Screen.MediaViewer.createRoute(mediaUrl))
                },
                onUserClick = { userId ->
                    // Navigate to user profile
                    navController.navigate(Screen.Profile.route)
                }
            )
        }
        
        // Profile
        composable(Screen.Profile.route) {
            ProfileScreen(
                onEditProfileClick = {
                    navController.navigate(Screen.EditProfile.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },
                onBackClick = { navController.navigateUp() }
            )
        }
        
        // Settings
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBackClick = { navController.navigateUp() },
                onPrivacyClick = {
                    navController.navigate(Screen.Privacy.route)
                },
                onNotificationsClick = {
                    navController.navigate(Screen.Notifications.route)
                },
                onDataUsageClick = {
                    navController.navigate(Screen.DataUsage.route)
                },
                onHelpClick = {
                    navController.navigate(Screen.Help.route)
                },
                onAboutClick = {
                    navController.navigate(Screen.About.route)
                },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        
        // Media Viewer
        composable(
            route = Screen.MediaViewer.route,
            arguments = listOf(navArgument("mediaUrl") { type = NavType.StringType })
        ) { backStackEntry ->
            val mediaUrl = backStackEntry.arguments?.getString("mediaUrl") ?: ""
            MediaViewerScreen(
                mediaUrl = mediaUrl,
                onBackClick = { navController.navigateUp() }
            )
        }
    }
}
