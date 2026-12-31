package com.momentum.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.ClassicColors
import com.momentum.app.ui.theme.ClassicTypography
import com.momentum.app.ui.theme.Look
import com.momentum.app.ui.theme.MomentumTypography
import com.momentum.app.ui.theme.ThemeMode
import com.momentum.app.util.TimeOfDay

/** The width the preview is laid out at before it is shrunk to the space it is given. */
private const val PREVIEW_WIDTH = 270f

/** Everything below the line from the top right corner to the bottom left one. */
private val LowerHalf = GenericShape { size, _ ->
    moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close()
}

/**
 * The home screen in the theme [mode] at a fraction of its size, whatever theme the app itself
 * is in: the same colours, type, icons and shapes, with a made-up day. The themes that follow
 * the phone show their light side and their dark one, split from corner to corner.
 */
@Composable
fun LookPreview(mode: String, modifier: Modifier = Modifier) {
    val auto = mode == ThemeMode.SYSTEM || mode == ThemeMode.ROSE_SYSTEM
    BoxWithConstraints(modifier.clearAndSetSemantics { }) {
        // Everything inside is measured in dp and sp of a smaller unit, so it shrinks as one;
        // the phone's text size does not apply to a picture.
        val shrunk = Density(LocalDensity.current.density * maxWidth.value / PREVIEW_WIDTH, 1f)
        CompositionLocalProvider(LocalDensity provides shrunk) {
            MiniHome(mode, dark = ThemeMode.isDark(mode, systemDark = false))
            if (auto) Box(Modifier.fillMaxSize().clip(LowerHalf)) { MiniHome(mode, dark = true) }
        }
    }
}

@Composable
private fun MiniHome(mode: String, dark: Boolean) {
    val c = ThemeMode.colorsOf(mode, systemDark = dark)
    if (ThemeMode.lookOf(mode) == Look.CLASSIC) MiniRose(c) else MiniMeadow(c)
}

private val ColorScheme.dark get() = surface.luminance() < 0.5f

private class MiniItem(val title: String, val detail: String, val icon: String, val color: Color, val done: Boolean)

