package com.momentum.app.ui.screens.journal

import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.cardTitle
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.contentOrWhite
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.util.PlaceFinder
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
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
                Text("Mood", style = MaterialTheme.typography.cardTitle)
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
                    tint = typical.color.asInk,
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

/**
 * The day's photos in the editor. One photo is shown large; several sit in a row of squares.
 * Each can be removed, and a chip adds more while there is room.
 */
@Composable
fun JournalPhotosSection(
    photos: List<String>,
    canAdd: Boolean,
    onPick: () -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        if (photos.size == 1) {
            JournalPhotoSection(photo = photos.first(), onPick = onPick, onRemove = { onRemove(photos.first()) })
        } else if (photos.size > 1) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                photos.forEach { name ->
                    val bitmap = rememberJournalPhoto(name, maxEdge = 500)
                    Box(modifier = Modifier.size(132.dp).clip(Ui.field).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Photo for this day",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        MomentumCircleButton(
                            icon = AppIcons.resolve("x"),
                            onClick = { onRemove(name) },
                            contentDescription = "Remove photo",
                            size = 30.dp,
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                        )
                    }
                }
            }
        }
        if (canAdd) {
            MomentumChip(
                selected = false, onClick = onPick,
                label = if (photos.isEmpty()) "Add photos" else "Add another",
                leadingIcon = AppIcons.resolve("image"),
            )
        }
    }
}

/**
 * The entry's tags, each removed by a tap, then tags used before as suggestions, then a field
 * to type a new one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEditor(
    tags: List<String>,
    suggestions: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    var typing by remember { mutableStateOf("") }
    val add = {
        if (typing.isNotBlank()) { onAdd(typing); typing = "" }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (tags.isNotEmpty() || suggestions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                tags.forEach { tag ->
                    MomentumChip(selected = true, onClick = { onRemove(tag) }, label = "#$tag", accentColor = Hue.Journal)
                }
                suggestions.forEach { tag ->
                    MomentumChip(selected = false, onClick = { onAdd(tag) }, label = "#$tag")
                }
            }
        }
        MomentumTextField(
            value = typing,
            onValueChange = { text ->
                // A space or comma finishes a tag, as it does when typing hashtags anywhere else.
                if (text.endsWith(' ') || text.endsWith(',')) { typing = text.dropLast(1); add() } else typing = text
            },
            label = "Add a tag (a person, a place, a theme)",
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.None),
            keyboardActions = KeyboardActions(onDone = { add() }),
            trailingIcon = if (typing.isNotBlank()) {
                { MomentumCircleButton(AppIcons.resolve("plus"), add, contentDescription = "Add tag", size = 32.dp) }
            } else null,
        )
    }
}

/** What the app already recorded for the day: tasks finished, habits done, goals worked on. */
@Composable
fun DaySummaryCard(summary: DaySummary, isToday: Boolean, modifier: Modifier = Modifier) {
    MomentumCard(modifier = modifier, padding = Spacing.lg) {
        Text(if (isToday) "Today so far" else "That day", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Spacing.sm))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (summary.tasksDone.isNotEmpty()) {
                SummaryLine(
                    icon = "check-circle", color = Hue.Tasks,
                    head = if (summary.tasksDone.size == 1) "1 task done" else "${summary.tasksDone.size} tasks done",
                    detail = summary.tasksDone.joinToString(", "),
                )
            }
            if (summary.habitsDone.isNotEmpty()) {
                SummaryLine(
                    icon = "repeat", color = Hue.Habits,
                    head = if (summary.habitsDone.size == 1) "1 habit kept" else "${summary.habitsDone.size} habits kept",
                    detail = summary.habitsDone.joinToString(", "),
                )
            }
            summary.goals.forEach { (name, amount) ->
                SummaryLine(icon = "target", color = Hue.Goals, head = name, detail = "$amount logged")
            }
        }
    }
}

