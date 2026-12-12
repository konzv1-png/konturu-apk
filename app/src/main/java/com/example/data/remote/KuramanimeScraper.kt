package com.example.data.remote

import com.example.data.model.AnimeDetail
import com.example.data.model.AnimeItem
import com.example.data.model.EpisodeItem
import com.example.data.model.EpisodeStreamResult
import com.example.data.model.HomeCatalog
import com.example.data.model.HomeCategory
import com.example.data.model.ScheduleDay
import com.example.data.model.VideoSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.net.URLEncoder

class KuramanimeScraper(private val fetcher: WebViewHtmlFetcher) {

  private suspend fun fetchDocumentWithJsFallback(url: String, referer: String): Document {
    val html = fetcher.fetchHtml(url, referer)
    val doc = Jsoup.parse(html, url)
    // If OkHttp returned a JS-hydrated shell with no anime cards yet, retry via WebView
    if (parseAnimeCards(doc, referer).isEmpty()) {
      val webHtml = fetcher.fetchHtml(url, referer, forceWebView = true)
      return Jsoup.parse(webHtml, url)
    }
    return doc
  }

  suspend fun fetchHomeCatalog(baseUrl: String, category: HomeCategory): HomeCatalog {
    return when (category) {
      HomeCategory.FOR_YOU -> {
        val doc = fetchDocumentWithJsFallback(baseUrl, baseUrl)
        val allCards = parseAnimeCards(doc, baseUrl)
        val parsedOngoing = parseSectionCards(doc, baseUrl, "ongoing", "sedang tayang")
        val parsedCompleted = parseSectionCards(doc, baseUrl, "finished", "selesai tayang")
        val parsedMovie = parseSectionCards(doc, baseUrl, "movie", "layar lebar")

        val ongoingIds = parsedOngoing.map { it.detailUrl }.toSet()
        val completedOverlapsOngoing =
          parsedCompleted.isEmpty() ||
            (ongoingIds.isNotEmpty() && parsedCompleted.count { it.detailUrl in ongoingIds } > parsedCompleted.size / 2)
        val movieOverlapsOngoing =
          parsedMovie.isEmpty() ||
            (ongoingIds.isNotEmpty() && parsedMovie.count { it.detailUrl in ongoingIds } > parsedMovie.size / 2)

        coroutineScope {
          val ongoingPage1Deferred = async {
            runCatching { fetchHomeCategoryPageFast(baseUrl, HomeCategory.ONGOING, 1) }.getOrDefault(emptyList())
          }
          val ongoingPage2Deferred = async {
            runCatching { fetchHomeCategoryPageFast(baseUrl, HomeCategory.ONGOING, 2) }.getOrDefault(emptyList())
          }
          val completedDeferred =
            if (completedOverlapsOngoing) {
              async { runCatching { fetchHomeCategoryPageFast(baseUrl, HomeCategory.COMPLETED, 1) }.getOrDefault(emptyList()) }
            } else null
          val movieDeferred =
            if (movieOverlapsOngoing) {
              async { runCatching { fetchHomeCategoryPageFast(baseUrl, HomeCategory.MOVIE, 1) }.getOrDefault(emptyList()) }
            } else null

          val ongoingPage1 = ongoingPage1Deferred.await()
          val ongoingPage2 = ongoingPage2Deferred.await()
          val ongoingMerged =
            (ongoingPage1.ifEmpty { parsedOngoing } + parsedOngoing + ongoingPage2)
              .distinctBy { it.id.ifBlank { it.detailUrl } }
              .ifEmpty { allCards.distinctBy { it.id.ifBlank { it.detailUrl } } }

          val completedList =
            (completedDeferred?.await()?.takeIf { it.isNotEmpty() } ?: parsedCompleted)
              .distinctBy { it.id.ifBlank { it.detailUrl } }

          val movieList =
            (movieDeferred?.await()?.takeIf { it.isNotEmpty() } ?: parsedMovie)
              .distinctBy { it.id.ifBlank { it.detailUrl } }

          val hero = (parsedOngoing.ifEmpty { ongoingMerged }.ifEmpty { allCards }).take(6)
          val grid = (ongoingMerged + allCards).distinctBy { it.id.ifBlank { it.detailUrl } }

          HomeCatalog(
            heroItems = hero,
            gridItems = grid,
            ongoingRow = ongoingMerged,
            completedRow = completedList,
            movieRow = movieList,
          )
        }
      }
      else -> {
        val firstPageUrl = buildCategoryPageUrl(baseUrl, category, 1)
        val doc = fetchDocumentWithJsFallback(firstPageUrl, baseUrl)
        val page1 = parseAnimeCards(doc, baseUrl)
        val page2 = runCatching { fetchHomeCategoryPageFast(baseUrl, category, 2) }.getOrDefault(emptyList())
        val cards = (page1 + page2).distinctBy { it.id.ifBlank { it.detailUrl } }
        HomeCatalog(
          heroItems = cards.take(5),
          gridItems = cards,
        )
      }
    }
  }

  suspend fun fetchHomeCategoryPage(
    baseUrl: String,
    category: HomeCategory,
    page: Int = 1,
  ): List<AnimeItem> {
    val targetUrl = buildCategoryPageUrl(baseUrl, category, page)
    val doc = fetchDocumentWithJsFallback(targetUrl, baseUrl)
    return parseAnimeCards(doc, baseUrl).distinctBy { it.id.ifBlank { it.detailUrl } }
  }

  private suspend fun fetchHomeCategoryPageFast(
    baseUrl: String,
    category: HomeCategory,
    page: Int,
  ): List<AnimeItem> {
    val targetUrl = buildCategoryPageUrl(baseUrl, category, page)
    val html = fetcher.fetchHtml(targetUrl, baseUrl)
    val doc = Jsoup.parse(html, targetUrl)
    return parseAnimeCards(doc, baseUrl).distinctBy { it.id.ifBlank { it.detailUrl } }
  }

  private fun buildCategoryPageUrl(baseUrl: String, category: HomeCategory, page: Int): String {
    val effectivePath =
      if (category == HomeCategory.FOR_YOU) HomeCategory.ONGOING.path
      else category.path
    val baseTarget = "$baseUrl$effectivePath"
    val quickOrder =
      if (category == HomeCategory.ONGOING || category == HomeCategory.FOR_YOU) "updated"
      else "latest"
    if (page <= 1) {
      return if (effectivePath.startsWith("/quick/")) "$baseTarget?order_by=$quickOrder" else baseTarget
    }
    val separator = if (baseTarget.contains("?")) "&" else "?"
    return if (effectivePath.startsWith("/quick/")) {
      "$baseTarget?order_by=$quickOrder&page=$page"
    } else {
      "$baseTarget${separator}page=$page"
    }
  }

  suspend fun fetchCatalogPage(
    baseUrl: String,
    query: String = "",
    genre: String = "",
    status: String = "",
    orderBy: String = "updated",
    page: Int = 1,
  ): List<AnimeItem> {
    val params = mutableListOf<String>()
    if (query.isNotBlank()) params += "search=${URLEncoder.encode(query.trim(), "UTF-8")}"
    if (genre.isNotBlank()) params += "genre=${URLEncoder.encode(genre.lowercase(), "UTF-8")}"
    if (status.isNotBlank()) params += "status=${URLEncoder.encode(status.lowercase(), "UTF-8")}"
    if (orderBy.isNotBlank()) params += "order_by=${URLEncoder.encode(orderBy, "UTF-8")}"
    if (page > 1) params += "page=$page"

    val url =
      if (params.isEmpty()) "$baseUrl/anime"
      else "$baseUrl/anime?${params.joinToString("&")}"

    val doc = fetchDocumentWithJsFallback(url, baseUrl)
    return parseAnimeCards(doc, baseUrl).distinctBy { it.id.ifBlank { it.title } }
  }

