package com.momentum.app.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Terms of Service") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(8.dp))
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

            Spacer(Modifier.height(24.dp))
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
