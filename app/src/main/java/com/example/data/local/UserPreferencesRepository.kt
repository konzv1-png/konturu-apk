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
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DecoderMode
import com.example.data.model.SmartEnhanceMode
import com.example.data.model.SubtitleFontPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
}
