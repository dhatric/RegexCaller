package com.regexcaller.callblocker.ui.screens

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavController
import com.regexcaller.callblocker.ui.Routes
import com.regexcaller.callblocker.ui.components.RingBlockTopBar
import com.regexcaller.callblocker.ui.components.SectionCard
import com.regexcaller.callblocker.ui.components.Spacing
import com.regexcaller.callblocker.ui.components.SupportingText
import com.regexcaller.callblocker.ui.theme.RingBlockAllow
import com.regexcaller.callblocker.ui.theme.RingBlockAllowContainer
import com.regexcaller.callblocker.ui.theme.ringBlockPrimaryButtonColors
import com.regexcaller.callblocker.util.hasCallScreeningRole

@Composable
fun OnboardingScreen(navController: NavController) {
    val context = LocalContext.current
    val canNavigateBack = navController.previousBackStackEntry != null

    fun contactsPermissionGranted() = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

    var roleGranted by remember { mutableStateOf(hasCallScreeningRole(context)) }
    var contactsGranted by remember { mutableStateOf(contactsPermissionGranted()) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        roleGranted = hasCallScreeningRole(context)
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        contactsGranted = granted
    }

    // The user can also grant or revoke the role and permission from system Settings.
    LifecycleResumeEffect(Unit) {
        roleGranted = hasCallScreeningRole(context)
        contactsGranted = contactsPermissionGranted()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            RingBlockTopBar(
                title = "Enable Call Blocking",
                onBack = if (canNavigateBack) {
                    { navController.popBackStack(); Unit }
                } else {
                    null
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            StatusCard(roleGranted)

            if (!roleGranted) {
                SupportingText(
                    "RingBlock works as a silent background filter. Your Phone app is not replaced. " +
                        "Tap below and Android will ask you to confirm once."
                )

                Button(
                    onClick = {
                        val roleManager = context.getSystemService(RoleManager::class.java)
                        if (roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true) {
                            roleLauncher.launch(
                                roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ringBlockPrimaryButtonColors()
                ) {
                    Text("Grant Call Screening Permission")
                }

                SectionCard(title = "What happens when you grant this") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        listOf(
                            "Your current Phone app stays the default dialer",
                            "RingBlock checks each incoming call on your device",
                            "Matched calls are blocked or silenced before they ring",
                            "Unmatched calls ring normally",
                            "You can revoke this anytime in Android Settings"
                        ).forEach { line -> SupportingText("•  $line") }
                    }
                }
            } else {
                if (!contactsGranted) {
                    SectionCard(
                        title = "Optional: Contacts access",
                        supportingText = "Without it, Android may skip screening for calls from saved " +
                            "contacts. RingBlock never uploads or shares your contacts."
                    ) {
                        FilledTonalButton(
                            onClick = {
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Contacts Permission")
                        }
                    }
                }

                Button(
                    onClick = {
                        if (canNavigateBack) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ringBlockPrimaryButtonColors()
                ) {
                    Text(if (canNavigateBack) "Done" else "Start Adding Rules")
                }
            }
        }
    }
}

@Composable
private fun StatusCard(roleGranted: Boolean) {
    val container = if (roleGranted) RingBlockAllowContainer else MaterialTheme.colorScheme.errorContainer
    val content = if (roleGranted) RingBlockAllow else MaterialTheme.colorScheme.onErrorContainer
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content)
    ) {
        Row(
            modifier = Modifier.padding(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            Icon(
                imageVector = if (roleGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null
            )
            Text(
                text = if (roleGranted) {
                    "Call screening is active"
                } else {
                    "Call screening permission not granted yet"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
