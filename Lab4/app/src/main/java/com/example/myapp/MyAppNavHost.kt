package com.example.myapp

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.myapp.auth.LoginScreen
import com.example.myapp.books.ui.edit.BookScreen
import com.example.myapp.books.ui.list.BooksScreen

const val authRoute = "auth"
const val booksRoute = "books"
const val newBookRoute = "book-new"
const val bookRoute = "book/{id}"

@Composable
fun MyAppNavHost() {
    val myAppViewModel = viewModel<MyAppViewModel>(factory = MyAppViewModel.Factory)
    val session by myAppViewModel.session.collectAsStateWithLifecycle()

    val current = session
    if (current == null) {
        // still reading the saved token: avoids flashing the login page when already logged in
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val navController = rememberNavController()
    val startDestination = remember { if (current.isLoggedIn) booksRoute else authRoute }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(authRoute) {
            LoginScreen()
        }
        composable(booksRoute) {
            BooksScreen(
                username = current.username,
                onBookClick = { id -> navController.navigate("book/$id") },
                onAddBook = { navController.navigate(newBookRoute) },
                onLogout = { myAppViewModel.logout() },
            )
        }
        composable(
            route = bookRoute,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) {
            BookScreen(bookId = it.arguments?.getLong("id"), onClose = { navController.popBackStack() })
        }
        composable(newBookRoute) {
            BookScreen(bookId = null, onClose = { navController.popBackStack() })
        }
    }

    // logging in or out (or the server rejecting the JWT) switches between the two parts of the app
    LaunchedEffect(current.isLoggedIn) {
        val onAuth = navController.currentDestination?.route == authRoute
        if (current.isLoggedIn == onAuth) {
            val target = if (current.isLoggedIn) booksRoute else authRoute
            Log.d("MyAppNavHost", "navigate to $target")
            navController.navigate(target) { popUpTo(0) { inclusive = true } }
        }
    }
}
