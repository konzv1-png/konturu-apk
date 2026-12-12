package com.example.data.local

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DecoderMode
import com.example.data.model.MalAuthSession
import com.example.data.model.MalSyncLink
import com.example.data.model.SmartEnhanceMode
import com.example.data.model.SubtitleFontPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kuramanime_prefs")

data class PlayerPreferences(
  val baseUrl: String = DEFAULT_BASE_URL,
  val defaultSmartEnhance: Boolean = true,
  val defaultDecoder: DecoderMode = DecoderMode.HW_PLUS,
  val defaultSpeed: Float = 1.0f,
  val backgroundPlayEnabled: Boolean = false,
  val enhanceMode: SmartEnhanceMode = SmartEnhanceMode.VIVID,
  val enhanceSharpness: Float = SmartEnhanceMode.VIVID.sharpness,
  val enhanceContrast: Float = SmartEnhanceMode.VIVID.contrast,
  val enhanceSaturation: Float = SmartEnhanceMode.VIVID.saturation,
  val enhanceBrightness: Float = SmartEnhanceMode.VIVID.brightness,
  val subtitleFontPreset: SubtitleFontPreset = SubtitleFontPreset.ARIAL_ROUNDED,
  val customSubtitleFontPath: String = "",
  val customSubtitleFontName: String = "",
  val subtitleFontScale: Float = 1.0f,
  val subtitleOutlineThickness: Float = DEFAULT_OUTLINE_THICKNESS,
  val subtitleBottomPaddingDp: Float = DEFAULT_BOTTOM_PADDING_DP,
) {
  companion object {
    const val DEFAULT_BASE_URL = "https://v20.kuramanime.ing"
    const val DEFAULT_OUTLINE_THICKNESS = 0.085f
    const val DEFAULT_BOTTOM_PADDING_DP = 16f
  }
}

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val BASE_URL = stringPreferencesKey("base_url")
    val SMART_ENHANCE = booleanPreferencesKey("default_smart_enhance")
    val DECODER_MODE = stringPreferencesKey("default_decoder_mode")
    val PLAYBACK_SPEED = floatPreferencesKey("default_playback_speed")
    val BACKGROUND_PLAY = booleanPreferencesKey("background_play")
    val ENHANCE_MODE = stringPreferencesKey("enhance_mode")
    val ENHANCE_SHARPNESS = floatPreferencesKey("enhance_sharpness")
    val ENHANCE_CONTRAST = floatPreferencesKey("enhance_contrast")
    val ENHANCE_SATURATION = floatPreferencesKey("enhance_saturation")
    val ENHANCE_BRIGHTNESS = floatPreferencesKey("enhance_brightness")
    val SUBTITLE_FONT_PRESET = stringPreferencesKey("subtitle_font_preset")
    val CUSTOM_SUBTITLE_FONT_PATH = stringPreferencesKey("custom_subtitle_font_path")
    val CUSTOM_SUBTITLE_FONT_NAME = stringPreferencesKey("custom_subtitle_font_name")
    val SUBTITLE_FONT_SCALE = floatPreferencesKey("subtitle_font_scale")
    val SUBTITLE_OUTLINE_THICKNESS = floatPreferencesKey("subtitle_outline_thickness")
    val SUBTITLE_BOTTOM_PADDING_DP = floatPreferencesKey("subtitle_bottom_padding_dp")
    val MAL_SESSION_JSON = stringPreferencesKey("mal_session_json")
    val MAL_AUTO_SYNC = booleanPreferencesKey("mal_auto_sync")
    val MAL_SYNC_LINKS_JSON = stringPreferencesKey("mal_sync_links_json")
    val MAL_PENDING_VERIFIER = stringPreferencesKey("mal_pending_verifier")
    val MAL_PENDING_STATE = stringPreferencesKey("mal_pending_state")
    val MAL_PENDING_CREATED_MS = longPreferencesKey("mal_pending_created_ms")
  }

  private val malJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  val malSessionFlow: Flow<MalAuthSession?> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.MAL_SESSION_JSON].orEmpty()
      if (raw.isBlank()) null
      else runCatching { malJson.decodeFromString<MalAuthSession>(raw) }.getOrNull()
    }

  val malAutoSyncFlow: Flow<Boolean> =
    context.dataStore.data.map { prefs -> prefs[Keys.MAL_AUTO_SYNC] ?: true }

  val malSyncLinksFlow: Flow<Map<String, MalSyncLink>> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.MAL_SYNC_LINKS_JSON].orEmpty()
      if (raw.isBlank()) emptyMap()
      else runCatching { malJson.decodeFromString<Map<String, MalSyncLink>>(raw) }.getOrDefault(emptyMap())
    }

  val preferencesFlow: Flow<PlayerPreferences> =
    context.dataStore.data.map { prefs ->
      val decoderName = prefs[Keys.DECODER_MODE] ?: DecoderMode.HW_PLUS.name
      val decoder = DecoderMode.entries.find { it.name == decoderName } ?: DecoderMode.HW_PLUS
      val modeName = prefs[Keys.ENHANCE_MODE] ?: SmartEnhanceMode.VIVID.name
      val enhanceMode = SmartEnhanceMode.entries.find { it.name == modeName } ?: SmartEnhanceMode.VIVID
      val fontPresetName = prefs[Keys.SUBTITLE_FONT_PRESET] ?: SubtitleFontPreset.ARIAL_ROUNDED.name
      val subtitleFontPreset =
        SubtitleFontPreset.entries.find { it.name == fontPresetName } ?: SubtitleFontPreset.ARIAL_ROUNDED
      val customPath = prefs[Keys.CUSTOM_SUBTITLE_FONT_PATH].orEmpty()
      val customName = prefs[Keys.CUSTOM_SUBTITLE_FONT_NAME].orEmpty()
      val resolvedPreset =
        if (subtitleFontPreset == SubtitleFontPreset.EXTERNAL &&
          (customPath.isBlank() || !File(customPath).exists())
        ) {
          SubtitleFontPreset.ARIAL_ROUNDED
        } else {
          subtitleFontPreset
        }
      PlayerPreferences(
        baseUrl = (prefs[Keys.BASE_URL] ?: PlayerPreferences.DEFAULT_BASE_URL).trimEnd('/'),
        defaultSmartEnhance = prefs[Keys.SMART_ENHANCE] ?: true,
        defaultDecoder = decoder,
        defaultSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
        backgroundPlayEnabled = prefs[Keys.BACKGROUND_PLAY] ?: false,
        enhanceMode = enhanceMode,
        enhanceSharpness = prefs[Keys.ENHANCE_SHARPNESS] ?: enhanceMode.sharpness,
        enhanceContrast = prefs[Keys.ENHANCE_CONTRAST] ?: enhanceMode.contrast,
        enhanceSaturation = prefs[Keys.ENHANCE_SATURATION] ?: enhanceMode.saturation,
        enhanceBrightness = prefs[Keys.ENHANCE_BRIGHTNESS] ?: enhanceMode.brightness,
        subtitleFontPreset = resolvedPreset,
        customSubtitleFontPath = customPath,
        customSubtitleFontName = customName,
        subtitleFontScale = (prefs[Keys.SUBTITLE_FONT_SCALE] ?: 1.0f).coerceIn(0.7f, 1.5f),
        subtitleOutlineThickness =
          (prefs[Keys.SUBTITLE_OUTLINE_THICKNESS] ?: PlayerPreferences.DEFAULT_OUTLINE_THICKNESS)
            .coerceIn(0f, 0.24f),
        subtitleBottomPaddingDp =
          (prefs[Keys.SUBTITLE_BOTTOM_PADDING_DP] ?: PlayerPreferences.DEFAULT_BOTTOM_PADDING_DP)
            .coerceIn(4f, 48f),
      )
    }

  suspend fun updateBaseUrl(url: String) {
    val clean = url.trim().trimEnd('/').let { if (it.startsWith("http")) it else "https://$it" }
    context.dataStore.edit { it[Keys.BASE_URL] = clean }
  }

  suspend fun setDefaultSmartEnhance(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SMART_ENHANCE] = enabled }
  }

  suspend fun setDefaultDecoder(mode: DecoderMode) {
    context.dataStore.edit { it[Keys.DECODER_MODE] = mode.name }
  }

  suspend fun setDefaultSpeed(speed: Float) {
    context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
  }

  suspend fun setBackgroundPlay(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BACKGROUND_PLAY] = enabled }
  }

  suspend fun updateEnhanceTuning(
    mode: SmartEnhanceMode,
    sharpness: Float,
    contrast: Float,
    saturation: Float,
    brightness: Float,
  ) {
    context.dataStore.edit {
      it[Keys.ENHANCE_MODE] = mode.name
      it[Keys.ENHANCE_SHARPNESS] = sharpness
      it[Keys.ENHANCE_CONTRAST] = contrast
      it[Keys.ENHANCE_SATURATION] = saturation
      it[Keys.ENHANCE_BRIGHTNESS] = brightness
    }
  }

  suspend fun setSubtitleFontPreset(preset: SubtitleFontPreset) {
    context.dataStore.edit { it[Keys.SUBTITLE_FONT_PRESET] = preset.name }
  }

  suspend fun updateSubtitleAppearance(
    fontScale: Float,
    outlineThickness: Float,
    bottomPaddingDp: Float,
  ) {
    context.dataStore.edit {
      it[Keys.SUBTITLE_FONT_SCALE] = fontScale.coerceIn(0.7f, 1.5f)
      it[Keys.SUBTITLE_OUTLINE_THICKNESS] = outlineThickness.coerceIn(0f, 0.24f)
      it[Keys.SUBTITLE_BOTTOM_PADDING_DP] = bottomPaddingDp.coerceIn(4f, 48f)
    }
  }

  suspend fun importExternalSubtitleFont(uri: Uri): Result<Pair<String, String>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val displayName = resolveDisplayName(uri) ?: "custom_font.ttf"
        val ext =
          displayName.substringAfterLast('.', "ttf").lowercase().let {
            if (it == "otf" || it == "ttf") it else "ttf"
          }
        val fontDir = File(context.filesDir, "subtitle_fonts").apply { if (!exists()) mkdirs() }
        val destFile = File(fontDir, "subtitle_font_${System.currentTimeMillis()}.$ext")

        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(destFile).use { output ->
            input.copyTo(output)
          }
        } ?: error("Tidak dapat membaca file font yang dipilih.")

        if (!destFile.exists() || destFile.length() < 128L) {
          destFile.delete()
          error("File font tidak valid atau kosong.")
        }

        val header = ByteArray(4)
        destFile.inputStream().use { it.read(header) }
        val isTtf = header[0] == 0x00.toByte() && header[1] == 0x01.toByte() && header[2] == 0x00.toByte() && header[3] == 0x00.toByte()
        val tag = String(header, Charsets.US_ASCII)
        val validMagic = isTtf || tag == "OTTO" || tag == "true" || tag == "ttcf" || tag == "typ1"
        if (!validMagic) {
          destFile.delete()
          error("File bukan font .ttf atau .otf yang valid.")
        }
        runCatching { Typeface.createFromFile(destFile) }.getOrElse {
          destFile.delete()
          error("Gagal memuat font. Pastikan file .ttf atau .otf tidak rusak.")
        }

        // Remove older imported font files to keep storage clean
        fontDir.listFiles()?.forEach { old ->
          if (old.absolutePath != destFile.absolutePath) {
            runCatching { old.delete() }
          }
        }

        context.dataStore.edit {
          it[Keys.SUBTITLE_FONT_PRESET] = SubtitleFontPreset.EXTERNAL.name
          it[Keys.CUSTOM_SUBTITLE_FONT_PATH] = destFile.absolutePath
          it[Keys.CUSTOM_SUBTITLE_FONT_NAME] = displayName
        }
        Pair(destFile.absolutePath, displayName)
      }
    }

  private fun resolveDisplayName(uri: Uri): String? {
    runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) {
            val name = cursor.getString(idx)?.trim()
            if (!name.isNullOrBlank()) return name
          }
        }
      }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
  }

  suspend fun savePendingMalPkce(codeVerifier: String, state: String) {
    context.dataStore.edit {
      it[Keys.MAL_PENDING_VERIFIER] = codeVerifier
      it[Keys.MAL_PENDING_STATE] = state
      it[Keys.MAL_PENDING_CREATED_MS] = System.currentTimeMillis()
    }
  }

  suspend fun consumePendingMalPkce(returnedState: String): String? {
    val prefs = context.dataStore.data.first()
    val expectedState = prefs[Keys.MAL_PENDING_STATE].orEmpty()
    val verifier = prefs[Keys.MAL_PENDING_VERIFIER].orEmpty()
    val createdMs = prefs[Keys.MAL_PENDING_CREATED_MS] ?: 0L

    // Clear immediately so authorization codes/states cannot be replayed
    context.dataStore.edit {
      it.remove(Keys.MAL_PENDING_VERIFIER)
      it.remove(Keys.MAL_PENDING_STATE)
      it.remove(Keys.MAL_PENDING_CREATED_MS)
    }

    if (expectedState.isBlank() || returnedState.isBlank() || verifier.isBlank()) return null
    val stateMatches =
      MessageDigest.isEqual(
        expectedState.toByteArray(Charsets.UTF_8),
        returnedState.toByteArray(Charsets.UTF_8),
      )
    val notExpired = System.currentTimeMillis() - createdMs <= 15 * 60 * 1000L
    return if (stateMatches && notExpired) verifier else null
  }

  suspend fun saveMalSession(session: MalAuthSession) {
    context.dataStore.edit {
      it[Keys.MAL_SESSION_JSON] = malJson.encodeToString(session)
    }
  }

  suspend fun clearMalSession() {
    context.dataStore.edit {
      it.remove(Keys.MAL_SESSION_JSON)
      it.remove(Keys.MAL_PENDING_VERIFIER)
      it.remove(Keys.MAL_PENDING_STATE)
      it.remove(Keys.MAL_PENDING_CREATED_MS)
    }
  }

  suspend fun setMalAutoSync(enabled: Boolean) {
    context.dataStore.edit { it[Keys.MAL_AUTO_SYNC] = enabled }
  }

  suspend fun upsertMalSyncLink(link: MalSyncLink) {
    context.dataStore.edit { prefs ->
      val current =
        prefs[Keys.MAL_SYNC_LINKS_JSON]
          ?.takeIf { it.isNotBlank() }
          ?.let { raw -> runCatching { malJson.decodeFromString<Map<String, MalSyncLink>>(raw) }.getOrNull() }
          .orEmpty()
          .toMutableMap()
      current[link.kuramaAnimeId] = link
      prefs[Keys.MAL_SYNC_LINKS_JSON] = malJson.encodeToString(current)
    }
  }
}
