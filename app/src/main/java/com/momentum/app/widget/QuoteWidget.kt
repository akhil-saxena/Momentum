package com.momentum.app.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.material3.GlanceTheme
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.momentum.app.MainActivity
import com.momentum.app.data.model.Quote
import com.momentum.app.util.QuoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Home screen widget (4x1) that displays a daily motivational quote.
 *
 * Uses [QuoteRepository] to fetch the quote of the day (with network fallback).
 * Tapping opens [MainActivity].
 */
class QuoteWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val quote = withContext(Dispatchers.IO) { loadQuote() }

        provideContent {
            GlanceTheme {
                Content(quote)
            }
        }
    }

    private suspend fun loadQuote(): Quote {
        try {
            return QuoteRepository().getDailyQuote()
        } catch (e: Exception) {
            Log.e("QuoteWidget", "Failed to load quote", e)
            return Quote("Keep going.", "Momentum")
        }
    }
}

@Composable
private fun Content(quote: Quote) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(12.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "\u201C${quote.text}\u201D",
            style = TextStyle(
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp,
                color = GlanceTheme.colors.onSurface,
            ),
            maxLines = 3,
        )

        Spacer(GlanceModifier.height(4.dp))

        Text(
            text = "\u2014 ${quote.author}",
            style = TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = GlanceTheme.colors.onSurfaceVariant,
            ),
        )
    }
}

/** Broadcast receiver for [QuoteWidget]. */
class QuoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuoteWidget()
}
