package com.momentum.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File

/**
 * Keeps journal photos as files in the app's private storage. An entry holds only the file
 * name. Photos are copied in at a reduced size, so the journal does not depend on the picture
 * staying in the gallery and does not grow by a full camera image per day.
 *
 * Backups carry the photos inside the backup file; an entry whose photo is missing shows none.
 */
object JournalPhotos {
    private const val FOLDER = "journal"
    private const val MAX_EDGE = 1600

    /** The folder the photos are kept in; backups read from it and restore into it. */
    fun folder(context: Context): File = File(context.filesDir, FOLDER).apply { mkdirs() }

    fun file(context: Context, name: String): File = File(folder(context), name)

    /**
     * Copies the picture at [uri] into the journal folder for [date], scaled so its longer
     * edge is at most [MAX_EDGE] pixels.
     *
     * @return the stored file's name, or null if the picture could not be read.
     */
    fun import(context: Context, uri: Uri, date: String): String? = runCatching {
        val bitmap = decode(context, uri) ?: return null
        val name = "$date-${System.currentTimeMillis()}.jpg"
        file(context, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        name
    }.getOrNull()

    /** Reads a stored photo, sampled down to roughly [maxEdge] pixels; null if it is missing. */
    fun load(context: Context, name: String, maxEdge: Int): Bitmap? = runCatching {
        val file = file(context, name)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdge) sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    fun delete(context: Context, name: String) {
        runCatching { file(context, name).delete() }
    }

    /** Decodes with the picture's rotation applied, scaled to fit [MAX_EDGE]. */
    private fun decode(context: Context, uri: Uri): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_EDGE) {
                    val scale = MAX_EDGE.toFloat() / longest
                    decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)?.let { full ->
                val longest = maxOf(full.width, full.height)
                if (longest <= MAX_EDGE) full else {
                    val scale = MAX_EDGE.toFloat() / longest
                    Bitmap.createScaledBitmap(full, (full.width * scale).toInt(), (full.height * scale).toInt(), true)
                }
            }
        }
}
