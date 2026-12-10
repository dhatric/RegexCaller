package com.regexcaller.callblocker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.regexcaller.callblocker.data.db.BlockRule
import com.regexcaller.callblocker.engine.NumberNormalizer
import com.regexcaller.callblocker.engine.PatternMatcher
import com.regexcaller.callblocker.ui.navigateBack
import com.regexcaller.callblocker.ui.components.RingBlockTopBar
import com.regexcaller.callblocker.ui.components.SectionCard
import com.regexcaller.callblocker.ui.components.SectionHeader
import com.regexcaller.callblocker.ui.components.Spacing
import com.regexcaller.callblocker.ui.components.actionStyleFor
import com.regexcaller.callblocker.ui.viewmodel.BlockRuleViewModel

@Composable
fun TestScreen(
    navController: NavController,
    viewModel: BlockRuleViewModel = viewModel()
) {
    var rawNumber by remember { mutableStateOf("") }
    val rules by viewModel.allRules.collectAsStateWithLifecycle()

    val matchResult = remember(rawNumber, rules) {
        if (rawNumber.isBlank()) null
        else PatternMatcher.findMatchingRule(rawNumber, rules)
    }

    Scaffold(
        topBar = {
            RingBlockTopBar(title = "Rule Matcher", onBack = { navController.navigateBack() })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            SectionCard(
                title = "Try a number",
                supportingText = "See which of your enabled rules would handle a call from this number."
            ) {
                OutlinedTextField(
                    value = rawNumber,
                    onValueChange = { rawNumber = it },
                    label = { Text("Phone number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = {
                        if (rawNumber.isNotBlank()) {
                            Text("Normalized: ${NumberNormalizer.normalize(rawNumber)}")
                        }
                    }
                )
            }

            if (rawNumber.isNotBlank()) {
                SectionHeader("Result", modifier = Modifier.padding(top = Spacing.s))
                MatchResultCard(matchResult)
            }
        }
    }
}

@Composable
private fun MatchResultCard(match: BlockRule?) {
    val style = match?.let { actionStyleFor(it.action) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(
            containerColor = style?.container ?: MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = style?.content ?: MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            if (match == null || style == null) {
                Text("Call would ring normally", style = MaterialTheme.typography.titleMedium)
                Text(
                    "No enabled rule matches this number.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val verb = when (style.label) {
                    "Block" -> "blocked"
                    "Silence" -> "silenced"
                    else -> "always allowed"
                }
                Text("Call would be $verb", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Rule: ${match.label.ifBlank { "Unnamed rule" }}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Pattern: ${match.pattern}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