  suspend fun fetchSchedule(baseUrl: String, day: ScheduleDay): List<AnimeItem> {
    val url =
      if (day == ScheduleDay.ALL) "$baseUrl/schedule"
      else "$baseUrl/schedule?scheduled_day=${day.queryParam}"

    val doc = fetchDocumentWithJsFallback(url, baseUrl)
    val items = parseAnimeCards(doc, baseUrl, defaultDay = day.label)
    return items.distinctBy { "${it.id}_${it.scheduleDay}" }
  }

  suspend fun fetchAnimeDetail(baseUrl: String, detailUrl: String): AnimeDetail {
    val fullUrl = normalizeUrl(baseUrl, detailUrl)
    val doc = Jsoup.parse(fetcher.fetchHtml(fullUrl, baseUrl), baseUrl)
    val (id, slug) = extractIdAndSlug(fullUrl)

    val title =
      doc.selectFirst(".anime__details__title h3")?.text()?.trim()
        ?: doc.selectFirst("h1, h2")?.text()?.trim()
        ?: doc.selectFirst("meta[property=og:title]")?.attr("content")?.substringBefore(" - Kuramanime")?.trim()
        ?: slug.replace("-", " ").replaceFirstChar { it.uppercase() }

    val altTitle = doc.selectFirst(".anime__details__title span")?.text()?.trim().orEmpty()
    val posterUrl =
      extractImageUrl(doc.selectFirst(".anime__details__pic"), baseUrl)
        .ifBlank { extractImageUrl(doc.selectFirst("img.poster, .anime__details__pic img, img[src*=poster], img[data-src], main img"), baseUrl) }
        .ifBlank { doc.selectFirst("meta[property=og:image]")?.attr("content")?.trim().orEmpty() }

    val synopsis =
      doc.select(".anime__details__text p, #synopsisField, .synopsis p, [id*=synopsis] p, [class*=synopsis] p")
        .joinToString("\n\n") { it.text().trim() }
        .trim()
        .ifBlank { doc.selectFirst("meta[name=description]")?.attr("content")?.trim().orEmpty() }

    val infoMap = mutableMapOf<String, String>()
    doc.select(".anime__details__widget ul li").forEach { li ->
      val key = li.selectFirst("span")?.text()?.replace(":", "")?.trim()?.lowercase().orEmpty()
      val full = li.text().trim()
      val value = if (key.isNotBlank()) full.substringAfter(":").trim() else ""
      if (key.isNotBlank() && value.isNotBlank()) {
        infoMap[key] = value
      }
    }

    val genres =
      doc.select(".anime__details__widget a[href*=genre], a[href*=/properties/genre/]")
        .map { it.text().trim().trimEnd(',') }
        .filter { it.isNotBlank() }
        .distinct()

    val score =
      doc.selectFirst(".anime__details__rating .rating, .score")?.text()?.trim()
        ?: infoMap["skor"]
        ?: infoMap["score"]
        ?: ""

    val episodes = parseEpisodesFromDetail(doc, baseUrl, fullUrl)
    val related = parseAnimeCards(doc, baseUrl).filterNot { it.id == id }.take(9)
    val malIdHint =
      doc.select("a[href*=myanimelist.net/anime/]")
        .firstNotNullOfOrNull { el ->
          Regex("myanimelist\\.net/anime/(\\d+)")
            .find(el.attr("href"))
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
        }

    return AnimeDetail(
      id = id,
      slug = slug,
      title = title,
      alternativeTitle = altTitle,
      posterUrl = posterUrl,
      detailUrl = fullUrl,
      synopsis = synopsis.ifBlank { "Sinopsis belum tersedia." },
      score = score,
      status = infoMap["status"] ?: "Ongoing",
      type = infoMap["tipe"] ?: infoMap["type"] ?: "TV",
      totalEpisodes = infoMap["episode"] ?: infoMap["total eps"] ?: episodes.size.toString(),
      season = infoMap["musim"] ?: infoMap["season"] ?: "",
      studio = infoMap["studio"] ?: "",
      aired = infoMap["tayang"] ?: infoMap["aired"] ?: "",
      duration = infoMap["durasi"] ?: infoMap["duration"] ?: "24 mnt",
      genres = genres,
      episodes = episodes,
      relatedAnime = related,
      malIdHint = malIdHint,
    )
  }

