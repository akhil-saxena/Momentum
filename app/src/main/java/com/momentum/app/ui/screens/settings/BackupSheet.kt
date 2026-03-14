package com.momentum.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.util.ExportUtils
import kotlinx.coroutines.launch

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
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Export Data", style = MaterialTheme.typography.titleMedium)

            OutlinedButton(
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
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text("Export JSON", fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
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
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text("Export CSV", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
