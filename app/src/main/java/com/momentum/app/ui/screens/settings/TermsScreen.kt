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
            Text("Terms of Service", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Last updated: March 2026",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TermsSectionText(
                "Acceptance of Terms",
                "By using Momentum, you agree to these terms. If you do not agree, please do not use the app.",
            )
            TermsSectionText(
                "Use of the App",
                "Momentum is a personal productivity app for tracking goals and progress. You may use it for personal, non-commercial purposes.",
            )
            TermsSectionText(
                "Your Data",
                "All data you enter is stored locally on your device. If you choose to enable Google Drive backup, your data is stored in your own Google Drive account. We do not have access to your data.",
            )
            TermsSectionText(
                "No Warranties",
                "The app is provided \"as is\" without warranties of any kind. We do not guarantee uninterrupted or error-free operation.",
            )
            TermsSectionText(
                "Limitation of Liability",
                "We are not liable for any data loss, damages, or issues arising from your use of the app. You are responsible for maintaining backups of your data.",
            )
            TermsSectionText(
                "Changes to Terms",
                "We may update these terms from time to time. Continued use of the app constitutes acceptance of the updated terms.",
            )

            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

@Composable
private fun TermsSectionText(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Text(
        body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
