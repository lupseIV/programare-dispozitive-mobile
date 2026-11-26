package com.example.myapp.books.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A book, as stored by the server (backend/store.go) and cached locally by Room. */
@Entity(tableName = "books")
data class Book(
    @PrimaryKey val id: Long = 0,
    val title: String = "",
    val author: String = "",
    val genre: String = "",
    val year: Int = 0,
    val pages: Int = 0,
    val read: Boolean = false,
    val rating: Int = 0,          // 0 = not rated, 1..5
    val notes: String = "",
    val photo: String = "",       // file name under /uploads/, set by the web client of lab 3
    val lat: Double? = null,
    val lng: Double? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val version: Int = 0,         // sent back on update; a stale version gets 409 Conflict
)

/** One page of GET /api/books */
data class BookPage(
    val items: List<Book>,
    val total: Int,
    val page: Int,
    val size: Int,
)
