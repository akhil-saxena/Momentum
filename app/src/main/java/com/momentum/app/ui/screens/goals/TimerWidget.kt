package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.momentum.app.data.model.TimerMode
import com.momentum.app.data.model.TimerState
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing

/**
 * Card widget displaying a stopwatch timer for time-based goal tracking.
 * Shows a start button when idle, or an elapsed-time display with a stop button when running.
 *
 * @param state current timer state (running, elapsed seconds, mode)
 * @param projectColor accent color for the elapsed time display
 * @param onStart called with the timer mode when the user starts the timer
 * @param onStop called when the user stops the timer to log the elapsed time
 */
@Composable
fun TimerWidget(
    state: TimerState,
    projectColor: Color,
    onStart: (TimerMode) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MomentumCard(modifier = modifier) {
        Text(
            text = "Timer",
            style = MaterialTheme.typography.titleMedium,
        )

        Spacer(Modifier.height(Spacing.md))

        if (!state.isRunning) {
            MomentumOutlinedButton(
                text = "Start Timer",
                onClick = { onStart(TimerMode.STOPWATCH) },
                leadingIcon = Icons.Default.PlayArrow,
                modifier = Modifier.semantics { contentDescription = "Start timer" },
            )
        } else {
            // Running timer
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val hours = state.elapsedSeconds / 3600
                val minutes = (state.elapsedSeconds % 3600) / 60
                val seconds = state.elapsedSeconds % 60

                Text(
                    text = "%02d:%02d:%02d".format(hours, minutes, seconds),
                    style = MaterialTheme.typography.headlineLarge,
                    color = projectColor,
                )

                Spacer(Modifier.height(Spacing.xs))

                Text(
                    text = state.mode.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(Spacing.md))

                MomentumButton(
                    text = "Stop & Log",
                    onClick = onStop,
                    containerColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { contentDescription = "Stop timer" },
                )
            }
        }
    }
}
