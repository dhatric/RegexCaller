package com.regexcaller.callblocker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.regexcaller.callblocker.R
import com.regexcaller.callblocker.data.db.BlockRule
import com.regexcaller.callblocker.data.model.BlockAction
import com.regexcaller.callblocker.ui.Routes
import com.regexcaller.callblocker.ui.components.ActionBadge
import com.regexcaller.callblocker.ui.components.RingBlockTopBar
import com.regexcaller.callblocker.ui.components.SectionCard
import com.regexcaller.callblocker.ui.components.SectionHeader
import com.regexcaller.callblocker.ui.components.Spacing
import com.regexcaller.callblocker.ui.components.SupportingText
import com.regexcaller.callblocker.ui.theme.ringBlockAssistChipColors
import com.regexcaller.callblocker.ui.theme.ringBlockPrimaryButtonColors
import com.regexcaller.callblocker.ui.theme.ringBlockSectionCardColors
import com.regexcaller.callblocker.ui.viewmodel.BlockRuleViewModel

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: BlockRuleViewModel = viewModel()
) {
    val rules by viewModel.allRules.collectAsStateWithLifecycle()
    val enabledCount = rules.count { it.isEnabled }
    val blockedCalls = rules.filter { it.action == BlockAction.BLOCK }.sumOf { it.matchCount }
    val silencedCalls = rules.filter { it.action == BlockAction.SILENCE }.sumOf { it.matchCount }
    var pendingDeleteRule by remember { mutableStateOf<BlockRule?>(null) }

    pendingDeleteRule?.let { rule ->
        DeleteRuleDialog(
            ruleLabel = rule.label,
            onConfirm = {
                viewModel.delete(rule)
                pendingDeleteRule = null
            },
            onDismiss = { pendingDeleteRule = null }
        )
    }

    Scaffold(
        topBar = {
            RingBlockTopBar(
                title = stringResource(R.string.app_name),
                titleColor = MaterialTheme.colorScheme.primary,
                actions = {
                    IconButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            // Only offer the FAB once there are rules; the empty state has its own CTA.
            if (rules.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(Routes.ADD_RULE) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add rule") },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(
                start = Spacing.l,
                top = Spacing.l,
                end = Spacing.l,
                bottom = Spacing.fabClearance
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            item {
                HomeSummaryCard(
                    totalRules = rules.size,
                    enabledRules = enabledCount,
                    blockedCalls = blockedCalls,
                    silencedCalls = silencedCalls
                )
            }

            item {
                SectionHeader(
                    title = "Rules",
                    modifier = Modifier.padding(top = Spacing.s)
                )
            }

            if (rules.isEmpty()) {
                item {
                    EmptyStateCard(
                        onAddRule = { navController.navigate(Routes.ADD_RULE) }
                    )
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    RuleCard(
                        rule = rule,
                        onToggle = { enabled -> viewModel.setEnabled(rule.id, enabled) },
                        onEdit = { navController.navigate(Routes.editRule(rule.id)) },
                        onDelete = { pendingDeleteRule = rule }
                    )
                }
            }
        }
    }
}

@Composable
internal fun DeleteRuleDialog(
    ruleLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete rule?") },
        text = { Text("This will permanently remove ${ruleLabel.ifBlank { "this rule" }}.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun HomeSummaryCard(
    totalRules: Int,
    enabledRules: Int,
    blockedCalls: Int,
    silencedCalls: Int = 0
) {
    SectionCard(
        title = if (enabledRules > 0) "Protection active" else "No active rules",
        supportingText = if (enabledRules > 0) {
            "Matching calls are handled automatically."
        } else {
            "Turn on a rule to start screening calls."
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            SummaryStat(
                value = "$enabledRules of $totalRules",
                label = "Rules on",
                modifier = Modifier.weight(1f)
            )
            SummaryStat(
                value = blockedCalls.toString(),
                label = if (silencedCalls > 0) {
                    "Blocked to date · $silencedCalls silenced"
                } else {
                    "Calls blocked to date"
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun EmptyStateCard(
    onAddRule: () -> Unit
) {
    SectionCard(
        title = "Start blocking smarter",
        supportingText = "Create rules to block, silence, or allow calls by number pattern."
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            listOf("98765*", "*1234", "9876?00000").forEach { example ->
                AssistChip(
                    onClick = onAddRule,
                    colors = ringBlockAssistChipColors(),
                    label = { Text(example) }
                )
            }
        }
        Button(
            onClick = onAddRule,
            colors = ringBlockPrimaryButtonColors(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Rule")
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun RuleCard(
    rule: BlockRule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val name = rule.label.ifBlank { "Unnamed rule" }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = ringBlockSectionCardColors(),
        onClick = onEdit
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.l, top = Spacing.m, end = Spacing.s, bottom = Spacing.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = rule.pattern + if (rule.isRegex) "  ·  regex" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.semantics {
                        contentDescription = "Rule $name enabled"
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s)
            ) {
                ActionBadge(action = rule.action)
                SupportingText(
                    text = when (rule.matchCount) {
                        0 -> "No matches yet"
                        1 -> "1 match"
                        else -> "${rule.matchCount} matches"
                    },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit rule $name"
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete rule $name"
                    )
                }
            }
        }
    }
}
