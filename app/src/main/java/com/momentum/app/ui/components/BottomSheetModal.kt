package com.momentum.app.ui.components

import androidx.compose.ui.unit.dp
import com.momentum.app.ui.theme.AppLook
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import com.momentum.app.ui.theme.Radius

/**
 * Modal bottom sheet wrapper that is shown or hidden based on [visible].
 * Uses the app's rounded-corner styling and a drag handle.
 *
 * @param visible Controls whether the sheet is displayed.
 * @param onDismiss Called when the user dismisses the sheet (swipe or scrim tap).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomentumBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (visible) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            // A half-open sheet cannot grow when the keyboard appears, so fields end up
            // underneath it. Fully expanded, the content sits above the keyboard.
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = (if (AppLook.classic) 20.dp else Radius.xxl).let { RoundedCornerShape(topStart = it, topEnd = it) },
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            // Keeps the last control clear of the gesture bar, lifts the sheet's content above
            // the keyboard, and lets it scroll when the space left is shorter than the content.
            Box(
                Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
            ) { content() }
        }
    }
}
