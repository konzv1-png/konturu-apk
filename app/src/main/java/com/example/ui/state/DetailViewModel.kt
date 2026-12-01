package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HistoryEntity
import com.example.data.model.AnimeDetail
import com.example.data.model.EpisodeItem
import com.example.data.model.UiState
import com.example.data.model.VideoSource
import com.example.data.remote.CloudflareChallengeException
import com.example.data.repository.KuramanimeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DownloadPickerState(
  val episode: EpisodeItem,
  val isLoading: Boolean = false,
  val isResolvingSelected: Boolean = false,
  val sources: List<VideoSource> = emptyList(),
  val errorMessage: String? = null,
)

class DetailViewModel(
  private val repository: KuramanimeRepository,
  private val detailUrl: String,
  private val animeIdHint: String,
) : ViewModel() {

  private val _detailState = MutableStateFlow<UiState<AnimeDetail>>(UiState.Loading)
  val detailState: StateFlow<UiState<AnimeDetail>> = _detailState.asStateFlow()

  private val _lastHistory = MutableStateFlow<HistoryEntity?>(null)
  val lastHistory: StateFlow<HistoryEntity?> = _lastHistory.asStateFlow()

  private val _downloadPickerState = MutableStateFlow<DownloadPickerState?>(null)
  val downloadPickerState: StateFlow<DownloadPickerState?> = _downloadPickerState.asStateFlow()

  private val _downloadFeedbackMessage = MutableStateFlow<String?>(null)
  val downloadFeedbackMessage: StateFlow<String?> = _downloadFeedbackMessage.asStateFlow()

  val isBookmarked: StateFlow<Boolean> =
    repository
      .observeIsBookmarked(animeIdHint)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

  init {
    loadDetail()
  }

  fun loadDetail() {
    viewModelScope.launch {
      _detailState.value = UiState.Loading
      try {
        val detail = repository.getAnimeDetail(detailUrl)
        _detailState.value = UiState.Success(detail)
        val hist = repository.getHistoryForAnime(detail.id)
        _lastHistory.value = hist
        // Silently pre-warm resume/latest episode and Episode 1 in background for instant playback
        val targetEp =
          hist?.let { h -> detail.episodes.find { it.number == h.episodeNumber } }
            ?: detail.episodes.firstOrNull()
        if (targetEp != null) {
          repository.prefetchEpisodeStream(targetEp.watchUrl, detail.title, targetEp.number)
        }
        val firstEp = detail.episodes.lastOrNull()
        if (firstEp != null && firstEp.watchUrl != targetEp?.watchUrl) {
          repository.prefetchEpisodeStream(firstEp.watchUrl, detail.title, firstEp.number)
        }
      } catch (e: CloudflareChallengeException) {
        _detailState.value =
          UiState.Error(
            message = e.message ?: "Verifikasi browser dibutuhkan",
            needsBrowserVerification = true,
            targetUrl = e.url,
          )
      } catch (e: Exception) {
        _detailState.value =
          UiState.Error(
            message = e.message ?: "Gagal memuat detail anime.",
            targetUrl = detailUrl,
          )
      }
    }
  }

  fun toggleBookmark() {
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    viewModelScope.launch { repository.toggleBookmark(detail, isBookmarked.value) }
  }

  fun openDownloadPicker(episode: EpisodeItem) {
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    viewModelScope.launch {
      _downloadPickerState.value = DownloadPickerState(episode = episode, isLoading = true)
      try {
        val stream = repository.getEpisodeStream(episode.watchUrl, detail.title, episode.number)
        val sorted =
          stream.sources.sortedWith(
            compareBy(
              { src ->
                when {
                  src.streamUrl.contains(".m3u8", ignoreCase = true) -> 4
                  src.isDirectStream -> 0
                  src.isDownloadMirror && src.streamUrl.contains("pixeldrain", true) -> 1
                  src.isDownloadMirror -> 2
                  else -> 3
                }
              },
              { src ->
                when {
                  src.quality.contains("1080", true) -> 0
                  src.quality.contains("720", true) -> 1
                  src.quality.contains("480", true) -> 2
                  src.quality.contains("360", true) -> 3
                  else -> 4
                }
              },
            ),
          )
        _downloadPickerState.value =
          DownloadPickerState(
            episode = episode,
            isLoading = false,
            sources = sorted,
            errorMessage =
              if (sorted.isEmpty()) "Tidak ada server unduhan yang ditemukan untuk episode ini."
              else null,
          )
      } catch (e: Exception) {
        _downloadPickerState.value =
          DownloadPickerState(
            episode = episode,
            isLoading = false,
            errorMessage = e.message ?: "Gagal memuat daftar resolusi & server unduhan.",
          )
      }
    }
  }

  fun confirmDownloadWithSource(source: VideoSource) {
    val picker = _downloadPickerState.value ?: return
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    if (picker.isResolvingSelected) return

    viewModelScope.launch {
      _downloadPickerState.value = picker.copy(isResolvingSelected = true, errorMessage = null)
      val resolved =
        if (!source.isDirectStream || source.streamUrl.contains("pixeldrain", true)) {
          runCatching { repository.resolveVideoSource(source, picker.episode.watchUrl) }
            .getOrDefault(source)
        } else {
          source
        }

      if (!resolved.isDirectStream) {
        _downloadPickerState.value =
          picker.copy(
            isResolvingSelected = false,
            errorMessage = "Server ${source.serverName} tidak menyediakan tautan file langsung. Silakan pilih server lain (misalnya Kuramadrive atau Pixeldrain).",
          )
        return@launch
      }
      if (resolved.streamUrl.contains(".m3u8", ignoreCase = true)) {
        _downloadPickerState.value =
          picker.copy(
            isResolvingSelected = false,
            errorMessage = "Server HLS (.m3u8) hanya untuk streaming. Pilih server MP4/MKV atau Pixeldrain untuk mengunduh.",
          )
        return@launch
      }

      repository.startEpisodeDownload(
        animeId = detail.id,
        slug = detail.slug,
        animeTitle = detail.title,
        posterUrl = detail.posterUrl,
        episodeNumber = picker.episode.number,
        episodeLabel = picker.episode.label,
        watchUrl = picker.episode.watchUrl,
        preferredSource = resolved,
      )
      _downloadPickerState.value = null
      _downloadFeedbackMessage.value =
        "Mengunduh ${picker.episode.label} (${resolved.quality} • ${resolved.serverName})"
    }
  }

  fun dismissDownloadPicker() {
    _downloadPickerState.value = null
  }

  fun clearDownloadFeedback() {
    _downloadFeedbackMessage.value = null
  }

  companion object {
    fun factory(
      repository: KuramanimeRepository,
      detailUrl: String,
      animeIdHint: String,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return DetailViewModel(repository, detailUrl, animeIdHint) as T
        }
      }
  }
}
