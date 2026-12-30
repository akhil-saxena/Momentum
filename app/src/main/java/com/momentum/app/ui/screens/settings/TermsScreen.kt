package com.momentum.app.ui.screens.settings

import androidx.compose.runtime.Composable

/** The terms of use, kept short and in plain words. */
@Composable
fun TermsScreen(onBack: () -> Unit) {
    LegalPage(
        title = "Terms of Service",
        updated = "Last updated: December 30, 2026",
        sections = listOf(
            "Using Momentum" to
                "By using Momentum you agree to these terms. If you do not agree, please do not use " +
                "the app. You may use it on any device you own or control, in line with the law where " +
                "you live.",
            "Your content" to
                "What you write in the app is yours. It is stored on your phone, and in your own " +
                "Google Drive if you turn on Drive backup. We do not hold a copy.",
            "Backups are your responsibility" to
                "Because your content lives only on your phone, it is lost if the phone is lost, reset " +
                "or the app is uninstalled. Save a backup from Settings if you want to keep it.",
            "No warranty" to
                "The app is provided as it is, without warranties of any kind. We try to keep it " +
                "reliable, but cannot promise it will always work or be free of mistakes.",
            "Liability" to
                "As far as the law allows, we are not liable for indirect or consequential loss arising " +
                "from use of the app, including loss of data.",
            "Changes" to
                "These terms may change as the app does. The date at the top shows the latest version, " +
                "and continuing to use the app means you accept it.",
            "Contact" to
                "Questions about these terms: $FEEDBACK_EMAIL",
        ),
        onBack = onBack,
    )
}
