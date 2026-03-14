package com.momentum.app.ui.theme

import org.junit.Assert.*
import org.junit.Test

class FeatherIconsTest {
    @Test
    fun `known icon names return non-null ImageVector`() {
        val knownIcons = listOf(
            "target", "book", "code", "briefcase", "activity", "award",
            "star", "zap", "heart", "globe", "music", "pen-tool",
            "check-circle", "calendar", "chevron-right", "chevron-left",
            "x", "plus", "more-horizontal", "trash-2", "check", "settings",
            "navigation", "feather", "trending-up", "edit-3", "shield",
            "clock", "cpu", "layers", "circle", "refresh-cw",
        )
        for (name in knownIcons) {
            assertNotNull("Icon '$name' should resolve", FeatherIcon.resolve(name))
        }
    }

    @Test
    fun `unknown icon name returns fallback`() {
        val result = FeatherIcon.resolve("nonexistent-icon-xyz")
        assertNotNull("Unknown icon should return fallback", result)
    }

    @Test
    fun `ProjectDefaults ICONS all resolve`() {
        val projectIcons = listOf(
            "target", "book", "code", "briefcase",
            "activity", "award", "star", "zap",
            "heart", "globe", "music", "pen-tool",
        )
        for (name in projectIcons) {
            assertNotNull("Project icon '$name' should resolve", FeatherIcon.resolve(name))
        }
    }
}
