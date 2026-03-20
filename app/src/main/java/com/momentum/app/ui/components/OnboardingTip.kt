package com.momentum.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

/**
 * A one-time contextual tip bubble shown to help new users discover features.
 *
 * The tip is displayed with a fade-in animation and persists until the user taps
 * "Got it", at which point [onDismiss] is called and the component collapses.
 * The caller is responsible for reading/writing the dismissed state via SettingsDao
 * (typically keyed by [settingsKey]) so the tip is only shown once.
 *
 * @param text The tip message to display.
 * @param settingsKey Identifier for this tip (used by the caller to persist dismissal).
 * @param dismissed Whether this tip has already been dismissed.
 * @param onDismiss Called when the user taps "Got it" to permanently dismiss the tip.
 */
@Composable
fun OnboardingTip(
    text: String,
    settingsKey: String,
    dismissed: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = !dismissed,
        enter = fadeIn(animationSpec = tween(MomentumMotion.ENTER_DURATION)) +
            expandVertically(animationSpec = tween(MomentumMotion.ENTER_DURATION)),
        exit = fadeOut(animationSpec = tween(MomentumMotion.EXIT_DURATION)) +
            shrinkVertically(animationSpec = tween(MomentumMotion.EXIT_DURATION)),
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            shape = RoundedCornerShape(Radius.md),
            color = MaterialTheme.colorScheme.primaryContainer,
            tonalElevation = Spacing.xs,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                TextButton(onClick = onDismiss) {
                    Text(
                        "Got it",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
