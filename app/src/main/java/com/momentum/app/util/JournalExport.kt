package com.momentum.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.momentum.app.R
import com.momentum.app.data.model.JournalEntryEntity
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Writes the journal out as something to keep or print: plain text, or a PDF with the
 * photos in it. Unlike a backup, an export is for reading and cannot be restored.
 */
object JournalExport {
    private val MOODS = mapOf(1 to "Rough", 2 to "Low", 3 to "Okay", 4 to "Good", 5 to "Great")
    private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())

    /** "Tuesday, 29 December 2026 · Good"; an unreadable date is shown as stored. */
    internal fun heading(entry: JournalEntryEntity): String {
        val day = runCatching { LocalDate.parse(entry.date).format(DAY) }.getOrDefault(entry.date)
        return listOfNotNull(day, MOODS[entry.mood], entry.place?.takeIf { it.isNotBlank() }).joinToString(" \u00B7 ")
    }

    /** Oldest first, the order a journal is read in. */
    internal fun ordered(entries: List<JournalEntryEntity>) = entries.sortedBy { it.date }

    /**
     * The whole journal as plain text: a title, then each day under its date and mood. A
     * day's photo is noted in words, since text cannot carry it.
     */
    fun toText(entries: List<JournalEntryEntity>): String = buildString {
        val all = ordered(entries)
        append("Journal\n")
        append(if (all.size == 1) "1 entry" else "${all.size} entries")
        append("\n")
        all.forEach { entry ->
            append("\n").append(heading(entry)).append("\n")
            if (entry.body.isNotBlank()) append(entry.body.trim()).append("\n")
            TagList.parse(entry.tags).takeIf { it.isNotEmpty() }?.let { tags -> append(tags.joinToString(" ") { "#$it" }).append("\n") }
            val photos = PhotoList.parse(entry.photo).size
            if (photos == 1) append("[Photo]\n") else if (photos > 1) append("[$photos photos]\n")
        }
    }

    // A4 at 72 points to the inch, with a comfortable margin.
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 56f
    private const val PHOTO_MAX_H = 240f

    /** Writes the journal to [file] as a PDF, one entry after another, photos included. */
    fun writePdf(context: Context, entries: List<JournalEntryEntity>, file: File) {
        val face = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull() ?: Typeface.DEFAULT
        val title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(face, Typeface.BOLD); textSize = 22f; color = 0xFF172E42.toInt() }
        val head = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(face, Typeface.BOLD); textSize = 12f; color = 0xFF172E42.toInt() }
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = 11f; color = 0xFF2B3A44.toInt() }
        val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = 9f; color = 0xFF7B8A93.toInt() }
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val width = (PAGE_W - 2 * MARGIN).toInt()
        val bottom = PAGE_H - MARGIN

        fun layout(text: String, paint: TextPaint): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.25f).build()

        val pdf = PdfDocument()
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var y = MARGIN

        fun newPage() {
            page?.let { pdf.finishPage(it) }
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            y = MARGIN
            page!!.canvas.drawText(pageNumber.toString(), PAGE_W - MARGIN - 8f, PAGE_H - 28f, small)
        }

        /** Draws wrapped text, carrying on to a new page line by line when it runs out of room. */
        fun draw(text: String, paint: TextPaint, gapAfter: Float) {
            val block = layout(text, paint)
            var line = 0
            while (line < block.lineCount) {
                var last = line
                val top = block.getLineTop(line)
                while (last + 1 < block.lineCount && y + (block.getLineBottom(last + 1) - top) <= bottom) last++
                if (y + (block.getLineBottom(line) - top) > bottom) {
                    newPage()
                    continue
                }
                val canvas = page!!.canvas
                canvas.save()
                canvas.translate(MARGIN, y - top)
                canvas.clipRect(0, top, width, block.getLineBottom(last))
                block.draw(canvas)
                canvas.restore()
                y += block.getLineBottom(last) - top
                line = last + 1
            }
            y += gapAfter
        }

        fun drawPhoto(bitmap: Bitmap) {
            val scale = minOf(width / bitmap.width.toFloat(), PHOTO_MAX_H / bitmap.height)
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            if (y + h > bottom) newPage()
            page!!.canvas.drawBitmap(bitmap, null, RectF(MARGIN, y, MARGIN + w, y + h), bitmapPaint)
            y += h + 10f
        }

        val all = ordered(entries)
        newPage()
        draw("Journal", title, 2f)
        draw(if (all.size == 1) "1 entry" else "${all.size} entries", small, 18f)
        all.forEach { entry ->
            // Keep a day's heading with at least a little of what follows it.
            if (y + 48f > bottom) newPage()
            draw(heading(entry), head, 4f)
            if (entry.body.isNotBlank()) draw(entry.body.trim(), body, 8f)
            PhotoList.parse(entry.photo).forEach { name -> JournalPhotos.load(context, name, 1200)?.let { drawPhoto(it) } }
            y += 10f
        }
        page?.let { pdf.finishPage(it) }
        file.outputStream().use { pdf.writeTo(it) }
        pdf.close()
    }

    /** Offers a finished export to other apps through the share sheet. */
    fun share(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Export journal"))
    }
}
