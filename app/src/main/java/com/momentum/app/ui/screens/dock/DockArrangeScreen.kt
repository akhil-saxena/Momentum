package com.momentum.app.ui.screens.dock

import com.momentum.app.ui.theme.AppLook
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.momentum.app.ui.components.DockArranger
import com.momentum.app.ui.components.DockOrder
import com.momentum.app.ui.components.MomentumTextButton
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.theme.Spacing

/**
 * Arranging the dock on the dock itself: it sits where it always does, with both rows out,
 * and an item is held and dragged to where it should live.
 */
@Composable
fun DockArrangeScreen(onBack: () -> Unit, viewModel: DockViewModel = hiltViewModel()) {
    val order by viewModel.order.collectAsStateWithLifecycle()
    Scaffold(topBar = { MomentumTopBar(title = "Arrange the bar", onBack = onBack) }) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = Spacing.xxl).padding(bottom = 160.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Hold an item, then drag it",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    "The bottom row is always in view. The row above it appears when you pull the bar up, " +
                        "or tap its handle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (order != DockOrder.default) {
                    Spacer(Modifier.height(Spacing.md))
                    MomentumTextButton(text = "Put it back how it was", onClick = viewModel::reset)
                }
            }
            DockArranger(
                order = order,
                onReorder = viewModel::setOrder,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // The classic bar runs edge to edge and sees to the system bar itself.
                    .then(
                        if (AppLook.classic) Modifier else Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp)
                            .widthIn(max = 480.dp)
                    )
                    .fillMaxWidth(),
            )
        }
    }
}
