package com.momentum.app.ui.components

import com.momentum.app.ui.theme.AppLook
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.momentum.app.ui.theme.Spacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The app's one "done, Undo" message: a snackbar that stays for a few seconds after something
 * was deleted or moved, with a button that puts it back.
 *
 * It belongs to the app and not to a screen, because a delete often closes the screen it was
 * made on (deleting a habit from its edit screen, a goal from its own). The message is shown by
 * [UndoBarHost], which sits above every screen, and the undo runs on the app's own scope, so it
 * still works after the view model that asked for it is gone. For that reason [show]'s `onUndo`
 * should call a repository, not a view model's scope.
 */
object UndoBar {
    /** How long the message stays before the change becomes final. */
    const val TIMEOUT_MS = 5000L

    internal val host = SnackbarHostState()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var current: Job? = null

    /**
     * Shows [message] with an Undo button. A message already showing is replaced, and what it
     * offered to undo becomes final.
     *
     * @param onUndo Puts things back; runs only if Undo is tapped in time.
     */
    /** Whether the dock is on screen, so the message sits just above it and no higher than it must. */
    var dockShowing by androidx.compose.runtime.mutableStateOf(true)

    fun show(message: String, onUndo: suspend () -> Unit) {
        current?.cancel()
        current = scope.launch {
            val result = withTimeoutOrNull(TIMEOUT_MS) {
                host.showSnackbar(message, actionLabel = "Undo", duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) {
                // A second delete right after tapping Undo must not cut this restore short.
                withContext(NonCancellable) { onUndo() }
            }
        }
    }
}

/**
 * Where [UndoBar]'s message appears. Placed once, over the whole app, at the bottom of the
 * window and lifted clear of the floating bottom bar.
 */
@Composable
fun UndoBarHost(modifier: Modifier = Modifier) {
    SnackbarHost(
        hostState = UndoBar.host,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = if (UndoBar.dockShowing) DockCollapsedHeight + Spacing.sm else Spacing.sm),
    ) { data ->
        // Drawn like the dock it sits above: a paper pill with a hairline, the action in green.
        androidx.compose.material3.Snackbar(
            snackbarData = data,
            modifier = Modifier.padding(horizontal = Spacing.sm),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(if (AppLook.classic) 12.dp else 22.dp),
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.inverseSurface,
            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = androidx.compose.material3.MaterialTheme.colorScheme.run {
                if (AppLook.classic) inversePrimary else primaryContainer
            },
        )
    }
}