@Composable
private fun SummaryLine(icon: String, color: androidx.compose.ui.graphics.Color, head: String, detail: String) {
    Row(verticalAlignment = Alignment.Top) {
        IconBadge(icon = AppIcons.resolve(icon), color = color, size = 32.dp)
        Spacer(Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(head, style = MaterialTheme.typography.labelLarge)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Where an entry was written. The place can be typed, or filled in from where the phone is,
 * which asks for the phone's approximate location the first time.
 *
 * @param find looks up the name of the current place, roughly or exactly; null if it cannot be found
 */
@Composable
fun PlaceSheet(
    visible: Boolean,
    place: String?,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
    find: suspend (exact: Boolean) -> String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember(visible) { mutableStateOf(place.orEmpty()) }
    var finding by remember(visible) { mutableStateOf(false) }
    var failed by remember(visible) { mutableStateOf<String?>(null) }
    val lookUp = { exact: Boolean ->
        finding = true
        failed = null
        scope.launch {
            val found = find(exact)
            finding = false
            if (found != null) text = found
            else failed = "Could not find where you are. Check that location is on, or type the place."
        }
        Unit
    }
    val askRough = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) lookUp(false) else failed = "You can still type the place without location access."
    }
    // Android shows its own choice of precise or approximate when both are asked for.
    val askExact = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        when {
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true -> lookUp(true)
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> {
                lookUp(false)
                failed = "Only approximate access was allowed, so this is the area and not the street."
            }
            else -> failed = "You can still type the place without location access."
        }
    }
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text("Where was this written?", style = MaterialTheme.typography.headlineSmall)
            MomentumTextField(
                value = text,
                onValueChange = { text = it },
                label = "Place",
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Words),
                keyboardActions = KeyboardActions(onDone = { onSave(text) }),
            )
            // Three ways to fill it in: type it, or let the phone say roughly or exactly where it is.
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                MomentumChip(
                    selected = false,
                    onClick = {
                        if (PlaceFinder.hasPermission(context)) lookUp(false)
                        else askRough.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    label = "My area",
                    leadingIcon = AppIcons.resolve("place"),
                )
                MomentumChip(
                    selected = false,
                    onClick = {
                        if (PlaceFinder.hasExactPermission(context)) lookUp(true)
                        else askExact.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                        )
                    },
                    label = "My exact place",
                    leadingIcon = AppIcons.resolve("navigation"),
                )
            }
            Text(
                failed ?: if (finding) "Finding where you are\u2026"
                    else "Your area is the neighbourhood and town; your exact place adds the street. Either way only " +
                        "the name is kept, on this phone, and your position is not stored. Leave it empty for no place.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                if (place != null) MomentumTextButton(text = "Remove", onClick = { onSave(null) }, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.weight(1f))
                MomentumButton(text = "Save", onClick = { onSave(text) })
            }
        }
    }
}

/**
 * A month of moods: each day a disc in its mood's colour, plain where no mood was chosen.
 * Arrows move between months; a day up to today opens its entry.
 */
@Composable
fun MoodMonthCard(moods: Map<String, Int>, onOpenDay: (String) -> Unit, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val firstDay = com.momentum.app.ui.theme.LocalWeekStart.current
    MomentumCard(modifier = modifier, padding = Spacing.lg) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Month of moods", style = MaterialTheme.typography.let { if (AppLook.classic) it.cardTitle else it.titleSmall })
                Text(
                    month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + month.year,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MomentumCircleButton(AppIcons.resolve("chevron-left"), { month = month.minusMonths(1) }, contentDescription = "Earlier month", size = 34.dp)
            Spacer(Modifier.width(Spacing.sm))
            if (month < YearMonth.from(today)) {
                MomentumCircleButton(AppIcons.resolve("chevron-right"), { month = month.plusMonths(1) }, contentDescription = "Later month", size = 34.dp)
            } else {
                Spacer(Modifier.width(34.dp))
            }
        }
        Spacer(Modifier.height(Spacing.md))
        // Blank cells before the 1st line the days up under their weekdays.
        val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
        val cells: List<LocalDate?> = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
        Row(modifier = Modifier.fillMaxWidth()) {
            (0 until 7).forEach { i ->
                Text(
                    firstDay.plus(i.toLong()).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                (0 until 7).forEach { i ->
                    val day = week.getOrNull(i)
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (day != null) {
                            val mood = Mood.of(moods[day.toString()])
                            val reachable = !day.isAfter(today)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(Ui.round)
                                    .background(mood?.color ?: androidx.compose.ui.graphics.Color.Transparent)
                                    .then(
                                        if (day == today && mood == null) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, Ui.round)
                                        else Modifier
                                    )
                                    .clickable(enabled = reachable) { onOpenDay(day.toString()) }
                                    .semantics {
                                        contentDescription = day.dayOfMonth.toString() + (mood?.let { ", ${it.label}" } ?: "")
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        mood != null -> mood.color.contentOrWhite
                                        reachable -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