@Composable
private fun MiniMeadow(c: ColorScheme) {
    val type = MomentumTypography
    val card = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(
            Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(112.dp).clip(card).border(1.dp, c.outlineVariant, card)) {
                PixelScene(
                    if (c.dark) TimeOfDay.NIGHT else TimeOfDay.MORNING,
                    Modifier.fillMaxSize(), columns = 64, animated = false,
                )
                Text(
                    if (c.dark) "Good night" else "Good morning",
                    style = type.titleLarge, maxLines = 1,
                    color = if (c.dark) Color(0xFFFFFEF8) else c.onSurface,
                    modifier = Modifier.padding(start = 14.dp, top = 10.dp),
                )
            }
            Text("Today", style = type.titleLarge, color = c.onBackground)
            listOf(
                MiniItem("Morning walk", "12 days in a row", "repeat", Color(0xFF3FA066), true),
                MiniItem("Buy groceries", "5:30 PM", "check-circle", Color(0xFFE99A2B), false),
                MiniItem("Read 12 books", "8 of 12", "book-open", Color(0xFF3D8FD9), false),
                MiniItem("Learn Spanish", "24 of 40 hours", "globe", Color(0xFF7E5BD6), false),
                MiniItem("Plan tomorrow", "9:30 PM", "check-circle", Color(0xFFE99A2B), false),
            ).forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clip(card).background(c.surface)
                        .border(1.dp, c.outlineVariant, card).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(item.color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(AppIcons.of(item.icon, Look.MEADOW), null, Modifier.size(19.dp), tint = item.color) }
                    MiniText(item, c, type.titleMedium, type.bodySmall, Modifier.weight(1f))
                    MiniCheck(item.done, c.primary, c.onPrimary, c.primary.copy(alpha = 0.55f), 26, Look.MEADOW)
                }
            }
        }
        // The floating bar with the add button in the middle of it; the list ends behind it.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(42.dp).background(c.background))
        Row(
            Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth().height(60.dp)
                .clip(RoundedCornerShape(26.dp)).background(c.surface)
                .border(1.dp, c.outlineVariant, RoundedCornerShape(26.dp)),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("sun", "check-circle", "", "repeat", "target").forEachIndexed { i, icon ->
                if (icon.isEmpty()) MiniAdd(c.primary, c.onPrimary, CircleShape, 40, Look.MEADOW)
                else Icon(
                    AppIcons.of(icon, Look.MEADOW), null, Modifier.size(23.dp),
                    tint = if (i == 0) c.primary else c.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MiniRose(c: ColorScheme) {
    val type = ClassicTypography
    val card = RoundedCornerShape(14.dp)
    val accent = if (c.dark) c.primary else ClassicColors.Rose
    val ink = Color(0xFF1A1A1A)
    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(
            Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.padding(top = 10.dp)) {
                Text("Wednesday, 14 May", style = type.headlineMedium, color = c.onBackground, maxLines = 1)
                Text("1 of 5 done", style = type.bodySmall, color = c.onSurfaceVariant)
            }
            // The week, each day in the colours of what was done on it.
            Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val tints = listOf(Color(0xFF8FCB8F), Color(0xFF89CFF0), Color(0xFFE88D9B))
                (12..17).forEachIndexed { i, day ->
                    val shape = RoundedCornerShape(9.dp)
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(shape)
                            .background(if (i < 3) tints[i].copy(alpha = 0.32f) else c.surface)
                            .border(if (i == 2) 2.dp else 1.dp, if (i == 2) accent else c.outlineVariant, shape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$day", style = type.bodyMedium, color = c.onSurface, textAlign = TextAlign.Center,
                            fontWeight = if (i == 2) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
            listOf(
                MiniItem("Morning walk", "12 days in a row", "", Color(0xFF8FCB8F), true),
                MiniItem("Buy groceries", "5:30 PM", "", Color(0xFFFFB347), false),
                MiniItem("Read 12 books", "8 of 12", "", Color(0xFF89CFF0), false),
                MiniItem("Learn Spanish", "24 of 40 hours", "", Color(0xFFB8A9C9), false),
                MiniItem("Plan tomorrow", "9:30 PM", "", Color(0xFFFFB347), false),
                MiniItem("Drink water", "3 of 8 glasses", "", Color(0xFF89CFF0), false),
            ).forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clip(card).background(c.surface)
                        .border(1.dp, c.outlineVariant, card).padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniText(item, c, type.titleMedium, type.bodySmall, Modifier.weight(1f), dot = true)
                    MiniCheck(item.done, accent, ink, if (c.dark) ClassicColors.RingDark else ClassicColors.Ring, 23, Look.CLASSIC)
                }
            }
        }
        // The bar from edge to edge, and the square add button above it.
        Box(Modifier.align(Alignment.BottomEnd).offset(x = (-14).dp, y = (-72).dp)) {
            MiniAdd(accent, ink, RoundedCornerShape(14.dp), 46, Look.CLASSIC)
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(c.surface)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.outlineVariant))
            Row(
                Modifier.fillMaxWidth().height(58.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("sun", "check-circle", "repeat", "target", "calendar").forEachIndexed { i, icon ->
                    Box(
                        Modifier.size(width = 42.dp, height = 28.dp).clip(CircleShape)
                            .background(if (i == 0) c.primaryContainer else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            AppIcons.of(icon, Look.CLASSIC), null, Modifier.size(20.dp),
                            tint = if (i == 0) c.primary else c.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniText(
    item: MiniItem, c: ColorScheme, title: TextStyle, detail: TextStyle, modifier: Modifier, dot: Boolean = false,
) {
    Column(modifier) {
        Text(
            item.title, style = title, maxLines = 1,
            color = if (item.done) c.onSurfaceVariant else c.onSurface,
            textDecoration = if (item.done) TextDecoration.LineThrough else null,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (dot) Box(Modifier.size(7.dp).clip(CircleShape).background(item.color))
            Text(item.detail, style = detail, color = c.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun MiniCheck(done: Boolean, fill: Color, tick: Color, ring: Color, size: Int, look: Look) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(if (done) fill else Color.Transparent)
            .border(2.dp, if (done) fill else ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) { if (done) Icon(AppIcons.of("check", look), null, Modifier.size((size * 0.62f).dp), tint = tick) }
}

@Composable
private fun MiniAdd(fill: Color, ink: Color, shape: Shape, size: Int, look: Look) {
    Box(Modifier.size(size.dp).clip(shape).background(fill), contentAlignment = Alignment.Center) {
        Icon(AppIcons.of("plus", look), null, Modifier.size(22.dp), tint = ink)
    }
}
