package com.momentum.app.util

import com.momentum.app.data.model.Quote
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides motivational quotes from a curated local collection of 300 quotes.
 * No network dependency — works offline, fast, no API license concerns.
 */
@Singleton
class QuoteRepository @Inject constructor() {

    private var lastQuote: Quote? = null

    /**
     * Returns a random quote, ensuring it differs from the last returned one.
     */
    fun getRandomQuote(): Quote {
        val candidates = LOCAL_QUOTES.filter { it != lastQuote }
        val quote = candidates.random()
        lastQuote = quote
        return quote
    }

    /**
     * Returns a deterministic "quote of the day" based on the current date.
     * Same quote all day, different quote each day.
     */
    suspend fun getDailyQuote(): Quote {
        val dayOfYear = LocalDate.now().dayOfYear
        return LOCAL_QUOTES[dayOfYear % LOCAL_QUOTES.size]
    }
}
