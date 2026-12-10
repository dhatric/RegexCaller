package com.regexcaller.callblocker.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.regexcaller.callblocker.R
import com.regexcaller.callblocker.data.transfer.RuleImportStats
import com.regexcaller.callblocker.ui.navigateBack
import com.regexcaller.callblocker.ui.Routes
import com.regexcaller.callblocker.ui.components.RingBlockTopBar
import com.regexcaller.callblocker.ui.components.SectionCard
import com.regexcaller.callblocker.ui.components.Spacing
import com.regexcaller.callblocker.ui.viewmodel.BlockRuleViewModel
import java.time.LocalDate

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: BlockRuleViewModel = viewModel()
) {
    val context = LocalContext.current
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
    val uiState by viewModel.transferUiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportRules(uri)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importRules(uri)
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeTransferMessage()
        }
    }

    uiState.lastImportSummary?.let { summary ->
        ImportSummaryDialog(
            summary = summary,
            onDismiss = viewModel::clearImportSummary
        )
    }

    SettingsScreenContent(
        isBusy = uiState.isBusy,
        snackbarHostState = snackbarHostState,
        onBack = { navController.navigateBack() },
        onExportClick = {
            exportLauncher.launch("ringblock-rules-${LocalDate.now()}.json")
        },
        onImportClick = {
            importLauncher.launch(arrayOf("application/json"))
        },
        onOpenPermissionsClick = {
            navController.navigate(Routes.ONBOARDING)
        },
        onOpenRuleTesterClick = {
            navController.navigate(Routes.TEST)
        },
        onOpenPrivacyPolicyClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl)))
            } catch (e: ActivityNotFoundException) {
                // No browser installed; nothing sensible to do.
            }
        }
    )
}

@Composable
fun SettingsScreenContent(
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onOpenPermissionsClick: () -> Unit,
    onOpenRuleTesterClick: () -> Unit,
    onOpenPrivacyPolicyClick: () -> Unit
) {
    Scaffold(
        topBar = { RingBlockTopBar(title = "Settings", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            SectionCard(
                title = "Permissions & setup",
                supportingText = "Check call screening and Contacts access if calls aren't being screened."
            ) {
                SettingsButton("Open Permissions Setup", enabled = !isBusy, onClick = onOpenPermissionsClick)
            }

            SectionCard(
                title = "Rule backup",
                supportingText = "Save your rules to a JSON file or restore a RingBlock backup. Imports skip exact duplicates."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    SettingsButton(
                        "Export Rules",
                        enabled = !isBusy,
                        onClick = onExportClick,
                        modifier = Modifier.weight(1f)
                    )
                    SettingsButton(
                        "Import Rules",
                        enabled = !isBusy,
                        onClick = onImportClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SectionCard(
                title = "Tools",
                supportingText = "Check whether a number would be blocked by your current rules."
            ) {
                SettingsButton("Open Rule Matcher", enabled = !isBusy, onClick = onOpenRuleTesterClick)
            }

            SectionCard(
                title = "Privacy",
                supportingText = "RingBlock keeps everything on your device. It has no internet access, ads or analytics."
            ) {
                SettingsButton(
                    stringResource(R.string.open_privacy_policy),
                    enabled = !isBusy,
                    onClick = onOpenPrivacyPolicyClick
                )
            }
        }
    }
}

@Composable
private fun SettingsButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    FilledTonalButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Text(text)
    }
}

@Composable
internal fun ImportSummaryDialog(
    summary: RuleImportStats,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Summary") },
        text = {
            Text(
                "Imported ${summary.importedCount} rules and skipped ${summary.skippedCount} duplicates."
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    )
}
