package com.regexcaller.callblocker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.regexcaller.callblocker.data.db.BlockRule
import com.regexcaller.callblocker.data.model.BlockAction
import com.regexcaller.callblocker.engine.PatternMatcher
import com.regexcaller.callblocker.ui.components.RingBlockTopBar
import com.regexcaller.callblocker.ui.components.SectionCard
import com.regexcaller.callblocker.ui.components.Spacing
import com.regexcaller.callblocker.ui.theme.ringBlockFilterChipColors
import com.regexcaller.callblocker.ui.theme.ringBlockPrimaryButtonColors
import com.regexcaller.callblocker.ui.viewmodel.BlockRuleViewModel

private enum class RuleMode {
    SIMPLE,
    REGEX
}

private data class ActionUiModel(
    val action: String,
    val label: String,
    val description: String
)

private val actionUiModels = listOf(
    ActionUiModel(
        action = BlockAction.BLOCK,
        label = "Block",
        description = "Reject matching calls before they ring."
    ),
    ActionUiModel(
        action = BlockAction.SILENCE,
        label = "Silence",
        description = "Let matching calls arrive silently."
    ),
    ActionUiModel(
        action = BlockAction.ALLOW,
        label = "Allow",
        description = "Never block matching calls."
    )
)

private fun actionUiModelFor(action: String): ActionUiModel =
    actionUiModels.firstOrNull { it.action == action } ?: actionUiModels.first()

