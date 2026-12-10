package com.regexcaller.callblocker.ui.screens

import android.app.role.RoleManager
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.navigation.NavController
import com.regexcaller.callblocker.ui.Routes
import com.regexcaller.callblocker.ui.theme.ringBlockPrimaryButtonColors
import com.regexcaller.callblocker.ui.theme.ringBlockSectionCardColors
import com.regexcaller.callblocker.ui.theme.ringBlockTopAppBarColors
import com.regexcaller.callblocker.util.hasCallScreeningRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(navController: NavController) {
    val context = LocalContext.current
    val canNavigateBack = navController.previousBackStackEntry != null

    var roleGranted by remember { mutableStateOf(hasCallScreeningRole(context)) }

    var contactsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        roleGranted = hasCallScreeningRole(context)
    }

    // The user can also grant or revoke the role and permission from system Settings.
    LifecycleResumeEffect(Unit) {
        roleGranted = hasCallScreeningRole(context)
        contactsGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        onPauseOrDispose { }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        contactsGranted = granted
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = ringBlockTopAppBarColors(),
                title = { Text("Enable Call Blocking", color = MaterialTheme.colorScheme.onSurface) },
                navigationIcon = {
                    if (canNavigateBack) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Status card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (roleGranted)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (roleGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (roleGranted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                    Text(
                        if (roleGranted)
                            "Call screening is active."
                        else
                            "Call screening permission not granted yet.",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (roleGranted) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                }
            }

            if (!roleGranted) {
                Text(
                    "RingBlock works as a silent background filter. " +
                    "Your Phone app will NOT be replaced.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    "Tap the button below. Android will show a one-time " +
                    "confirmation dialog.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

                // Samsung-specific reassurance
                Card(
                    colors = ringBlockSectionCardColors(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "What happens when you grant this permission:",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("• Current Phone stays as your default dialer", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• RingBlock silently checks each call", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Matched calls are blocked before they ring", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Unmatched calls ring normally through Phone", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• You can revoke this anytime in Android Settings", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Text(
                    "Everything is set up! Your call screening is active.",
                    style = MaterialTheme.typography.titleSmall
                )

                if (!contactsGranted) {
                    Card(
                        colors = ringBlockSectionCardColors(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Optional but recommended: Allow Contacts permission",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Without this, Android may skip screening for calls from saved contacts.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ringBlockPrimaryButtonColors()
                            ) {
                                Text("Grant Contacts Permission")
                            }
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
