package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HistoryEntity
import com.example.data.model.AnimeDetail
import com.example.data.model.EpisodeItem
import com.example.data.model.MalAnimeCandidate
import com.example.data.model.MalAnimeExtendedInfo
import com.example.data.model.MalAuthSession
import com.example.data.model.MalStatus
import com.example.data.model.MalSyncLink
import com.example.data.model.PvDirectStream
import com.example.data.model.UiState
import com.example.data.model.VideoSource
import com.example.data.remote.CloudflareChallengeException
import com.example.data.repository.KuramanimeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class DownloadPickerState(
  val episode: EpisodeItem,
  val isLoading: Boolean = false,
  val isResolvingSelected: Boolean = false,
  val sources: List<VideoSource> = emptyList(),
  val errorMessage: String? = null,
)

data class MalSyncPickerState(
  val searchQuery: String = "",
  val isLoading: Boolean = false,
  val isSaving: Boolean = false,
  val candidates: List<MalAnimeCandidate> = emptyList(),
  val selectedCandidate: MalAnimeCandidate? = null,
  val selectedStatus: MalStatus = MalStatus.WATCHING,
  val watchedEpisodes: Int = 0,
  val selectedScore: Int = 0,
  val errorMessage: String? = null,
)

data class MalExtendedInfoState(
  val isLoading: Boolean = false,
  val data: MalAnimeExtendedInfo? = null,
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

  private val _malSyncPickerState = MutableStateFlow<MalSyncPickerState?>(null)
  val malSyncPickerState: StateFlow<MalSyncPickerState?> = _malSyncPickerState.asStateFlow()

  private val _malExtendedInfoState = MutableStateFlow(MalExtendedInfoState())
  val malExtendedInfoState: StateFlow<MalExtendedInfoState> = _malExtendedInfoState.asStateFlow()
  private var malInfoJob: Job? = null

  private val _pvStreamCandidates = MutableStateFlow<List<PvDirectStream>>(emptyList())
  val pvStreamCandidates: StateFlow<List<PvDirectStream>> = _pvStreamCandidates.asStateFlow()

  private val _selectedPvIndex = MutableStateFlow(0)
  val selectedPvIndex: StateFlow<Int> = _selectedPvIndex.asStateFlow()

  private val _isResolvingPv = MutableStateFlow(false)
  val isResolvingPv: StateFlow<Boolean> = _isResolvingPv.asStateFlow()
  private var pvResolveJob: Job? = null
  private var lastResolvedPvKey: String? = null

  val malSession: StateFlow<MalAuthSession?> =
    repository.malSessionFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val malLink: StateFlow<MalSyncLink?> =
    repository.malSyncLinksFlow
      .map { links ->
        val resolvedId = (_detailState.value as? UiState.Success)?.data?.id ?: animeIdHint
        links[resolvedId] ?: links[animeIdHint]
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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
        loadMalExtendedInfo(detail)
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

  fun openMalSyncDialog() {
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    val existingLink = malLink.value
    val histEpisode = _lastHistory.value?.episodeNumber ?: 0
    val initialWatched = maxOf(existingLink?.syncedWatchedEpisodes ?: 0, histEpisode)
    val totalHint = detail.totalEpisodes.filter { it.isDigit() }.toIntOrNull() ?: detail.episodes.size
    val initialStatus =
      existingLink?.syncedStatus
        ?: if (totalHint > 0 && initialWatched >= totalHint) MalStatus.COMPLETED else MalStatus.WATCHING

    _malSyncPickerState.value =
      MalSyncPickerState(
        searchQuery = existingLink?.malTitle ?: detail.title,
        isLoading = true,
        selectedStatus = initialStatus,
        watchedEpisodes = initialWatched,
        selectedScore = existingLink?.syncedScore ?: 0,
      )
    searchMalCandidates(existingLink?.malTitle ?: detail.title, useDetailHints = true)
  }

  fun searchMalCandidates(query: String, useDetailHints: Boolean = false) {
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    val current = _malSyncPickerState.value ?: return
    _malSyncPickerState.value = current.copy(searchQuery = query, isLoading = true, errorMessage = null)
    viewModelScope.launch {
      val existingLink = malLink.value
      repository
        .findMalMatchesForAnime(
          title = query,
          altTitle = if (useDetailHints) detail.alternativeTitle else "",
          malIdHint = if (useDetailHints) detail.malIdHint else null,
          existingMalId = if (useDetailHints) existingLink?.malId else null,
        )
        .onSuccess { candidates ->
          val picked =
            candidates.find { it.malId == existingLink?.malId }
              ?: candidates.firstOrNull()
          val latest = _malSyncPickerState.value ?: return@onSuccess
          val bestWatched = maxOf(latest.watchedEpisodes, picked?.myWatchedEpisodes ?: 0)
          val bestStatus =
            picked?.myStatus
              ?: existingLink?.syncedStatus
              ?: latest.selectedStatus
          _malSyncPickerState.value =
            latest.copy(
              isLoading = false,
              candidates = candidates,
              selectedCandidate = picked,
              selectedStatus = bestStatus,
              watchedEpisodes = bestWatched,
              selectedScore = picked?.myScore?.takeIf { it > 0 } ?: latest.selectedScore,
              errorMessage =
                if (candidates.isEmpty()) "Anime tidak ditemukan di MyAnimeList. Coba ubah kata kunci."
                else null,
            )
        }
        .onFailure { err ->
          val latest = _malSyncPickerState.value ?: return@onFailure
          _malSyncPickerState.value =
            latest.copy(
              isLoading = false,
              errorMessage = err.message ?: "Gagal mencari anime di MyAnimeList.",
            )
        }
    }
  }

  fun selectMalCandidate(candidate: MalAnimeCandidate) {
    val current = _malSyncPickerState.value ?: return
    val histEp = _lastHistory.value?.episodeNumber ?: 0
    _malSyncPickerState.value =
      current.copy(
        selectedCandidate = candidate,
        selectedStatus = candidate.myStatus ?: current.selectedStatus,
        watchedEpisodes = maxOf(histEp, candidate.myWatchedEpisodes, current.watchedEpisodes),
        selectedScore = candidate.myScore.takeIf { it > 0 } ?: current.selectedScore,
      )
  }

  fun updateMalDialogStatus(status: MalStatus) {
    val current = _malSyncPickerState.value ?: return
    val detail = (_detailState.value as? UiState.Success)?.data
    val totalEps =
      current.selectedCandidate?.numEpisodes?.takeIf { it > 0 }
        ?: detail?.totalEpisodes?.filter { it.isDigit() }?.toIntOrNull()
        ?: detail?.episodes?.size
        ?: 0
    val nextWatched =
      if (status == MalStatus.COMPLETED && totalEps > 0) totalEps
      else current.watchedEpisodes
    _malSyncPickerState.value = current.copy(selectedStatus = status, watchedEpisodes = nextWatched)
  }

  fun updateMalDialogEpisodes(episodes: Int) {
    val current = _malSyncPickerState.value ?: return
    val maxEps = current.selectedCandidate?.numEpisodes?.takeIf { it > 0 }
    val clamped = if (maxEps != null) episodes.coerceIn(0, maxEps) else episodes.coerceAtLeast(0)
    _malSyncPickerState.value = current.copy(watchedEpisodes = clamped)
  }

  fun updateMalDialogScore(score: Int) {
    val current = _malSyncPickerState.value ?: return
    _malSyncPickerState.value = current.copy(selectedScore = score.coerceIn(0, 10))
  }

  fun submitMalSync() {
    val current = _malSyncPickerState.value ?: return
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    val chosen = current.selectedCandidate ?: run {
      _malSyncPickerState.value = current.copy(errorMessage = "Pilih judul anime dari MyAnimeList terlebih dahulu.")
      return
    }
    if (current.isSaving) return
    _malSyncPickerState.value = current.copy(isSaving = true, errorMessage = null)
    viewModelScope.launch {
      repository
        .syncAnimeToMal(
          kuramaAnimeId = detail.id,
          title = detail.title,
          altTitle = detail.alternativeTitle,
          totalEpisodesHint = detail.totalEpisodes,
          watchedEpisodeNumber = current.watchedEpisodes,
          forceStatus = current.selectedStatus,
          score = current.selectedScore.takeIf { it > 0 },
          selectedCandidate = chosen,
          malIdHint = detail.malIdHint,
        )
        .onSuccess { link ->
          _malSyncPickerState.value = null
          _downloadFeedbackMessage.value =
            "Tersinkron ke MAL: ${link.syncedStatus.labelId} (Ep ${link.syncedWatchedEpisodes})"
          loadMalExtendedInfo(detail, overrideMalId = link.malId)
        }
        .onFailure { err ->
          val latest = _malSyncPickerState.value ?: return@onFailure
          _malSyncPickerState.value =
            latest.copy(
              isSaving = false,
              errorMessage = err.message ?: "Gagal menyimpan status ke MyAnimeList.",
            )
        }
    }
  }

  fun quickMarkCompletedOnMal() {
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    viewModelScope.launch {
      val epCount =
        detail.totalEpisodes.filter { it.isDigit() }.toIntOrNull()
          ?: detail.episodes.maxOfOrNull { it.number }
          ?: 1
      repository
        .syncAnimeToMal(
          kuramaAnimeId = detail.id,
          title = detail.title,
          altTitle = detail.alternativeTitle,
          totalEpisodesHint = detail.totalEpisodes,
          watchedEpisodeNumber = epCount,
          forceStatus = MalStatus.COMPLETED,
          malIdHint = detail.malIdHint,
        )
        .onSuccess { link ->
          _downloadFeedbackMessage.value = "MAL diperbarui: ${link.malTitle} (${link.syncedStatus.labelId})"
        }
        .onFailure { err ->
          _downloadFeedbackMessage.value = err.message ?: "Gagal menyinkronkan ke MyAnimeList."
        }
    }
  }

  fun dismissMalSyncDialog() {
    _malSyncPickerState.value = null
  }

  fun selectPvIndex(index: Int) {
    val detail = (_detailState.value as? UiState.Success)?.data ?: return
    val info = _malExtendedInfoState.value.data
    val promos = info?.promoVideos.orEmpty()
    val safeIndex = index.coerceIn(0, (promos.size - 1).coerceAtLeast(0))
    _selectedPvIndex.value = safeIndex
    val ytId = promos.getOrNull(safeIndex)?.youtubeId
    resolvePvForDetail(
      detail = detail,
      youtubeId = ytId,
      malId = info?.malId?.takeIf { it > 0 } ?: detail.malIdHint,
      extraTitles = buildExtraSeasonTitles(info),
    )
  }

  private fun buildExtraSeasonTitles(info: MalAnimeExtendedInfo?): List<String> {
    if (info == null) return emptyList()
    return buildList {
      if (info.englishTitle.isNotBlank()) add(info.englishTitle)
      if (info.title.isNotBlank()) add(info.title)
      addAll(info.synonyms.filter { it.isNotBlank() })
    }.distinctBy { it.lowercase() }
  }

  private fun resolvePvForDetail(
    detail: AnimeDetail,
    youtubeId: String?,
    malId: Int?,
    extraTitles: List<String> = emptyList(),
  ) {
    val key = "${youtubeId.orEmpty()}|${malId ?: 0}|${detail.id}|${extraTitles.joinToString("|").lowercase()}"
    if (key == lastResolvedPvKey && _pvStreamCandidates.value.isNotEmpty()) return
    lastResolvedPvKey = key
    pvResolveJob?.cancel()
    pvResolveJob =
      viewModelScope.launch {
        _isResolvingPv.value = true
        try {
          val streams =
            runCatching {
              repository.resolvePvStreams(
                youtubeId = youtubeId,
                malId = malId,
                animeTitle = detail.title,
                altTitle = detail.alternativeTitle,
                extraTitles = extraTitles,
              )
            }.getOrDefault(emptyList())
          if (streams.isNotEmpty() && streams != _pvStreamCandidates.value) {
            _pvStreamCandidates.value = streams
          }
        } finally {
          _isResolvingPv.value = false
        }
      }
  }

  private fun loadMalExtendedInfo(
    detail: AnimeDetail,
    overrideMalId: Int? = null,
  ) {
    malInfoJob?.cancel()
    malInfoJob =
      viewModelScope.launch {
        _malExtendedInfoState.value = _malExtendedInfoState.value.copy(isLoading = true)
        var resolvedPvOnce = false
        var triggeredWithYoutube = false
        val slowStartFallback =
          launch {
            kotlinx.coroutines.delay(2_200L)
            if (!resolvedPvOnce) {
              resolvedPvOnce = true
              resolvePvForDetail(detail = detail, youtubeId = null, malId = overrideMalId ?: detail.malIdHint)
            }
          }
        withTimeoutOrNull(32_000L) {
          runCatching {
            repository
              .streamMalExtendedInfo(
                kuramaAnimeId = detail.id,
                title = detail.title,
                altTitle = detail.alternativeTitle,
                malIdHint = overrideMalId ?: detail.malIdHint,
              )
              .collect { partialOrFull ->
                _malExtendedInfoState.value =
                  MalExtendedInfoState(isLoading = true, data = partialOrFull)
                val targetPromo =
                  partialOrFull.promoVideos.getOrNull(_selectedPvIndex.value)
                    ?: partialOrFull.promoVideos.firstOrNull()
                val resolvedMalId = partialOrFull.malId.takeIf { it > 0 } ?: detail.malIdHint
                val extras = buildExtraSeasonTitles(partialOrFull)
                if (targetPromo != null && !triggeredWithYoutube) {
                  triggeredWithYoutube = true
                  resolvedPvOnce = true
                  slowStartFallback.cancel()
                  resolvePvForDetail(
                    detail = detail,
                    youtubeId = targetPromo.youtubeId,
                    malId = resolvedMalId,
                    extraTitles = extras,
                  )
                } else if (!resolvedPvOnce) {
                  resolvedPvOnce = true
                  slowStartFallback.cancel()
                  resolvePvForDetail(
                    detail = detail,
                    youtubeId = null,
                    malId = resolvedMalId,
                    extraTitles = extras,
                  )
                } else if (extras.isNotEmpty() && _pvStreamCandidates.value.isEmpty() && pvResolveJob?.isActive != true) {
                  resolvePvForDetail(
                    detail = detail,
                    youtubeId = targetPromo?.youtubeId,
                    malId = resolvedMalId,
                    extraTitles = extras,
                  )
                }
              }
          }
        }
        slowStartFallback.cancel()
        val finalInfo = _malExtendedInfoState.value.data
        _malExtendedInfoState.value = _malExtendedInfoState.value.copy(isLoading = false)
        if (!resolvedPvOnce || (!triggeredWithYoutube && _pvStreamCandidates.value.isEmpty())) {
          val fallbackPromo = finalInfo?.promoVideos?.firstOrNull()
          resolvePvForDetail(
            detail = detail,
            youtubeId = fallbackPromo?.youtubeId,
            malId = finalInfo?.malId?.takeIf { it > 0 } ?: detail.malIdHint,
            extraTitles = buildExtraSeasonTitles(finalInfo),
          )
        }
      }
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
