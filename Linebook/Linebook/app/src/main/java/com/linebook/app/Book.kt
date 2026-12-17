package com.linebook.app

data class BookLine(
    val text: String,
    val page: Int
)

data class Book(
    val id: String,
    val title: String,
    val createdAt: Long,
    val lines: List<BookLine>
)

data class LikedLine(
    val book: Book,
    val lineIndex: Int,
    val line: BookLine
)
