package com.momentum.app.ui.components

import androidx.compose.foundation.layout.size
import com.momentum.app.ui.theme.Ui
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
        streak >= 100 -> "100 days"
        streak >= 50 -> "50 days"
        streak >= 30 -> "A month"
        streak >= 14 -> "Two weeks"
        streak >= 7 -> "A week"
        else -> "$streak days"
    }

    val message = when {
        streak >= 100 -> "A hundred days of showing up for this."
        streak >= 50 -> "Fifty days, one after another."
        streak >= 30 -> "A whole month without a gap."
        streak >= 14 -> "Fourteen days in a row."
        streak >= 7 -> "Seven days in a row."
        else -> "$streak days in a row."
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            shape = Ui.card,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                androidx.compose.material3.Icon(
                    com.momentum.app.ui.theme.AppIcons.resolve("flame"), contentDescription = null,
                    tint = com.momentum.app.ui.theme.Hue.Sun,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.height(Spacing.md))
                Text(
                    milestone,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    "$goalName, every day so far",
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
                    shape = Ui.control,
                ) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
