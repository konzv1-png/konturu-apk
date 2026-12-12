package com.example.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AspectRatioMode
import com.example.data.model.DecoderMode
import com.example.data.model.EpisodeStreamResult
import com.example.data.model.SmartEnhanceConfig
import com.example.data.model.SmartEnhanceMode
import com.example.data.model.SubtitleFontPreset
import com.example.data.model.UiState
import com.example.data.model.VideoSource
import com.example.data.remote.CloudflareChallengeException
import com.example.data.repository.KuramanimeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class PlayerUiSettings(
  val smartEnhance: SmartEnhanceConfig = SmartEnhanceConfig(),
  val decoderMode: DecoderMode = DecoderMode.HW_PLUS,
  val playbackSpeed: Float = 1.0f,
  val aspectRatio: AspectRatioMode = AspectRatioMode.FIT,
  val isMuted: Boolean = false,
  val isLocked: Boolean = false,
  val isMirrored: Boolean = false,
  val isVerticalFlipped: Boolean = false,
  val nightMode: Boolean = false,
  val volumeBoost: Boolean = false,
  val backgroundPlay: Boolean = false,
  val isLooping: Boolean = false,
  val abRepeatStartMs: Long? = null,
  val abRepeatEndMs: Long? = null,
  val sleepTimerMinutes: Int? = null,
  val subtitleFontPreset: SubtitleFontPreset = SubtitleFontPreset.ARIAL_ROUNDED,
  val customSubtitleFontPath: String = "",
  val customSubtitleFontName: String = "",
  val subtitleFontScale: Float = 1.0f,
  val subtitleOutlineThickness: Float = 0.085f,
  val subtitleBottomPaddingDp: Float = 16f,
)

