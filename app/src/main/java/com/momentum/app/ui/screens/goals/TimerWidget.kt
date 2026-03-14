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
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.TimerMode
import com.momentum.app.data.model.TimerState
import com.momentum.app.ui.components.MomentumCard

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

        Spacer(Modifier.height(12.dp))

        if (!state.isRunning) {
            // Mode selector + start
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onStart(TimerMode.STOPWATCH) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stopwatch")
                }
                OutlinedButton(
                    onClick = { onStart(TimerMode.POMODORO) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pomodoro")
                }
            }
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

                Spacer(Modifier.height(4.dp))

                Text(
                    text = state.mode.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stop & Log")
                }
            }
        }
    }
}
