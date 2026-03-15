package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.momentumTopAppBarColors

/**
 * Static screen displaying the Momentum Terms of Service.
 *
 * @param onBack called to return to the Settings screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = { Text("Terms of Service") },
                navigationIcon = {
                    MomentumIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back",
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.lg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Spacer(Modifier.height(Spacing.sm))
            Text(
                "Effective Date: March 15, 2026",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Section(
                "1. Agreement",
                "By downloading, installing, or using Momentum (\"the App\"), you agree to be bound by these Terms of Service. If you do not agree to these terms, you must not use the App.",
            )
            Section(
                "2. License",
                "We grant you a limited, non-exclusive, non-transferable, revocable license to use the App for personal, non-commercial purposes on devices you own or control.",
            )
            Section(
                "3. User Data",
                "All data you create within the App is stored locally on your device. If you enable cloud sync, your data is transmitted to and stored in your personal Google Drive account. We do not access, collect, or retain any of your data on our servers.",
            )
            Section(
                "4. Acceptable Use",
                "You agree to use the App in compliance with all applicable laws. You may not reverse-engineer, decompile, or disassemble the App, or use it to develop competing products.",
            )
            Section(
                "5. Disclaimer of Warranties",
                "The App is provided on an \"as-is\" and \"as-available\" basis. We make no representations or warranties of any kind, express or implied, regarding the App's reliability, accuracy, availability, or fitness for a particular purpose.",
            )
            Section(
                "6. Limitation of Liability",
                "To the fullest extent permitted by law, we shall not be liable for any indirect, incidental, special, consequential, or punitive damages, including but not limited to loss of data, arising from your use of the App.",
            )
            Section(
                "7. Modifications",
                "We reserve the right to modify these terms at any time. Updated terms will be made available within the App. Your continued use of the App following any changes constitutes acceptance of the revised terms.",
            )
            Section(
                "8. Termination",
                "We may suspend or terminate your access to the App at any time, without notice, for conduct that we believe violates these terms or is harmful to other users or the App.",
            )

            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

@Composable
private fun Section(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(
        body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
