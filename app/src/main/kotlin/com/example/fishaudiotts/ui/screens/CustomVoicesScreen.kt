package com.example.fishaudiotts.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fishaudiotts.data.db.VoiceEntity
import com.example.fishaudiotts.ui.components.AppCard
import com.example.fishaudiotts.ui.components.EmptyState
import com.example.fishaudiotts.util.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Custom Voices Screen - Manage favorite voices
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomVoicesScreen(
    voices: Flow<List<VoiceEntity>> = flowOf(emptyList()),
    defaultVoiceId: String? = null,
    currentlyPlayingVoiceId: String? = null,
    onNavigateBack: () -> Unit = {},
    onSetDefault: (String) -> Unit = {},
    onRemoveVoice: (String) -> Unit = {},
    onAddVoiceById: (String, String) -> Unit = { _, _ -> },
    onPlayVoice: (String) -> Unit = {},
    onStopVoice: () -> Unit = {}
) {
    val voiceList by voices.collectAsState(initial = emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    var newVoiceId by remember { mutableStateOf("") }
    var newVoiceNickname by remember { mutableStateOf("") }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add voice by ID") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Paste a voice ID from fish.audio and give it a nickname.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newVoiceId,
                        onValueChange = { newVoiceId = it },
                        label = { Text("Voice ID") },
                        placeholder = { Text("Paste voice ID") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newVoiceNickname,
                        onValueChange = { newVoiceNickname = it },
                        label = { Text("Nickname (optional)") },
                        placeholder = { Text("My custom voice") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newVoiceId.isNotBlank()) {
                            onAddVoiceById(
                                newVoiceId.trim(),
                                newVoiceNickname.trim().ifEmpty { "Custom Voice" }
                            )
                            newVoiceId = ""
                            newVoiceNickname = ""
                            showAddDialog = false
                        }
                    },
                    enabled = newVoiceId.isNotBlank()
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My voices") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (voiceList.size < Constants.MAX_FAVORITE_VOICES) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add voice"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Text(
                text = "${voiceList.size} of ${Constants.MAX_FAVORITE_VOICES} favorites saved",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            if (voiceList.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = "No favorite voices yet",
                    subtitle = "Find voices in Discover, or tap + to add one by its ID.",
                    modifier = Modifier.padding(top = 32.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(voiceList, key = { it.id }) { voice ->
                        val isPlaying = currentlyPlayingVoiceId == voice.referenceId
                        VoiceListItem(
                            voice = voice,
                            isDefault = voice.id == defaultVoiceId || voice.isDefault,
                            isPlaying = isPlaying,
                            onSetDefault = { onSetDefault(voice.id) },
                            onRemove = { onRemoveVoice(voice.id) },
                            onPlay = {
                                if (isPlaying) onStopVoice() else onPlayVoice(voice.referenceId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceListItem(
    voice: VoiceEntity,
    isDefault: Boolean,
    isPlaying: Boolean = false,
    onSetDefault: () -> Unit,
    onRemove: () -> Unit,
    onPlay: () -> Unit
) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = voice.nickname,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isDefault) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "Default",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = voice.referenceId,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (voice.emotion.isNotEmpty()) {
                    Text(
                        text = voice.emotion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(onClick = onPlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Stop preview" else "Preview voice"
                )
            }
            if (!isDefault) {
                FilledTonalButton(
                    onClick = onSetDefault,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Set default")
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Remove voice",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
