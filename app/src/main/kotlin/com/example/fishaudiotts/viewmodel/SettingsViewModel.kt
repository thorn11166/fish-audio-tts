package com.example.fishaudiotts.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fishaudiotts.data.backup.BackupManager
import com.example.fishaudiotts.util.Constants
import com.example.fishaudiotts.util.FileLogger
import com.example.fishaudiotts.util.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for Settings screen
 * Manages TTS parameters and API configuration
 */
class SettingsViewModel(context: Context) : ViewModel() {
    
    interface SettingsChangeListener {
        fun onSettingsChanged()
    }
    
    private val appContext = context.applicationContext
    private val preferencesManager = PreferencesManager(appContext)
    private val backupManager = BackupManager(appContext)
    private val logger = FileLogger.getInstance(appContext)
    private var changeListener: SettingsChangeListener? = null

    companion object {
        private const val TAG = "SettingsViewModel"
    }
    
    private val _apiKey = MutableStateFlow("")
    val apiKey: StateFlow<String> = _apiKey
    
    private val _ttsModel = MutableStateFlow(Constants.DEFAULT_TTS_MODEL)
    val ttsModel: StateFlow<String> = _ttsModel
    
    private val _voiceSpeed = MutableStateFlow(1.0f)
    val voiceSpeed: StateFlow<Float> = _voiceSpeed
    
    private val _voiceVolume = MutableStateFlow(0.0f)
    val voiceVolume: StateFlow<Float> = _voiceVolume
    
    private val _temperature = MutableStateFlow(0.7f)
    val temperature: StateFlow<Float> = _temperature
    
    private val _topP = MutableStateFlow(0.7f)
    val topP: StateFlow<Float> = _topP
    
    private val _audioFormat = MutableStateFlow("mp3")
    val audioFormat: StateFlow<String> = _audioFormat
    
    private val _sampleRate = MutableStateFlow(44100)
    val sampleRate: StateFlow<Int> = _sampleRate
    
    private val _latencyMode = MutableStateFlow(Constants.DEFAULT_LATENCY)
    val latencyMode: StateFlow<String> = _latencyMode
    
    private val _language = MutableStateFlow("")
    val language: StateFlow<String> = _language
    
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving
    
    private val _saveMessage = MutableStateFlow<String?>(null)
    val saveMessage: StateFlow<String?> = _saveMessage
    
    private val _backupMessage = MutableStateFlow<String?>(null)
    val backupMessage: StateFlow<String?> = _backupMessage
    
    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy
    
    init {
        // Load settings synchronously in init block
        // PreferencesManager calls are fast (local SharedPreferences <5ms) - no coroutine needed
        // This ensures all settings are loaded before UI renders, preventing race conditions
        loadSettingsSynchronously()
    }
    
    private fun loadSettingsSynchronously() {
        _apiKey.value = preferencesManager.getApiKey() ?: ""
        _ttsModel.value = preferencesManager.getTtsModel()
        _voiceSpeed.value = preferencesManager.getVoiceSpeed()
        _voiceVolume.value = preferencesManager.getVoiceVolume()
        _temperature.value = preferencesManager.getTemperature()
        _topP.value = preferencesManager.getTopP()
        _audioFormat.value = preferencesManager.getAudioFormat()
        _sampleRate.value = preferencesManager.getSampleRate()
        _latencyMode.value = Constants.resolveLatency(_ttsModel.value, preferencesManager.getLatencyMode())
        _language.value = preferencesManager.getLanguage()
    }
    
    fun updateApiKey(key: String) {
        _apiKey.value = key
    }
    
    fun updateTtsModel(model: String) {
        _ttsModel.value = Constants.resolveModel(model)
        // s3-pro-free does not support latency "low"
        _latencyMode.value = Constants.resolveLatency(_ttsModel.value, _latencyMode.value)
    }
    
    fun updateVoiceSpeed(speed: Float) {
        _voiceSpeed.value = speed
    }
    
