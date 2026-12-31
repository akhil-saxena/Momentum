package com.momentum.app.ui.screens.settings

import com.momentum.app.ui.animation.fadingEdges
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.theme.readingWidth
import com.momentum.app.ui.theme.Spacing

/**
 * The privacy policy, in the same words as the published one in
 * store-listing/privacy-policy.md. Change both together.
 */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    LegalPage(
        title = "Privacy Policy",
        updated = "Last updated: December 30, 2026",
        sections = listOf(
            "In short" to
                "Everything you write in Momentum stays on your phone. We run no servers that hold it, " +
                "we never see it, and we never sell information about you.",
            "What stays on your phone" to
                "Your goals, progress logs and milestones, tasks and checklists, habits and check-ins, " +
                "notes, journal entries with their moods, tags, places and photos, and your settings.\n\n" +
                "A photo you add to a journal entry or a note is copied into the app's private storage. The app " +
                "does not read the rest of your photo library; you pick one picture at a time through " +
                "your phone's own photo picker.",
            "Backups you start yourself" to
                "You can save a backup file, or export the journal as a PDF or text file, and keep or " +
                "send it wherever you like.\n\n" +
                "If you connect Google Drive, a backup file is saved to your own Drive account. We " +
                "cannot see or open it. You choose whether backups include your photos. You can disconnect, or delete the backups from your Drive, at " +
                "any time.",
            "Places in the journal" to
                "You can add where a journal entry was written. You can type the place, or tap to use " +
                "your area or your exact place. Only then does the app ask your phone for its location, " +
                "approximate or precise as you chose, and your phone's own service turns it into a place " +
                "name: a neighbourhood and town, or a street as well. The app keeps only that name, on " +
                "your phone. It does not store your position, does not follow your location, and never " +
                "sends it to us.",
            "Journal lock" to
                "The lock is checked by your phone. The app only learns whether it passed, and never " +
                "sees or stores your fingerprint, face, PIN or password.",
            "Reminders" to
                "Reminders are scheduled on your phone. Nothing in a notification is sent to us.",
            "Analytics" to
                "The app uses Google Firebase Analytics to understand in general terms how it is used, " +
                "such as which screens are opened. This covers anonymous usage events, diagnostics and " +
                "device identifiers, handled by Google under its own privacy policy. It never includes " +
                "anything you write, and never your photos. The app shows no ads and does not use your " +
                "advertising ID.",
            "What we do not collect" to
                "Your name, email address or phone number. The content of your goals, tasks, habits, " +
                "notes or journal. Your photos, your location, contacts or files. Biometric, financial or " +
                "health information.",
            "Your choices" to
                "Delete everything at any time from Settings, or by uninstalling the app. Save a backup " +
                "whenever you like. Turn reminders, Drive backup and the journal lock on or off as you " +
                "wish.",
            "Children" to
                "Momentum does not knowingly collect data from children under 13.",
            "Changes" to
                "If this policy changes, the date at the top changes with it.",
            "Contact" to
                "Questions about this policy: $FEEDBACK_EMAIL",
        ),
        onBack = onBack,
    )
}

/** A plain page of headed paragraphs, shared by the privacy policy and the terms. */
@Composable
internal fun LegalPage(
    title: String,
    updated: String,
    sections: List<Pair<String, String>>,
    onBack: () -> Unit,
) {
    Scaffold(topBar = { MomentumTopBar(title = title, onBack = onBack) }) { padding ->
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .fadingEdges(scroll)
                .verticalScroll(scroll)
                .readingWidth()
                .padding(horizontal = Spacing.screen),
        ) {
            Spacer(Modifier.height(Spacing.sm))
            Text(
                updated,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            sections.forEach { (heading, body) ->
                Spacer(Modifier.height(Spacing.lg))
                Text(heading, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}
