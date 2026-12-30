package com.momentum.app.ui.screens.journal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.util.JournalLock

/** True while the journal lock is on and has not been opened; previews hide their text. */
val LocalJournalLocked = compositionLocalOf { false }

/**
 * Stands in front of a journal screen while the journal is locked: asks the phone to confirm
 * its owner as soon as it appears, and offers to ask again if that was cancelled.
 */
@Composable
fun JournalGate(onNavigateBack: (() -> Unit)?, ask: Boolean = true, content: @Composable () -> Unit) {
    if (!LocalJournalLocked.current) {
        content()
        return
    }
    val context = LocalContext.current
    val unlock = { JournalLock.authenticate(context, "Unlock journal") {} }
    LaunchedEffect(ask) { if (ask) unlock() }

    Scaffold(
        // As a page the app shell and the page title take care of the system bars.
        contentWindowInsets = if (onNavigateBack == null) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (onNavigateBack != null) MomentumTopBar(title = "Journal", onBack = onNavigateBack)
            else MomentumLargeTopBar(title = "Journal")
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            EmptyState(
                title = "Journal is locked",
                subtitle = "Use your fingerprint or screen lock to open it",
                ctaText = "Unlock",
                onCta = unlock,
                icon = AppIcons.resolve("lock"),
            )
        }
    }
}
