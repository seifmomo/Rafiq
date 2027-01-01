package com.rafiq.app.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rafiq.app.data.local.UserPreferences
import com.rafiq.app.presentation.awareness.AwarenessScreen
import com.rafiq.app.presentation.assistant.AssistantBookingScreen
import com.rafiq.app.presentation.bookinghistory.BookingHistoryScreen
import com.rafiq.app.presentation.bookinghistory.BookingInvoiceScreen
import com.rafiq.app.presentation.chat.ChatScreen
import com.rafiq.app.presentation.companionscore.CompanionScoreScreen
import com.rafiq.app.presentation.contacts.ContactsScreen
import com.rafiq.app.presentation.fall.FallDetectionScreen
import com.rafiq.app.presentation.gamification.AddPlaceScreen
import com.rafiq.app.presentation.home.HomeScreen
import com.rafiq.app.presentation.hospital.HospitalScreen
import com.rafiq.app.presentation.intro.IntroPage
import com.rafiq.app.presentation.intro.IntroScreen
import com.rafiq.app.presentation.intro.LoginScreen
import com.rafiq.app.presentation.learning.LearningScreen
import com.rafiq.app.presentation.map.MapScreen
import com.rafiq.app.presentation.medication.MedicationScreen
import com.rafiq.app.presentation.settings.SettingsScreen
import com.rafiq.app.presentation.sos.SosScreen
import com.rafiq.app.presentation.signlanguage.SignLanguageScreen
import com.rafiq.app.presentation.tracking.LiveTrackingScreen
import com.rafiq.app.presentation.voice.VoiceScreen
import com.rafiq.app.ui.components.RafiqBottomNavBar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class Screen(val route: String) {
    object Login : Screen("login_screen")
    object Intro : Screen("intro_screen")
    object Home : Screen("home_screen")
    object Map : Screen("map_screen")
    object Voice : Screen("voice_screen")
    object Settings : Screen("settings_screen")
    object AddPlace : Screen("add_place_screen")
    object AssistantBooking : Screen("assistant_booking_screen")
    object SOS : Screen("sos_screen")
    object Learning : Screen("learning_screen")
    object Awareness : Screen("awareness_screen")
    object Hospital : Screen("hospital_screen")
    object CompanionScore : Screen("companion_score_screen")
    object Contacts : Screen("contacts_screen")
    object Medication : Screen("medication_screen")
    object Chat : Screen("chat_screen")
    object SignLanguage : Screen("sign_language_screen")
    object BookingHistory : Screen("booking_history_screen")
    object BookingInvoice : Screen("booking_invoice_screen/{bookingId}") {
        fun withId(bookingId: String) = "booking_invoice_screen/$bookingId"
    }
    object FallDetection : Screen("fall_detection_screen")
    object LiveTracking : Screen("live_tracking_screen")
}

private val bottomBarRoutes = setOf(
    Screen.Home.route,
    Screen.SOS.route,
    Screen.Medication.route,
    Screen.Chat.route,
    Screen.Settings.route
)

@Composable
fun RafiqNavigation(
    startDestination: String = Screen.Home.route,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute in bottomBarRoutes) {
                RafiqBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(paddingValues),
            enterTransition = { slideInHorizontally(tween(280)) { it / 4 } + fadeIn(tween(280)) },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(220)) }
        ) {
            composable(Screen.Login.route) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val userPreferences = remember { UserPreferences(context) }
                LoginScreen(
                    onLoginSuccess = {
                        scope.launch {
                            val introDone = userPreferences.introCompleted.first()
                            val nextRoute = if (introDone) Screen.Home.route else Screen.Intro.route
                            navController.navigate(nextRoute) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        }
                    }
                )
            }
            composable(Screen.Intro.route) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val userPreferences = remember { UserPreferences(context) }
                val completeIntro: () -> Unit = {
                    scope.launch { userPreferences.setIntroCompleted(true) }
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Intro.route) { inclusive = true }
                    }
                }
                IntroScreen(
                    pages = listOf(
                        IntroPage("RAFIQ", "Your Companion, Every Step."),
                        IntroPage("Navigate Life with Confidence", "Real-time guidance, personalized insights, and a companion who never leaves your side."),
                        IntroPage("AI Powered. Human Centered.", "Smart assistance tailored to your needs, keeping you connected and safe.")
                    ),
                    onGetStarted = completeIntro,
                    onSkip = completeIntro
                )
            }
            composable(Screen.Home.route) {
                HomeScreen(navController = navController)
            }
            composable(Screen.Map.route) {
                MapScreen(navController = navController)
            }
            composable(Screen.Voice.route) {
                VoiceScreen(navController = navController)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(navController = navController)
            }
            composable(Screen.AddPlace.route) {
                AddPlaceScreen(navController = navController)
            }
            composable(Screen.AssistantBooking.route) {
                AssistantBookingScreen(navController = navController)
            }
            composable(Screen.SOS.route) {
                SosScreen(navController = navController)
            }
            composable(Screen.Learning.route) {
                LearningScreen(navController = navController)
            }
            composable(Screen.Awareness.route) {
                AwarenessScreen(navController = navController)
            }
            composable(Screen.Hospital.route) {
                HospitalScreen(navController = navController)
            }
            composable(Screen.CompanionScore.route) {
                CompanionScoreScreen(navController = navController)
            }
            composable(Screen.Contacts.route) {
                ContactsScreen(navController = navController)
            }
            composable(Screen.Medication.route) {
                MedicationScreen(navController = navController)
            }
            composable(Screen.Chat.route) {
                ChatScreen(navController = navController)
            }
            composable(Screen.SignLanguage.route) {
                SignLanguageScreen(navController = navController)
            }
            composable(Screen.BookingHistory.route) {
                BookingHistoryScreen(navController = navController)
            }
            composable(Screen.FallDetection.route) {
                FallDetectionScreen(navController = navController)
            }
            composable(Screen.LiveTracking.route) {
                LiveTrackingScreen(navController = navController)
            }
            composable(
                route = Screen.BookingInvoice.route,
                arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
            ) {
                BookingInvoiceScreen(
                    bookingId = it.arguments?.getString("bookingId").orEmpty(),
                    navController = navController
                )
            }
        }
    }
}