  suspend fun fetchEpisodeStream(
    baseUrl: String,
    watchUrl: String,
    animeTitleHint: String,
    episodeNumberHint: Int,
  ): EpisodeStreamResult {
    val cleanUrl = normalizeUrl(baseUrl, watchUrl)
    val activatedUrl =
      if (cleanUrl.contains("activate_stream=")) cleanUrl
      else if (cleanUrl.contains("?")) "$cleanUrl&activate_stream=1"
      else "$cleanUrl?activate_stream=1"

    val rawHtml = fetcher.fetchHtml(activatedUrl, baseUrl)
    var doc = Jsoup.parse(rawHtml, baseUrl)
    val title =
      doc.selectFirst("#animeTitle, .breadcrumb__links span, h1, h2")?.text()?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: animeTitleHint

    val sources = mutableListOf<VideoSource>()

    fun collectFromDoc(d: Document, refUrl: String) {
      d.select("video source, video[src]").forEach { el ->
        val src = el.attr("src").trim()
        if (src.startsWith("http") && !WebViewHtmlFetcher.isAdUrl(src)) {
          val quality = el.attr("size").ifBlank { el.attr("label") }.ifBlank { "HD" }
          sources +=
            VideoSource(
              serverName = "Kuramadrive",
              quality = if (quality.endsWith("p", true)) quality else "${quality}p",
              streamUrl = src,
              isDirectStream = true,
              headers = mapOf("Referer" to refUrl),
            )
        }
      }

      d.select("iframe[src], iframe[data-src]").forEach { iframe ->
        val src = iframe.attr("src").ifBlank { iframe.attr("data-src") }.trim()
        if (src.startsWith("http") && !WebViewHtmlFetcher.isNonVideoIframeUrl(src)) {
          sources +=
            VideoSource(
              serverName = guessServerName(src),
              quality = "Auto",
              streamUrl = src,
              isDirectStream = WebViewHtmlFetcher.isDirectMediaUrl(src),
              headers = mapOf("Referer" to refUrl),
            )
        }
      }

      // Scan inline scripts & data attributes for direct .mp4 / .m3u8 / kuramadrive links
      val regexMedia =
        Regex("https?://[^\"'\\s<>\\\\]+\\.(?:mp4|m3u8)(?:\\?[^\"'\\s<>\\\\]*)?", RegexOption.IGNORE_CASE)
      regexMedia.findAll(d.html()).forEach { m ->
        val url = m.value.replace("\\/", "/")
        if (!WebViewHtmlFetcher.isAdUrl(url) && sources.none { it.streamUrl == url }) {
          sources +=
            VideoSource(
              serverName = guessServerName(url),
              quality = Regex("(\\d{3,4}p)").find(url)?.value ?: "HD",
              streamUrl = url,
              isDirectStream = true,
              headers = mapOf("Referer" to refUrl),
            )
        }
      }

      // Collect all Tautan Unduh mirrors (Hardsub / Softsub, MP4 / MKV, Extra 1 / Extra 2 / kDrive / etc.)
      collectDownloadMirrors(d, baseUrl, refUrl, sources)

      d.select("a[href*=.mp4], a[href*=.mkv], a[href*=kuramadrive], a[href*=pixeldrain]").forEach { a ->
        val rawHref = a.attr("href").trim()
        if (rawHref.isBlank() || rawHref.startsWith("#") || rawHref.startsWith("javascript:")) return@forEach
        val href = normalizeUrl(baseUrl, rawHref)
        val pdDirect = WebViewHtmlFetcher.extractPixeldrainDirectUrl(href)
        val effectiveHref = pdDirect ?: href
        val label = a.text().trim()
        if (href.startsWith("http") &&
          (pdDirect != null || WebViewHtmlFetcher.isDirectMediaUrl(effectiveHref)) &&
          !WebViewHtmlFetcher.isAdUrl(href) &&
          sources.none { it.streamUrl == href || it.streamUrl == effectiveHref }
        ) {
          val meta = extractDownloadGroupMetadata(a)
          val baseLabel =
            if (pdDirect != null && !label.contains("pixeldrain", true)) {
              "${label.ifBlank { "Mirror" }} • Pixeldrain"
            } else {
              label.ifBlank { guessServerName(effectiveHref) }
            }
          val serverTitle =
            if (meta.formatLabel.isNotBlank() && !baseLabel.contains(meta.formatLabel, true)) {
              "$baseLabel (${meta.formatLabel})"
            } else {
              baseLabel
            }
          sources +=
            VideoSource(
              serverName = serverTitle,
              quality = meta.quality.ifBlank { Regex("(\\d{3,4}p)").find(label)?.value ?: "720p" },
              streamUrl = effectiveHref,
              isDirectStream = true,
              headers = mapOf("Referer" to if (pdDirect != null) "https://pixeldrain.com/" else refUrl),
              subType = meta.subType,
              formatLabel = meta.formatLabel,
              fileSize = meta.fileSize,
              isDownloadMirror = true,
            )
        }
      }
    }

    collectFromDoc(doc, activatedUrl)

    val alreadyDirectFromSsr = sources.any { it.isDirectStream }

    // If SSR HTML did not include a direct <video> stream (common on older/JS-hydrated episodes),
    // extract streams via WebView while keeping Tautan Unduh mirrors ready for parallel resolution.
    if (!alreadyDirectFromSsr) {
      val sniffed = fetcher.extractStreamsViaWebView(activatedUrl, baseUrl)
      sniffed.directVideoUrls.forEach { (u, q) ->
        if (sources.none { it.streamUrl == u }) {
          sources +=
            VideoSource(
              serverName = guessServerName(u),
              quality = if (q.endsWith("p", true) || q == "HD") q else "${q}p",
              streamUrl = u,
              isDirectStream = true,
              headers = mapOf("Referer" to activatedUrl),
              subType = "Stream",
            )
        }
      }
      sniffed.embedIframeUrls.forEach { u ->
        if (!WebViewHtmlFetcher.isNonVideoIframeUrl(u) && sources.none { it.streamUrl == u }) {
          sources +=
            VideoSource(
              serverName = guessServerName(u),
              quality = "Auto",
              streamUrl = u,
              isDirectStream = WebViewHtmlFetcher.isDirectMediaUrl(u),
              headers = mapOf("Referer" to activatedUrl),
              subType = "Stream",
            )
        }
      }
      if (sniffed.renderedHtml.isNotBlank()) {
        doc = Jsoup.parse(sniffed.renderedHtml, baseUrl)
        collectFromDoc(doc, activatedUrl)
      }
    }

    // Only probe #changeServer options if we STILL have no direct stream
    if (sources.none { it.isDirectStream }) {
      val serverOptions = doc.select("#changeServer option, select[name=server] option")
      for (opt in serverOptions.take(2)) {
        val serverKey = opt.attr("value").trim()
        val label = opt.text().trim()
        if (serverKey.isNotBlank() && !opt.hasAttr("selected")) {
          val serverUrl =
            cleanUrl.let {
              if (it.contains("?")) "$it&activate_stream=1&stream_server=$serverKey"
              else "$it?activate_stream=1&stream_server=$serverKey"
            }
          runCatching {
            val sniffedServer = fetcher.extractStreamsViaWebView(serverUrl, activatedUrl)
            sniffedServer.directVideoUrls.forEach { (s, q) ->
              if (sources.none { it.streamUrl == s }) {
                sources +=
                  VideoSource(
                    serverName = label.ifBlank { serverKey },
                    quality = if (q.endsWith("p", true) || q == "HD") q else "${q}p",
                    streamUrl = s,
                    isDirectStream = true,
                    headers = mapOf("Referer" to serverUrl),
                    subType = "Stream",
                  )
              }
            }
            sniffedServer.embedIframeUrls.forEach { s ->
              if (!WebViewHtmlFetcher.isNonVideoIframeUrl(s) && sources.none { it.streamUrl == s }) {
                sources +=
                  VideoSource(
                    serverName = label.ifBlank { guessServerName(s) },
                    quality = "Auto",
                    streamUrl = s,
                    isDirectStream = WebViewHtmlFetcher.isDirectMediaUrl(s),
                    headers = mapOf("Referer" to serverUrl),
                    subType = "Stream",
                  )
              }
            }
          }
          if (sources.any { it.isDirectStream }) break
        }
      }
    }

    val dedupedSources =
      sources.distinctBy { "${it.streamUrl}|${it.serverName}|${it.quality}|${it.subType}" }

    // Fast-path: convert any pixeldrain.com/u/<id> URLs in-memory immediately (0ms)
    val fastNormalizedSources =
      dedupedSources.map { src ->
        val pdDirect = WebViewHtmlFetcher.extractPixeldrainDirectUrl(src.streamUrl)
        if (pdDirect != null) {
          src.copy(
            streamUrl = pdDirect,
            isDirectStream = true,
            headers = mapOf("Referer" to "https://pixeldrain.com/"),
          )
        } else {
          src
        }
      }

    // Only resolve the single highest-priority mirror during initial playback load.
    // If a direct stream is already ready, cap the Hardsub 720p Extra 1 HTTP check at 2.2s and skip WebView fallback
    // so video startup never blocks for 9+ seconds.
    val alreadyHasDirect = fastNormalizedSources.any { it.isDirectStream }
    val priorityMirrorIdx =
      fastNormalizedSources.indexOfFirst {
        !it.isDirectStream &&
          it.isDownloadMirror &&
          it.quality.contains("720", true) &&
          it.subType.equals("Hardsub", true) &&
          (it.serverName.contains("Extra 1", true) || it.streamUrl.contains("pixeldrain", true))
      }.takeIf { it >= 0 }
        ?: fastNormalizedSources.indexOfFirst {
          !it.isDirectStream &&
            it.isDownloadMirror &&
            it.quality.contains("720", true) &&
            (it.serverName.contains("Extra 1", true) || it.streamUrl.contains("pixeldrain", true))
        }
    val embedFallbackIdx =
      if (!alreadyHasDirect && priorityMirrorIdx < 0) {
        fastNormalizedSources.indexOfFirst { !it.isDirectStream && !it.isDownloadMirror }
      } else -1

    val resolvedSources =
      coroutineScope {
        fastNormalizedSources
          .mapIndexed { idx, src ->
            when {
              src.isDirectStream -> async { src }
              idx == priorityMirrorIdx -> async {
                if (alreadyHasDirect) {
                  kotlinx.coroutines.withTimeoutOrNull(2_200L) {
                    runCatching { resolveVideoSource(src, activatedUrl, allowWebViewFallback = false) }.getOrDefault(src)
                  } ?: src
                } else {
                  runCatching { resolveVideoSource(src, activatedUrl, allowWebViewFallback = true) }.getOrDefault(src)
                }
              }
              idx == embedFallbackIdx -> async {
                val sniffed = fetcher.sniffMediaUrlFromEmbed(src.streamUrl, activatedUrl)
                if (!sniffed.isNullOrBlank()) {
                  val pdSniffed = WebViewHtmlFetcher.extractPixeldrainDirectUrl(sniffed)
                  src.copy(
                    streamUrl = pdSniffed ?: sniffed,
                    isDirectStream = true,
                    headers =
                      if (pdSniffed != null) mapOf("Referer" to "https://pixeldrain.com/")
                      else src.headers,
                  )
                } else {
                  src
                }
              }
              else -> async { src }
            }
          }
          .awaitAll()
          .toMutableList()
      }

    // Order sources with 720p as default stream priority (never defaulting to 480p when 720p exists):
    // 0. Direct 720p Stream or Hardsub 720p Extra 1 (Pixeldrain)
    // 1. Direct Softsub 720p Extra 1 (Pixeldrain)
    // 2. Direct 1080p / HD / Auto Stream
    // 3. Direct 480p / 360p Stream
    // 4. Unresolved Hardsub / Softsub 720p Extra 1 mirrors
    // 5. Remaining mirrors
    fun resolutionRank(q: String): Int {
      val lower = q.lowercase()
      return when {
        lower.contains("720") -> 0
        lower.contains("1080") || lower.contains("fhd") -> 1
        lower.contains("hd") || lower.contains("auto") -> 2
        lower.contains("480") -> 3
        lower.contains("360") -> 4
        else -> 5
      }
    }

    val orderedSources =
      resolvedSources
        .distinctBy { "${it.streamUrl}|${it.serverName}|${it.quality}|${it.subType}" }
        .sortedWith(
          compareBy<VideoSource>(
            { src ->
              val is720 = src.quality.contains("720", true)
              val isExtra1OrPd =
                src.serverName.contains("Extra 1", true) || src.streamUrl.contains("pixeldrain", true)
              when {
                src.subType.equals("Hardsub", true) && is720 && isExtra1OrPd && src.isDirectStream -> 0
                !src.isDownloadMirror && src.isDirectStream && is720 -> 1
                src.subType.equals("Softsub", true) && is720 && isExtra1OrPd && src.isDirectStream -> 2
                !src.isDownloadMirror && src.isDirectStream && !src.quality.contains("480", true) && !src.quality.contains("360", true) -> 3
                src.isDirectStream && is720 -> 4
                !src.isDownloadMirror && src.isDirectStream -> 5
                src.subType.equals("Hardsub", true) && is720 && isExtra1OrPd -> 6
                src.subType.equals("Softsub", true) && is720 && isExtra1OrPd -> 7
                src.isDownloadMirror && is720 && src.streamUrl.contains("pixeldrain", true) -> 8
                src.isDownloadMirror && is720 -> 9
                src.isDirectStream -> 10
                else -> 11
              }
            },
            { src -> resolutionRank(src.quality) },
          ),
        )
        .toMutableList()

    // Do NOT inject the raw Kuramanime web page with chat/ads as a playable stream source.
    // Instead, if zero direct or embed sources were found, PlayerViewModel shows a clean Retry / Verifikasi Browser prompt.

    val prevUrl =
      doc.selectFirst("a.before__episode, a[title*=Sebelumnya], a:contains(Prev), a:contains(Sebelumnya)")
        ?.attr("href")
        ?.let { normalizeUrl(baseUrl, it) }

    val nextUrl =
      doc.selectFirst("a.after__episode, a[title*=Selanjutnya], a:contains(Next), a:contains(Selanjutnya)")
        ?.attr("href")
        ?.let { normalizeUrl(baseUrl, it) }

    return EpisodeStreamResult(
      animeTitle = title,
      episodeLabel = "Episode $episodeNumberHint",
      episodeNumber = episodeNumberHint,
      watchPageUrl = cleanUrl,
      sources = orderedSources,
      prevEpisodeUrl = prevUrl,
      nextEpisodeUrl = nextUrl,
    )
  }

