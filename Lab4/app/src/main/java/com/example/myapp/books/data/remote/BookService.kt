package com.example.myapp.books.data.remote

import com.example.myapp.books.data.Book
import com.example.myapp.books.data.BookPage
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** REST API of the books server. The JWT is added by [com.example.myapp.core.data.remote.TokenInterceptor]. */
interface BookService {
    @GET("/api/books")
    suspend fun find(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 200,
    ): BookPage

    @GET("/api/books/{id}")
    suspend fun read(@Path("id") id: Long): Book

    @POST("/api/books")
    suspend fun create(@Body book: Book): Book

    @PUT("/api/books/{id}")
    suspend fun update(@Path("id") id: Long, @Body book: Book): Book

    @DELETE("/api/books/{id}")
    suspend fun delete(@Path("id") id: Long): Response<Unit>
}
