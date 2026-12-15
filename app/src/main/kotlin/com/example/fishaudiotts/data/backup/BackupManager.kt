package com.example.fishaudiotts.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.example.fishaudiotts.BuildConfig
import com.example.fishaudiotts.data.db.AppDatabase
import com.example.fishaudiotts.data.db.VoiceEntity
import com.example.fishaudiotts.util.Constants
import com.example.fishaudiotts.util.PreferencesManager
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Backup payload written to / read from a JSON file.
 *
 * Fields are nullable on purpose: a backup file may come from an older or newer
 * app version, so parsing never trusts every field to be present.
 */
data class BackupPayload(
    val schemaVersion: Int? = 1,
    val exportedAt: String? = null,
    val appVersion: String? = null,
    val settings: BackupSettings? = null,
    val voices: List<BackupVoice>? = null
)

data class BackupSettings(
    val apiKey: String? = null,
    val ttsModel: String? = null,
    val voiceSpeed: Float? = null,
    val voiceVolume: Float? = null,
    val temperature: Float? = null,
    val topP: Float? = null,
    val audioFormat: String? = null,
    val sampleRate: Int? = null,
    val normalizeText: Boolean? = null,
    val latencyMode: String? = null,
    val language: String? = null,
    val defaultVoiceId: String? = null
)

data class BackupVoice(
    val id: String? = null,
    val nickname: String? = null,
    val referenceId: String? = null,
    val emotion: String? = null,
    val isDefault: Boolean? = null,
    val createdAt: Long? = null
)

/**
 * Exports and restores everything the user configured:
 * all settings (including the API key), favorite voices and the default voice.
 */
class BackupManager(context: Context) {

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MIME_TYPE = "application/json"

        private val prettyGson: Gson = GsonBuilder().setPrettyPrinting().create()
        private val gson: Gson = Gson()

        fun suggestedFileName(): String =
            "fish-audio-tts-backup-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.json"

        fun encode(payload: BackupPayload): String = prettyGson.toJson(payload)

        /**
         * Decodes backup file bytes to text, tolerating the encodings files pick up in the wild:
         * plain UTF-8, UTF-8 with BOM (some editors and cloud drives add one), and UTF-16 with BOM.
         */
        fun decodeBackupBytes(bytes: ByteArray): String {
            if (bytes.isEmpty()) throw IllegalArgumentException("The file is empty")
            return when {
                bytes.size >= 3 &&
                    bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                    String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
                bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                    String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
                bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                    String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
                else -> String(bytes, Charsets.UTF_8)
            }
        }

