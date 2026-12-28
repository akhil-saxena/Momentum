package com.momentum.app.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.parseHexColor

/** One choice in a widget's setup screen. */
data class WidgetOption(
    val id: String?,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val color: Color,
)

/** Builds the option for a goal, with its own icon and colour. */
fun WidgetGoalData.toOption(subtitle: String? = null) = WidgetOption(
    id = id,
    title = name,
    subtitle = subtitle,
    icon = AppIcons.resolve(icon),
    color = parseHexColor(color) ?: Hue.Goals,
)

/**
 * The screen shown when a widget is added and needs a choice made: a title and a list of
 * options, styled like the rest of the app.
 *
 * @param emptyText Shown instead of the list when there is nothing to choose from.
 */
@Composable
fun WidgetOptionPicker(
    title: String,
    subtitle: String,
    options: List<WidgetOption>,
    onSelected: (WidgetOption) -> Unit,
    emptyText: String = "",
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { MomentumLargeTopBar(title = title, subtitle = subtitle) },
    ) { padding ->
        if (options.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center,
            ) {
                EmptyState(title = "No goals yet", subtitle = emptyText, icon = AppIcons.resolve("target"))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
            ) {
                items(options, key = { it.id ?: "all" }) { option ->
                    MomentumCard(padding = Spacing.lg, onClick = { onSelected(option) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon = option.icon, color = option.color)
                            Spacer(Modifier.width(Spacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(option.title, style = MaterialTheme.typography.titleMedium)
                                if (option.subtitle != null) {
                                    Text(
                                        option.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
