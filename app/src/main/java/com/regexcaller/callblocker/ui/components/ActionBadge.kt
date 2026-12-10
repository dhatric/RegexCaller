package com.regexcaller.callblocker.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.regexcaller.callblocker.data.model.BlockAction
import com.regexcaller.callblocker.ui.theme.RingBlockAllow
import com.regexcaller.callblocker.ui.theme.RingBlockAllowContainer

/** Visual identity of a rule action, shared by every screen that shows one. */
data class ActionStyle(
    val label: String,
    val container: Color,
    val content: Color
)

@Composable
fun actionStyleFor(action: String): ActionStyle =
    when (action.trim().uppercase()) {
        BlockAction.BLOCK -> ActionStyle(
            label = "Block",
            container = MaterialTheme.colorScheme.errorContainer,
            content = MaterialTheme.colorScheme.onErrorContainer
        )
        BlockAction.SILENCE -> ActionStyle(
            label = "Silence",
            container = MaterialTheme.colorScheme.secondaryContainer,
            content = MaterialTheme.colorScheme.onSecondaryContainer
        )
        else -> ActionStyle(
            label = "Allow",
            container = RingBlockAllowContainer,
            content = RingBlockAllow
        )
    }

/** Small pill showing a rule's action. */
@Composable
fun ActionBadge(action: String, modifier: Modifier = Modifier) {
    val style = actionStyleFor(action)
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = style.container,
        contentColor = style.content
    ) {
        Text(
            text = style.label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs)
        )
    }
}
