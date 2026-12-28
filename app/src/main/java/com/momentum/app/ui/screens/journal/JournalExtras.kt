package com.momentum.app.ui.screens.journal

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.engine.Anniversary
import com.momentum.app.engine.MoodTrend
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.IconLabel
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui
import com.momentum.app.util.JournalPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Fewer moods than this in the window and the chart says nothing worth drawing. */
private const val MIN_MOOD_POINTS = 3

/** Loads a stored journal photo off the main thread; null while loading or if it is missing. */
@Composable
fun rememberJournalPhoto(name: String?, maxEdge: Int): Bitmap? {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, name, maxEdge) {
        value = name?.let { withContext(Dispatchers.IO) { JournalPhotos.load(context, it, maxEdge) } }
    }
    return bitmap
}

/**
 * The day's photo in the editor: the picture with a way to remove it, or a chip to add one.
 */
@Composable
fun JournalPhotoSection(photo: String?, onPick: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val bitmap = rememberJournalPhoto(photo, maxEdge = 1200)
    if (photo == null || bitmap == null) {
        // Also shown when the file is missing, as after restoring a backup on another phone.
        MomentumChip(
            selected = false, onClick = onPick, label = "Add a photo",
            leadingIcon = AppIcons.resolve("image"), modifier = modifier,
        )
        return
    }
    Box(modifier = modifier.fillMaxWidth()) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Photo for this day",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                // Keep the picture's shape, but stop a tall portrait from filling the screen.
                .aspectRatio((bitmap.width.toFloat() / bitmap.height).coerceIn(0.8f, 2f))
                .clip(Ui.field),
        )
        MomentumCircleButton(
            icon = AppIcons.resolve("x"),
            onClick = onRemove,
            contentDescription = "Remove photo",
            size = 36.dp,
            modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.sm),
        )
    }
}

/**
 * Mood over the last month: one dot per day that has a mood, in that mood's colour, joined by
 * a faint line. Hidden until there are enough days to show a shape.
 */
@Composable
fun MoodTrendCard(trend: MoodTrend, modifier: Modifier = Modifier) {
    if (trend.points.size < MIN_MOOD_POINTS) return
    val typical = Mood.of(trend.average?.roundToInt())
    val guide = MaterialTheme.colorScheme.outlineVariant
    val line = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surface
    val summary = "Mood over the last ${trend.days} days" + (typical?.let { ", mostly ${it.label.lowercase()}" } ?: "")

    MomentumCard(modifier = modifier, padding = Spacing.lg) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Mood", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Last ${trend.days} days",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (typical != null) {
                IconLabel(
                    icon = typical.icon,
                    text = "Mostly ${typical.label.lowercase()}",
                    tint = typical.color,
                    style = MaterialTheme.typography.labelMedium,
                    gap = Spacing.xs,
                )
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .semantics { contentDescription = summary },
        ) {
            val radius = 4.dp.toPx()
            val top = radius
            val bottom = size.height - radius
            fun x(index: Int) = radius + (size.width - 2 * radius) * index / (trend.days - 1).coerceAtLeast(1)
            fun y(mood: Int) = bottom - (bottom - top) * (mood - 1) / 4f

            // Guides at rough, okay and great.
            listOf(1, 3, 5).forEach { level ->
                drawLine(guide, Offset(0f, y(level)), Offset(size.width, y(level)), strokeWidth = 1.dp.toPx())
            }
            val path = Path()
            trend.points.forEachIndexed { i, point ->
                if (i == 0) path.moveTo(x(point.index), y(point.mood)) else path.lineTo(x(point.index), y(point.mood))
            }
            drawPath(path, line, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            trend.points.forEach { point ->
                val centre = Offset(x(point.index), y(point.mood))
                // A ring in the card's colour keeps the line from running into the dot.
                drawCircle(surface, radius + 1.5.dp.toPx(), centre)
                drawCircle(Mood.of(point.mood)?.color ?: line, radius, centre)
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "${trend.days} days ago", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** What was written on this date in an earlier year, as a card that opens that entry. */
@Composable
fun OnThisDayCard(anniversary: Anniversary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val entry = anniversary.entry
    val mood = Mood.of(entry.mood)
    MomentumCard(modifier = modifier, padding = Spacing.lg, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = AppIcons.resolve("history"), color = Hue.Journal)
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (anniversary.yearsAgo == 1) "On this day, a year ago" else "On this day, ${anniversary.yearsAgo} years ago",
                    style = MaterialTheme.typography.titleMedium,
                )
                val preview = entry.body.ifBlank { mood?.let { "The day felt ${it.label.lowercase()}" } ?: "A photo" }
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
