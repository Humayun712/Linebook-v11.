package com.linebook.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Stores extracted books and all reading preferences locally on the device. */
class BookStore(context: Context) {
    private val appContext = context.applicationContext
    private val booksDirectory = File(appContext.filesDir, "books").apply { mkdirs() }
    private val preferences = appContext.getSharedPreferences("linebook_state", Context.MODE_PRIVATE)

    fun saveBook(book: Book) {
        val root = JSONObject()
            .put("id", book.id)
            .put("title", book.title)
            .put("createdAt", book.createdAt)
        val lines = JSONArray()
        book.lines.forEach { line ->
            lines.put(JSONObject().put("text", line.text).put("page", line.page))
        }
        root.put("lines", lines)
        File(booksDirectory, "${book.id}.json").writeText(root.toString(), Charsets.UTF_8)
    }

    fun loadBooks(): List<Book> = booksDirectory.listFiles { file ->
        file.isFile && file.extension.equals("json", ignoreCase = true)
    }?.mapNotNull { file ->
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val linesJson = root.getJSONArray("lines")
            val lines = ArrayList<BookLine>(linesJson.length())
            for (index in 0 until linesJson.length()) {
                val item = linesJson.getJSONObject(index)
                lines += BookLine(
                    text = item.optString("text"),
                    page = item.optInt("page", 1)
                )
            }
            Book(
                id = root.getString("id"),
                title = root.optString("title", "Untitled book"),
                createdAt = root.optLong("createdAt", file.lastModified()),
                lines = lines
            )
        }.getOrNull()
    }?.sortedByDescending { it.createdAt } ?: emptyList()

    /** Removes the imported book, its extracted text, saved position, and likes. */
    fun deleteBook(bookId: String) {
        File(booksDirectory, "$bookId.json").delete()
        preferences.edit()
            .remove("position_$bookId")
            .remove("likes_$bookId")
            .apply()
    }

    fun savePosition(bookId: String, position: Int) {
        preferences.edit().putInt("position_$bookId", position.coerceAtLeast(0)).apply()
    }

    fun getPosition(bookId: String): Int = preferences.getInt("position_$bookId", 0)

    fun getLikedIndices(bookId: String): Set<Int> = preferences
        .getStringSet("likes_$bookId", emptySet())
        .orEmpty()
        .mapNotNull { it.toIntOrNull() }
        .toSet()

    /** Returns true when the line is liked after this call, false when it was unliked. */
    fun toggleLike(bookId: String, lineIndex: Int): Boolean {
        val likes = getLikedIndices(bookId).toMutableSet()
        val nowLiked = if (likes.contains(lineIndex)) {
            likes.remove(lineIndex)
            false
        } else {
            likes.add(lineIndex)
            true
        }
        preferences.edit()
            .putStringSet("likes_$bookId", likes.map { it.toString() }.toSet())
            .apply()
        return nowLiked
    }

    fun loadLikedLines(): List<LikedLine> {
        return loadBooks().flatMap { book ->
            getLikedIndices(book.id)
                .filter { it in book.lines.indices }
                .sorted()
                .map { index -> LikedLine(book, index, book.lines[index]) }
        }.sortedByDescending { it.book.createdAt }
    }

    fun isDarkMode(): Boolean = preferences.getBoolean("dark_mode", false)

    fun setDarkMode(enabled: Boolean) {
        preferences.edit().putBoolean("dark_mode", enabled).apply()
    }

    fun getReaderBackground(): Int = preferences.getInt("reader_background", 0)

    fun setReaderBackground(index: Int) {
        preferences.edit().putInt("reader_background", index.coerceAtLeast(0)).apply()
    }
}