  private suspend fun resolvePixeldrainListFileUrl(listId: String): String? {
    val jsonText = fetcher.fetchJsonText("https://pixeldrain.com/api/list/$listId")
    if (!jsonText.isNullOrBlank()) {
      val fromJson =
        runCatching {
          val obj = org.json.JSONObject(jsonText)
          val files = obj.optJSONArray("files") ?: return@runCatching null
          val firstFile = files.optJSONObject(0) ?: return@runCatching null
          val fileId = firstFile.optString("id").takeIf { it.isNotBlank() } ?: return@runCatching null
          "https://pixeldrain.com/api/file/$fileId"
        }.getOrNull()
      if (fromJson != null) return fromJson
    }
    // WebView HTML fallback for /l/<listId> if JSON API was rate-limited or blocked
    val listHtml = runCatching { fetcher.fetchHtml("https://pixeldrain.com/l/$listId") }.getOrNull().orEmpty()
    val urlHit =
      Regex("https?://[^\"'\\s<>\\\\]*pixeldrain\\.[a-z0-9.-]+/(?:api/filesystem|api/file|u|file|d)/[^\"'\\s<>\\\\]+", RegexOption.IGNORE_CASE)
        .find(listHtml)
        ?.value
        ?.let { WebViewHtmlFetcher.extractPixeldrainDirectUrl(it) }
    if (urlHit != null) return urlHit
    val firstId =
      Regex("\"id\"\\s*:\\s*\"([A-Za-z0-9_-]{4,})\"").find(listHtml)?.groupValues?.getOrNull(1)
    return firstId?.let { "https://pixeldrain.com/api/file/$it" }
  }

