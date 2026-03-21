package com.momentum.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import com.momentum.app.ui.theme.Anim
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.IconSize

/**
 * Section with a tappable header that expands/collapses its content with animation.
 * The header displays a title, item count, and a rotating chevron indicator.
 *
 * @param title Section heading.
 * @param count Item count shown in parentheses next to the title; null hides the count.
 * @param expanded Initial expanded state; the user can toggle via tap.
 */
@Composable
fun CollapsibleSection(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(expanded) }

    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = Anim.normal),
        label = "chevronRotation",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ComponentSize.sectionHeaderHeight)
                .clickable { isExpanded = !isExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (count != null) "$title ($count)" else title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                modifier = Modifier
                    .size(IconSize.lg)
                    .rotate(rotationAngle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                animationSpec = tween(durationMillis = Anim.normal),
            ) + fadeIn(
                animationSpec = tween(durationMillis = Anim.normal),
            ),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = Anim.normal),
            ) + fadeOut(
                animationSpec = tween(durationMillis = Anim.normal),
            ),
        ) {
            content()
        }
    }
}
