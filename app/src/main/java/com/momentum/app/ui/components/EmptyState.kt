package com.momentum.app.ui.components

import androidx.compose.material3.ButtonDefaults
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import com.momentum.app.ui.theme.Ui
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.momentum.app.ui.theme.Anim
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing

/**
 * Centered placeholder shown when a list or screen has no content.
 * Fades in on first composition and optionally includes a call-to-action button.
 *
 * @param title Primary empty-state message.
 * @param subtitle Secondary descriptive text.
 * @param ctaText Label for the optional action button.
 * @param onCta Click handler for the action button; required when [ctaText] is non-null.
 * @param icon Optional large icon displayed above the title.
 */
@Composable
fun EmptyState(
    title: String,
    subtitle: String = "",
    ctaText: String? = null,
    onCta: (() -> Unit)? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = Anim.normal),
        label = "emptyStateFadeIn",
    )

    LaunchedEffect(Unit) {
        visible = true
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.lg)
            .alpha(alpha),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, Ui.round),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(IconSize.xxl),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(Spacing.sm))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (ctaText != null && onCta != null) {
            Spacer(modifier = Modifier.height(Spacing.sm))
            Button(
                onClick = onCta,
                modifier = Modifier.height(ComponentSize.buttonHeight),
                shape = Ui.control,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.accentFill,
                    contentColor = MaterialTheme.colorScheme.onAccentFill,
                ),
            ) {
                Text(ctaText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Said under an [EmptyState] when a list is empty only because everything in it is archived. */
const val ARCHIVED_BELOW = "Open Archived below to see them or bring one back"

/**
 * One quiet line for an empty section inside a screen that has other content.
 * Use [EmptyState] only when the whole screen is empty.
 */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(vertical = Spacing.sm),
    )
}
