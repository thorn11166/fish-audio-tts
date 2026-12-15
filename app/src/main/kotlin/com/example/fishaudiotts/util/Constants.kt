package com.example.fishaudiotts.util

/**
 * App-wide constants
 */
object Constants {
    // API
    const val FISH_AUDIO_BASE_URL = "https://api.fish.audio"
    const val TTS_ENDPOINT = "/v1/tts"
    const val API_TIMEOUT_SECONDS = 120L
    
    // TTS Models (Fish Audio, December 2026)
    // S3 Pro is the recommended model; Drama 3 is the expressive model.
    const val MODEL_S3_PRO = "s3-pro"
    const val MODEL_S3_PRO_FREE = "s3-pro-free"
    const val MODEL_DRAMA_3 = "drama-3"
    const val MODEL_S2_1_PRO = "s2.1-pro"
    const val MODEL_S2_PRO = "s2-pro"
    /** Retired by Fish Audio on Dec 31, 2026 — kept only for preference migration. */
    const val MODEL_S1 = "s1"
    const val DEFAULT_TTS_MODEL = MODEL_S3_PRO_FREE

    /** Legacy model IDs and the model each one is migrated to. */
    val LEGACY_MODEL_MIGRATIONS = mapOf(
        "s2.1-pro-free" to MODEL_S3_PRO_FREE,
        MODEL_S1 to MODEL_S3_PRO
    )

    /** Maps retired model IDs onto the model Fish Audio serves for them now. */
    fun resolveModel(model: String?): String {
        if (model.isNullOrBlank()) return DEFAULT_TTS_MODEL
        return LEGACY_MODEL_MIGRATIONS[model] ?: model
    }

    /** S3 models tune sampling themselves: temperature/top_p are accepted but have no effect. */
    fun isS3Model(model: String?): Boolean =
        model == MODEL_S3_PRO || model == MODEL_S3_PRO_FREE

    // Latency-quality trade-off (Fish Audio `latency` field)
    const val LATENCY_LOW = "low"
    const val LATENCY_BALANCED = "balanced"
    const val LATENCY_NORMAL = "normal"
    const val DEFAULT_LATENCY = LATENCY_BALANCED

    /** `low` is not available on s3-pro-free, so fall back to balanced there. */
    fun resolveLatency(model: String?, latency: String?): String {
        val candidate = if (latency.isNullOrBlank()) DEFAULT_LATENCY else latency
        return if (model == MODEL_S3_PRO_FREE && candidate == LATENCY_LOW) {
            LATENCY_BALANCED
        } else {
            candidate
        }
    }
    
    // Audio Formats
    const val FORMAT_MP3 = "mp3"
    const val FORMAT_WAV = "wav"
    const val FORMAT_PCM = "pcm"
    const val FORMAT_OPUS = "opus"
    
    // Sample Rates
    const val SAMPLE_RATE_8K = 8000
    const val SAMPLE_RATE_16K = 16000
    const val SAMPLE_RATE_24K = 24000
    const val SAMPLE_RATE_44_1K = 44100
    const val SAMPLE_RATE_48K = 48000
    
    // Prosody
    const val SPEED_MIN = 0.5
    const val SPEED_MAX = 2.0
    const val SPEED_DEFAULT = 1.0
    const val VOLUME_MIN = -20.0
    const val VOLUME_MAX = 20.0
    const val VOLUME_DEFAULT = 0.0
    
    // Database
    const val DATABASE_NAME = "fish_audio_tts.db"
    const val MAX_FAVORITE_VOICES = 15
    
    // Debug
    const val MAX_DEBUG_AUDIO_FILES = 50
    const val MAX_REQUEST_LOGS = 100
    const val DEBUG_AUDIO_DIR = "debug_audio"
    const val REQUEST_LOG_FILE_NAME = "request_logs.json"
    
    // Deep Link Schemes
    const val DEEP_LINK_SCHEME = "fishaudiotts"
    const val DEEP_LINK_HOST_SPEAK = "speak"
    const val DEEP_LINK_HOST_SETTINGS = "settings"
    const val DEEP_LINK_HOST_DISCOVER = "discover"
    
    // Default Voice Models (for demo)
    val DEMO_VOICES = listOf(
        "8ef4a238714b45718ce04243307c57a7",  // E-girl
        "802e3bc2b27e49c2995d23ef70e6ac89",  // Energetic Male
        "933563129e564b19a115bedd57b7406a",  // Sarah
        "bf322df2096a46f18c579d0baa36f41d",  // Adrian
        "b347db033a6549378b48d00acb0d06cd"   // Selene
    )
    
    val DEMO_VOICE_NAMES = mapOf(
        "8ef4a238714b45718ce04243307c57a7" to "E-girl",
        "802e3bc2b27e49c2995d23ef70e6ac89" to "Energetic Male",
        "933563129e564b19a115bedd57b7406a" to "Sarah",
        "bf322df2096a46f18c579d0baa36f41d" to "Adrian",
        "b347db033a6549378b48d00acb0d06cd" to "Selene"
    )
}