        /**
         * Parses and validates a backup file. Throws [IllegalArgumentException]
         * with a user-readable message when the file is not a usable backup.
         */
        fun parseBackupJson(json: String): BackupPayload {
            // Strip any leftover byte-order mark and surrounding whitespace
            val trimmed = json.trim().removePrefix("\uFEFF").trim()
            if (trimmed.isEmpty()) throw IllegalArgumentException("The file is empty")

            val root = try {
                JsonParser.parseString(trimmed).asJsonObject
            } catch (e: Exception) {
                throw IllegalArgumentException("Not a valid backup file (invalid JSON)")
            }

            val versionElement = root.get("schemaVersion")
            if (versionElement == null || !versionElement.isJsonPrimitive) {
                throw IllegalArgumentException("Not a Fish Audio TTS backup file (missing schemaVersion)")
            }
            val version = try {
                versionElement.asInt
            } catch (e: Exception) {
                throw IllegalArgumentException("Not a Fish Audio TTS backup file (invalid schemaVersion)")
            }
            if (version < 1) throw IllegalArgumentException("Invalid backup schema version: $version")
            if (version > CURRENT_SCHEMA_VERSION) {
                throw IllegalArgumentException(
                    "This backup was made by a newer app version (schema $version). Update the app and try again."
                )
            }

            val settingsElement = root.get("settings")
            if (settingsElement == null || !settingsElement.isJsonObject) {
                throw IllegalArgumentException("Backup file has no settings section")
            }
            val voicesElement = root.get("voices")
            if (voicesElement != null && !voicesElement.isJsonArray) {
                throw IllegalArgumentException("Backup file has an invalid voices section")
            }

            val payload = try {
                gson.fromJson(root, BackupPayload::class.java)
            } catch (e: Exception) {
                throw IllegalArgumentException("Not a valid backup file (unexpected field types)")
            } ?: throw IllegalArgumentException("Not a valid backup file")

            val settings = payload.settings
                ?: throw IllegalArgumentException("Backup file has no settings section")

            // Migrate retired model IDs and clamp latency to what the model supports
            val model = Constants.resolveModel(settings.ttsModel)
            val normalizedSettings = settings.copy(
                ttsModel = model,
                latencyMode = Constants.resolveLatency(model, settings.latencyMode)
            )

            val voices = (payload.voices ?: emptyList()).map { voice ->
                val id = voice.id?.trim().orEmpty()
                if (id.isEmpty()) throw IllegalArgumentException("Backup contains a favorite voice without an ID")
                voice.copy(
                    id = id,
                    referenceId = voice.referenceId?.trim().orEmpty().ifEmpty { id },
                    nickname = voice.nickname?.trim().orEmpty().ifEmpty { id }
                )
            }

            return payload.copy(settings = normalizedSettings, voices = voices)
        }
    }

    private val appContext = context.applicationContext
    private val preferencesManager = PreferencesManager(appContext)
    private val database = AppDatabase.getInstance(appContext)
    private val voiceDao = database.voiceDao()

    suspend fun buildBackupPayload(): BackupPayload {
        val voices = voiceDao.getAllVoices().first()
        return BackupPayload(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()),
            appVersion = BuildConfig.VERSION_NAME,
            settings = BackupSettings(
                apiKey = preferencesManager.getApiKey() ?: "",
                ttsModel = preferencesManager.getTtsModel(),
                voiceSpeed = preferencesManager.getVoiceSpeed(),
                voiceVolume = preferencesManager.getVoiceVolume(),
                temperature = preferencesManager.getTemperature(),
                topP = preferencesManager.getTopP(),
                audioFormat = preferencesManager.getAudioFormat(),
                sampleRate = preferencesManager.getSampleRate(),
                normalizeText = preferencesManager.getNormalizeText(),
                latencyMode = preferencesManager.getLatencyMode(),
                language = preferencesManager.getLanguage(),
                defaultVoiceId = preferencesManager.getDefaultVoiceId()
            ),
            voices = voices.map { voice ->
                BackupVoice(
                    id = voice.id,
                    nickname = voice.nickname,
                    referenceId = voice.referenceId,
                    emotion = voice.emotion,
                    isDefault = voice.isDefault,
                    createdAt = voice.createdAt
                )
            }
        )
    }

    suspend fun buildBackupJson(): String = encode(buildBackupPayload())

    /**
     * Replaces all settings, favorite voices and the default voice with the backup's contents.
     */
    suspend fun applyBackup(payload: BackupPayload) {
        val settings = payload.settings
            ?: throw IllegalArgumentException("Backup file has no settings section")
        val model = Constants.resolveModel(settings.ttsModel)

        preferencesManager.setApiKey(settings.apiKey ?: "")
        preferencesManager.setTtsModel(model)
        preferencesManager.setVoiceSpeed(settings.voiceSpeed ?: 1.0f)
        preferencesManager.setVoiceVolume(settings.voiceVolume ?: 0.0f)
        preferencesManager.setTemperature(settings.temperature ?: 0.7f)
        preferencesManager.setTopP(settings.topP ?: 0.7f)
        preferencesManager.setAudioFormat(settings.audioFormat ?: Constants.FORMAT_MP3)
        preferencesManager.setSampleRate(settings.sampleRate ?: 44100)
        preferencesManager.setNormalizeText(settings.normalizeText ?: true)
        preferencesManager.setLatencyMode(Constants.resolveLatency(model, settings.latencyMode))
        preferencesManager.setLanguage(settings.language ?: "")

        val voices = payload.voices ?: emptyList()
        // Exactly one default: the first voice flagged as default, else the saved defaultVoiceId
        val defaultVoiceId = voices.firstOrNull { it.isDefault == true }?.id
            ?: settings.defaultVoiceId?.takeIf { id -> voices.any { it.id == id } }
        val now = System.currentTimeMillis()
        val entities = voices.map { voice ->
            val id = voice.id?.trim().orEmpty()
            if (id.isEmpty()) throw IllegalArgumentException("Backup contains a favorite voice without an ID")
            VoiceEntity(
                id = id,
                nickname = voice.nickname?.trim().orEmpty().ifEmpty { id },
                referenceId = voice.referenceId?.trim().orEmpty().ifEmpty { id },
                emotion = voice.emotion ?: "",
                isDefault = id == defaultVoiceId,
                createdAt = voice.createdAt ?: now
            )
        }

        database.withTransaction {
            voiceDao.deleteAll()
            voiceDao.insertAll(entities)
        }
        preferencesManager.setDefaultVoiceId(defaultVoiceId)
    }
}
