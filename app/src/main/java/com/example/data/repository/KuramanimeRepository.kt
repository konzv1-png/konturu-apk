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
import com.example.data.model.ScheduleDay
import android.net.Uri
import com.example.data.model.SmartEnhanceMode
import com.example.data.model.SubtitleFontPreset
import com.example.data.model.VideoSource
import com.example.data.remote.KuramanimeScraper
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
) {
  private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val episodeStreamCache = ConcurrentHashMap<String, EpisodeStreamResult>()
  private val inFlightEpisodeFetches = ConcurrentHashMap<String, Deferred<EpisodeStreamResult>>()

  val preferencesFlow: Flow<PlayerPreferences> = prefsRepo.preferencesFlow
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
}
