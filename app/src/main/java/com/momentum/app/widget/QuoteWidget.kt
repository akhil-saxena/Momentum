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
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.momentum.app.MainActivity
import com.momentum.app.R
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import com.momentum.app.data.model.Quote
import com.momentum.app.util.QuoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuoteWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val quote = withContext(Dispatchers.IO) { loadQuote(context) }
        provideContent {
            Content(quote)
        }
    }

    private fun loadQuote(context: Context): Quote {
        // Read persisted quote (same as app)
        return QuoteRepository.readPersistedQuote(context) ?: Quote("A little each day adds up.", "Momentum")
    }
}

// Same values as widget_text_primary / widget_text_secondary in res/values and values-night.
private val QuoteText = ColorProvider(day = Color(0xFF172E42), night = Color(0xFFEAF2EC))
private val QuoteAuthor = ColorProvider(day = Color(0xFF5B6B74), night = Color(0xFFA9B8BC))

@Composable
private fun Content(quote: Quote) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(R.color.widget_bg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "\u201C${quote.text}\u201D",
            style = TextStyle(
                fontStyle = FontStyle.Italic,
                fontSize = 13.sp,
                color = QuoteText,
            ),
            maxLines = 3,
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = "\u2014 ${quote.author}",
            style = TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = QuoteAuthor,
            ),
        )
    }
}

class QuoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuoteWidget()
}
