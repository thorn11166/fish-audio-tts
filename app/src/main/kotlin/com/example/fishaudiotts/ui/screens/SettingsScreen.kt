package com.example.fishaudiotts.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fishaudiotts.ui.components.VaporwaveButton
import com.example.fishaudiotts.ui.components.VaporwaveCard
import com.example.fishaudiotts.ui.theme.TorBoxCard
import com.example.fishaudiotts.ui.theme.TorBoxGreenLight
import com.example.fishaudiotts.ui.theme.TorBoxGreen
import com.example.fishaudiotts.ui.theme.TorBoxBlack
import com.example.fishaudiotts.ui.theme.VapSolidBg
import com.example.fishaudiotts.ui.theme.TorBoxText
import com.example.fishaudiotts.ui.theme.vaporwaveGradient
import com.example.fishaudiotts.util.Constants
import com.example.fishaudiotts.viewmodel.SettingsViewModel

/**
 * Settings Screen - API configuration and TTS parameters
 */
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
    val topP by viewModel.topP.collectAsState()
    val audioFormat by viewModel.audioFormat.collectAsState()
    val latencyMode by viewModel.latencyMode.collectAsState()
    val language by viewModel.language.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val saveMessage by viewModel.saveMessage.collectAsState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vaporwaveGradient)
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = TorBoxGreen
                )
            }
            
            Text(
                text = "⚙️ Settings",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TorBoxGreen
            )
        }
        
        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            // API Key Section
            VaporwaveCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "🔑 API Configuration",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorBoxGreen,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { viewModel.updateApiKey(it) },
                        label = { Text("Fish Audio API Key", color = TorBoxGreenLight) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TorBoxGreen,
                            unfocusedBorderColor = TorBoxCard,
                            focusedTextColor = TorBoxText,
                            unfocusedTextColor = TorBoxText
                        )
                    )
                }
            }
            
            // Model Selection
            VaporwaveCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "🎵 TTS Model",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorBoxGreen,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Constants.MODEL_S3_PRO_FREE to "S3 Pro Free (recommended)",
                            Constants.MODEL_S3_PRO to "S3 Pro",
                            Constants.MODEL_DRAMA_3 to "Drama 3 (expressive)",
                            Constants.MODEL_S2_1_PRO to "S2.1 Pro (legacy)",
                            Constants.MODEL_S2_PRO to "S2 Pro (legacy)"
                        ).forEach { (model, label) ->
                            ModelButton(
                                label = label,
                                isSelected = ttsModel == model,
                                onClick = { viewModel.updateTtsModel(model) }
                            )
                        }
                    }
                }
            }
            
            // Prosody Settings
            VaporwaveCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "🎙️ Voice Control",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorBoxGreen,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    // Speed
                    SettingSlider(
                        label = "Speed: ${String.format("%.1f", voiceSpeed)}x",
                        value = voiceSpeed,
                        onValueChange = { viewModel.updateVoiceSpeed(it) },
                        valueRange = 0.5f..2.0f
                    )
                    
                    // Volume
                    SettingSlider(
                        label = "Volume: ${String.format("%+.1f", voiceVolume)}dB",
                        value = voiceVolume,
                        onValueChange = { viewModel.updateVoiceVolume(it) },
                        valueRange = -20f..20f
                    )
                    
                    // Temperature (S3 models tune sampling automatically, so the slider only applies to older models)
                    if (Constants.isS3Model(ttsModel)) {
                        Text(
                            text = "Temperature is tuned automatically by S3 models.",
                            fontSize = 12.sp,
                            color = TorBoxGreenLight,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } else {
                        SettingSlider(
                            label = "Temperature: ${String.format("%.1f", temperature)}",
                            value = temperature,
                            onValueChange = { viewModel.updateTemperature(it) },
                            valueRange = 0f..1f
                        )
                    }
                }
            }
            
            // Latency & Language
            VaporwaveCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "⚡ Latency",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorBoxGreen,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "Lower latency starts playback sooner; normal gives the best quality.",
                        fontSize = 12.sp,
                        color = TorBoxGreenLight,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Constants.LATENCY_BALANCED to "Balanced (default)",
                            Constants.LATENCY_LOW to "Low (lowest latency)",
                            Constants.LATENCY_NORMAL to "Normal (best quality)"
                        ).forEach { (mode, label) ->
                            val available = !(ttsModel == Constants.MODEL_S3_PRO_FREE && mode == Constants.LATENCY_LOW)
                            ModelButton(
                                label = if (available) label else "$label — S3 Pro only",
                                isSelected = latencyMode == mode,
                                enabled = available,
                                onClick = { viewModel.updateLatencyMode(mode) }
                            )
                        }
                    }
                    if (ttsModel == Constants.MODEL_S3_PRO_FREE) {
                        Text(
                            text = "S3 Pro Free does not support Low latency; Balanced is used instead.",
                            fontSize = 11.sp,
                            color = TorBoxGreenLight,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    
                    Text(
                        text = "🌐 Language",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TorBoxGreen,
                        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)
                    )
                    Text(
                        text = "Controls how numbers, dates, units and symbols are read aloud. Auto-detect is best for mixed-language text.",
                        fontSize = 12.sp,
                        color = TorBoxGreenLight,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    val languageOptions = listOf(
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        languageOptions.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowItems.forEach { (code, label) ->
                                    ModelButton(
                                        label = label,
                                        isSelected = language == code,
                                        onClick = { viewModel.updateLanguage(code) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            
            // Save Button
            if (saveMessage != null) {
                Text(
                    text = saveMessage!!,
                    color = TorBoxGreenLight,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp)
                )
            }
            
            VaporwaveButton(
                text = "Save Settings",
                onClick = { viewModel.saveSettings() },
                isLoading = isSaving
            )
        }
    }
}

@Composable
private fun ModelButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = if (isSelected) TorBoxGreen.copy(alpha = 0.3f) else TorBoxCard.copy(alpha = 0.1f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                !enabled -> TorBoxText.copy(alpha = 0.4f)
                isSelected -> TorBoxGreen
                else -> TorBoxText
            }
        )
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(text = label, fontSize = 12.sp, color = TorBoxGreenLight)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}