  private suspend fun normalizePixeldrainAny(
    url: String,
    source: VideoSource,
    verifyPlayable: Boolean = false,
  ): VideoSource? {
    val direct = WebViewHtmlFetcher.extractPixeldrainDirectUrl(url)
    if (direct != null) {
      val updatedName =
        if (source.serverName.contains("Pixeldrain", true)) source.serverName
        else "${source.serverName} • Pixeldrain"
      val webPageUrl = WebViewHtmlFetcher.extractPixeldrainWebPageUrl(url) ?: url
      if (verifyPlayable && !fetcher.probePixeldrainDirectPlayable(direct)) {
        // Open the Pixeldrain viewer page (/d/<id> or /u/<id>) in offscreen WebView to grab the real hotlink
        val scrapedHotlink = fetcher.extractHotlinkFromPixeldrainPage(webPageUrl)
        if (!scrapedHotlink.isNullOrBlank() && fetcher.probePixeldrainDirectPlayable(scrapedHotlink)) {
          return source.copy(
            serverName = updatedName,
            streamUrl = scrapedHotlink,
            isDirectStream = true,
            headers = mapOf("Referer" to "https://pixeldrain.com/"),
          )
        }
        return source.copy(
          serverName = updatedName,
          streamUrl = webPageUrl,
          isDirectStream = false,
          headers = mapOf("Referer" to "https://pixeldrain.com/"),
        )
      }
      return source.copy(
        serverName = updatedName,
        streamUrl = direct,
        isDirectStream = true,
        headers = mapOf("Referer" to "https://pixeldrain.com/"),
      )
    }
    WebViewHtmlFetcher.extractPixeldrainListId(url)?.let { listId ->
      val updatedName =
        if (source.serverName.contains("Pixeldrain", true)) source.serverName
        else "${source.serverName} • Pixeldrain"
      val listPageUrl = "https://pixeldrain.com/l/$listId"
      val fileUrl = resolvePixeldrainListFileUrl(listId)
      if (fileUrl != null) {
        if (verifyPlayable && !fetcher.probePixeldrainDirectPlayable(fileUrl)) {
          val scrapedHotlink = fetcher.extractHotlinkFromPixeldrainPage(listPageUrl)
          if (!scrapedHotlink.isNullOrBlank() && fetcher.probePixeldrainDirectPlayable(scrapedHotlink)) {
            return source.copy(
              serverName = updatedName,
              streamUrl = scrapedHotlink,
              isDirectStream = true,
              headers = mapOf("Referer" to "https://pixeldrain.com/"),
            )
          }
          val fallbackPage = WebViewHtmlFetcher.extractPixeldrainWebPageUrl(fileUrl) ?: listPageUrl
          return source.copy(
            serverName = updatedName,
            streamUrl = fallbackPage,
            isDirectStream = false,
            headers = mapOf("Referer" to "https://pixeldrain.com/"),
          )
        }
        return source.copy(
          serverName = updatedName,
          streamUrl = fileUrl,
          isDirectStream = true,
          headers = mapOf("Referer" to "https://pixeldrain.com/"),
        )
      }
      if (verifyPlayable) {
        val scrapedHotlink = fetcher.extractHotlinkFromPixeldrainPage(listPageUrl)
        if (!scrapedHotlink.isNullOrBlank()) {
          return source.copy(
            serverName = updatedName,
            streamUrl = scrapedHotlink,
            isDirectStream = true,
            headers = mapOf("Referer" to "https://pixeldrain.com/"),
          )
        }
      }
      return source.copy(
        serverName = updatedName,
        streamUrl = listPageUrl,
        isDirectStream = false,
        headers = mapOf("Referer" to "https://pixeldrain.com/"),
      )
    }
    return null
  }

  suspend fun resolveVideoSource(
    source: VideoSource,
    watchPageUrl: String,
    allowWebViewFallback: Boolean = true,
  ): VideoSource {
    normalizePixeldrainAny(source.streamUrl, source, verifyPlayable = allowWebViewFallback)?.let { return it }
    if (source.isDirectStream) return source
    val referer = source.headers["Referer"] ?: watchPageUrl

    // 1. Try fast HTTP resolution (with up to 2 intermediate HTML/meta/JS hops before WebView)
    var currentProbeUrl = source.streamUrl
    var currentReferer = referer
    for (hop in 0 until 2) {
      normalizePixeldrainAny(currentProbeUrl, source, verifyPlayable = allowWebViewFallback)?.let { return it }

      val (directHttpUrl, html) = fetcher.resolveDirectMediaViaHttp(currentProbeUrl, currentReferer)
      if (!directHttpUrl.isNullOrBlank()) {
        normalizePixeldrainAny(directHttpUrl, source, verifyPlayable = allowWebViewFallback)?.let { return it }
        return source.copy(
          streamUrl = directHttpUrl,
          isDirectStream = true,
          headers = mapOf("Referer" to currentProbeUrl),
        )
      }

      if (html.isBlank()) break

      val unescapedHtml =
        runCatching { java.net.URLDecoder.decode(html.replace("\\/", "/"), "UTF-8") }
          .getOrDefault(html.replace("\\/", "/"))

      // Check base64-encoded Pixeldrain / video URLs inside atob('...') or query strings
      Regex("([A-Za-z0-9+/=]{24,})").findAll(unescapedHtml).forEach { m ->
        val b64 = m.groupValues[1]
        val decoded =
          runCatching {
            String(android.util.Base64.decode(b64, android.util.Base64.DEFAULT), Charsets.UTF_8).trim()
          }.getOrNull()
        if (!decoded.isNullOrBlank() &&
          (decoded.startsWith("http://") || decoded.startsWith("https://")) &&
          decoded.length in 12..500 &&
          decoded.all { it.code in 33..126 }
        ) {
          normalizePixeldrainAny(decoded, source, verifyPlayable = allowWebViewFallback)?.let { return it }
          if (WebViewHtmlFetcher.isDirectMediaUrl(decoded) && !WebViewHtmlFetcher.isAdUrl(decoded)) {
            return source.copy(
              streamUrl = decoded,
              isDirectStream = true,
              headers = mapOf("Referer" to currentProbeUrl),
            )
          }
        }
      }

      // Check HTML / scripts / links / encoded params for pixeldrain URLs (u, file, d, l, api/file, api/filesystem)
      val pixeldrainHit =
        Regex("https?://[^\"'\\s<>\\\\]*pixeldrain\\.[a-z0-9.-]+/(?:api/filesystem|api/file|u|file|d|l)/[^\"'\\s<>\\\\]+", RegexOption.IGNORE_CASE)
          .find(unescapedHtml)
          ?.value
      if (!pixeldrainHit.isNullOrBlank()) {
        normalizePixeldrainAny(pixeldrainHit, source, verifyPlayable = allowWebViewFallback)?.let { return it }
      }

      val doc = Jsoup.parse(html, currentProbeUrl)
      val metaRefreshUrl =
        doc.selectFirst("meta[http-equiv~=refresh i]")
          ?.attr("content")
          ?.let { Regex("url\\s*=\\s*['\"]?([^'\";\\s]+)", RegexOption.IGNORE_CASE).find(it)?.groupValues?.getOrNull(1) }
          ?.let { normalizeUrl(currentProbeUrl, it) }
      if (!metaRefreshUrl.isNullOrBlank() && metaRefreshUrl != currentProbeUrl) {
        normalizePixeldrainAny(metaRefreshUrl, source, verifyPlayable = allowWebViewFallback)?.let { return it }
        if (WebViewHtmlFetcher.isDirectMediaUrl(metaRefreshUrl)) {
          return source.copy(
            streamUrl = metaRefreshUrl,
            isDirectStream = true,
            headers = mapOf("Referer" to currentProbeUrl),
          )
        }
        currentReferer = currentProbeUrl
        currentProbeUrl = metaRefreshUrl
        continue
      }

      val videoSrc =
        doc.selectFirst("video source[src], video[src]")?.attr("src")?.trim()
          ?.takeIf { it.startsWith("http") && !WebViewHtmlFetcher.isAdUrl(it) }
      if (!videoSrc.isNullOrBlank()) {
        return source.copy(
          streamUrl = videoSrc,
          isDirectStream = true,
          headers = mapOf("Referer" to currentProbeUrl),
        )
      }

      val directRegex =
        Regex("https?://[^\"'\\s<>\\\\]+\\.(?:mp4|mkv|m3u8)(?:\\?[^\"'\\s<>\\\\]*)?", RegexOption.IGNORE_CASE)
      val regexHit =
        directRegex.findAll(unescapedHtml)
          .map { it.value }
          .firstOrNull { !WebViewHtmlFetcher.isAdUrl(it) }
      if (!regexHit.isNullOrBlank()) {
        return source.copy(
          streamUrl = regexHit,
          isDirectStream = true,
          headers = mapOf("Referer" to currentProbeUrl),
        )
      }

      val directAnchor =
        doc.select("a[href], [data-url], [data-href], form[action]")
          .mapNotNull { el ->
            el.attr("abs:href")
              .ifBlank { el.attr("abs:action") }
              .ifBlank { el.attr("data-url") }
              .ifBlank { el.attr("data-href") }
              .trim()
              .takeIf { it.startsWith("http") && !WebViewHtmlFetcher.isAdUrl(it) }
          }
          .firstOrNull {
            WebViewHtmlFetcher.extractPixeldrainDirectUrl(it) != null ||
              WebViewHtmlFetcher.extractPixeldrainListId(it) != null ||
              WebViewHtmlFetcher.isDirectMediaUrl(it)
          }
      if (!directAnchor.isNullOrBlank()) {
        normalizePixeldrainAny(directAnchor, source, verifyPlayable = allowWebViewFallback)?.let { return it }
        return source.copy(
          streamUrl = directAnchor,
          isDirectStream = true,
          headers = mapOf("Referer" to currentProbeUrl),
        )
      }

      // Check JS window.location / download intermediate button link for next HTTP hop
      val jsNextUrl =
        Regex("(?:window\\.location(?:\\.href)?|location\\.replace)\\s*[=(]\\s*['\"]([^'\"]+)['\"]", RegexOption.IGNORE_CASE)
          .find(unescapedHtml)?.groupValues?.getOrNull(1)
          ?.let { normalizeUrl(currentProbeUrl, it) }
          ?.takeIf { it.startsWith("http") && it != currentProbeUrl && !WebViewHtmlFetcher.isAdUrl(it) }
      if (!jsNextUrl.isNullOrBlank()) {
        currentReferer = currentProbeUrl
        currentProbeUrl = jsNextUrl
        continue
      }
      break
    }

    if (!allowWebViewFallback) return source

    // 2. Fallback to WebView sniffer (handles JS countdowns, Cloudflare, and redirect chains to Pixeldrain)
    val sniffedUrl = fetcher.sniffMediaUrlFromEmbed(currentProbeUrl, currentReferer)
    if (!sniffedUrl.isNullOrBlank()) {
      normalizePixeldrainAny(sniffedUrl, source, verifyPlayable = true)?.let { return it }
      return source.copy(
        streamUrl = sniffedUrl,
        isDirectStream = true,
        headers = mapOf("Referer" to currentProbeUrl),
      )
    }

    return source
  }

