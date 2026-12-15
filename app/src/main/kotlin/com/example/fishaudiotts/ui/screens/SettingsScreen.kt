package com.example.fishaudiotts.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.unit.dp
import com.example.fishaudiotts.data.backup.BackupManager
import com.example.fishaudiotts.ui.components.AppButton
import com.example.fishaudiotts.ui.components.AppButtonStyle
import com.example.fishaudiotts.ui.components.AppCard
import com.example.fishaudiotts.ui.components.OptionRow
import com.example.fishaudiotts.util.Constants
import com.example.fishaudiotts.viewmodel.SettingsViewModel

private val LANGUAGE_OPTIONS = listOf(
    "" to "Auto-detect",
    "en" to "English",
    "es-MX" to "Spanish (Mexico)",
    "es" to "Spanish (Spain)",
    "fr" to "French",
    "de" to "German",
    "it" to "Italian",
    "pt-BR" to "Portuguese (Brazil)",
    "nl" to "Dutch",
    "pl" to "Polish",
    "ru" to "Russian",
    "ar" to "Arabic",
    "hi" to "Hindi",
    "ja" to "Japanese",
    "ko" to "Korean",
    "zh-CN" to "Chinese (Mandarin)",
    "tr" to "Turkish",
    "sv" to "Swedish",
    "tl" to "Tagalog"
)

/**
 * Settings Screen - API configuration, TTS parameters and backup/restore
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val apiKey by viewModel.apiKey.collectAsState()
    val ttsModel by viewModel.ttsModel.collectAsState()
    val voiceSpeed by viewModel.voiceSpeed.collectAsState()
    val voiceVolume by viewModel.voiceVolume.collectAsState()
    val temperature by viewModel.temperature.collectAsState()
    val latencyMode by viewModel.latencyMode.collectAsState()
    val language by viewModel.language.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val saveMessage by viewModel.saveMessage.collectAsState()
    val backupMessage by viewModel.backupMessage.collectAsState()
    val isBackupBusy by viewModel.isBackupBusy.collectAsState()

    var languageMenuExpanded by remember { mutableStateOf(false) }
    val selectedLanguageLabel = LANGUAGE_OPTIONS
        .firstOrNull { it.first == language }?.second ?: LANGUAGE_OPTIONS.first().second

    // File picker for exporting a backup; the system handles storage permission
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupManager.MIME_TYPE)
    ) { uri ->
        if (uri != null) viewModel.createBackup(uri)
    }
    // File picker for importing a backup; confirm before overwriting anything
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore backup?") },
            text = {
                Text("This replaces all settings, favorite voices and the default voice with the contents of the backup file.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestoreUri = null
                    viewModel.restoreBackup(uri)
                }) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // API key
            AppCard {
                SectionTitle("API key")
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { viewModel.updateApiKey(it) },
                    label = { Text("Fish Audio API key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Model selection
            AppCard {
                SectionTitle("TTS model")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(
                        Constants.MODEL_S3_PRO_FREE to "S3 Pro Free (recommended)",
                        Constants.MODEL_S3_PRO to "S3 Pro",
                        Constants.MODEL_DRAMA_3 to "Drama 3 (expressive)",
                        Constants.MODEL_S2_1_PRO to "S2.1 Pro (legacy)",
                        Constants.MODEL_S2_PRO to "S2 Pro (legacy)"
                    ).forEach { (model, label) ->
                        OptionRow(
                            label = label,
                            selected = ttsModel == model,
                            onClick = { viewModel.updateTtsModel(model) }
                        )
                    }
                }
            }

            // Voice control
            AppCard {
                SectionTitle("Voice control")
                SettingSlider(
                    label = "Speed",
                    valueText = "${String.format("%.1f", voiceSpeed)}×",
                    value = voiceSpeed,
                    onValueChange = { viewModel.updateVoiceSpeed(it) },
                    valueRange = 0.5f..2.0f
                )
                SettingSlider(
                    label = "Volume",
                    valueText = "${String.format("%+.1f", voiceVolume)} dB",
                    value = voiceVolume,
                    onValueChange = { viewModel.updateVoiceVolume(it) },
                    valueRange = -20f..20f
                )
                // S3 models tune sampling automatically, so the slider only applies to older models
                if (Constants.isS3Model(ttsModel)) {
                    SupportingText(
                        text = "Temperature is tuned automatically by S3 models.",
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else {
                    SettingSlider(
                        label = "Temperature",
                        valueText = String.format("%.1f", temperature),
                        value = temperature,
                        onValueChange = { viewModel.updateTemperature(it) },
                        valueRange = 0f..1f
                    )
                }
            }

            // Latency & Language
            AppCard {
                SectionTitle("Latency")
                SupportingText("Lower latency starts playback sooner; normal gives the best quality.")
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(
                        Constants.LATENCY_BALANCED to "Balanced (default)",
                        Constants.LATENCY_LOW to "Low (lowest latency)",
                        Constants.LATENCY_NORMAL to "Normal (best quality)"
                    ).forEach { (mode, label) ->
                        val available = !(ttsModel == Constants.MODEL_S3_PRO_FREE && mode == Constants.LATENCY_LOW)
                        OptionRow(
                            label = if (available) label else "$label — S3 Pro only",
                            selected = latencyMode == mode,
                            enabled = available,
                            onClick = { viewModel.updateLatencyMode(mode) }
                        )
                    }
                }
                if (ttsModel == Constants.MODEL_S3_PRO_FREE) {
                    SupportingText(
                        text = "S3 Pro Free does not support Low latency; Balanced is used instead.",
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                SectionTitle(
                    text = "Language",
                    modifier = Modifier.padding(top = 20.dp)
                )
                SupportingText("Controls how numbers, dates, units and symbols are read aloud. Auto-detect is best for mixed-language text.")
                ExposedDropdownMenuBox(
                    expanded = languageMenuExpanded,
                    onExpandedChange = { languageMenuExpanded = !languageMenuExpanded },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    OutlinedTextField(
                        value = selectedLanguageLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Spoken language") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = languageMenuExpanded,
                        onDismissRequest = { languageMenuExpanded = false }
                    ) {
                        LANGUAGE_OPTIONS.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    viewModel.updateLanguage(code)
                                    languageMenuExpanded = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                            )
                        }
                    }
                }
            }

            // Backup & Restore
            AppCard {
                SectionTitle("Backup & restore")
                SupportingText("Saves all settings, your API key, favorite voices and the default voice to a JSON file. The file contains your API key in plain text, so keep it private.")
                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppButton(
                        text = "Export backup",
                        onClick = {
                            viewModel.clearBackupMessage()
                            exportLauncher.launch(BackupManager.suggestedFileName())
                        },
                        style = AppButtonStyle.TONAL,
                        enabled = !isBackupBusy,
                        icon = Icons.Rounded.FileDownload,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AppButton(
                        text = "Import backup",
                        onClick = {
                            viewModel.clearBackupMessage()
                            importLauncher.launch(arrayOf("*/*"))
                        },
                        style = AppButtonStyle.OUTLINED,
                        enabled = !isBackupBusy,
                        icon = Icons.Rounded.FileUpload,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                backupMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (message.contains("failed", ignoreCase = true)) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            // Save
            Column {
                if (saveMessage != null) {
                    Text(
                        text = saveMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (saveMessage!!.contains("Failed", ignoreCase = true)) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                AppButton(
                    text = "Save settings",
                    onClick = { viewModel.saveSettings() },
                    isLoading = isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SupportingText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
private fun SettingSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
