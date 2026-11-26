package com.example.myapp.books.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookScreen(bookId: Long?, onClose: () -> Unit) {
    val viewModel = viewModel<BookViewModel>(factory = BookViewModel.Factory(bookId))
    val state = viewModel.uiState
    val form = viewModel.form
    val busy = state.isSaving || state.isDeleting
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.isDone) {
        if (state.isDone) onClose()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (state.isNew) R.string.new_book else R.string.book)) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!state.isNew && !state.isLoading) {
                        IconButton(onClick = { confirmDelete = true }, enabled = !busy) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                        }
                    }
                    TextButton(
                        onClick = viewModel::save,
                        enabled = !busy && !state.isLoading && state.loadError == null
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Save")
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize(), contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            state.loadError != null -> Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Could not load this book", style = MaterialTheme.typography.titleMedium)
                Text(state.loadError, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onClose) { Text("Back to the list") }
            }

            else -> Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                state.notice?.let { Message(it, isError = false, onDismiss = viewModel::dismissNotice) }
                state.error?.let { Message(it, isError = true) }

                val enabled = !busy
                val change = viewModel::onFormChange
                FormField("Title *", form.title, state.fieldErrors["title"], enabled) { change(form.copy(title = it)) }
                FormField("Author *", form.author, state.fieldErrors["author"], enabled) { change(form.copy(author = it)) }
                FormField("Genre", form.genre, state.fieldErrors["genre"], enabled, placeholder = "e.g. Sci-Fi") {
                    change(form.copy(genre = it))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormField(
                        "Year", form.year, state.fieldErrors["year"], enabled,
                        number = true, modifier = Modifier.weight(1f)
                    ) { change(form.copy(year = it.filter(Char::isDigit).take(4))) }
                    FormField(
                        "Pages", form.pages, state.fieldErrors["pages"], enabled,
                        number = true, modifier = Modifier.weight(1f)
                    ) { change(form.copy(pages = it.filter(Char::isDigit).take(6))) }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("I've read it", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (form.read) "Finished" else "Not finished yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = form.read, onCheckedChange = { change(form.copy(read = it)) }, enabled = enabled)
                }

                Column {
                    Text("Rating", style = MaterialTheme.typography.bodyLarge)
                    RatingBar(form.rating, enabled) { change(form.copy(rating = it)) }
                    state.fieldErrors["rating"]?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                OutlinedTextField(
                    label = { Text("Notes") },
                    value = form.notes,
                    onValueChange = { change(form.copy(notes = it)) },
                    enabled = enabled,
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this book?") },
            text = { Text("\"${form.title}\" will be removed from your list.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    error: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    number: Boolean = false,
    placeholder: String? = null,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        label = { Text(label) },
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (number) KeyboardType.Number else KeyboardType.Text,
            capitalization = if (number) KeyboardCapitalization.None else KeyboardCapitalization.Words,
            imeAction = ImeAction.Next
        ),
        modifier = modifier
    )
}

@Composable
private fun RatingBar(rating: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (star in 1..5) {
            IconButton(
                // tapping the current rating again clears it
                onClick = { onChange(if (star == rating) 0 else star) },
                enabled = enabled
            ) {
                Icon(
                    if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "$star stars",
                    tint = if (star <= rating) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Text(
            if (rating == 0) "Not rated" else "$rating / 5",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Message(text: String, isError: Boolean, onDismiss: (() -> Unit)? = null) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer,
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (onDismiss != null) TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}
