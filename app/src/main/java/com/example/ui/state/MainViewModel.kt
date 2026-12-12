package com.example.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PlayerPreferences
import com.example.data.model.AnimeItem
import com.example.data.model.DecoderMode
import com.example.data.model.HomeCatalog
import com.example.data.model.HomeCategory
import com.example.data.model.MalAuthSession
import com.example.data.model.MalSyncLink
import com.example.data.model.ScheduleDay
import com.example.data.model.SubtitleFontPreset
import com.example.data.model.UiState
import com.example.data.remote.CloudflareChallengeException
import com.example.data.repository.KuramanimeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class MainViewModel(private val repository: KuramanimeRepository) : ViewModel() {

  private val _selectedCategory = MutableStateFlow(HomeCategory.FOR_YOU)
  val selectedCategory: StateFlow<HomeCategory> = _selectedCategory.asStateFlow()

  private val _homeState = MutableStateFlow<UiState<HomeCatalog>>(UiState.Loading)
  val homeState: StateFlow<UiState<HomeCatalog>> = _homeState.asStateFlow()

  private val _loadingMoreSections = MutableStateFlow<Set<HomeCategory>>(emptySet())
  val loadingMoreSections: StateFlow<Set<HomeCategory>> = _loadingMoreSections.asStateFlow()

  private val _exhaustedSections = MutableStateFlow<Set<HomeCategory>>(emptySet())
  val exhaustedSections: StateFlow<Set<HomeCategory>> = _exhaustedSections.asStateFlow()

  private val sectionPages = mutableMapOf<HomeCategory, Int>()

  private val _exploreQuery = MutableStateFlow("")
  val exploreQuery: StateFlow<String> = _exploreQuery.asStateFlow()

  private val _exploreGenre = MutableStateFlow("")
  val exploreGenre: StateFlow<String> = _exploreGenre.asStateFlow()

  private val _exploreStatus = MutableStateFlow("")
  val exploreStatus: StateFlow<String> = _exploreStatus.asStateFlow()

  private val _exploreOrder = MutableStateFlow("updated")
  val exploreOrder: StateFlow<String> = _exploreOrder.asStateFlow()

  private val _explorePage = MutableStateFlow(1)
  val explorePage: StateFlow<Int> = _explorePage.asStateFlow()

  private val _exploreState = MutableStateFlow<UiState<List<AnimeItem>>>(UiState.Loading)
  val exploreState: StateFlow<UiState<List<AnimeItem>>> = _exploreState.asStateFlow()

  private val _selectedDay = MutableStateFlow(todayScheduleDay())
  val selectedDay: StateFlow<ScheduleDay> = _selectedDay.asStateFlow()

  private val _scheduleState = MutableStateFlow<UiState<List<AnimeItem>>>(UiState.Loading)
  val scheduleState: StateFlow<UiState<List<AnimeItem>>> = _scheduleState.asStateFlow()

  val preferences: StateFlow<PlayerPreferences> =
    repository.preferencesFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      PlayerPreferences(),
    )

  val bookmarks: StateFlow<List<BookmarkEntity>> =
    repository.bookmarksFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val history: StateFlow<List<HistoryEntity>> =
    repository.historyFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val downloads: StateFlow<List<DownloadEntity>> =
    repository.downloadsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val malSession: StateFlow<MalAuthSession?> =
    repository.malSessionFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      null,
    )

  val malAutoSync: StateFlow<Boolean> =
    repository.malAutoSyncFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      true,
    )

  val malSyncLinks: StateFlow<Map<String, MalSyncLink>> =
    repository.malSyncLinksFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyMap(),
    )

  val isMalConfigured: Boolean = repository.isMalClientConfigured()

  private val _malPendingAuthUri = MutableStateFlow<Uri?>(null)
  val malPendingAuthUri: StateFlow<Uri?> = _malPendingAuthUri.asStateFlow()

  private val _malIsBusy = MutableStateFlow(false)
  val malIsBusy: StateFlow<Boolean> = _malIsBusy.asStateFlow()

  private val _malFeedbackMessage = MutableStateFlow<String?>(null)
  val malFeedbackMessage: StateFlow<String?> = _malFeedbackMessage.asStateFlow()

  init {
    loadHome(HomeCategory.FOR_YOU)
    loadExplore(resetPage = true)
    loadSchedule(_selectedDay.value)
  }

  fun selectCategory(category: HomeCategory) {
    _selectedCategory.value = category
    loadHome(category)
  }

  fun loadHome(category: HomeCategory = _selectedCategory.value) {
    viewModelScope.launch {
      _homeState.value = UiState.Loading
      _loadingMoreSections.value = emptySet()
      _exhaustedSections.value = emptySet()
      sectionPages.clear()
      if (category == HomeCategory.FOR_YOU) {
        sectionPages[HomeCategory.ONGOING] = 2
        sectionPages[HomeCategory.COMPLETED] = 1
        sectionPages[HomeCategory.MOVIE] = 1
      } else {
        sectionPages[category] = 2
      }

      try {
        val (catalog, fromCache) = repository.getHomeCatalog(category)
        if (catalog.gridItems.isEmpty() && catalog.heroItems.isEmpty() && catalog.ongoingRow.isEmpty()) {
          _homeState.value =
            UiState.Error(
              message = "Tidak ada daftar anime ditemukan dari server saat ini.",
              needsBrowserVerification = true,
              targetUrl = repository.currentBaseUrl(),
            )
        } else {
          _homeState.value = UiState.Success(catalog, isFromCache = fromCache)
        }
      } catch (e: CloudflareChallengeException) {
        _homeState.value =
          UiState.Error(
            message = e.message ?: "Perlu verifikasi browser",
            needsBrowserVerification = true,
            targetUrl = e.url,
          )
      } catch (e: Exception) {
        _homeState.value =
          UiState.Error(
            message = e.message ?: "Gagal memuat katalog Kuramanime.",
            needsBrowserVerification = false,
            targetUrl = repository.currentBaseUrl(),
          )
      }
    }
  }

  fun loadMoreHomeSection(sectionCategory: HomeCategory) {
    val currentSuccess = _homeState.value as? UiState.Success ?: return
    if (sectionCategory in _loadingMoreSections.value || sectionCategory in _exhaustedSections.value) {
      return
    }
    val nextPage = (sectionPages[sectionCategory] ?: 1) + 1
    _loadingMoreSections.value = _loadingMoreSections.value + sectionCategory

    viewModelScope.launch {
      try {
        val more = repository.loadHomeSectionPage(sectionCategory, nextPage)
        val latestState = _homeState.value as? UiState.Success ?: currentSuccess
        val catalog = latestState.data
        val activeCategory = _selectedCategory.value

        var addedCount = 0
        val updatedCatalog =
          if (activeCategory == HomeCategory.FOR_YOU) {
            when (sectionCategory) {
              HomeCategory.ONGOING -> {
                val merged = (catalog.ongoingRow + more).distinctBy { it.id.ifBlank { it.detailUrl } }
                addedCount = merged.size - catalog.ongoingRow.size
                catalog.copy(
                  ongoingRow = merged,
                  gridItems = (catalog.gridItems + more).distinctBy { it.id.ifBlank { it.detailUrl } },
                )
              }
              HomeCategory.COMPLETED -> {
                val merged = (catalog.completedRow + more).distinctBy { it.id.ifBlank { it.detailUrl } }
                addedCount = merged.size - catalog.completedRow.size
                catalog.copy(completedRow = merged)
              }
              HomeCategory.MOVIE -> {
                val merged = (catalog.movieRow + more).distinctBy { it.id.ifBlank { it.detailUrl } }
                addedCount = merged.size - catalog.movieRow.size
                catalog.copy(movieRow = merged)
              }
              else -> {
                val merged = (catalog.gridItems + more).distinctBy { it.id.ifBlank { it.detailUrl } }
                addedCount = merged.size - catalog.gridItems.size
                catalog.copy(gridItems = merged)
              }
            }
          } else {
            val merged = (catalog.gridItems + more).distinctBy { it.id.ifBlank { it.detailUrl } }
            addedCount = merged.size - catalog.gridItems.size
            catalog.copy(gridItems = merged)
          }

        if (addedCount > 0) {
          sectionPages[sectionCategory] = nextPage
          _homeState.value = latestState.copy(data = updatedCatalog)
        } else {
          _exhaustedSections.value = _exhaustedSections.value + sectionCategory
        }
      } catch (_: Exception) {
        // Keep existing items intact if background pagination request fails
      } finally {
        _loadingMoreSections.value = _loadingMoreSections.value - sectionCategory
      }
    }
  }

  fun updateExploreFilters(
    query: String = _exploreQuery.value,
    genre: String = _exploreGenre.value,
    status: String = _exploreStatus.value,
    orderBy: String = _exploreOrder.value,
  ) {
    _exploreQuery.value = query
    _exploreGenre.value = genre
    _exploreStatus.value = status
    _exploreOrder.value = orderBy
    loadExplore(resetPage = true)
  }

  fun loadExplore(resetPage: Boolean = false) {
    viewModelScope.launch {
      if (resetPage) _explorePage.value = 1
      _exploreState.value = UiState.Loading
      try {
        val list =
          repository.exploreAnime(
            query = _exploreQuery.value,
            genre = _exploreGenre.value,
            status = _exploreStatus.value,
            orderBy = _exploreOrder.value,
            page = _explorePage.value,
          )
        _exploreState.value = UiState.Success(list)
      } catch (e: CloudflareChallengeException) {
        _exploreState.value =
          UiState.Error(
            message = e.message ?: "Perlu verifikasi browser",
            needsBrowserVerification = true,
            targetUrl = e.url,
          )
      } catch (e: Exception) {
        _exploreState.value =
          UiState.Error(
            message = e.message ?: "Gagal memuat pencarian.",
            targetUrl = repository.currentBaseUrl(),
          )
      }
    }
  }

  fun loadNextExplorePage() {
    val current = (_exploreState.value as? UiState.Success)?.data ?: return
    val nextPage = _explorePage.value + 1
    viewModelScope.launch {
      runCatching {
        val more =
          repository.exploreAnime(
            query = _exploreQuery.value,
            genre = _exploreGenre.value,
            status = _exploreStatus.value,
            orderBy = _exploreOrder.value,
            page = nextPage,
          )
        if (more.isNotEmpty()) {
          _explorePage.value = nextPage
          _exploreState.value = UiState.Success((current + more).distinctBy { it.id })
        }
      }
    }
  }

  fun selectScheduleDay(day: ScheduleDay) {
    _selectedDay.value = day
    loadSchedule(day)
  }

  fun loadSchedule(day: ScheduleDay = _selectedDay.value) {
    viewModelScope.launch {
      _scheduleState.value = UiState.Loading
      try {
        val (list, fromCache) = repository.getSchedule(day)
        _scheduleState.value = UiState.Success(list, isFromCache = fromCache)
      } catch (e: CloudflareChallengeException) {
        _scheduleState.value =
          UiState.Error(
            message = e.message ?: "Perlu verifikasi browser",
            needsBrowserVerification = true,
            targetUrl = e.url,
          )
      } catch (e: Exception) {
        _scheduleState.value =
          UiState.Error(
            message = e.message ?: "Gagal memuat jadwal rilis.",
            targetUrl = repository.currentBaseUrl(),
          )
      }
    }
  }

  fun deleteDownload(entity: DownloadEntity) {
    viewModelScope.launch { repository.deleteDownload(entity) }
  }

  fun retryDownload(entity: DownloadEntity) {
    repository.startEpisodeDownload(
      animeId = entity.animeId,
      slug = entity.slug,
      animeTitle = entity.animeTitle,
      posterUrl = entity.posterUrl,
      episodeNumber = entity.episodeNumber,
      episodeLabel = entity.episodeLabel,
      watchUrl = entity.sourceUrl,
    )
  }

  fun clearHistory() {
    viewModelScope.launch { repository.clearWatchHistory() }
  }

  fun updateBaseUrl(url: String) {
    viewModelScope.launch {
      repository.updateBaseUrl(url)
      loadHome(_selectedCategory.value)
      loadExplore(resetPage = true)
      loadSchedule(_selectedDay.value)
    }
  }

  fun setDefaultSmartEnhance(enabled: Boolean) {
    viewModelScope.launch { repository.setDefaultSmartEnhance(enabled) }
  }

  fun selectEnhanceMode(mode: com.example.data.model.SmartEnhanceMode) {
    viewModelScope.launch {
      val current = preferences.value
      if (mode == com.example.data.model.SmartEnhanceMode.CUSTOM) {
        repository.updateEnhanceTuning(
          mode = mode,
          sharpness = current.enhanceSharpness,
          contrast = current.enhanceContrast,
          saturation = current.enhanceSaturation,
          brightness = current.enhanceBrightness,
        )
      } else {
        repository.updateEnhanceTuning(
          mode = mode,
          sharpness = mode.sharpness,
          contrast = mode.contrast,
          saturation = mode.saturation,
          brightness = mode.brightness,
        )
      }
    }
  }

  fun updateEnhanceTuning(
    mode: com.example.data.model.SmartEnhanceMode,
    sharpness: Float,
    contrast: Float,
    saturation: Float,
    brightness: Float,
  ) {
    viewModelScope.launch {
      repository.updateEnhanceTuning(mode, sharpness, contrast, saturation, brightness)
    }
  }

  fun setDefaultDecoder(mode: DecoderMode) {
    viewModelScope.launch { repository.setDefaultDecoder(mode) }
  }

  fun setDefaultSpeed(speed: Float) {
    viewModelScope.launch { repository.setDefaultSpeed(speed) }
  }

  fun setBackgroundPlay(enabled: Boolean) {
    viewModelScope.launch { repository.setBackgroundPlay(enabled) }
  }

  fun setSubtitleFontPreset(preset: SubtitleFontPreset) {
    viewModelScope.launch { repository.setSubtitleFontPreset(preset) }
  }

  fun updateSubtitleAppearance(
    fontScale: Float,
    outlineThickness: Float,
    bottomPaddingDp: Float,
  ) {
    viewModelScope.launch {
      repository.updateSubtitleAppearance(fontScale, outlineThickness, bottomPaddingDp)
    }
  }

  fun importExternalSubtitleFont(uri: Uri) {
    viewModelScope.launch { repository.importExternalSubtitleFont(uri) }
  }

  fun refreshAllAfterVerification() {
    loadHome(_selectedCategory.value)
    loadExplore(resetPage = true)
    loadSchedule(_selectedDay.value)
  }

  fun startMalLogin() {
    if (!repository.isMalClientConfigured()) {
      _malFeedbackMessage.value =
        "MAL_CLIENT_ID belum diatur. Tambahkan MAL_CLIENT_ID di panel Secrets AI Studio dengan redirect kuramanime://mal/callback."
      return
    }
    viewModelScope.launch {
      _malIsBusy.value = true
      repository.beginMalOAuth()
        .onSuccess { authUri ->
          _malPendingAuthUri.value = authUri
        }
        .onFailure { err ->
          _malFeedbackMessage.value = err.message ?: "Gagal memulai login MyAnimeList."
        }
      _malIsBusy.value = false
    }
  }

  fun clearPendingMalAuthUri() {
    _malPendingAuthUri.value = null
  }

  fun handleMalRedirect(uri: Uri) {
    viewModelScope.launch {
      _malIsBusy.value = true
      repository.handleMalOAuthCallback(uri)
        .onSuccess { session ->
          _malFeedbackMessage.value = "Berhasil masuk ke MyAnimeList sebagai ${session.username}!"
        }
        .onFailure { err ->
          _malFeedbackMessage.value = err.message ?: "Login MyAnimeList gagal."
        }
      _malIsBusy.value = false
    }
  }

  fun logoutMal() {
    viewModelScope.launch {
      repository.logoutMal()
      _malFeedbackMessage.value = "Akun MyAnimeList telah dikeluarkan."
    }
  }

  fun refreshMalProfile() {
    viewModelScope.launch {
      _malIsBusy.value = true
      repository.refreshMalProfile()
        .onSuccess { session ->
          _malFeedbackMessage.value =
            "Profil ${session.username} diperbarui (${session.watchingCount} ditonton, ${session.completedCount} selesai)."
        }
        .onFailure { err ->
          _malFeedbackMessage.value = err.message ?: "Gagal memperbarui profil MyAnimeList."
        }
      _malIsBusy.value = false
    }
  }

  fun setMalAutoSync(enabled: Boolean) {
    viewModelScope.launch {
      repository.setMalAutoSync(enabled)
    }
  }

  fun syncAllHistoryToMal(includeBookmarksAsPlanToWatch: Boolean = false) {
    viewModelScope.launch {
      if (_malIsBusy.value) return@launch
      _malIsBusy.value = true
      _malFeedbackMessage.value = "Menyinkronkan daftar tontonan ke MyAnimeList..."
      repository.syncAllLocalHistoryToMal(includeBookmarksAsPlanToWatch)
        .onSuccess { summary ->
          _malFeedbackMessage.value =
            buildString {
              append("Sinkronisasi selesai: ${summary.syncedCount} diperbarui")
              if (summary.skippedCount > 0) append(", ${summary.skippedCount} sudah terbaru")
              if (summary.failedCount > 0) append(", ${summary.failedCount} gagal")
              append(".")
            }
        }
        .onFailure { err ->
          _malFeedbackMessage.value = err.message ?: "Gagal menyinkronkan ke MyAnimeList."
        }
      _malIsBusy.value = false
    }
  }

  fun clearMalFeedback() {
    _malFeedbackMessage.value = null
  }

  companion object {
    fun todayScheduleDay(): ScheduleDay {
      return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> ScheduleDay.MONDAY
        Calendar.TUESDAY -> ScheduleDay.TUESDAY
        Calendar.WEDNESDAY -> ScheduleDay.WEDNESDAY
        Calendar.THURSDAY -> ScheduleDay.THURSDAY
        Calendar.FRIDAY -> ScheduleDay.FRIDAY
        Calendar.SATURDAY -> ScheduleDay.SATURDAY
        Calendar.SUNDAY -> ScheduleDay.SUNDAY
        else -> ScheduleDay.ALL
      }
    }

    fun factory(repository: KuramanimeRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MainViewModel(repository) as T
        }
      }
  }
}
