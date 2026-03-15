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
 * Static screen displaying the Momentum Privacy Policy.
 *
 * @param onBack called to return to the Settings screen
 */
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
            Text(
                "Effective Date: March 15, 2026",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Section(
                "1. Overview",
                "Momentum is designed with privacy at its core. This policy explains how your information is handled when you use the App.",
            )
            Section(
                "2. Data Collection",
                "Momentum does not collect, transmit, or store any personal information on external servers. We do not use analytics, advertising frameworks, crash reporting services, or any form of third-party tracking.",
            )
            Section(
                "3. Local Storage",
                "All data you create — including goals, tasks, progress logs, milestones, and preferences — is stored exclusively on your device in an encrypted local database. This data is not accessible to us or any third party.",
            )
            Section(
                "4. Cloud Sync",
                "If you choose to enable cloud sync via Google Drive, your data is encrypted and uploaded to a folder in your personal Google Drive account. We do not have access to your Google account or the data stored within it. Cloud sync is entirely optional and requires your explicit authorization.",
            )
            Section(
                "5. Third-Party Services",
                "The App does not integrate with advertising networks, analytics platforms, or data brokers. The only third-party service used is Google Drive, and only when you explicitly enable cloud sync.",
            )
            Section(
                "6. Permissions",
                "The App may request the following device permissions:\n\n• Notifications — to deliver daily goal reminders and task due date alerts.\n• Internet — required only for optional Google Drive cloud sync.\n\nThese permissions are used solely for the stated purposes and can be revoked at any time through your device settings.",
            )
            Section(
                "7. Data Retention",
                "Your data persists on your device for as long as you use the App. You may delete all data at any time through Settings. Uninstalling the App removes all locally stored data permanently.",
            )
            Section(
                "8. Children's Privacy",
                "The App is not directed at children under 13. We do not knowingly collect information from children.",
            )
            Section(
                "9. Changes to This Policy",
                "We may update this policy periodically. Changes will be reflected within the App with an updated effective date. Continued use of the App constitutes acceptance of the revised policy.",
            )
            Section(
                "10. Contact",
                "For questions or concerns regarding this privacy policy, please contact us at saxena.akhil42@gmail.com.",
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
