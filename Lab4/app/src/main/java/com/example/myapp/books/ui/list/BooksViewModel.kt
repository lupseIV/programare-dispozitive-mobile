package com.example.myapp.books.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapp.MyApplication
import com.example.myapp.books.data.Book
import com.example.myapp.books.data.BookRepository
import com.example.myapp.core.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BooksUiState(
    val books: List<Book> = emptyList(),
    val isLoaded: Boolean = false,      // the local cache has been read at least once
    val isRefreshing: Boolean = false,
    val refreshError: String? = null,   // shown above the (cached) list
)

class BooksViewModel(private val bookRepository: BookRepository) : ViewModel() {
    private val refreshState = MutableStateFlow(BooksUiState(isRefreshing = true))

    val uiState: StateFlow<BooksUiState> =
        combine(bookRepository.bookStream, refreshState) { books, refresh ->
            refresh.copy(books = books, isLoaded = true)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BooksUiState())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            refreshState.value = refreshState.value.copy(isRefreshing = true, refreshError = null)
            val error = runCatching { bookRepository.refresh() }.exceptionOrNull()
            refreshState.value = BooksUiState(isRefreshing = false, refreshError = error?.userMessage())
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app =
                    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication)
                BooksViewModel(app.container.bookRepository)
            }
        }
    }
}