  private data class DownloadGroupMeta(
    val formatLabel: String = "",
    val quality: String = "",
    val subType: String = "",
    val fileSize: String = "",
  )

  private fun collectDownloadMirrors(
    doc: Document,
    baseUrl: String,
    refUrl: String,
    sources: MutableList<VideoSource>,
  ) {
    val downloadRoots = linkedSetOf<Element>()
    downloadRoots += doc.select("#animeDownloadLink, .anime__details__download, [id*=downloadLink], [id*=download]")

    // Also locate Tailwind "TAUTAN UNDUH" sections dynamically by heading text
    doc.select("h1, h2, h3, h4, h5, h6, p, div, span").forEach { el ->
      val own = el.ownText().lowercase()
      if (own.contains("tautan unduh")) {
        var container: Element? = el.parent()
        for (i in 0..3) {
          if (container == null) break
          val linkCount = container.select("a[href]").size
          if (linkCount >= 2) {
            downloadRoots += container
            break
          }
          container = container.parent()
        }
      }
    }

    // Also include blocks whose text has format+subtitle patterns like "MKV 720p (Softsub)" or "MP4 480p (Hardsub)"
    doc.select("div, section").forEach { el ->
      val t = el.ownText()
      if (t.length in 8..100 &&
        (t.contains("softsub", true) || t.contains("hardsub", true)) &&
        Regex("\\d{3,4}p", RegexOption.IGNORE_CASE).containsMatchIn(t)
      ) {
        el.parent()?.let { downloadRoots += it }
      }
    }

    downloadRoots.forEach { root ->
      root.select("a[href]").forEach { a ->
        val rawHref = a.attr("href").trim()
        if (rawHref.isBlank() || rawHref.startsWith("#") || rawHref.startsWith("javascript:")) return@forEach
        val fullHref = normalizeUrl(baseUrl, rawHref)
        if (!fullHref.startsWith("http") || WebViewHtmlFetcher.isAdUrl(fullHref)) return@forEach

        val lowerHref = fullHref.lowercase()
        val label = a.text().trim()
        val isMirrorButtonLabel =
          label.contains("extra", true) ||
            label.contains("kdrive", true) ||
            label.contains("pixeldrain", true) ||
            label.contains("mega", true) ||
            label.contains("gdrive", true) ||
            label.contains("kraken", true) ||
            label.contains("mirror", true)

        if (label.isBlank() ||
          lowerHref.contains("discord") ||
          lowerHref.contains("t.me") ||
          lowerHref.contains("telegram") ||
          lowerHref.contains("instagram") ||
          lowerHref.contains("twitter") ||
          lowerHref.contains("youtube") ||
          lowerHref.contains("tiktok") ||
          lowerHref.contains("facebook") ||
          (!isMirrorButtonLabel && (
            lowerHref.contains("/episode/") ||
              lowerHref.contains("/properties/") ||
              (lowerHref.contains(baseUrl.lowercase()) && lowerHref.contains("/anime/") && !lowerHref.contains("download"))
            ))
        ) {
          return@forEach
        }

        val meta = extractDownloadGroupMetadata(a)
        val knownMirrorHost =
          lowerHref.contains("kuramadrive") ||
            lowerHref.contains("pixeldrain") ||
            lowerHref.contains("kdrive") ||
            lowerHref.contains("krakenfiles") ||
            lowerHref.contains("filelions") ||
            lowerHref.contains("streamwish") ||
            lowerHref.contains("mega.nz") ||
            lowerHref.contains("drive.google") ||
            isMirrorButtonLabel ||
            meta.subType.isNotBlank() ||
            meta.formatLabel.isNotBlank()

        if (!knownMirrorHost) return@forEach

        val pdDirect = WebViewHtmlFetcher.extractPixeldrainDirectUrl(fullHref)
        val effectiveUrl = pdDirect ?: fullHref
        if (sources.any { it.streamUrl == fullHref || it.streamUrl == effectiveUrl }) return@forEach
        val isDirect = pdDirect != null || WebViewHtmlFetcher.isDirectMediaUrl(effectiveUrl)
        val hostPart =
          if (lowerHref.contains("pixeldrain") && !label.contains("pixeldrain", true)) "$label • Pixeldrain"
          else label.ifBlank { guessServerName(fullHref) }
        val serverTitle =
          if (meta.formatLabel.isNotBlank()) "$hostPart (${meta.formatLabel})"
          else hostPart

        sources +=
          VideoSource(
            serverName = serverTitle,
            quality = meta.quality.ifBlank { "HD" },
            streamUrl = effectiveUrl,
            isDirectStream = isDirect,
            headers = mapOf("Referer" to if (pdDirect != null) "https://pixeldrain.com/" else refUrl),
            subType = meta.subType.ifBlank { "Unduh" },
            formatLabel = meta.formatLabel,
            fileSize = meta.fileSize,
            isDownloadMirror = true,
          )
      }
    }
  }