private val simpleExamples = listOf("98765*", "*1234", "9876?00000", "9876543210")
private const val regexExample = "^\\+91.*00$"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRuleScreen(
    navController: NavController,
    editRuleId: Long? = null,
    viewModel: BlockRuleViewModel = viewModel()
) {
    var label by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(RuleMode.SIMPLE) }
    var action by remember { mutableStateOf(BlockAction.BLOCK) }
    var patternError by remember { mutableStateOf<String?>(null) }
    var existingRule by remember { mutableStateOf<BlockRule?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val isEditing = editRuleId != null
    val isRegex = mode == RuleMode.REGEX
    val selectedAction = actionUiModelFor(action)
    val previewText = remember(pattern, mode, action) {
        buildPreviewText(
            pattern = pattern,
            isRegex = isRegex,
            actionLabel = selectedAction.label
        )
    }

    LaunchedEffect(editRuleId) {
        if (editRuleId != null) {
            val rule = viewModel.getRuleById(editRuleId)
            if (rule != null) {
                existingRule = rule
                label = rule.label
                pattern = rule.pattern
                mode = if (rule.isRegex) RuleMode.REGEX else RuleMode.SIMPLE
                action = rule.action.trim().uppercase()
                    .takeIf { BlockAction.isValid(it) } ?: BlockAction.BLOCK
            }
        }
    }

    LaunchedEffect(pattern, mode) {
        patternError = if (pattern.isNotBlank()) {
            PatternMatcher.validatePattern(pattern, isRegex)
        } else {
            null
        }
    }

    val ruleToDelete = existingRule
    if (showDeleteConfirmation && ruleToDelete != null) {
        DeleteRuleDialog(
            ruleLabel = ruleToDelete.label,
            onConfirm = {
                viewModel.delete(ruleToDelete)
                showDeleteConfirmation = false
                navController.popBackStack()
            },
            onDismiss = { showDeleteConfirmation = false }
        )
    }

    Scaffold(
        topBar = {
            RingBlockTopBar(
                title = if (isEditing) "Edit Rule" else "Add Rule",
                onBack = { navController.popBackStack() },
                actions = {
                    if (isEditing && existingRule != null) {
                        IconButton(onClick = { showDeleteConfirmation = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Rule")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .padding(horizontal = Spacing.l, vertical = Spacing.m)
                ) {
                    Button(
                        onClick = {
                            val trimmedPattern = pattern.trim()
                            val finalLabel = label.trim().ifBlank { trimmedPattern }
                            val newRule = BlockRule(
                                id = existingRule?.id ?: 0L,
                                label = finalLabel,
                                pattern = trimmedPattern,
                                isRegex = isRegex,
                                action = action,
                                isEnabled = existingRule?.isEnabled ?: true,
                                matchCount = existingRule?.matchCount ?: 0,
                                createdAt = existingRule?.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis()
                            )

                            if (isEditing) {
                                viewModel.update(newRule)
                            } else {
                                viewModel.insert(newRule)
                            }
                            navController.popBackStack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = pattern.isNotBlank() && patternError == null,
                        colors = ringBlockPrimaryButtonColors()
                    ) {
                        Text(if (isEditing) "Save Changes" else "Add Rule")
                    }
                }
            }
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
                title = "Match",
                supportingText = if (isRegex) {
                    "Advanced: a regular expression tested against the incoming number."
                } else {
                    "Use * for any digits and ? for exactly one digit."
                }
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    RuleMode.entries.forEachIndexed { index, ruleMode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = RuleMode.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                activeBorderColor = MaterialTheme.colorScheme.primary,
                                inactiveBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            selected = mode == ruleMode,
                            onClick = { mode = ruleMode },
                            label = { Text(if (ruleMode == RuleMode.SIMPLE) "Simple" else "Regex") }
                        )
                    }
                }
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text(if (isRegex) "Regex pattern" else "Number or pattern") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = patternError != null,
                    placeholder = { Text(if (isRegex) regexExample else "98765*") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isRegex) KeyboardType.Ascii else KeyboardType.Phone
                    ),
                    supportingText = if (patternError != null) {
                        { Text(patternError.orEmpty()) }
                    } else {
                        null
                    }
                )
                ExampleChips(
                    isRegex = isRegex,
                    onExampleSelected = { pattern = it }
                )
            }

            SectionCard(title = "Action") {
                ActionSection(
                    selectedAction = action,
                    onActionSelected = { action = it }
                )
            }

            SectionCard(title = "Name") {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Name (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    supportingText = { Text("Leave blank to use the pattern.") }
                )
            }

            if (pattern.isNotBlank() && patternError == null) {
                SectionCard(title = "Preview") {
                    PreviewSection(
                        pattern = pattern,
                        patternError = patternError,
                        previewText = previewText,
                        isRegex = isRegex,
                        actionDescription = selectedAction.description
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExampleChips(
    isRegex: Boolean,
    onExampleSelected: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        val examples = if (isRegex) listOf(regexExample) else simpleExamples
        examples.forEach { example ->
            FilterChip(
                selected = false,
                onClick = { onExampleSelected(example) },
                colors = ringBlockFilterChipColors(),
                label = { Text(example) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionSection(
    selectedAction: String,
    onActionSelected: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        actionUiModels.forEach { actionModel ->
            FilterChip(
                selected = selectedAction == actionModel.action,
                onClick = { onActionSelected(actionModel.action) },
                colors = ringBlockFilterChipColors(),
                label = { Text(actionModel.label) }
            )
        }
    }
    Text(
        text = actionUiModelFor(selectedAction).description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun PreviewSection(
    pattern: String,
    patternError: String?,
    previewText: String?,
    isRegex: Boolean,
    actionDescription: String
) {
    when {
        patternError != null -> {
            Text(
                text = patternError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        else -> {
            Text(
                text = previewText ?: "",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

private fun buildPreviewText(
    pattern: String,
    isRegex: Boolean,
    actionLabel: String
): String? {
    if (pattern.isBlank()) return null

    val actionText = when (actionLabel) {
        "Block" -> "Blocks"
        "Silence" -> "Silences"
        else -> "Always allows"
    }
    return if (isRegex) {
        "$actionText calls when the regex finds a match in the incoming number."
    } else {
        val description = PatternMatcher.getPatternDescription(pattern)
            .removePrefix("Matches ")
        "$actionText calls from $description."
    }
}
