package com.momentum.app.util

/**
 * A journal entry keeps its photos as file names joined by commas in one column. File names
 * are made by the app and never contain a comma.
 */
object PhotoList {
    fun parse(field: String?): List<String> =
        field?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    /** Null for no photos, so an entry without any stores nothing. */
    fun format(names: List<String>): String? = names.filter { it.isNotBlank() }.joinToString(",").ifEmpty { null }
}

/** Tags are kept the same way: lower-case words joined by commas, without the hash. */
object TagList {
    fun parse(field: String?): List<String> =
        field?.split(',')?.map { clean(it) }?.filter { it.isNotEmpty() }?.distinct().orEmpty()

    fun format(tags: List<String>): String? = tags.map { clean(it) }.filter { it.isNotEmpty() }.distinct().joinToString(",").ifEmpty { null }

    /** A tag as stored: no hash, no commas, no spaces at the ends, lower case. */
    fun clean(tag: String): String = tag.trim().trimStart('#').replace(",", " ").trim().lowercase()
}