  private fun extractDownloadGroupMetadata(anchor: Element): DownloadGroupMeta {
    val qualityRegex = Regex("\\d{3,4}p", RegexOption.IGNORE_CASE)
    fun isGroupHeading(txt: String): Boolean =
      txt.length in 5..140 &&
        ((txt.contains("hardsub", true) || txt.contains("softsub", true)) && qualityRegex.containsMatchIn(txt))

    fun isSecondaryHeading(txt: String): Boolean =
      txt.length in 5..140 &&
        (txt.contains("mkv", true) || txt.contains("mp4", true) || txt.contains("hardsub", true) || txt.contains("softsub", true))

    val candidates = mutableListOf<String>()
    // Walk strictly backwards from the anchor and its enclosing containers so we match the
    // nearest preceding group header (e.g. "MP4 720p (Hardsub)") and never an earlier group.
    var node: Element? = anchor
    for (depth in 0..4) {
      if (node == null) break
      var prev = node.previousElementSibling()
      var steps = 0
      while (prev != null && steps < 18) {
        val txt = prev.text().trim()
        if (isGroupHeading(txt)) {
          candidates += txt
          break
        }
        if (isSecondaryHeading(txt)) {
          candidates += txt
        }
        // Stop scanning further back once we hit another download anchor from a previous group
        if (prev.tagName().equals("h6", true) || prev.tagName().equals("h5", true)) {
          break
        }
        prev = prev.previousElementSibling()
        steps++
      }
      if (candidates.any { isGroupHeading(it) }) break

      val parent = node.parent() ?: break
      val parentOwn = parent.ownText().trim()
      if (isGroupHeading(parentOwn)) {
        candidates += parentOwn
        break
      }
      node = parent
    }

    val bestLine =
      candidates.firstOrNull { isGroupHeading(it) }
        ?: candidates.firstOrNull { isSecondaryHeading(it) || qualityRegex.containsMatchIn(it) }.orEmpty()

    val subType =
      when {
        bestLine.contains("softsub", true) -> "Softsub"
        bestLine.contains("hardsub", true) -> "Hardsub"
        else -> ""
      }
    val formatLabel =
      when {
        bestLine.contains("mkv", true) -> "MKV"
        bestLine.contains("mp4", true) -> "MP4"
        else -> ""
      }
    val quality = Regex("(\\d{3,4}p)", RegexOption.IGNORE_CASE).find(bestLine)?.value.orEmpty()
    val fileSize =
      Regex("(\\d+(?:[.,]\\d+)?\\s*(?:MB|GB))", RegexOption.IGNORE_CASE).find(bestLine)?.value.orEmpty()

    return DownloadGroupMeta(
      formatLabel = formatLabel,
      quality = quality,
      subType = subType,
      fileSize = fileSize,
    )
  }

  private fun parseSectionCards(
    doc: Document,
    baseUrl: String,
    vararg sectionKeywords: String,
  ): List<AnimeItem> {
    val headings = doc.select(".section-title, h4, h3, h2")
    for (headingEl in headings) {
      val headingText = headingEl.text().trim().lowercase()
      if (headingText.isBlank() || headingText.length > 90) continue
      if (sectionKeywords.none { headingText.contains(it) }) continue

      // 1. Walk up to the header row/block and inspect its immediate following siblings until the next section heading
      var headerBlock: Element = headingEl
      for (depth in 0..3) {
        val parent = headerBlock.parent() ?: break
        val titleCount = parent.select(".section-title, h4, h3, h2").size
        if (titleCount > 1) break
        headerBlock = parent
      }

      val siblingCards = mutableListOf<AnimeItem>()
      var sibling = headerBlock.nextElementSibling()
      var steps = 0
      while (sibling != null && steps < 6) {
        if (sibling.selectFirst(".section-title, h4, h3, h2") != null &&
          parseAnimeCards(sibling, baseUrl).isEmpty()
        ) {
          break
        }
        val found = parseAnimeCards(sibling, baseUrl)
        if (found.isNotEmpty()) {
          siblingCards += found
          break
        }
        if (sibling.selectFirst(".section-title") != null) break
        sibling = sibling.nextElementSibling()
        steps++
      }
      if (siblingCards.isNotEmpty()) {
        return siblingCards.distinctBy { it.detailUrl }
      }

      // 2. Fallback: find the smallest enclosing container that holds only this single section title
      var container: Element? = headingEl.parent()
      for (depth in 0..4) {
        if (container == null) break
        val sectionTitleCount = container.select(".section-title").size
        if (sectionTitleCount > 1) break
        val found = parseAnimeCards(container, baseUrl)
        if (found.isNotEmpty()) {
          return found.distinctBy { it.detailUrl }
        }
        container = container.parent()
      }
    }
    return emptyList()
  }

  private fun parseAnimeCards(
    root: Element,
    baseUrl: String,
    defaultDay: String = "",
  ): List<AnimeItem> {
    // 1. Try classic Kuramanime selectors first
    val structuredCards =
      root.select(".product__item, .anime__item, .filter__gallery .product__sidebar__view__item, .anime-card")

    val parsedFromStructured =
      structuredCards.mapNotNull { card -> parseSingleCardElement(card, baseUrl, defaultDay) }
    if (parsedFromStructured.isNotEmpty()) {
      return parsedFromStructured.distinctBy { it.detailUrl }
    }

    // 2. Universal card discovery: scan every valid /anime/{slug} link that sits inside/around an image card
    val seenUrls = LinkedHashSet<String>()
    val universalItems = mutableListOf<AnimeItem>()

    root.select("a[href]").forEach { anchor ->
      val rawHref = anchor.attr("href").trim()
      if (!isAnimeCardHref(rawHref)) return@forEach

      val fullHref = normalizeUrl(baseUrl, rawHref)
      val detailUrl = stripEpisodeSuffix(fullHref)
      if (!seenUrls.add(detailUrl)) {
        // Still allow updating title/poster if earlier anchor had empty poster/title
        val existingIdx = universalItems.indexOfFirst { it.detailUrl == detailUrl }
        if (existingIdx >= 0) {
          val existing = universalItems[existingIdx]
          val container = findCardContainer(anchor)
          val candidate = extractCardFromAnchorAndContainer(anchor, container, baseUrl, detailUrl, defaultDay)
          if (candidate != null) {
            val betterPoster = existing.posterUrl.ifBlank { candidate.posterUrl }
            val betterTitle =
              if (candidate.title.length > existing.title.length && !candidate.title.startsWith("Ep "))
                candidate.title
              else existing.title
            val betterEp = existing.episodeText.ifBlank { candidate.episodeText }
            universalItems[existingIdx] =
              existing.copy(posterUrl = betterPoster, title = betterTitle, episodeText = betterEp)
          }
        }
        return@forEach
      }

      val container = findCardContainer(anchor)
      val item = extractCardFromAnchorAndContainer(anchor, container, baseUrl, detailUrl, defaultDay)
      if (item != null) {
        universalItems += item
      }
    }

    return universalItems.filter { it.posterUrl.isNotBlank() || it.title.length > 2 }
  }

  private fun parseSingleCardElement(
    card: Element,
    baseUrl: String,
    defaultDay: String,
  ): AnimeItem? {
    val linkEl =
      card.selectFirst("h5 a[href], a[href*=/anime/]")
        ?: card.takeIf { it.tagName() == "a" }
        ?: return null
    val rawHref = linkEl.attr("href").trim()
    if (!isAnimeCardHref(rawHref)) return null

    val detailUrl = stripEpisodeSuffix(normalizeUrl(baseUrl, rawHref))
    return extractCardFromAnchorAndContainer(linkEl, card, baseUrl, detailUrl, defaultDay)
  }

