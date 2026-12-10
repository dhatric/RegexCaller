package com.regexcaller.callblocker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
                        .widthIn(max = 840.dp)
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
