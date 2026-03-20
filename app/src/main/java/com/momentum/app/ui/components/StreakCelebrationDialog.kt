package com.momentum.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

@Composable
fun StreakCelebrationDialog(
    streak: Int,
    goalName: String,
    onDismiss: () -> Unit,
) {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = MomentumMotion.bounce)
    }

    val milestone = when {
        streak >= 100 -> "100 Days!"
        streak >= 50 -> "50 Days!"
        streak >= 30 -> "1 Month!"
        streak >= 14 -> "2 Weeks!"
        streak >= 7 -> "1 Week!"
        else -> "$streak Days!"
    }

    val message = when {
        streak >= 100 -> "Incredible dedication! You're unstoppable."
        streak >= 50 -> "Half a century of consistency. Legendary!"
        streak >= 30 -> "A full month! Your habit is locked in."
        streak >= 14 -> "Two weeks strong! You're building momentum."
        streak >= 7 -> "Your first week! The habit is forming."
        else -> "Keep it up! Every day counts."
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            shape = RoundedCornerShape(Radius.xxl),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("\uD83D\uDD25", fontSize = 48.sp)
                Spacer(Modifier.height(Spacing.md))
                Text(
                    milestone,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    "$streak-day streak on $goalName",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.md))
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.xl))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Radius.xl),
                ) {
                    Text("Keep Going!", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
