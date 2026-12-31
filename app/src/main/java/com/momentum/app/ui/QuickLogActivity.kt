package com.momentum.app.ui

import com.momentum.app.ui.theme.accentFill
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.screens.goals.SmartLogModal
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.theme.MomentumTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Lightweight activity launched by the home screen widget's "+" button.
 *
 * Slides up the same sheet as the app itself, over the home screen, where the user can quickly log progress for
 * a specific goal (identified by the `goal_id` intent extra) without
 * navigating through the full app. After logging, it broadcasts a
 * widget-refresh intent so the widget updates immediately.
 */
@AndroidEntryPoint
class QuickLogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val goalId = intent.getStringExtra("goal_id") ?: run { finish(); return }

        setContent {
            MomentumTheme {
                QuickLogSheet(
                    goalId = goalId,
                    onDismiss = { finish() },
                    onLogged = { success ->
                        if (success) {
                            Toast.makeText(this, "Logged", Toast.LENGTH_SHORT).show()
                            // Explicit package: implicit broadcasts to manifest receivers are
                            // blocked on API 26+, so without this the widgets never refresh.
                            sendBroadcast(
                                Intent("com.momentum.goals.WIDGET_REFRESH").setPackage(packageName),
                            )
                        } else {
                            Toast.makeText(this, "That goal is no longer here", Toast.LENGTH_SHORT).show()
                        }
                        finish()
                    },
                )
            }
        }
    }
}

/**
 * The app's own log sheet, for one goal.
 *
 * @param goalId the ID of the goal to log progress for
 * @param onDismiss callback invoked when the sheet is dismissed without logging
 * @param onLogged callback invoked once the log is saved, or could not be
 * @param viewModel the ViewModel that loads goal info and persists the log
 */
@Composable
private fun QuickLogSheet(
    goalId: String,
    onDismiss: () -> Unit,
    onLogged: (Boolean) -> Unit,
    viewModel: QuickLogViewModel = hiltViewModel(
        creationCallback = { factory: QuickLogViewModel.Factory ->
            factory.create(goalId)
        }
    ),
) {
    val goalName by viewModel.goalName.collectAsState()
    val unit by viewModel.unit.collectAsState()
    val color by viewModel.color.collectAsState()
    var submitted by remember { mutableStateOf(false) }

    SmartLogModal(
        visible = !submitted,
        // The sheet closes itself after a submit too. The activity must outlive the write, or
        // the log would be dropped with it, so then it finishes from [onLogged] instead.
        onDismiss = { if (!submitted) onDismiss() },
        onSubmit = { amount, note ->
            submitted = true
            viewModel.log(amount, note, onLogged)
        },
        unit = unit,
        projectName = goalName,
        required = 0.0,
        logged = 0.0,
        accentColor = parseHexColor(color) ?: MaterialTheme.colorScheme.accentFill,
        showGoal = goalName.isNotEmpty(),
    )
}
