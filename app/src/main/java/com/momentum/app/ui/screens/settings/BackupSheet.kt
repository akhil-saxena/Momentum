package com.momentum.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.ExportUtils
import kotlinx.coroutines.launch

/**
 * Bottom sheet for exporting app data as JSON or CSV files via the system share sheet.
 *
 * @param visible controls sheet visibility
 * @param onDismiss called when the sheet should close
 */
@Composable
fun BackupSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text("Export Data", style = MaterialTheme.typography.titleMedium)

            MomentumOutlinedButton(
                text = "Export JSON",
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db"
                            ).build()
                            val json = ExportUtils.exportJson(db)
                            ExportUtils.shareFile(context, json, "momentum-backup.json")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )

            MomentumOutlinedButton(
                text = "Export CSV",
                onClick = {
                    scope.launch {
                        try {
                            val db = androidx.room.Room.databaseBuilder(
                                context, MomentumDatabase::class.java, "momentum.db"
                            ).build()
                            val csv = ExportUtils.exportCsv(db)
                            ExportUtils.shareFile(context, csv, "momentum-export.csv")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )

            Spacer(Modifier.height(Spacing.lg))
        }
    }
}
