package com.regexcaller.callblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.regexcaller.callblocker.ui.Routes
import com.regexcaller.callblocker.ui.screens.AddRuleScreen
import com.regexcaller.callblocker.ui.screens.HomeScreen
import com.regexcaller.callblocker.ui.screens.OnboardingScreen
import com.regexcaller.callblocker.ui.screens.SettingsScreen
import com.regexcaller.callblocker.ui.screens.TestScreen
import com.regexcaller.callblocker.ui.theme.CallBlockerTheme
import com.regexcaller.callblocker.util.hasCallScreeningRole

private const val NAV_ANIM_MS = 250

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            CallBlockerTheme {
                val navController = rememberNavController()
                val startDestination = remember {
                    if (hasCallScreeningRole(this@MainActivity)) Routes.HOME else Routes.ONBOARDING
                }

                // Keep content readable on tablets, foldables and desktop windows.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 840.dp),
                    // Navigation's default is a slow 700 ms cross-fade, which looks like the old
                    // screen lingering. Use a quick Material shared-axis style slide instead.
                    enterTransition = {
                        slideInHorizontally(tween(NAV_ANIM_MS)) { it / 6 } + fadeIn(tween(NAV_ANIM_MS))
                    },
                    exitTransition = { fadeOut(tween(NAV_ANIM_MS / 2)) },
                    popEnterTransition = { fadeIn(tween(NAV_ANIM_MS)) },
                    popExitTransition = {
                        slideOutHorizontally(tween(NAV_ANIM_MS)) { it / 6 } + fadeOut(tween(NAV_ANIM_MS / 2))
                    }
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(navController)
                    }
                    composable(Routes.ADD_RULE) {
                        AddRuleScreen(navController)
                    }
                    composable(
                        route = Routes.EDIT_RULE,
                        arguments = listOf(navArgument(Routes.ARG_RULE_ID) { type = NavType.LongType })
                    ) { backStack ->
                        AddRuleScreen(
                            navController,
                            editRuleId = backStack.arguments?.getLong(Routes.ARG_RULE_ID)
                        )
                    }
                    composable(Routes.TEST) {
                        TestScreen(navController)
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(navController)
                    }
                    composable(Routes.ONBOARDING) {
                        OnboardingScreen(navController)
                    }
                }
                }
            }
        }
    }
}
