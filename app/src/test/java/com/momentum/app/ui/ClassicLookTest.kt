package com.momentum.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.momentum.app.ui.components.Dest
import com.momentum.app.ui.components.DockOrder
import com.momentum.app.ui.screens.goals.todayLine
import com.momentum.app.ui.screens.settings.ThemeFamily
import com.momentum.app.ui.screens.settings.themeName
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.ClassicColors
import com.momentum.app.ui.theme.ClassicIcons
import com.momentum.app.ui.theme.ClassicPalette
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Look
import com.momentum.app.ui.theme.ProjectDefaults
import com.momentum.app.ui.theme.RoseColors
import com.momentum.app.ui.theme.RoseDarkColors
import com.momentum.app.ui.theme.ThemeMode
import com.momentum.app.ui.theme.inkOn
import com.momentum.app.ui.theme.readableOn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The classic look behind the Rose themes: nothing missing from it, and everything readable. */
class ClassicLookTest {
    @After fun back() { AppLook.current = Look.MEADOW }

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return maxOf(la, lb) / minOf(la, lb)
    }

    private fun hex(s: String) = Color(0xFF000000 or s.removePrefix("#").toLong(16))

    /** Everything a goal or habit can be coloured with, as the classic look draws it. */
    private val pastels = (ProjectDefaults.COLORS + Hue.HABIT_COLORS +
        // Colours from the first version, still in people's databases.
        listOf("#E88D9B", "#F0A8B8", "#B8A9C9", "#89CFF0", "#77DD77", "#FFB347", "#E06B63", "#AEC6CF", "#8B9A8B", "#D4A843", "#CB99C9", "#836953"))
        .map { hex(ClassicPalette.shown(it)) }.distinct()

    @Test fun `every icon has a line version`() {
        assertEquals(emptySet<String>(), AppIcons.names - ClassicIcons.names)
        // Building them parses their paths, which is where a mistyped one would fail.
        ClassicIcons.names.forEach { ClassicIcons.resolve(it) }
    }

    @Test fun `text reads on every surface`() {
        fun check(name: String, c: ColorScheme) {
            listOf(
                "text on card" to (c.onSurface to c.surface),
                "text on page" to (c.onBackground to c.background),
                "muted on card" to (c.onSurfaceVariant to c.surface),
                "muted on page" to (c.onSurfaceVariant to c.background),
                "muted on chip" to (c.onSurfaceVariant to c.surfaceContainerHighest),
                "accent on card" to (c.primary to c.surface),
                "accent on page" to (c.primary to c.background),
                "selected chip" to (c.onPrimaryContainer to c.primaryContainer),
                "error on card" to (c.error to c.surface),
                "snackbar" to (c.inverseOnSurface to c.inverseSurface),
                "snackbar action" to (c.inversePrimary to c.inverseSurface),
            ).forEach { (what, pair) ->
                val got = contrast(pair.first, pair.second)
                assertTrue("$name, $what: $got", got >= 4.5f)
            }
        }
        check("rose", RoseColors)
        check("rose dark", RoseDarkColors)
        assertTrue(contrast(inkOn(ClassicColors.Rose), ClassicColors.Rose) >= 4.5f)
    }

    @Test fun `a goal's colour can be read as text, and written on`() {
        pastels.forEach { color ->
            assertTrue("$color on white", contrast(readableOn(color, RoseColors.surface), RoseColors.surface) >= 4.5f)
            assertTrue("$color on black", contrast(readableOn(color, RoseDarkColors.surface), RoseDarkColors.surface) >= 4.5f)
            assertTrue("on $color", contrast(inkOn(color), color) >= 4.5f)
            // The icon sits on a disc tinted with the same colour.
            val disc = color.copy(alpha = 0.22f).compositeOver(RoseColors.surface)
            assertTrue("$color on its disc", contrast(readableOn(color, RoseColors.surface), disc) >= 3f)
        }
    }

    @Test fun `colours that differ today still differ`() {
        val shown = ProjectDefaults.COLORS.map { ClassicPalette.shown(it) }
        assertEquals(shown.size, shown.toSet().size)
        assertEquals("#E88D9B", ClassicPalette.shown("#e8607a"))
        assertEquals("#123456", ClassicPalette.shown("#123456"))
    }

    @Test fun `themes map to a look and to light or dark`() {
        assertEquals(Look.CLASSIC, ThemeMode.lookOf(ThemeMode.ROSE))
        assertEquals(Look.CLASSIC, ThemeMode.lookOf(ThemeMode.ROSE_DARK))
        listOf("system", "light", "dark", "from a newer version").forEach { assertEquals(Look.MEADOW, ThemeMode.lookOf(it)) }
        assertFalse(ThemeMode.isDark(ThemeMode.ROSE, systemDark = true))
        assertTrue(ThemeMode.isDark(ThemeMode.ROSE_DARK, systemDark = false))
        assertTrue(ThemeMode.isDark("system", systemDark = true))
    }

    @Test fun `every theme is offered once, and draws in its own colours`() {
        val offered = ThemeFamily.entries.flatMap { f -> f.shades.map { it.first } }
        assertEquals(6, offered.toSet().size)
        assertEquals(offered.size, offered.toSet().size)
        assertTrue(ThemeMode.colorsOf(ThemeMode.ROSE_SYSTEM, true) === RoseDarkColors)
        assertTrue(ThemeMode.colorsOf(ThemeMode.ROSE_SYSTEM, false) === RoseColors)
        // The theme that is gone, and one that is not here yet.
        assertEquals(ThemeMode.DARK, ThemeMode.of("midnight"))
        assertEquals("Rose, dark", themeName(ThemeMode.ROSE_DARK))
        assertEquals("Meadow, auto", themeName("from a newer version"))
    }

    @Test fun `the bar keeps an arrangement and otherwise follows the look`() {
        assertEquals(4, DockOrder.ROW_ONE)
        val meadow = DockOrder.parse(null)
        AppLook.current = Look.CLASSIC
        assertEquals(5, DockOrder.ROW_ONE)
        assertEquals(Dest.Calendar, DockOrder.parse("")[4])
        assertEquals(meadow.toSet(), DockOrder.default.toSet())
        assertEquals(Dest.Notes, DockOrder.parse("Notes,Today")[0])
    }

    @Test fun `the goals line counts properly`() {
        assertEquals("One goal would like some time today.", todayLine(0, 1))
        assertEquals("Three goals would like some time today.", todayLine(0, 3))
        assertEquals("One of three goals is done for today.", todayLine(1, 3))
        assertEquals("Two of three goals are done for today.", todayLine(2, 3))
        assertEquals("All three goals are done for today.", todayLine(3, 3))
        assertEquals("Today's goal is done.", todayLine(1, 1))
    }
}
