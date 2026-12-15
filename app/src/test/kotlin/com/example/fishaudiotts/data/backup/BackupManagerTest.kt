package com.example.fishaudiotts.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    private val validBackupJson = """
        {
          "schemaVersion": 1,
          "exportedAt": "2026-12-15T12:00:00+0000",
          "appVersion": "1.2.0",
          "settings": {
            "apiKey": "sk-fish-example",
            "ttsModel": "s3-pro-free",
            "voiceSpeed": 1.25,
            "voiceVolume": -3.0,
            "temperature": 0.6,
            "topP": 0.8,
            "audioFormat": "mp3",
            "sampleRate": 44100,
            "normalizeText": true,
            "latencyMode": "balanced",
            "language": "en",
            "defaultVoiceId": "voice-b"
          },
          "voices": [
            {
              "id": "voice-a",
              "nickname": "Narrator",
              "referenceId": "ref-a",
              "emotion": "",
              "isDefault": false,
              "createdAt": 1000
            },
            {
              "id": "voice-b",
              "nickname": "E-girl",
              "referenceId": "ref-b",
              "emotion": "happy",
              "isDefault": true,
              "createdAt": 2000
            }
          ]
        }
    """.trimIndent()

    @Test
    fun encodeThenParseRoundTripsEverything() {
        val payload = BackupPayload(
            exportedAt = "2026-12-15T12:00:00+0000",
            appVersion = "1.2.0",
            settings = BackupSettings(
                apiKey = "sk-fish-example",
                ttsModel = "s3-pro",
                voiceSpeed = 1.25f,
                voiceVolume = -3.0f,
                temperature = 0.6f,
                topP = 0.8f,
                audioFormat = "mp3",
                sampleRate = 44100,
                normalizeText = true,
                latencyMode = "low",
                language = "ja",
                defaultVoiceId = "voice-b"
            ),
            voices = listOf(
                BackupVoice("voice-a", "Narrator", "ref-a", "", false, 1000),
                BackupVoice("voice-b", "E-girl", "ref-b", "happy", true, 2000)
            )
        )

        val parsed = BackupManager.parseBackupJson(BackupManager.encode(payload))

        assertEquals(1, parsed.schemaVersion)
        val settings = parsed.settings!!
        assertEquals("sk-fish-example", settings.apiKey)
        assertEquals("s3-pro", settings.ttsModel)
        assertEquals(1.25f, settings.voiceSpeed!!, 0.0001f)
        assertEquals(-3.0f, settings.voiceVolume!!, 0.0001f)
        assertEquals("low", settings.latencyMode)
        assertEquals("ja", settings.language)
        assertEquals("voice-b", settings.defaultVoiceId)
        val voices = parsed.voices!!
        assertEquals(2, voices.size)
        assertEquals("Narrator", voices[0].nickname)
        assertEquals(true, voices[1].isDefault)
        assertEquals(2000L, voices[1].createdAt)
    }

    @Test
    fun parseKeepsValidBackupIntact() {
        val parsed = BackupManager.parseBackupJson(validBackupJson)
        val settings = parsed.settings!!
        assertEquals("sk-fish-example", settings.apiKey)
        assertEquals("s3-pro-free", settings.ttsModel)
        assertEquals("balanced", settings.latencyMode)
        assertEquals("en", settings.language)
        assertEquals(2, parsed.voices!!.size)
        assertEquals("voice-b", parsed.voices!!.first { it.isDefault == true }.id)
    }

    @Test
    fun parseMigratesRetiredModelAndClampsLatency() {
        val legacyJson = validBackupJson
            .replace("\"s3-pro-free\"", "\"s2.1-pro-free\"")
            .replace("\"latencyMode\": \"balanced\"", "\"latencyMode\": \"low\"")
        val settings = BackupManager.parseBackupJson(legacyJson).settings!!
        assertEquals("s3-pro-free", settings.ttsModel)
        assertEquals("balanced", settings.latencyMode)

        val s1Json = validBackupJson.replace("\"s3-pro-free\"", "\"s1\"")
        assertEquals("s3-pro", BackupManager.parseBackupJson(s1Json).settings!!.ttsModel)
    }

    @Test
    fun parseRejectsNonBackupFiles() {
        assertEquals(
            "The file is empty",
            assertThrows(IllegalArgumentException::class.java) { BackupManager.parseBackupJson("   ") }.message
        )
        assertTrue(
            assertThrows(IllegalArgumentException::class.java) { BackupManager.parseBackupJson("not json") }
                .message!!.contains("invalid JSON")
        )
        assertTrue(
            assertThrows(IllegalArgumentException::class.java) { BackupManager.parseBackupJson("{\"hello\":1}") }
                .message!!.contains("missing schemaVersion")
        )
        assertTrue(
            assertThrows(IllegalArgumentException::class.java) {
                BackupManager.parseBackupJson("{\"schemaVersion\":1}")
            }.message!!.contains("no settings section")
        )
    }

    @Test
    fun parseRejectsNewerSchema() {
        val newer = validBackupJson.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")
        assertTrue(
            assertThrows(IllegalArgumentException::class.java) { BackupManager.parseBackupJson(newer) }
                .message!!.contains("newer app version")
        )
    }

    @Test
    fun parseRejectsVoiceWithoutId() {
        val badVoice = validBackupJson.replace("\"id\": \"voice-a\"", "\"id\": \"  \"")
        assertTrue(
            assertThrows(IllegalArgumentException::class.java) { BackupManager.parseBackupJson(badVoice) }
                .message!!.contains("without an ID")
        )
    }

    @Test
    fun decodeHandlesUtf8BomAndUtf16Files() {
        val plain = validBackupJson.toByteArray(Charsets.UTF_8)
        assertEquals(validBackupJson, BackupManager.decodeBackupBytes(plain))

        val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + plain
        val decodedBom = BackupManager.decodeBackupBytes(withBom)
        assertEquals("s3-pro-free", BackupManager.parseBackupJson(decodedBom).settings!!.ttsModel)

        val utf16le = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + validBackupJson.toByteArray(Charsets.UTF_16LE)
        assertEquals("sk-fish-example", BackupManager.parseBackupJson(BackupManager.decodeBackupBytes(utf16le)).settings!!.apiKey)

        val utf16be = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + validBackupJson.toByteArray(Charsets.UTF_16BE)
        assertEquals("sk-fish-example", BackupManager.parseBackupJson(BackupManager.decodeBackupBytes(utf16be)).settings!!.apiKey)

        assertTrue(
            assertThrows(IllegalArgumentException::class.java) { BackupManager.decodeBackupBytes(ByteArray(0)) }
                .message!!.contains("empty")
        )
    }

    @Test
    fun parseToleratesLeadingBomCharacter() {
        val withBomChar = "\uFEFF$validBackupJson"
        assertEquals("sk-fish-example", BackupManager.parseBackupJson(withBomChar).settings!!.apiKey)
    }

    @Test
    fun parseAcceptsBackupWithoutVoices() {
        val noVoices = """
            {"schemaVersion":1,"settings":{"apiKey":"sk-fish-example","ttsModel":"s3-pro"}}
        """.trimIndent()
        val parsed = BackupManager.parseBackupJson(noVoices)
        assertTrue(parsed.voices!!.isEmpty())
        assertEquals("s3-pro", parsed.settings!!.ttsModel)
        assertEquals("balanced", parsed.settings!!.latencyMode)
        assertNull(parsed.settings!!.language)
    }
}
