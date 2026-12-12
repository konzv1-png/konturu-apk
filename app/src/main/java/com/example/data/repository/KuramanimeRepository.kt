package com.example.data.repository

import android.content.Context
import com.example.data.local.BookmarkEntity
import com.example.data.local.CachedAnimeEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.KuramanimeDao
import com.example.data.local.PlayerPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AnimeDetail
import com.example.data.model.AnimeItem
import com.example.data.model.DecoderMode
import com.example.data.model.EpisodeStreamResult
import com.example.data.model.HomeCatalog
import com.example.data.model.HomeCategory
import com.example.data.model.MalAnimeCandidate
import com.example.data.model.MalAuthSession
import com.example.data.model.MalBatchSyncSummary
import com.example.data.model.MalStatus
import com.example.data.model.MalSyncLink
import com.example.data.model.MalAnimeExtendedInfo
import com.example.data.model.PvDirectStream
import com.example.data.model.ScheduleDay
import android.net.Uri
import com.example.data.model.SmartEnhanceMode
import com.example.data.model.SubtitleFontPreset
import com.example.data.model.VideoSource
import com.example.data.remote.KuramanimeScraper
import com.example.data.remote.MalApiException
import com.example.data.remote.MalMetadataClient
import com.example.data.remote.MalUnauthorizedException
import com.example.data.remote.MyAnimeListApi
import com.example.data.remote.PvStreamResolver
import com.example.data.remote.WebViewHtmlFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class KuramanimeRepository(
  private val context: Context,
  private val dao: KuramanimeDao,
  private val scraper: KuramanimeScraper,
  private val fetcher: WebViewHtmlFetcher,
  private val prefsRepo: UserPreferencesRepository,
  private val malApi: MyAnimeListApi,
  private val malMetadataClient: MalMetadataClient = MalMetadataClient(),
  private val pvStreamResolver: PvStreamResolver = PvStreamResolver(),
) {
  private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val malRefreshMutex = Mutex()
  private val episodeStreamCache = ConcurrentHashMap<String, EpisodeStreamResult>()
  private val inFlightEpisodeFetches = ConcurrentHashMap<String, Deferred<EpisodeStreamResult>>()

  val preferencesFlow: Flow<PlayerPreferences> = prefsRepo.preferencesFlow
  val malSessionFlow: Flow<MalAuthSession?> = prefsRepo.malSessionFlow
  val malAutoSyncFlow: Flow<Boolean> = prefsRepo.malAutoSyncFlow
  val malSyncLinksFlow: Flow<Map<String, MalSyncLink>> = prefsRepo.malSyncLinksFlow
  val bookmarksFlow: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
  val historyFlow: Flow<List<HistoryEntity>> = dao.observeHistory()
  val downloadsFlow: Flow<List<DownloadEntity>> = dao.observeDownloads()

  suspend fun currentBaseUrl(): String = prefsRepo.preferencesFlow.first().baseUrl

  suspend fun updateBaseUrl(url: String) = prefsRepo.updateBaseUrl(url)

  suspend fun setDefaultSmartEnhance(enabled: Boolean) = prefsRepo.setDefaultSmartEnhance(enabled)

  suspend fun setDefaultDecoder(mode: DecoderMode) = prefsRepo.setDefaultDecoder(mode)

  suspend fun setDefaultSpeed(speed: Float) = prefsRepo.setDefaultSpeed(speed)

  suspend fun setBackgroundPlay(enabled: Boolean) = prefsRepo.setBackgroundPlay(enabled)

  suspend fun updateEnhanceTuning(
    mode: SmartEnhanceMode,
    sharpness: Float,
    contrast: Float,
    saturation: Float,
    brightness: Float,
  ) = prefsRepo.updateEnhanceTuning(mode, sharpness, contrast, saturation, brightness)

  suspend fun setSubtitleFontPreset(preset: SubtitleFontPreset) =
    prefsRepo.setSubtitleFontPreset(preset)

  suspend fun updateSubtitleAppearance(
    fontScale: Float,
    outlineThickness: Float,
    bottomPaddingDp: Float,
  ) = prefsRepo.updateSubtitleAppearance(fontScale, outlineThickness, bottomPaddingDp)

  suspend fun importExternalSubtitleFont(uri: Uri): Result<Pair<String, String>> =
    prefsRepo.importExternalSubtitleFont(uri)

  suspend fun getHomeCatalog(category: HomeCategory): Pair<HomeCatalog, Boolean> {
    val baseUrl = currentBaseUrl()
    return try {
      val catalog = scraper.fetchHomeCatalog(baseUrl, category)
      val cacheItems =
        (catalog.heroItems + catalog.gridItems)
          .distinctBy { it.id }
          .map { it.toCachedEntity("HOME_${category.name}") }
      if (cacheItems.isNotEmpty()) {
        dao.clearCategoryCache("HOME_${category.name}")
        dao.insertCachedAnime(cacheItems)
      }
      Pair(catalog, false)
    } catch (e: Exception) {
      val cached = dao.getCachedByCategory("HOME_${category.name}").map { it.toAnimeItem() }
      if (cached.isNotEmpty()) {
        Pair(
          HomeCatalog(heroItems = cached.take(5), gridItems = cached, ongoingRow = cached),
          true,
        )
      } else {
        throw e
      }
    }
  }

  suspend fun loadHomeSectionPage(category: HomeCategory, page: Int): List<AnimeItem> {
    val baseUrl = currentBaseUrl()
    return scraper.fetchHomeCategoryPage(baseUrl, category, page)
  }

  suspend fun exploreAnime(
    query: String = "",
    genre: String = "",
    status: String = "",
    orderBy: String = "updated",
    page: Int = 1,
  ): List<AnimeItem> {
    val baseUrl = currentBaseUrl()
    return scraper.fetchCatalogPage(
      baseUrl = baseUrl,
      query = query,
      genre = genre,
      status = status,
      orderBy = orderBy,
      page = page,
    )
  }

  suspend fun getSchedule(day: ScheduleDay): Pair<List<AnimeItem>, Boolean> {
    val baseUrl = currentBaseUrl()
    return try {
      val list = scraper.fetchSchedule(baseUrl, day)
      if (list.isNotEmpty()) {
        dao.clearCategoryCache("SCHEDULE_${day.name}")
        dao.insertCachedAnime(list.map { it.toCachedEntity("SCHEDULE_${day.name}") })
      }
      Pair(list, false)
    } catch (e: Exception) {
      val cached = dao.getCachedByCategory("SCHEDULE_${day.name}").map { it.toAnimeItem() }
      if (cached.isNotEmpty()) Pair(cached, true) else throw e
    }
  }

  suspend fun getAnimeDetail(detailUrl: String): AnimeDetail {
    val baseUrl = currentBaseUrl()
    return scraper.fetchAnimeDetail(baseUrl, detailUrl)
  }

  suspend fun getEpisodeStream(
    watchUrl: String,
    animeTitleHint: String,
    episodeNumberHint: Int,
    forceRefresh: Boolean = false,
  ): EpisodeStreamResult {
    if (!forceRefresh) {
      episodeStreamCache[watchUrl]?.let { cached ->
        if (cached.sources.isNotEmpty()) return cached
      }
      inFlightEpisodeFetches[watchUrl]?.let { pending ->
        if (pending.isActive) {
          return pending.await()
        }
      }
    }

    val baseUrl = currentBaseUrl()
    val deferred =
      downloadScope.async {
        try {
          val result = scraper.fetchEpisodeStream(baseUrl, watchUrl, animeTitleHint, episodeNumberHint)
          if (result.sources.isNotEmpty()) {
            episodeStreamCache[watchUrl] = result
          }
          result
        } finally {
          inFlightEpisodeFetches.remove(watchUrl)
        }
      }
    if (!forceRefresh) {
      inFlightEpisodeFetches[watchUrl] = deferred
    }
    return deferred.await()
  }

  fun prefetchEpisodeStream(
    watchUrl: String,
    animeTitleHint: String,
    episodeNumberHint: Int,
  ) {
    if (episodeStreamCache.containsKey(watchUrl) || inFlightEpisodeFetches.containsKey(watchUrl)) return
    downloadScope.launch {
      runCatching {
        getEpisodeStream(watchUrl, animeTitleHint, episodeNumberHint, forceRefresh = false)
      }
    }
  }

  suspend fun resolveVideoSource(source: VideoSource, watchPageUrl: String): VideoSource {
    val resolved = scraper.resolveVideoSource(source, watchPageUrl)
    if (resolved.streamUrl != source.streamUrl) {
      episodeStreamCache[watchPageUrl]?.let { cached ->
        val updated =
          cached.sources.map { item ->
            if (item.streamUrl == source.streamUrl && item.serverName == source.serverName) resolved
            else item
          }
        episodeStreamCache[watchPageUrl] = cached.copy(sources = updated)
      }
    }
    return resolved
  }

  fun observeIsBookmarked(animeId: String): Flow<Boolean> = dao.observeIsBookmarked(animeId)

  suspend fun toggleBookmark(detail: AnimeDetail, currentlyBookmarked: Boolean) {
    if (currentlyBookmarked) {
      dao.deleteBookmark(detail.id)
    } else {
      dao.insertBookmark(
        BookmarkEntity(
          id = detail.id,
          slug = detail.slug,
          title = detail.title,
          posterUrl = detail.posterUrl,
          detailUrl = detail.detailUrl,
          episodeText = detail.totalEpisodes,
          score = detail.score,
          status = detail.status,
        ),
      )
    }
  }

  suspend fun toggleBookmarkItem(item: AnimeItem, currentlyBookmarked: Boolean) {
    if (currentlyBookmarked) {
      dao.deleteBookmark(item.id)
    } else {
      dao.insertBookmark(
        BookmarkEntity(
          id = item.id,
          slug = item.slug,
          title = item.title,
          posterUrl = item.posterUrl,
          detailUrl = item.detailUrl,
          episodeText = item.episodeText,
          score = item.score,
          status = item.status,
        ),
      )
    }
  }

  suspend fun saveWatchProgress(
    animeId: String,
    slug: String,
    animeTitle: String,
    posterUrl: String,
    detailUrl: String,
    episodeNumber: Int,
    episodeLabel: String,
    watchUrl: String,
    positionMs: Long,
    durationMs: Long,
  ) {
    dao.upsertHistory(
      HistoryEntity(
        animeId = animeId,
        slug = slug,
        animeTitle = animeTitle,
        posterUrl = posterUrl,
        detailUrl = detailUrl,
        episodeNumber = episodeNumber,
        episodeLabel = episodeLabel,
        watchUrl = watchUrl,
        positionMs = positionMs,
        durationMs = durationMs,
      ),
    )
  }

  suspend fun getHistoryForAnime(animeId: String): HistoryEntity? = dao.getHistoryForAnime(animeId)

  suspend fun clearWatchHistory() = dao.clearHistory()

  suspend fun getOfflineEpisodePath(animeId: String, episodeNumber: Int): String? {
    val key = "${animeId}_ep_$episodeNumber"
    val entity = dao.getDownloadByKey(key)
    if (entity != null && entity.status == "COMPLETED" && File(entity.localFilePath).exists()) {
      return entity.localFilePath
    }
    return null
  }

  fun startEpisodeDownload(
    animeId: String,
    slug: String,
    animeTitle: String,
    posterUrl: String,
    episodeNumber: Int,
    episodeLabel: String,
    watchUrl: String,
    preferredSource: VideoSource? = null,
  ) {
    val key = "${animeId}_ep_$episodeNumber"
    downloadScope.launch {
      val dir = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }
      val initialExt =
        if (preferredSource?.streamUrl?.contains(".mkv", true) == true ||
          preferredSource?.serverName?.contains("MKV", true) == true
        ) "mkv"
        else "mp4"
      var targetFile = File(dir, "${slug}_ep_${episodeNumber}.$initialExt")
      val displayLabel =
        if (preferredSource != null) {
          val baseLabel = episodeLabel.substringBefore(" • ")
          "$baseLabel • ${preferredSource.quality} (${preferredSource.serverName})"
        } else {
          episodeLabel
        }

      dao.upsertDownload(
        DownloadEntity(
          downloadKey = key,
          animeId = animeId,
          slug = slug,
          animeTitle = animeTitle,
          posterUrl = posterUrl,
          episodeNumber = episodeNumber,
          episodeLabel = displayLabel,
          sourceUrl = watchUrl,
          localFilePath = targetFile.absolutePath,
          status = "DOWNLOADING",
          progress = 0,
        ),
      )

      try {
        var directSource: VideoSource? = null
        if (preferredSource != null) {
          val resolved =
            if (!preferredSource.isDirectStream || preferredSource.streamUrl.contains("pixeldrain", true)) {
              runCatching { resolveVideoSource(preferredSource, watchUrl) }.getOrDefault(preferredSource)
            } else {
              preferredSource
            }
          if (resolved.isDirectStream && !resolved.streamUrl.contains(".m3u8", ignoreCase = true)) {
            directSource = resolved
          }
        } else {
          val streamInfo = getEpisodeStream(watchUrl, animeTitle, episodeNumber)
          directSource =
            streamInfo.sources.firstOrNull {
              it.isDirectStream && !it.streamUrl.contains(".m3u8", ignoreCase = true)
            }
          if (directSource == null) {
            val candidates = streamInfo.sources.filter { !it.isDirectStream }.take(3)
            for (cand in candidates) {
              val resolved = runCatching { resolveVideoSource(cand, watchUrl) }.getOrNull()
              if (resolved != null && resolved.isDirectStream && !resolved.streamUrl.contains(".m3u8", ignoreCase = true)) {
                directSource = resolved
                break
              }
            }
          }
        }

        if (directSource == null) {
          dao.updateDownloadProgress(key, "FAILED", 0, 0L, 0L, "")
          return@launch
        }

        val finalExt =
          if (directSource.streamUrl.contains(".mkv", true) || directSource.serverName.contains("MKV", true)) "mkv"
          else "mp4"
        targetFile = File(dir, "${slug}_ep_${episodeNumber}.$finalExt")

        val reqBuilder =
          Request.Builder()
            .url(directSource.streamUrl)
            .header("Accept", "*/*")
            .get()
        directSource.headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        fetcher.okHttpClient.newCall(reqBuilder.build()).execute().use { response ->
          val contentType = response.header("Content-Type").orEmpty().lowercase()
          if (!response.isSuccessful ||
            contentType.contains("text/html") ||
            contentType.contains("application/json")
          ) {
            dao.updateDownloadProgress(key, "FAILED", 0, 0L, 0L, "")
            return@use
          }
          val body = response.body ?: run {
            dao.updateDownloadProgress(key, "FAILED", 0, 0L, 0L, "")
            return@use
          }
          val totalBytes = body.contentLength().coerceAtLeast(0L)
          var downloaded = 0L
          var lastReportedProgress = -1

          body.byteStream().use { input ->
            FileOutputStream(targetFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read
                val progress =
                  if (totalBytes > 0) ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 99)
                  else 50
                if (progress != lastReportedProgress) {
                  lastReportedProgress = progress
                  dao.updateDownloadProgress(
                    key = key,
                    status = "DOWNLOADING",
                    progress = progress,
                    downloadedBytes = downloaded,
                    totalBytes = totalBytes,
                    localPath = targetFile.absolutePath,
                  )
                }
              }
            }
          }
          dao.updateDownloadProgress(
            key = key,
            status = "COMPLETED",
            progress = 100,
            downloadedBytes = downloaded,
            totalBytes = if (totalBytes > 0) totalBytes else downloaded,
            localPath = targetFile.absolutePath,
          )
        }
      } catch (_: Exception) {
        if (targetFile.exists()) targetFile.delete()
        dao.updateDownloadProgress(key, "FAILED", 0, 0L, 0L, "")
      }
    }
  }

  suspend fun deleteDownload(entity: DownloadEntity) {
    withContext(Dispatchers.IO) {
      if (entity.localFilePath.isNotBlank()) {
        runCatching { File(entity.localFilePath).delete() }
      }
      dao.deleteDownload(entity.downloadKey)
    }
  }

  private fun AnimeItem.toCachedEntity(category: String) =
    CachedAnimeEntity(
      cacheKey = "${category}_$id",
      category = category,
      id = id,
      slug = slug,
      title = title,
      posterUrl = posterUrl,
      detailUrl = detailUrl,
      episodeText = episodeText,
      badgeTopRight = badgeTopRight,
      score = score,
      quality = quality,
      type = type,
      status = status,
      genresCsv = genres.joinToString(","),
      studio = studio,
      scheduleDay = scheduleDay,
      scheduleTime = scheduleTime,
    )

  private fun CachedAnimeEntity.toAnimeItem() =
    AnimeItem(
      id = id,
      slug = slug,
      title = title,
      posterUrl = posterUrl,
      detailUrl = detailUrl,
      episodeText = episodeText,
      badgeTopRight = badgeTopRight,
      score = score,
      quality = quality,
      type = type,
      status = status,
      genres = genresCsv.split(",").filter { it.isNotBlank() },
      studio = studio,
      scheduleDay = scheduleDay,
      scheduleTime = scheduleTime,
    )

  // --- MyAnimeList OAuth 2.0 (PKCE) & Watch-List Sync ---

  fun isMalClientConfigured(): Boolean = malApi.isClientConfigured()

  suspend fun beginMalOAuth(): Result<Uri> =
    runCatching {
      val verifier = malApi.generateCodeVerifier()
      val state = malApi.generateState()
      val authUri = malApi.buildAuthorizeUri(verifier, state)
      prefsRepo.savePendingMalPkce(verifier, state)
      authUri
    }

  suspend fun handleMalOAuthCallback(uri: Uri): Result<MalAuthSession> =
    runCatching {
      if (uri.scheme != "kuramanime" || uri.host != "mal") {
        throw MalApiException("Tautan callback MyAnimeList tidak valid.")
      }
      val oauthError = uri.getQueryParameter("error")
      if (!oauthError.isNullOrBlank()) {
        val desc = uri.getQueryParameter("error_description") ?: oauthError
        throw MalApiException(
          if (oauthError == "access_denied") "Login MyAnimeList dibatalkan."
          else "Otorisasi MyAnimeList gagal: $desc",
        )
      }
      val code = uri.getQueryParameter("code").orEmpty()
      val returnedState = uri.getQueryParameter("state").orEmpty()
      if (code.isBlank()) {
        throw MalApiException("Kode otorisasi MyAnimeList tidak ditemukan.")
      }
      val verifier =
        prefsRepo.consumePendingMalPkce(returnedState)
          ?: throw MalApiException("Sesi login MyAnimeList tidak cocok atau kedaluwarsa. Coba login lagi.")

      val token = malApi.exchangeAuthorizationCode(code, verifier)
      val profile = malApi.fetchCurrentUser(token.accessToken)
      val session =
        MalAuthSession(
          accessToken = token.accessToken,
          refreshToken = token.refreshToken,
          expiresAtMs = System.currentTimeMillis() + (token.expiresIn * 1000L),
          username = profile.name.ifBlank { "MAL User" },
          pictureUrl = profile.picture,
          watchingCount = profile.animeStatistics?.numWatching ?: 0,
          completedCount = profile.animeStatistics?.numCompleted ?: 0,
          totalEntries = profile.animeStatistics?.numItems ?: 0,
        )
      prefsRepo.saveMalSession(session)
      session
    }

  suspend fun logoutMal() = prefsRepo.clearMalSession()

  suspend fun setMalAutoSync(enabled: Boolean) = prefsRepo.setMalAutoSync(enabled)

  suspend fun refreshMalProfile(): Result<MalAuthSession> =
    runCatching {
      withMalToken { token ->
        val profile = malApi.fetchCurrentUser(token)
        val existing =
          prefsRepo.malSessionFlow.first()
            ?: throw MalUnauthorizedException("Belum login ke MyAnimeList.")
        val updated =
          existing.copy(
            username = profile.name.ifBlank { existing.username },
            pictureUrl = profile.picture.ifBlank { existing.pictureUrl },
            watchingCount = profile.animeStatistics?.numWatching ?: existing.watchingCount,
            completedCount = profile.animeStatistics?.numCompleted ?: existing.completedCount,
            totalEntries = profile.animeStatistics?.numItems ?: existing.totalEntries,
          )
        prefsRepo.saveMalSession(updated)
        updated
      }
    }

  suspend fun findMalMatchesForAnime(
    title: String,
    altTitle: String = "",
    malIdHint: Int? = null,
    existingMalId: Int? = null,
  ): Result<List<MalAnimeCandidate>> =
    runCatching {
      withMalToken { token ->
        val results = mutableListOf<MalAnimeCandidate>()
        val directId = existingMalId ?: malIdHint
        if (directId != null && directId > 0) {
          runCatching { malApi.getAnimeById(token, directId) }.getOrNull()?.let { results.add(it) }
        }
        val cleanPrimary = MyAnimeListApi.sanitizeSearchQuery(title)
        if (cleanPrimary.isNotBlank()) {
          val searched = malApi.searchAnime(token, cleanPrimary, limit = 8)
          results.addAll(rankMalCandidates(title, altTitle, searched))
        }
        val cleanAlt = MyAnimeListApi.sanitizeSearchQuery(altTitle)
        if (results.size <= 1 && cleanAlt.isNotBlank() && !cleanAlt.equals(cleanPrimary, ignoreCase = true)) {
          val altSearched = malApi.searchAnime(token, cleanAlt, limit = 6)
          results.addAll(rankMalCandidates(title, altTitle, altSearched))
        }
        results.distinctBy { it.malId }
      }
    }

  suspend fun syncAnimeToMal(
    kuramaAnimeId: String,
    title: String,
    altTitle: String = "",
    totalEpisodesHint: String = "",
    watchedEpisodeNumber: Int,
    forceStatus: MalStatus? = null,
    score: Int? = null,
    selectedCandidate: MalAnimeCandidate? = null,
    malIdHint: Int? = null,
    refreshStatsAfter: Boolean = true,
  ): Result<MalSyncLink> =
    runCatching {
      val existingLink = prefsRepo.malSyncLinksFlow.first()[kuramaAnimeId]
      val targetCandidate =
        selectedCandidate
          ?: run {
            val matches =
              findMalMatchesForAnime(
                title = title,
                altTitle = altTitle,
                malIdHint = malIdHint,
                existingMalId = existingLink?.malId,
              ).getOrThrow()
            matches.firstOrNull()
              ?: throw MalApiException("Judul \"$title\" belum ditemukan di MyAnimeList.")
          }

      val totalEps =
        targetCandidate.numEpisodes.takeIf { it > 0 }
          ?: parseTotalEpisodeCount(totalEpisodesHint)
          ?: existingLink?.totalEpisodes?.takeIf { it > 0 }
          ?: 0

      val targetStatus =
        forceStatus
          ?: if (totalEps > 0 && watchedEpisodeNumber >= totalEps) {
            MalStatus.COMPLETED
          } else {
            MalStatus.WATCHING
          }

      val rawWatched =
        if (targetStatus == MalStatus.COMPLETED && totalEps > 0 && watchedEpisodeNumber <= 0) {
          totalEps
        } else if (targetStatus == MalStatus.COMPLETED && totalEps > 0 && watchedEpisodeNumber < totalEps) {
          // When explicitly marking as completed, MAL expects total episodes if known
          totalEps
        } else {
          watchedEpisodeNumber
        }

      val clampedWatched =
        if (totalEps > 0) rawWatched.coerceIn(0, totalEps)
        else rawWatched.coerceAtLeast(0)

      val updatedDto =
        withMalToken { token ->
          malApi.updateMyListStatus(
            accessToken = token,
            malId = targetCandidate.malId,
            status = targetStatus,
            watchedEpisodes = clampedWatched,
            score = score,
          )
        }

      val savedLink =
        MalSyncLink(
          kuramaAnimeId = kuramaAnimeId,
          malId = targetCandidate.malId,
          malTitle = targetCandidate.title,
          malPosterUrl = targetCandidate.posterUrl,
          totalEpisodes = totalEps,
          syncedStatus = MalStatus.fromApiValue(updatedDto.status),
          syncedWatchedEpisodes = updatedDto.numEpisodesWatched,
          syncedScore = updatedDto.score,
          lastSyncedAtMs = System.currentTimeMillis(),
        )
      prefsRepo.upsertMalSyncLink(savedLink)
      if (refreshStatsAfter) {
        runCatching { refreshMalProfile() }
      }
      savedLink
    }

  suspend fun autoSyncEpisodeIfConnected(
    kuramaAnimeId: String,
    title: String,
    episodeNumber: Int,
  ): MalSyncLink? {
    if (episodeNumber <= 0) return null
    val session = prefsRepo.malSessionFlow.first() ?: return null
    if (session.accessToken.isBlank()) return null
    if (!prefsRepo.malAutoSyncFlow.first()) return null

    val existingLink = prefsRepo.malSyncLinksFlow.first()[kuramaAnimeId]
    if (existingLink != null &&
      existingLink.syncedWatchedEpisodes >= episodeNumber &&
      (existingLink.syncedStatus == MalStatus.WATCHING || existingLink.syncedStatus == MalStatus.COMPLETED)
    ) {
      return existingLink
    }

    return syncAnimeToMal(
      kuramaAnimeId = kuramaAnimeId,
      title = title,
      watchedEpisodeNumber = episodeNumber,
      forceStatus = null,
      refreshStatsAfter = true,
    ).getOrNull()
  }

  suspend fun syncAllLocalHistoryToMal(
    includeBookmarksAsPlanToWatch: Boolean = false,
  ): Result<MalBatchSyncSummary> =
    runCatching {
      withMalToken { _ -> } // ensure authenticated up front
      val historyList = dao.observeHistory().first()
      val bookmarkList = if (includeBookmarksAsPlanToWatch) dao.observeBookmarks().first() else emptyList()
      val links = prefsRepo.malSyncLinksFlow.first()

      var syncedCount = 0
      var skippedCount = 0
      var failedCount = 0
      val syncedTitles = mutableListOf<String>()
      val failedMessages = mutableListOf<String>()

      for (hist in historyList) {
        val existingLink = links[hist.animeId]
        if (existingLink != null && existingLink.syncedWatchedEpisodes >= hist.episodeNumber) {
          skippedCount++
          continue
        }
        val candidates =
          findMalMatchesForAnime(
            title = hist.animeTitle,
            existingMalId = existingLink?.malId,
          ).getOrElse { err ->
            failedCount++
            failedMessages += "${hist.animeTitle}: ${err.message ?: "gagal mencari"}"
            continue
          }
        val best = candidates.firstOrNull()
        if (best == null) {
          failedCount++
          failedMessages += "${hist.animeTitle}: tidak ditemukan di MAL"
          continue
        }
        val targetEpisodes = maxOf(hist.episodeNumber, best.myWatchedEpisodes)
        val status =
          when {
            best.numEpisodes > 0 && targetEpisodes >= best.numEpisodes -> MalStatus.COMPLETED
            best.myStatus == MalStatus.COMPLETED -> MalStatus.COMPLETED
            else -> MalStatus.WATCHING
          }
        syncAnimeToMal(
          kuramaAnimeId = hist.animeId,
          title = hist.animeTitle,
          watchedEpisodeNumber = targetEpisodes,
          forceStatus = status,
          selectedCandidate = best,
          refreshStatsAfter = false,
        ).onSuccess {
          syncedCount++
          syncedTitles += "${best.title} (Ep ${it.syncedWatchedEpisodes} • ${it.syncedStatus.labelId})"
        }.onFailure { err ->
          failedCount++
          failedMessages += "${hist.animeTitle}: ${err.message ?: "gagal sync"}"
        }
      }

      if (includeBookmarksAsPlanToWatch) {
        val watchedIds = historyList.map { it.animeId }.toSet()
        for (bm in bookmarkList) {
          if (bm.id in watchedIds) continue
          val existingLink = links[bm.id]
          if (existingLink != null) {
            skippedCount++
            continue
          }
          val candidates =
            findMalMatchesForAnime(title = bm.title).getOrElse {
              failedCount++
              continue
            }
          val best = candidates.firstOrNull()
          if (best == null) {
            failedCount++
            continue
          }
          if (best.myStatus != null) {
            // Preserve user's existing MAL status if already in their list
            prefsRepo.upsertMalSyncLink(
              MalSyncLink(
                kuramaAnimeId = bm.id,
                malId = best.malId,
                malTitle = best.title,
                malPosterUrl = best.posterUrl,
                totalEpisodes = best.numEpisodes,
                syncedStatus = best.myStatus,
                syncedWatchedEpisodes = best.myWatchedEpisodes,
                syncedScore = best.myScore,
              ),
            )
            skippedCount++
            continue
          }
          syncAnimeToMal(
            kuramaAnimeId = bm.id,
            title = bm.title,
            totalEpisodesHint = bm.episodeText,
            watchedEpisodeNumber = 0,
            forceStatus = MalStatus.PLAN_TO_WATCH,
            selectedCandidate = best,
            refreshStatsAfter = false,
          ).onSuccess {
            syncedCount++
            syncedTitles += "${best.title} (${it.syncedStatus.labelId})"
          }.onFailure {
            failedCount++
          }
        }
      }

      runCatching { refreshMalProfile() }
      MalBatchSyncSummary(
        syncedCount = syncedCount,
        skippedCount = skippedCount,
        failedCount = failedCount,
        syncedTitles = syncedTitles,
        failedMessages = failedMessages,
      )
    }

  private suspend fun <T> withMalToken(block: suspend (String) -> T): T {
    val activeToken = ensureValidMalAccessToken(forceRefresh = false)
    return try {
      block(activeToken)
    } catch (_: MalUnauthorizedException) {
      val refreshedToken = ensureValidMalAccessToken(forceRefresh = true)
      try {
        block(refreshedToken)
      } catch (e: MalUnauthorizedException) {
        prefsRepo.clearMalSession()
        throw e
      }
    }
  }

  private suspend fun ensureValidMalAccessToken(forceRefresh: Boolean): String {
    return malRefreshMutex.withLock {
      val session =
        prefsRepo.malSessionFlow.first()
          ?: throw MalUnauthorizedException("Silakan login akun MyAnimeList terlebih dahulu.")
      val expiringSoon = System.currentTimeMillis() + 60_000L >= session.expiresAtMs
      if (!forceRefresh && !expiringSoon) {
        return@withLock session.accessToken
      }
      if (session.refreshToken.isBlank()) {
        prefsRepo.clearMalSession()
        throw MalUnauthorizedException("Sesi MyAnimeList kedaluwarsa. Silakan login ulang.")
      }
      val refreshed =
        try {
          malApi.refreshAccessToken(session.refreshToken)
        } catch (e: Exception) {
          if (e is MalUnauthorizedException) prefsRepo.clearMalSession()
          throw e
        }
      val newSession =
        session.copy(
          accessToken = refreshed.accessToken,
          refreshToken = refreshed.refreshToken.ifBlank { session.refreshToken },
          expiresAtMs = System.currentTimeMillis() + (refreshed.expiresIn * 1000L),
        )
      prefsRepo.saveMalSession(newSession)
      newSession.accessToken
    }
  }

  private fun parseTotalEpisodeCount(raw: String): Int? {
    val match = Regex("(\\d+)").find(raw) ?: return null
    return match.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
  }

  private fun rankMalCandidates(
    title: String,
    altTitle: String,
    candidates: List<MalAnimeCandidate>,
  ): List<MalAnimeCandidate> {
    val targetNorms =
      listOf(title, altTitle)
        .map { normalizeTitleForMatch(it) }
        .filter { it.isNotBlank() }
    val targetTokens = targetNorms.flatMap { it.split(' ') }.filter { it.length >= 2 }.toSet()

    return candidates.sortedByDescending { cand ->
      val candTitles =
        (listOf(cand.title) + cand.alternativeTitles)
          .map { normalizeTitleForMatch(it) }
          .filter { it.isNotBlank() }
      var score = 0.0
      for (ct in candTitles) {
        for (tt in targetNorms) {
          if (ct == tt) score = maxOf(score, 100.0)
          else if (ct.contains(tt) || tt.contains(ct)) score = maxOf(score, 70.0)
        }
      }
      if (targetTokens.isNotEmpty()) {
        val candTokens = candTitles.flatMap { it.split(' ') }.filter { it.length >= 2 }.toSet()
        val intersection = targetTokens.intersect(candTokens).size
        val union = targetTokens.union(candTokens).size.coerceAtLeast(1)
        score += (intersection.toDouble() / union.toDouble()) * 50.0
      }
      score
    }
  }

  fun streamMalExtendedInfo(
    kuramaAnimeId: String,
    title: String,
    altTitle: String = "",
    malIdHint: Int? = null,
  ) = kotlinx.coroutines.flow.flow {
    val existingMalId = prefsRepo.malSyncLinksFlow.first()[kuramaAnimeId]?.malId
    malMetadataClient
      .streamExtendedInfo(
        title = title,
        altTitle = altTitle,
        malIdHint = existingMalId ?: malIdHint,
      )
      .collect { emit(it) }
  }

  suspend fun resolvePvStreams(
    youtubeId: String?,
    malId: Int?,
    animeTitle: String,
    altTitle: String = "",
    extraTitles: List<String> = emptyList(),
  ): List<PvDirectStream> {
    return pvStreamResolver.resolvePlayableStreams(
      youtubeId = youtubeId,
      malId = malId,
      animeTitle = animeTitle,
      altTitle = altTitle,
      extraTitles = extraTitles,
    )
  }

  private fun normalizeTitleForMatch(raw: String): String {
    return MyAnimeListApi.sanitizeSearchQuery(raw)
      .lowercase()
      .replace(Regex("[^a-z0-9\\s]"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }
}
