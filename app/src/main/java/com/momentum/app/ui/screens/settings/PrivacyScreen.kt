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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = { Text("Privacy Policy") },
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
            Text("Privacy Policy", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Last updated: March 2026",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            PrivacySectionText(
                "No Data Collection",
                "Momentum does not collect, transmit, or store any personal data on external servers. We do not use analytics, crash reporting, or any third-party tracking services.",
            )
            PrivacySectionText(
                "Local Storage",
                "All your data — goals, tasks, logs, and settings — is stored locally on your device using an on-device database. This data never leaves your device unless you explicitly choose to export or back it up.",
            )
            PrivacySectionText(
                "Google Drive Backup",
                "If you choose to enable Google Drive backup, your data is uploaded to your own Google Drive account. We do not have access to your Google Drive or any data stored there. This feature requires your explicit consent.",
            )
            PrivacySectionText(
                "No Third-Party Sharing",
                "We do not share your data with any third parties. There are no ads, no partnerships, and no data brokers involved.",
            )
            PrivacySectionText(
                "Permissions",
                "Momentum may request the following permissions: notifications (to send daily reminders) and internet access (for optional Google Drive backup). These permissions are used solely for the stated purposes.",
            )
            PrivacySectionText(
                "Changes to This Policy",
                "We may update this privacy policy from time to time. Any changes will be reflected in the app. Continued use of the app constitutes acceptance of the updated policy.",
            )
            PrivacySectionText(
                "Contact",
                "If you have questions about this privacy policy, please reach out via the app's support channels.",
            )

            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

@Composable
private fun PrivacySectionText(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Text(
        body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
