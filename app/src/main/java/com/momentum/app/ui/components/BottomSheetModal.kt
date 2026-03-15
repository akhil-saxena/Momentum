package com.momentum.app.ui.components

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
            shape = RoundedCornerShape(topStart = Radius.xxl, topEnd = Radius.xxl),
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            content()
        }
    }
}