    fun updateVoiceVolume(volume: Float) {
        _voiceVolume.value = volume
    }
    
    fun updateTemperature(temp: Float) {
        _temperature.value = temp
    }
    
    fun updateTopP(p: Float) {
        _topP.value = p
    }
    
    fun updateAudioFormat(format: String) {
        _audioFormat.value = format
    }
    
    fun updateSampleRate(rate: Int) {
        _sampleRate.value = rate
    }
    
    fun updateLatencyMode(mode: String) {
        _latencyMode.value = Constants.resolveLatency(_ttsModel.value, mode)
    }
    
    fun updateLanguage(language: String) {
        _language.value = language
    }
    
    fun saveSettings() {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                preferencesManager.setApiKey(_apiKey.value)
                preferencesManager.setTtsModel(_ttsModel.value)
                preferencesManager.setVoiceSpeed(_voiceSpeed.value)
                preferencesManager.setVoiceVolume(_voiceVolume.value)
                preferencesManager.setTemperature(_temperature.value)
                preferencesManager.setTopP(_topP.value)
                preferencesManager.setAudioFormat(_audioFormat.value)
                preferencesManager.setSampleRate(_sampleRate.value)
                preferencesManager.setLatencyMode(_latencyMode.value)
                preferencesManager.setLanguage(_language.value)
                
                _saveMessage.value = "Settings saved successfully!"
                
                // Notify listener that settings changed
                notifySettingsChanged()
            } catch (e: Exception) {
                _saveMessage.value = "Failed to save settings: ${e.message}"
            } finally {
                _isSaving.value = false
            }
        }
    }
    
    fun clearSaveMessage() {
        _saveMessage.value = null
    }
    
    fun clearBackupMessage() {
        _backupMessage.value = null
    }
    
    /**
     * Writes all settings (including the API key), favorite voices and the default voice
     * to the document the user picked.
     */
    fun createBackup(uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupMessage.value = null
            try {
                val json = backupManager.buildBackupJson()
                withContext(Dispatchers.IO) {
                    val output = appContext.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Could not open the selected file for writing")
                    output.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                _backupMessage.value = "Backup exported successfully"
                logger.i(TAG, "Backup exported")
            } catch (e: Exception) {
                Log.e(TAG, "Backup export failed: ${e.message}", e)
                logger.e(TAG, "Backup export failed: ${e.message}", e)
                _backupMessage.value = "Backup failed: ${e.message ?: "unknown error"}"
            } finally {
                _isBackupBusy.value = false
            }
        }
    }
    
    /**
     * Reads the picked backup file and replaces all settings, favorite voices and the default voice.
     */
    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            _backupMessage.value = null
            try {
                val bytes = withContext(Dispatchers.IO) {
                    val input = appContext.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Could not open the selected file")
                    input.use { it.readBytes() }
                }
                val json = BackupManager.decodeBackupBytes(bytes)
                val payload = BackupManager.parseBackupJson(json)
                backupManager.applyBackup(payload)
                
                // Refresh the screen state from the restored preferences
                loadSettingsSynchronously()
                _saveMessage.value = null
                val voiceCount = payload.voices?.size ?: 0
                _backupMessage.value = "Backup restored: settings and $voiceCount favorite voice(s)"
                logger.i(TAG, "Backup restored: ${bytes.size} bytes, $voiceCount favorite voice(s)")
                
                // Let the rest of the app rebuild its API client and reload favorites
                notifySettingsChanged()
            } catch (e: Exception) {
                Log.e(TAG, "Backup restore failed: ${e.message}", e)
                logger.e(TAG, "Backup restore failed (${e.javaClass.simpleName}): ${e.message}", e)
                _backupMessage.value = "Restore failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                _isBackupBusy.value = false
            }
        }
    }
    
    fun setSettingsChangeListener(listener: SettingsChangeListener?) {
        changeListener = listener
    }
    
    fun notifySettingsChanged() {
        changeListener?.onSettingsChanged()
    }
}
