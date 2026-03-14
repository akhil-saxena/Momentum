package com.momentum.app.util

import com.momentum.app.data.model.Quote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuoteRepository @Inject constructor() {

    private val fallbackQuotes = listOf(
        Quote("The secret of getting ahead is getting started.", "Mark Twain"),
        Quote("It does not matter how slowly you go as long as you do not stop.", "Confucius"),
        Quote("Small daily improvements over time lead to stunning results.", "Robin Sharma"),
        Quote("Success is the sum of small efforts repeated day in and day out.", "Robert Collier"),
        Quote("The only way to do great work is to love what you do.", "Steve Jobs"),
        Quote("What you do today can improve all your tomorrows.", "Ralph Marston"),
        Quote("Don't watch the clock; do what it does. Keep going.", "Sam Levenson"),
        Quote("A journey of a thousand miles begins with a single step.", "Lao Tzu"),
        Quote("You don't have to be great to start, but you have to start to be great.", "Zig Ziglar"),
        Quote("Discipline is the bridge between goals and accomplishment.", "Jim Rohn"),
        Quote("Focus on being productive instead of busy.", "Tim Ferriss"),
        Quote("The best time to plant a tree was 20 years ago. The second best time is now.", "Chinese Proverb"),
        Quote("Progress is impossible without change.", "George Bernard Shaw"),
        Quote("Dream big. Start small. Act now.", "Robin Sharma"),
        Quote("Motivation gets you going. Habit keeps you growing.", "John C. Maxwell"),
    )

    private var lastQuote: Quote? = null

    fun getRandomQuote(): Quote {
        val candidates = fallbackQuotes.filter { it != lastQuote }
        val quote = candidates.random()
        lastQuote = quote
        return quote
    }

    suspend fun getDailyQuote(): Quote {
        // Try fetching from zenquotes.io with 3s timeout
        val remote = withTimeoutOrNull(3000L) {
            try {
                fetchRemoteQuote()
            } catch (_: Exception) {
                null
            }
        }
        if (remote != null) return remote

        // Fallback: deterministic local quote based on day-of-year
        val dayOfYear = LocalDate.now().dayOfYear
        return fallbackQuotes[dayOfYear % fallbackQuotes.size]
    }

    private suspend fun fetchRemoteQuote(): Quote? = withContext(Dispatchers.IO) {
        val url = URL("https://zenquotes.io/api/today")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 3000
        conn.readTimeout = 3000
        try {
            val response = conn.inputStream.bufferedReader().readText()
            // Response format: [{"q":"quote text","a":"author","h":"html"}]
            val quoteMatch = Regex("\"q\"\\s*:\\s*\"([^\"]+)\"").find(response)
            val authorMatch = Regex("\"a\"\\s*:\\s*\"([^\"]+)\"").find(response)
            if (quoteMatch != null && authorMatch != null) {
                Quote(quoteMatch.groupValues[1], authorMatch.groupValues[1])
            } else null
        } finally {
            conn.disconnect()
        }
    }
}
