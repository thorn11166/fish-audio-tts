package com.example.fishaudiotts.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.fishaudiotts.ui.components.EmptyState
import com.example.fishaudiotts.ui.components.VoicePreviewCard
import com.example.fishaudiotts.util.FileLogger
import com.example.fishaudiotts.viewmodel.SharedViewModel

/**
 * Voice Discovery Screen - Browse and search Fish Audio voices
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceDiscoveryScreen(
    viewModel: SharedViewModel,
    onNavigateBack: () -> Unit,
    onAddToFavorites: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val logger = remember { FileLogger.getInstance(context) }
    val keyboardController = LocalSoftwareKeyboardController.current
    var searchQuery by remember { mutableStateOf("") }
    var addedVoiceMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val currentlyPlayingVoiceId by viewModel.currentlyPlayingVoiceId.collectAsState()
    val favoriteVoices by viewModel.favoriteVoices.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isApiConfigured by viewModel.isApiConfigured.collectAsState()

    // Get set of favorite voice IDs for quick lookup
    val favoriteVoiceIds = remember(favoriteVoices) {
        favoriteVoices.map { it.id }.toSet()
    }

    // Load voices on first launch (only if API is configured)
    LaunchedEffect(Unit) {
        logger.d("VoiceDiscoveryScreen", "Screen launched, isApiConfigured: $isApiConfigured")
        if (isApiConfigured) {
            viewModel.searchVoices("")
        }
    }

    LaunchedEffect(addedVoiceMessage) {
        addedVoiceMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            addedVoiceMessage = null
        }
    }

    val performSearch = {
        keyboardController?.hide()
        if (isApiConfigured) {
            logger.d("VoiceDiscoveryScreen", "Searching for: '$searchQuery'")
            viewModel.searchVoices(searchQuery)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Discover voices") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search voices") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                performSearch()
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    enabled = isApiConfigured,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                    singleLine = true
                )

                val statusText = when {
                    !isApiConfigured -> "API key required. Add your key in Settings."
                    isSearching -> "Searching…"
                    else -> "${searchResults.size} voice${if (searchResults.size != 1) "s" else ""} found"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!isApiConfigured) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp)
                )

                errorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp, start = 8.dp)
                    )
                }
            }

            if (isSearching) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            // Voice list
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isSearching && searchResults.isEmpty() && isApiConfigured) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.Search,
                            title = "No voices found",
                            subtitle = "Try a different search."
                        )
                    }
                }
                items(searchResults, key = { it.id }) { voice ->
                    val isFavorite = favoriteVoiceIds.contains(voice.id)
                    VoicePreviewCard(
                        voiceName = voice.name,
                        description = voice.description ?: "No description",
                        onPlay = { viewModel.playVoicePreview(voice.id) },
                        onFavorite = {
                            if (!isFavorite) {
                                onAddToFavorites(voice.id, voice.name, voice.description ?: "")
                                addedVoiceMessage = "Added ${voice.name} to favorites"
                            }
                        },
                        isPlaying = currentlyPlayingVoiceId == voice.id,
                        isFavorite = isFavorite
                    )
                }
            }
        }
    }
}
