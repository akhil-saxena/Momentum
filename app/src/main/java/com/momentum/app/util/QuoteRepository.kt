package com.momentum.app.util

import android.content.Context
import com.momentum.app.data.model.Quote
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides motivational quotes. Persists the current quote to SharedPreferences
 * so the app and widget always show the same quote.
 */
@Singleton
class QuoteRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs = context.getSharedPreferences("momentum_quotes", Context.MODE_PRIVATE)
    private var lastQuote: Quote? = null

    /**
     * Returns the current persisted quote, or a daily default if none set.
     */
    suspend fun getDailyQuote(): Quote {
        val savedText = prefs.getString("current_quote_text", null)
        val savedAuthor = prefs.getString("current_quote_author", null)
        val savedDate = prefs.getString("current_quote_date", null)
        val today = LocalDate.now().toString()

        // If we have a saved quote for today, use it
        if (savedText != null && savedAuthor != null && savedDate == today) {
            return Quote(savedText, savedAuthor)
        }

        // Otherwise generate a deterministic daily quote and persist it
        val dayOfYear = LocalDate.now().dayOfYear
        val quote = LOCAL_QUOTES[dayOfYear % LOCAL_QUOTES.size]
        persistQuote(quote)
        return quote
    }

    /**
     * Returns a random quote (different from last), persists it for app + widget sync.
     */
    fun getRandomQuote(): Quote {
        val candidates = LOCAL_QUOTES.filter { it != lastQuote }
        val quote = candidates.random()
        lastQuote = quote
        persistQuote(quote)
        return quote
    }

    private fun persistQuote(quote: Quote) {
        prefs.edit()
            .putString("current_quote_text", quote.text)
            .putString("current_quote_author", quote.author)
            .putString("current_quote_date", LocalDate.now().toString())
            .apply()
    }

    companion object {
        /** Read the persisted quote from any process (including widget). */
        fun readPersistedQuote(context: Context): Quote? {
            val prefs = context.getSharedPreferences("momentum_quotes", Context.MODE_PRIVATE)
            val text = prefs.getString("current_quote_text", null) ?: return null
            val author = prefs.getString("current_quote_author", null) ?: return null
            return Quote(text, author)
        }
    }
}
