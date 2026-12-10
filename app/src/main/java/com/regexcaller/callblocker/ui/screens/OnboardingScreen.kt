package com.regexcaller.callblocker.ui.screens

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavController
import com.regexcaller.callblocker.R
import com.regexcaller.callblocker.ui.navigateBack
import com.regexcaller.callblocker.ui.Routes
import com.regexcaller.callblocker.ui.components.RingBlockTopBar
import com.regexcaller.callblocker.ui.components.SectionCard
import com.regexcaller.callblocker.ui.components.Spacing
import com.regexcaller.callblocker.ui.components.SupportingText
import com.regexcaller.callblocker.ui.theme.RingBlockAllow
import com.regexcaller.callblocker.ui.theme.RingBlockAllowContainer
import com.regexcaller.callblocker.ui.theme.ringBlockPrimaryButtonColors
import com.regexcaller.callblocker.util.hasCallScreeningRole

/**
 * First-run welcome and the place to (re)check permissions from Settings.
 * Speaks in user terms ("turn on call protection") rather than Android API names.
 */
@Composable
fun OnboardingScreen(navController: NavController) {
    val context = LocalContext.current
    val openedFromSettings = navController.previousBackStackEntry != null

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

    // The user can also grant or revoke access from system Settings.
    LifecycleResumeEffect(Unit) {
        roleGranted = hasCallScreeningRole(context)
        contactsGranted = contactsPermissionGranted()
        onPauseOrDispose { }
    }

    val finish: () -> Unit = {
        if (openedFromSettings) {
            navController.navigateBack()
        } else {
            navController.navigate(Routes.HOME) {
                popUpTo(Routes.ONBOARDING) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            if (openedFromSettings) {
                RingBlockTopBar(
                    title = "Permissions",
                    onBack = { navController.navigateBack() }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l)
        ) {
            if (!roleGranted) {
                WelcomeContent(
                    onTurnOn = {
                        val roleManager = context.getSystemService(RoleManager::class.java)
                        if (roleManager?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true) {
                            roleLauncher.launch(
                                roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                            )
                        }
                    }
                )
            } else {
                ReadyContent(
                    contactsGranted = contactsGranted,
                    onAllowContacts = {
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    finishLabel = if (openedFromSettings) "Done" else "Get started",
                    onFinish = finish
                )
            }
        }
    }
}

@Composable
private fun WelcomeContent(onTurnOn: () -> Unit) {
    Spacer(Modifier.height(Spacing.l))
    Image(
        painter = painterResource(R.mipmap.ic_launcher),
        contentDescription = null,
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
    )
    Text(
        text = "Stop unwanted calls",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center
    )
    SupportingText(
        "Create simple rules like \"block numbers starting with 140\" and RingBlock " +
            "quietly takes care of the rest.",
        textAlign = TextAlign.Center
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Benefit(Icons.Default.Phone, "Keeps your Phone app", "Calls still come through your usual dialer.")
        Benefit(Icons.Default.CheckCircle, "Works in the background", "No need to keep RingBlock open.")
        Benefit(Icons.Default.Lock, "Private by design", "Your rules and calls never leave this phone.")
    }

    Spacer(Modifier.height(Spacing.s))
    Button(
        onClick = onTurnOn,
        modifier = Modifier.fillMaxWidth(),
        colors = ringBlockPrimaryButtonColors()
    ) {
        Text("Turn on call protection")
    }
    Text(
        text = "Android will ask you to choose RingBlock as your caller ID & spam app. " +
            "You can change this anytime in Settings.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun ReadyContent(
    contactsGranted: Boolean,
    onAllowContacts: () -> Unit,
    finishLabel: String,
    onFinish: () -> Unit
) {
    Spacer(Modifier.height(Spacing.l))
    Surface(shape = CircleShape, color = RingBlockAllowContainer, contentColor = RingBlockAllow) {
        Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(48.dp))
        }
    }
    Text(
        text = "You're protected",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center
    )
    SupportingText(
        "RingBlock is now screening incoming calls. We've added a few sample rules, " +
            "switched off, so you can see how rules work.",
        textAlign = TextAlign.Center
    )

    if (!contactsGranted) {
        SectionCard(
            title = "Screen calls from contacts too?",
            supportingText = "Some phones skip screening for saved contacts unless RingBlock can " +
                "see them. Your contacts stay on this phone."
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onAllowContacts) {
                    Icon(Icons.Default.Person, contentDescription = null)
                    Spacer(Modifier.size(Spacing.s))
                    Text("Allow contacts")
                }
            }
        }
    }

    Button(
        onClick = onFinish,
        modifier = Modifier.fillMaxWidth(),
        colors = ringBlockPrimaryButtonColors()
    ) {
        Text(finishLabel)
    }
}

@Composable
private fun Benefit(icon: ImageVector, title: String, body: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            SupportingText(body)
        }
    }
}