  private fun extractCardFromAnchorAndContainer(
    anchor: Element,
    container: Element,
    baseUrl: String,
    detailUrl: String,
    defaultDay: String,
  ): AnimeItem? {
    val (id, slug) = extractIdAndSlug(detailUrl)
    if (id.isBlank()) return null

    val picEl =
      container.selectFirst(".product__item__pic, .set-bg, [data-setbg], img")
        ?: anchor.selectFirst("img, [data-setbg], [style*=background-image]")
    val poster = extractImageUrl(picEl, baseUrl)

    val leafTitle =
      container.select("p, span, div, h5, h4, h3")
        .map { it.ownText().trim() }
        .filter { text ->
          text.length > 2 &&
            !text.matches(Regex("^(Ep\\s*\\d+.*|HD|BD|FHD|SD|Sub Indo|Ongoing|Selesai|\\d+\\s*/\\s*\\?|\\?)$", RegexOption.IGNORE_CASE))
        }
        .maxByOrNull { it.length }

    val titleCandidate =
      container.selectFirst("h5 a, h5, h4, h3, .product__item__text a, .title, .anime-title")?.text()?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: anchor.attr("title").trim().takeIf { it.isNotBlank() }
        ?: picEl?.attr("alt")?.trim()?.takeIf { it.isNotBlank() }
        ?: leafTitle
        ?: slug.replace("-", " ").replaceFirstChar { it.uppercase() }

    val epText =
      container.selectFirst(".ep, .ep span, .episode, .actual-ep, [class*=ep]")?.text()?.trim()
        ?: Regex("(Ep\\s*\\d+[^|\\n]*)", RegexOption.IGNORE_CASE).find(container.text())?.value?.trim()
        ?: ""

    val viewOrScore = container.selectFirst(".view, .score, .rating")?.text()?.trim().orEmpty()
    val quality =
      container.selectFirst(".product__item__text ul li, .quality, [class*=quality]")?.text()?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: if (container.text().contains("HD", ignoreCase = true)) "HD" else "Sub Indo"

    val badge =
      when {
        epText.contains("movie", ignoreCase = true) -> "Movie"
        epText.contains("selesai", ignoreCase = true) -> "Selesai"
        epText.isNotBlank() -> "Ongoing"
        else -> "HD"
      }

    val timeMatch = Regex("(\\d{1,2}:\\d{2})").find(container.text())?.value.orEmpty()

    return AnimeItem(
      id = id,
      slug = slug,
      title = titleCandidate,
      posterUrl = poster,
      detailUrl = detailUrl,
      episodeText = epText.ifBlank { quality },
      badgeTopRight = badge,
      score = viewOrScore,
      quality = quality,
      scheduleDay = defaultDay,
      scheduleTime = timeMatch,
    )
  }

  private fun findCardContainer(anchor: Element): Element {
    var current: Element? = anchor
    for (depth in 0..4) {
      val parent = current?.parent() ?: break
      val animeLinkCount =
        parent.select("a[href]")
          .map { stripEpisodeSuffix(it.attr("href")) }
          .filter { isAnimeCardHref(it) }
          .distinct()
          .size
      if (animeLinkCount > 2) break
      val hasImg = parent.selectFirst("img, [data-setbg], .set-bg, .product__item__pic, [style*=background-image]") != null
      current = parent
      if (hasImg && depth >= 1) break
    }
    return current ?: anchor
  }

  private fun isAnimeCardHref(href: String): Boolean {
    if (href.isBlank() || href.startsWith("#") || href.startsWith("javascript:")) return false
    val path = runCatching { URI(href).path ?: href }.getOrDefault(href).lowercase()
    if (!path.contains("/anime/")) return false
    val afterAnime = path.substringAfter("/anime/").trim('/')
    if (afterAnime.isBlank()) return false
    val firstSeg = afterAnime.substringBefore('/')
    if (firstSeg in setOf("schedule", "properties", "quick", "search", "ongoing", "finished", "movie")) {
      return false
    }
    return true
  }

  private fun stripEpisodeSuffix(url: String): String {
    return url.replace(Regex("/episode/\\d+.*$"), "")
  }

  private fun parseEpisodesFromDetail(
    doc: Document,
    baseUrl: String,
    detailUrl: String,
  ): List<EpisodeItem> {
    val result = mutableListOf<EpisodeItem>()

    val popoverHtml = doc.selectFirst("#episodeLists")?.attr("data-content").orEmpty()
    if (popoverHtml.isNotBlank()) {
      val popDoc = Jsoup.parse(popoverHtml, baseUrl)
      popDoc.select("a[href]").forEach { a ->
        val href = normalizeUrl(baseUrl, a.attr("href"))
        val label = a.text().trim()
        val num = Regex("\\d+").find(label)?.value?.toIntOrNull() ?: (result.size + 1)
        result += EpisodeItem(number = num, label = label.ifBlank { "Ep $num" }, watchUrl = href)
      }
    }

    if (result.isEmpty()) {
      doc.select("a[href*=/episode/]").forEach { a ->
        val href = normalizeUrl(baseUrl, a.attr("href"))
        val label = a.text().trim()
        val epFromUrl = Regex("/episode/(\\d+)").find(href)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val num = epFromUrl ?: Regex("\\d+").find(label)?.value?.toIntOrNull() ?: (result.size + 1)
        result += EpisodeItem(number = num, label = label.ifBlank { "Ep $num" }, watchUrl = href)
      }
    }

    if (result.isEmpty()) {
      val cleanBase = detailUrl.trimEnd('/')
      result += EpisodeItem(number = 1, label = "Episode 1", watchUrl = "$cleanBase/episode/1")
    }

    return result.distinctBy { it.number }.sortedByDescending { it.number }
  }

  private fun extractImageUrl(el: Element?, baseUrl: String): String {
    if (el == null) return ""
    val attrs = listOf("data-setbg", "data-src", "data-lazy-src", "data-original", "src")
    for (attr in attrs) {
      val value = el.attr(attr).trim()
      if (value.isNotBlank() && !value.startsWith("data:image")) {
        return normalizeUrl(baseUrl, value)
      }
    }

    val srcset = el.attr("srcset").ifBlank { el.attr("data-srcset") }.trim()
    if (srcset.isNotBlank()) {
      val firstUrl = srcset.split(",").firstOrNull()?.trim()?.substringBefore(" ")
      if (!firstUrl.isNullOrBlank()) return normalizeUrl(baseUrl, firstUrl)
    }

    val style = el.attr("style")
    val urlMatch = Regex("url\\(['\"]?([^'\")]+)['\"]?\\)").find(style)?.groupValues?.getOrNull(1)
    if (!urlMatch.isNullOrBlank()) return normalizeUrl(baseUrl, urlMatch)

    return ""
  }

  private fun extractIdAndSlug(url: String): Pair<String, String> {
    val withId = Regex("/anime/(\\d+)/([^/?#]+)").find(url)
    if (withId != null) {
      return Pair(withId.groupValues[1], withId.groupValues[2])
    }
    val slugOnly = Regex("/anime/([^/?#]+)").find(url)?.groupValues?.getOrNull(1)
    if (!slugOnly.isNullOrBlank()) {
      return Pair(slugOnly, slugOnly)
    }
    val slugFallback = url.trimEnd('/').substringAfterLast('/').substringBefore('?')
    return Pair(slugFallback.hashCode().toString(), slugFallback)
  }

  private fun normalizeUrl(baseUrl: String, url: String): String {
    val trimmed = url.trim()
    return when {
      trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
      trimmed.startsWith("//") -> "https:$trimmed"
      trimmed.startsWith("/") -> "${baseUrl.trimEnd('/')}$trimmed"
      else -> "${baseUrl.trimEnd('/')}/$trimmed"
    }
  }

  private fun guessServerName(url: String): String {
    val lower = url.lowercase()
    return when {
      lower.contains("kuramadrive") -> "Kuramadrive"
      lower.contains("pixeldrain") -> "Pixeldrain"
      lower.contains("streamwish") -> "Streamwish"
      lower.contains("filelions") -> "Filelions"
      lower.contains("mp4upload") -> "MP4Upload"
      lower.contains("blogger") -> "Blogger"
      else -> "Server Embed"
    }
  }
}
