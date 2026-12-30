package com.vishal.jarvis.ui.nav

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vishal.jarvis.Prefs
import com.vishal.jarvis.data.ActivityLog
import com.vishal.jarvis.ui.screens.AboutScreen
import com.vishal.jarvis.ui.screens.ActivityScreen
import com.vishal.jarvis.ui.screens.AiSettingsScreen
import com.vishal.jarvis.ui.screens.AppearanceSettingsScreen
import com.vishal.jarvis.ui.screens.ChatScreen
import com.vishal.jarvis.ui.screens.DeviceHubScreen
import com.vishal.jarvis.ui.screens.HomeScreen
import com.vishal.jarvis.ui.screens.MemoryScreen
import com.vishal.jarvis.ui.screens.OnboardingScreen
import com.vishal.jarvis.ui.screens.OrbPreviewScreen
import com.vishal.jarvis.ui.screens.PrivacySettingsScreen
import com.vishal.jarvis.ui.screens.SettingsScreen
import com.vishal.jarvis.ui.screens.VoiceSettingsScreen
import com.vishal.jarvis.ui.theme.Palette
import com.vishal.jarvis.ui.theme.PallyTheme

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val CHAT_PATTERN = "chat?q={q}&voice={voice}"
    const val CHAT = "chat"
    const val ACTIVITY = "activity"
    const val MEMORY = "memory"
    const val HUB = "hub"
    const val SETTINGS = "settings"
    const val SETTINGS_VOICE = "settings/voice"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_PRIVACY = "settings/privacy"
    const val SETTINGS_AI = "settings/ai"
    const val SETTINGS_ABOUT = "settings/about"
    const val ORB_PREVIEW = "settings/orb-preview"

    fun chat(q: String? = null, voice: Boolean = false): String {
        val params = ArrayList<String>()
        if (!q.isNullOrBlank()) params.add("q=" + Uri.encode(q))
        if (voice) params.add("voice=1")
        return if (params.isEmpty()) CHAT else CHAT + "?" + params.joinToString("&")
    }
}

private data class TopDest(
    val route: String,
    val navRoute: String,
    val label: String,
    val icon: ImageVector
)

private val topDests = listOf(
    TopDest(Routes.HOME, Routes.HOME, "Home", Icons.Filled.Home),
    TopDest(Routes.CHAT_PATTERN, Routes.CHAT, "Chat", Icons.Filled.Send),
    TopDest(Routes.ACTIVITY, Routes.ACTIVITY, "Activity", Icons.Filled.DateRange),
    TopDest(Routes.MEMORY, Routes.MEMORY, "Memory", Icons.Filled.Star),
    TopDest(Routes.HUB, Routes.HUB, "Hub", Icons.Filled.Lock)
)

@Composable
fun PallyApp() {
    val ctx = LocalContext.current
    val nav = rememberNavController()
    var reduceMotion by remember { mutableStateOf(Prefs.reduceMotion(ctx)) }
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottom = topDests.any { it.route == currentRoute }

    PallyTheme(reduceMotion = reduceMotion) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Palette.Bg1, Palette.Bg0)))
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = Palette.TextPrimary,
                bottomBar = {
                    if (showBottom) {
                        NavigationBar(
                            containerColor = Palette.Bg1.copy(alpha = 0.96f),
                            tonalElevation = 0.dp
                        ) {
                            topDests.forEach { d ->
                                val selected = currentRoute == d.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            nav.navigate(d.navRoute) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(d.icon, contentDescription = d.label) },
                                    label = { Text(d.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Palette.Cyan,
                                        selectedTextColor = Palette.Cyan,
                                        indicatorColor = Palette.Cyan.copy(alpha = 0.14f),
                                        unselectedIconColor = Palette.TextMuted,
                                        unselectedTextColor = Palette.TextMuted
                                    )
                                )
                            }
                        }
                    }
                }
            ) { inner ->
                NavHost(
                    navController = nav,
                    startDestination = if (Prefs.onboardingDone(ctx)) Routes.HOME else Routes.ONBOARDING,
                    modifier = Modifier.padding(inner)
                ) {
                    composable(Routes.ONBOARDING) {
                        OnboardingScreen(onDone = {
                            Prefs.setOnboardingDone(ctx)
                            ActivityLog.add(ctx, "Onboarding poora", "Privacy aur permissions samjha diye", "system")
                            nav.navigate(Routes.HOME) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        })
                    }
                    composable(Routes.HOME) {
                        HomeScreen(nav = nav, reduceMotion = reduceMotion)
                    }
                    composable(
                        route = Routes.CHAT_PATTERN,
                        arguments = listOf(
                            navArgument("q") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("voice") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { entry ->
                        val q = entry.arguments?.getString("q")
                        val v = entry.arguments?.getString("voice")
                        ChatScreen(nav = nav, initialQuery = q, initialVoice = v == "1", reduceMotion = reduceMotion)
                    }
                    composable(Routes.ACTIVITY) {
                        ActivityScreen(nav = nav)
                    }
                    composable(Routes.MEMORY) {
                        MemoryScreen(nav = nav)
                    }
                    composable(Routes.HUB) {
                        DeviceHubScreen(nav = nav)
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(nav = nav)
                    }
                    composable(Routes.SETTINGS_VOICE) {
                        VoiceSettingsScreen(nav = nav)
                    }
                    composable(Routes.SETTINGS_APPEARANCE) {
                        AppearanceSettingsScreen(
                            nav = nav,
                            reduceMotion = reduceMotion,
                            onReduceMotionChange = { v ->
                                reduceMotion = v
                                Prefs.setReduceMotion(ctx, v)
                            }
                        )
                    }
                    composable(Routes.SETTINGS_PRIVACY) {
                        PrivacySettingsScreen(nav = nav)
                    }
                    composable(Routes.SETTINGS_AI) {
                        AiSettingsScreen(nav = nav)
                    }
                    composable(Routes.SETTINGS_ABOUT) {
                        AboutScreen(nav = nav)
                    }
                    composable(Routes.ORB_PREVIEW) {
                        OrbPreviewScreen(nav = nav, reduceMotion = reduceMotion)
                    }
                }
            }
        }
    }
}