class PlayerViewModel(
  private val repository: KuramanimeRepository,
  private val animeId: String,
  private val slug: String,
  private val animeTitle: String,
  private val posterUrl: String,
  private val detailUrl: String,
  initialWatchUrl: String,
  initialEpisodeNumber: Int,
) : ViewModel() {

  private val _streamState = MutableStateFlow<UiState<EpisodeStreamResult>>(UiState.Loading)
  val streamState: StateFlow<UiState<EpisodeStreamResult>> = _streamState.asStateFlow()

  private val _selectedSource = MutableStateFlow<VideoSource?>(null)
  val selectedSource: StateFlow<VideoSource?> = _selectedSource.asStateFlow()

  private val _isResolvingSource = MutableStateFlow(false)
  val isResolvingSource: StateFlow<Boolean> = _isResolvingSource.asStateFlow()

  private val _switchErrorMessage = MutableStateFlow<String?>(null)
  val switchErrorMessage: StateFlow<String?> = _switchErrorMessage.asStateFlow()

  private val _settings = MutableStateFlow(PlayerUiSettings())
  val settings: StateFlow<PlayerUiSettings> = _settings.asStateFlow()

  private val _currentWatchUrl = MutableStateFlow(initialWatchUrl)
  private val _currentEpisodeNumber = MutableStateFlow(initialEpisodeNumber)
  private val _resumePositionMs = MutableStateFlow(0L)
  val resumePositionMs: StateFlow<Long> = _resumePositionMs.asStateFlow()

  private val failedSourceUrls = linkedSetOf<String>()
  private var lastAutoSyncedEpisode: Int? = null

  init {
    viewModelScope.launch {
      val prefs = repository.preferencesFlow.first()
      _settings.value =
        _settings.value.copy(
          smartEnhance =
            SmartEnhanceConfig(
              enabled = prefs.defaultSmartEnhance,
              mode = prefs.enhanceMode,
              sharpness = prefs.enhanceSharpness,
              contrast = prefs.enhanceContrast,
              saturation = prefs.enhanceSaturation,
              brightness = prefs.enhanceBrightness,
            ),
          decoderMode = prefs.defaultDecoder,
          playbackSpeed = prefs.defaultSpeed,
          backgroundPlay = prefs.backgroundPlayEnabled,
          subtitleFontPreset = prefs.subtitleFontPreset,
          customSubtitleFontPath = prefs.customSubtitleFontPath,
          customSubtitleFontName = prefs.customSubtitleFontName,
          subtitleFontScale = prefs.subtitleFontScale,
          subtitleOutlineThickness = prefs.subtitleOutlineThickness,
          subtitleBottomPaddingDp = prefs.subtitleBottomPaddingDp,
        )
      val history = repository.getHistoryForAnime(animeId)
      if (history != null && history.episodeNumber == initialEpisodeNumber) {
        _resumePositionMs.value = history.positionMs
      }
      loadEpisode(_currentWatchUrl.value, _currentEpisodeNumber.value)
    }
  }

  fun loadEpisode(watchUrl: String, episodeNumber: Int, forceRefresh: Boolean = false) {
    _currentWatchUrl.value = watchUrl
    _currentEpisodeNumber.value = episodeNumber
    failedSourceUrls.clear()
    viewModelScope.launch {
      _streamState.value = UiState.Loading
      _selectedSource.value = null
      _switchErrorMessage.value = null
      try {
        val offlinePath = repository.getOfflineEpisodePath(animeId, episodeNumber)
        if (!offlinePath.isNullOrBlank()) {
          val localSource =
            VideoSource(
              serverName = "Offline Storage",
              quality = "Local HD",
              streamUrl = "file://$offlinePath",
              isDirectStream = true,
            )
          val result =
            EpisodeStreamResult(
              animeTitle = animeTitle,
              episodeLabel = "Episode $episodeNumber",
              episodeNumber = episodeNumber,
              watchPageUrl = watchUrl,
              sources = listOf(localSource),
            )
          _selectedSource.value = localSource
          _streamState.value = UiState.Success(result)
          return@launch
        }

        val result = repository.getEpisodeStream(watchUrl, animeTitle, episodeNumber, forceRefresh = forceRefresh)
        var finalResult = result
        var preferred =
          finalResult.sources.firstOrNull { it.isDirectStream && it.quality.contains("720", true) }
            ?: finalResult.sources.firstOrNull {
              it.isDirectStream && !it.quality.contains("480", true) && !it.quality.contains("360", true)
            }
            ?: finalResult.sources.firstOrNull { it.isDirectStream }

        // If no direct stream was found yet, try resolving the top 2 download/embed mirrors right now
        if (preferred == null && finalResult.sources.isNotEmpty()) {
          val candidates =
            finalResult.sources.filter { !it.isDirectStream }.take(2)
          for (cand in candidates) {
            val resolved = runCatching { repository.resolveVideoSource(cand, watchUrl) }.getOrNull()
            if (resolved != null && resolved.isDirectStream) {
              val updated =
                finalResult.sources.map { item ->
                  if (item.streamUrl == cand.streamUrl && item.serverName == cand.serverName) resolved
                  else item
                }
              finalResult = finalResult.copy(sources = updated)
              preferred = resolved
              break
            }
          }
        }

        if (preferred == null) {
          preferred = finalResult.sources.firstOrNull { !it.isDownloadMirror }
        }
        _selectedSource.value = preferred
        if (finalResult.sources.isEmpty() || preferred == null) {
          _streamState.value =
            UiState.Error(
              message = "Sumber video tidak ditemukan atau terhalang Cloudflare. Ketuk Coba Lagi atau Verifikasi Browser.",
              needsBrowserVerification = true,
              targetUrl = watchUrl,
            )
        } else {
          _streamState.value = UiState.Success(finalResult)
          finalResult.nextEpisodeUrl?.takeIf { it.isNotBlank() }?.let { nextUrl ->
            repository.prefetchEpisodeStream(nextUrl, animeTitle, episodeNumber + 1)
          }
          // Pre-resolve secondary 720p Extra 1 mirror (e.g. Softsub) in background without delaying playback
          val secondaryMirror =
            finalResult.sources.firstOrNull {
              !it.isDirectStream &&
                it.isDownloadMirror &&
                it.quality.contains("720", true) &&
                (it.serverName.contains("Extra 1", true) || it.streamUrl.contains("pixeldrain", true)) &&
                it != preferred
            }
          if (secondaryMirror != null) {
            viewModelScope.launch {
              val resolved = runCatching { repository.resolveVideoSource(secondaryMirror, watchUrl) }.getOrNull()
              if (resolved != null && resolved.streamUrl != secondaryMirror.streamUrl) {
                val latestSuccess = _streamState.value as? UiState.Success ?: return@launch
                val updated =
                  latestSuccess.data.sources.map { item ->
                    if (item.streamUrl == secondaryMirror.streamUrl && item.serverName == secondaryMirror.serverName) resolved
                    else item
                  }
                _streamState.value = UiState.Success(latestSuccess.data.copy(sources = updated))
              }
            }
          }
        }
      } catch (e: CloudflareChallengeException) {
        _streamState.value =
          UiState.Error(
            message = e.message ?: "Verifikasi browser dibutuhkan",
            needsBrowserVerification = true,
            targetUrl = e.url,
          )
      } catch (e: Exception) {
        _streamState.value =
          UiState.Error(
            message = e.message ?: "Gagal memuat stream video.",
            targetUrl = watchUrl,
          )
      }
    }
  }

  fun clearSwitchError() {
    _switchErrorMessage.value = null
  }

  fun selectSource(source: VideoSource) {
    val isNativePromotion = source.serverName.endsWith("(Native)")
    if (isNativePromotion && source.streamUrl in failedSourceUrls) {
      return
    }
    val isDirectPixeldrainApi =
      source.isDirectStream &&
        source.streamUrl.contains("pixeldrain", ignoreCase = true) &&
        (source.streamUrl.contains("/api/file/", ignoreCase = true) ||
          source.streamUrl.contains("/api/filesystem/", ignoreCase = true))

    if (source.isDirectStream && (!isDirectPixeldrainApi || isNativePromotion)) {
      _selectedSource.value = source
      return
    }
    val previousSource = _selectedSource.value
    viewModelScope.launch {
      _isResolvingSource.value = true
      val resolved =
        runCatching { repository.resolveVideoSource(source, _currentWatchUrl.value) }
          .getOrDefault(source)
      _isResolvingSource.value = false

      val currentSuccess = _streamState.value as? UiState.Success
      if (currentSuccess != null && resolved != source) {
        val updatedList =
          currentSuccess.data.sources.map { item ->
            if (item.streamUrl == source.streamUrl && item.serverName == source.serverName) resolved
            else item
          }
        _streamState.value = UiState.Success(currentSuccess.data.copy(sources = updatedList))
      }

      val isPixeldrainMirror =
        resolved.streamUrl.contains("pixeldrain", ignoreCase = true) ||
          source.serverName.contains("pixeldrain", ignoreCase = true)

      if (resolved.isDirectStream) {
        _selectedSource.value = resolved
      } else if (isPixeldrainMirror || !source.isDownloadMirror) {
        // Open Pixeldrain page (/d/<id>, /u/<id>, /l/<id>, or redirect wrapper) inside EmbedWebViewPlayer
        // instead of rejecting the server switch.
        _selectedSource.value = resolved
      } else if (previousSource != null) {
        _switchErrorMessage.value =
          "Server ${source.serverName} tidak dapat diputar langsung, tetap di server aktif."
      } else {
        _selectedSource.value = resolved
      }
    }
  }

  fun fallbackToNextDirectSource(failedSource: VideoSource, isNetworkError: Boolean = false) {
    failedSourceUrls.add(failedSource.streamUrl)
    val currentSuccess = _streamState.value as? UiState.Success ?: return
    if (isNetworkError && failedSourceUrls.size >= 2) {
      _selectedSource.value = null
      _streamState.value =
        UiState.Error(
          message = "Tidak ada koneksi internet atau server tidak dapat dijangkau. Periksa jaringan lalu coba lagi.",
          targetUrl = _currentWatchUrl.value,
        )
      return
    }
    if (!isNetworkError &&
      failedSource.streamUrl.contains("pixeldrain", ignoreCase = true) &&
      (failedSource.streamUrl.contains("/api/file/", ignoreCase = true) ||
        failedSource.streamUrl.contains("/api/filesystem/", ignoreCase = true))
    ) {
      val webFallbackUrl =
        com.example.data.remote.WebViewHtmlFetcher.extractPixeldrainWebPageUrl(failedSource.streamUrl)
      if (!webFallbackUrl.isNullOrBlank() && webFallbackUrl !in failedSourceUrls) {
        _switchErrorMessage.value = "Membuka pemutar web Pixeldrain..."
        _selectedSource.value =
          failedSource.copy(
            streamUrl = webFallbackUrl,
            isDirectStream = false,
            headers = mapOf("Referer" to "https://pixeldrain.com/"),
          )
        return
      }
    }
    val nextDirect =
      currentSuccess.data.sources.firstOrNull {
        it.isDirectStream &&
          it.streamUrl !in failedSourceUrls &&
          (it.streamUrl != failedSource.streamUrl || it.serverName != failedSource.serverName)
      }
    if (nextDirect != null) {
      _switchErrorMessage.value =
        if (isNetworkError) "Jaringan ke ${failedSource.serverName} gagal, mencoba ${nextDirect.serverName}..."
        else "Server ${failedSource.serverName} bermasalah, beralih ke ${nextDirect.serverName} (${nextDirect.quality})."
      _selectedSource.value = nextDirect
    } else if (isNetworkError) {
      _selectedSource.value = null
      _streamState.value =
        UiState.Error(
          message = "Tidak ada koneksi internet atau host video tidak ditemukan. Periksa jaringan lalu ketuk Coba Lagi.",
          targetUrl = _currentWatchUrl.value,
        )
    } else {
      _switchErrorMessage.value = "Gagal memutar dari server ${failedSource.serverName}."
    }
  }

  fun toggleSmartEnhance(): Boolean {
    val next = !_settings.value.smartEnhance.enabled
    _settings.value =
      _settings.value.copy(smartEnhance = _settings.value.smartEnhance.copy(enabled = next))
    viewModelScope.launch { repository.setDefaultSmartEnhance(next) }
    return next
  }

  fun selectEnhanceMode(mode: SmartEnhanceMode) {
    val current = _settings.value.smartEnhance
    val updated =
      if (mode == SmartEnhanceMode.CUSTOM) {
        current.copy(enabled = true, mode = mode)
      } else {
        current.copy(
          enabled = true,
          mode = mode,
          sharpness = mode.sharpness,
          contrast = mode.contrast,
          saturation = mode.saturation,
          brightness = mode.brightness,
        )
      }
    updateSmartEnhanceConfig(updated)
  }

  fun updateSmartEnhanceConfig(config: SmartEnhanceConfig) {
    _settings.value = _settings.value.copy(smartEnhance = config)
    viewModelScope.launch {
      repository.setDefaultSmartEnhance(config.enabled)
      repository.updateEnhanceTuning(
        mode = config.mode,
        sharpness = config.sharpness,
        contrast = config.contrast,
        saturation = config.saturation,
        brightness = config.brightness,
      )
    }
  }

  fun setDecoderMode(mode: DecoderMode) {
    _settings.value = _settings.value.copy(decoderMode = mode)
    viewModelScope.launch { repository.setDefaultDecoder(mode) }
  }

  fun cyclePlaybackSpeed(): Float {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val idx = speeds.indexOfFirst { kotlin.math.abs(it - _settings.value.playbackSpeed) < 0.05f }
    val next = speeds[(idx + 1) % speeds.size]
    _settings.value = _settings.value.copy(playbackSpeed = next)
    return next
  }

  fun setPlaybackSpeed(speed: Float) {
    _settings.value = _settings.value.copy(playbackSpeed = speed)
  }

  fun cycleAspectRatio(): AspectRatioMode {
    val modes = AspectRatioMode.entries
    val next = modes[(modes.indexOf(_settings.value.aspectRatio) + 1) % modes.size]
    _settings.value = _settings.value.copy(aspectRatio = next)
    return next
  }

  fun setAspectRatio(mode: AspectRatioMode) {
    _settings.value = _settings.value.copy(aspectRatio = mode)
  }

  fun toggleLock() {
    _settings.value = _settings.value.copy(isLocked = !_settings.value.isLocked)
  }

  fun toggleMute() {
    _settings.value = _settings.value.copy(isMuted = !_settings.value.isMuted)
  }

  fun toggleMirror() {
    _settings.value = _settings.value.copy(isMirrored = !_settings.value.isMirrored)
  }

  fun toggleVerticalFlip() {
    _settings.value = _settings.value.copy(isVerticalFlipped = !_settings.value.isVerticalFlipped)
  }

  fun toggleNightMode() {
    _settings.value = _settings.value.copy(nightMode = !_settings.value.nightMode)
  }

  fun toggleVolumeBoost() {
    _settings.value = _settings.value.copy(volumeBoost = !_settings.value.volumeBoost)
  }

  fun toggleBackgroundPlay() {
    val next = !_settings.value.backgroundPlay
    _settings.value = _settings.value.copy(backgroundPlay = next)
    viewModelScope.launch { repository.setBackgroundPlay(next) }
  }

  fun toggleLoop() {
    _settings.value = _settings.value.copy(isLooping = !_settings.value.isLooping)
  }

  fun selectSubtitleFontPreset(preset: SubtitleFontPreset) {
    _settings.value = _settings.value.copy(subtitleFontPreset = preset)
    viewModelScope.launch { repository.setSubtitleFontPreset(preset) }
    val label =
      if (preset == SubtitleFontPreset.EXTERNAL && _settings.value.customSubtitleFontName.isNotBlank()) {
        _settings.value.customSubtitleFontName
      } else {
        preset.label
      }
    _switchErrorMessage.value = "Font subtitle: $label"
  }

  fun importExternalSubtitleFont(uri: Uri) {
    viewModelScope.launch {
      val result = repository.importExternalSubtitleFont(uri)
      result.onSuccess { (path, name) ->
        _settings.value =
          _settings.value.copy(
            subtitleFontPreset = SubtitleFontPreset.EXTERNAL,
            customSubtitleFontPath = path,
            customSubtitleFontName = name,
          )
        _switchErrorMessage.value = "Font eksternal diterapkan: $name"
      }.onFailure { err ->
        _switchErrorMessage.value = err.message ?: "Gagal memuat file font eksternal."
      }
    }
  }

  fun updateSubtitleAppearance(
    fontScale: Float,
    outlineThickness: Float,
    bottomPaddingDp: Float,
  ) {
    val cleanScale = fontScale.coerceIn(0.7f, 1.5f)
    val cleanOutline = outlineThickness.coerceIn(0f, 0.24f)
    val cleanBottom = bottomPaddingDp.coerceIn(4f, 48f)
    _settings.value =
      _settings.value.copy(
        subtitleFontScale = cleanScale,
        subtitleOutlineThickness = cleanOutline,
        subtitleBottomPaddingDp = cleanBottom,
      )
    viewModelScope.launch {
      repository.updateSubtitleAppearance(cleanScale, cleanOutline, cleanBottom)
    }
  }

  fun setSleepTimer(minutes: Int?) {
    _settings.value = _settings.value.copy(sleepTimerMinutes = minutes)
  }

  fun toggleAbRepeat(currentPosMs: Long) {
    val current = _settings.value
    _settings.value =
      when {
        current.abRepeatStartMs == null -> current.copy(abRepeatStartMs = currentPosMs)
        current.abRepeatEndMs == null ->
          if (currentPosMs > current.abRepeatStartMs) current.copy(abRepeatEndMs = currentPosMs)
          else current.copy(abRepeatStartMs = null, abRepeatEndMs = null)
        else -> current.copy(abRepeatStartMs = null, abRepeatEndMs = null)
      }
  }

  fun persistProgress(positionMs: Long, durationMs: Long) {
    if (durationMs <= 0L) return
    val currentEp = _currentEpisodeNumber.value
    val ratio = positionMs.toFloat() / durationMs.toFloat()
    viewModelScope.launch {
      repository.saveWatchProgress(
        animeId = animeId,
        slug = slug,
        animeTitle = animeTitle,
        posterUrl = posterUrl,
        detailUrl = detailUrl,
        episodeNumber = currentEp,
        episodeLabel = "Episode $currentEp",
        watchUrl = _currentWatchUrl.value,
        positionMs = positionMs,
        durationMs = durationMs,
      )
      if (ratio >= 0.70f && lastAutoSyncedEpisode != currentEp) {
        lastAutoSyncedEpisode = currentEp
        val synced =
          repository.autoSyncEpisodeIfConnected(
            kuramaAnimeId = animeId,
            title = animeTitle,
            episodeNumber = currentEp,
          )
        if (synced != null) {
          _switchErrorMessage.value =
            "MyAnimeList: ${synced.syncedStatus.labelId} (Ep ${synced.syncedWatchedEpisodes})"
        }
      }
    }
  }

  companion object {
    fun factory(
      repository: KuramanimeRepository,
      animeId: String,
      slug: String,
      animeTitle: String,
      posterUrl: String,
      detailUrl: String,
      watchUrl: String,
      episodeNumber: Int,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return PlayerViewModel(
            repository = repository,
            animeId = animeId,
            slug = slug,
            animeTitle = animeTitle,
            posterUrl = posterUrl,
            detailUrl = detailUrl,
            initialWatchUrl = watchUrl,
            initialEpisodeNumber = episodeNumber,
          ) as T
        }
      }
  }
}
