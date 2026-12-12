package com.example.data.remote

import com.example.data.model.PvDirectStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

// --- YouTube InnerTube DTOs ---

@Serializable
private data class InnerTubeClientInfo(
  val clientName: String,
  val clientVersion: String,
  val deviceMake: String? = null,
  val deviceModel: String? = null,
  val osName: String? = null,
  val osVersion: String? = null,
  val androidSdkVersion: Int? = null,
  val visitorData: String? = null,
  val hl: String = "en",
  val gl: String = "US",
)

@Serializable
private data class InnerTubeContext(val client: InnerTubeClientInfo)

@Serializable
private data class InnerTubeContentPlaybackContext(val html5Preference: String = "HTML5_PREF_WANTS")

@Serializable
private data class InnerTubePlaybackContext(
  val contentPlaybackContext: InnerTubeContentPlaybackContext = InnerTubeContentPlaybackContext(),
)

@Serializable
private data class InnerTubePlayerRequest(
  val videoId: String,
  val context: InnerTubeContext,
  val playbackContext: InnerTubePlaybackContext = InnerTubePlaybackContext(),
  val contentCheckOk: Boolean = true,
  val racyCheckOk: Boolean = true,
)

@Serializable
private data class InnerTubeVisitorRequest(val context: InnerTubeContext)

@Serializable
private data class InnerTubeResponseContext(val visitorData: String? = null)

@Serializable
private data class InnerTubeVisitorResponse(val responseContext: InnerTubeResponseContext? = null)

@Serializable
private data class InnerTubePlayabilityStatus(val status: String? = null)

@Serializable
private data class InnerTubeFormat(
  val itag: Int = 0,
  val url: String? = null,
  val mimeType: String? = null,
  val height: Int? = null,
  val bitrate: Long? = null,
)

@Serializable
private data class InnerTubeStreamingData(
  val hlsManifestUrl: String? = null,
  val formats: List<InnerTubeFormat> = emptyList(),
  val adaptiveFormats: List<InnerTubeFormat> = emptyList(),
)

@Serializable
private data class InnerTubePlayerResponse(
  val playabilityStatus: InnerTubePlayabilityStatus? = null,
  val streamingData: InnerTubeStreamingData? = null,
)

// --- Dailymotion DTOs ---

@Serializable
private data class DailymotionVideoDto(
  val id: String = "",
  val title: String = "",
  val duration: Int = 0,
)

@Serializable
private data class DailymotionSearchDto(
  val list: List<DailymotionVideoDto> = emptyList(),
)

@Serializable
private data class DailymotionQualityItemDto(
  val type: String = "",
  val url: String = "",
)

@Serializable
private data class DailymotionQualitiesDto(
  val auto: List<DailymotionQualityItemDto> = emptyList(),
)

@Serializable
private data class DailymotionMetadataDto(
  val qualities: DailymotionQualitiesDto? = null,
)

// --- Sakugabooru DTOs ---

@Serializable
private data class SakugaTagDto(
  val id: Int = 0,
  val name: String = "",
  val count: Int = 0,
  val type: Int = 0,
)

@Serializable
private data class SakugaPostDto(
  val id: Int = 0,
  val tags: String = "",
  val score: Int = 0,
  val rating: String = "",
  @SerialName("file_size") val fileSize: Long = 0L,
  @SerialName("file_ext") val fileExt: String = "",
  @SerialName("file_url") val fileUrl: String = "",
)

class PvStreamResolver {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = true
  }

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(5, TimeUnit.SECONDS)
      .readTimeout(6, TimeUnit.SECONDS)
      .writeTimeout(5, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val fastClient =
    client.newBuilder()
      .connectTimeout(4, TimeUnit.SECONDS)
      .readTimeout(5, TimeUnit.SECONDS)
      .callTimeout(5500, TimeUnit.MILLISECONDS)
      .build()

  private data class CachedEntry(
    val streams: List<PvDirectStream>,
    val cachedAtMs: Long,
  )

  private val cache = ConcurrentHashMap<String, CachedEntry>()

  @Volatile private var cachedVisitorData: String? = null
  @Volatile private var cachedVisitorAtMs: Long = 0L

  suspend fun resolvePlayableStreams(
    youtubeId: String?,
    malId: Int?,
    animeTitle: String,
    altTitle: String = "",
    extraTitles: List<String> = emptyList(),
  ): List<PvDirectStream> =
    withContext(Dispatchers.IO) {
      val cleanYtId = youtubeId?.replace(Regex("[^A-Za-z0-9_-]"), "")?.takeIf { it.length >= 6 }
      val allTitles =
        buildList {
          add(animeTitle)
          addAll(altTitle.split(",", ";", "|"))
          addAll(extraTitles)
        }.map { MyAnimeListApi.stripTitleTags(it).trim() }
          .filter { it.length >= 2 }
          .distinctBy { it.lowercase() }

      val cacheKey = "${cleanYtId.orEmpty()}|${malId ?: 0}|${allTitles.joinToString("|").lowercase()}"
      val now = System.currentTimeMillis()
      cache[cacheKey]?.let { entry ->
        if (now - entry.cachedAtMs < CACHE_TTL_MS && entry.streams.isNotEmpty()) {
          return@withContext entry.streams
        }
      }

      val candidates = mutableListOf<PvDirectStream>()

      coroutineScope {
        val ytDeferred =
          async {
            if (cleanYtId == null) return@async emptyList<PvDirectStream>()
            withTimeoutOrNull(2600L) {
              val vd = runCatching { getOrFetchVisitorData() }.getOrNull()
              listOf(
                async { runCatching { fetchInnerTubeAndroidVr(cleanYtId, vd) }.getOrDefault(emptyList()) },
                async { runCatching { fetchInnerTubeIos(cleanYtId, vd) }.getOrDefault(emptyList()) },
              ).awaitAll().flatten()
            }.orEmpty()
          }

        val dmDeferred =
          async {
            withTimeoutOrNull(4200L) {
              runCatching { fetchDailymotionTrailers(allTitles) }.getOrDefault(emptyList())
            }.orEmpty()
          }

        candidates += ytDeferred.await()
        candidates += dmDeferred.await()
      }

      if (candidates.isEmpty()) {
        val sakugaClips =
          withTimeoutOrNull(3500L) {
            runCatching { fetchSakugabooruClips(allTitles) }.getOrDefault(emptyList())
          }.orEmpty()
        candidates += sakugaClips
      }

      val deduped = candidates.filter { it.url.startsWith("http") }.distinctBy { it.url }
      if (deduped.isNotEmpty()) {
        cache[cacheKey] = CachedEntry(streams = deduped, cachedAtMs = now)
      }
      deduped
    }

  private fun getOrFetchVisitorData(): String? {
    val now = System.currentTimeMillis()
    val existing = cachedVisitorData
    if (!existing.isNullOrBlank() && now - cachedVisitorAtMs < VISITOR_TTL_MS) {
      return existing
    }
    val payload =
      json.encodeToString(
        InnerTubeVisitorRequest(
          context =
            InnerTubeContext(
              client = InnerTubeClientInfo(clientName = "IOS", clientVersion = "20.10.4"),
            ),
        ),
      )
    val req =
      Request.Builder()
        .url(INNERTUBE_VISITOR_URL)
        .header("User-Agent", IOS_UA)
        .header("Content-Type", "application/json")
        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

    val vd =
      runCatching {
        fastClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@use null
          val raw = resp.body?.string().orEmpty()
          json.decodeFromString<InnerTubeVisitorResponse>(raw).responseContext?.visitorData
        }
      }.getOrNull()

    if (!vd.isNullOrBlank()) {
      cachedVisitorData = vd
      cachedVisitorAtMs = now
    }
    return vd
  }

  private fun fetchInnerTubeAndroidVr(videoId: String, visitorData: String?): List<PvDirectStream> {
    val ua =
      "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
    val body =
      InnerTubePlayerRequest(
        videoId = videoId,
        context =
          InnerTubeContext(
            client =
              InnerTubeClientInfo(
                clientName = "ANDROID_VR",
                clientVersion = "1.60.19",
                deviceMake = "Oculus",
                deviceModel = "Quest 3",
                osName = "Android",
                osVersion = "12L",
                androidSdkVersion = 32,
                visitorData = visitorData,
              ),
          ),
      )
    return executeInnerTubePlayer(body, ua, "28", "1.60.19")
  }

  private fun fetchInnerTubeIos(videoId: String, visitorData: String?): List<PvDirectStream> {
    val body =
      InnerTubePlayerRequest(
        videoId = videoId,
        context =
          InnerTubeContext(
            client =
              InnerTubeClientInfo(
                clientName = "IOS",
                clientVersion = "20.10.4",
                deviceMake = "Apple",
                deviceModel = "iPhone16,2",
                osName = "iPhone",
                osVersion = "18.3.2.22D82",
                visitorData = visitorData,
              ),
          ),
      )
    return executeInnerTubePlayer(body, IOS_UA, "5", "20.10.4")
  }

  private fun executeInnerTubePlayer(
    requestBody: InnerTubePlayerRequest,
    userAgent: String,
    clientNameId: String,
    clientVersion: String,
  ): List<PvDirectStream> {
    val payload = json.encodeToString(requestBody)
    val req =
      Request.Builder()
        .url(INNERTUBE_PLAYER_URL)
        .header("User-Agent", userAgent)
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .header("X-YouTube-Client-Name", clientNameId)
        .header("X-YouTube-Client-Version", clientVersion)
        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

    fastClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return emptyList()
      val raw = resp.body?.string().orEmpty()
      if (raw.isBlank()) return emptyList()
      val parsed = runCatching { json.decodeFromString<InnerTubePlayerResponse>(raw) }.getOrNull() ?: return emptyList()
      if (!parsed.playabilityStatus?.status.equals("OK", ignoreCase = true)) {
        return emptyList()
      }
      val data = parsed.streamingData ?: return emptyList()
      val headers = mapOf("User-Agent" to userAgent)
      val out = mutableListOf<PvDirectStream>()

      data.formats
        .filter { !it.url.isNullOrBlank() && it.mimeType?.contains("mp4", true) == true }
        .sortedByDescending { it.height ?: 0 }
        .take(2)
        .forEach { fmt ->
          val url = fmt.url!!
          if (probeStreamReachable(url, headers)) {
            out += PvDirectStream(url = url, headers = headers, sourceLabel = "PV YouTube")
          }
        }

      data.hlsManifestUrl?.takeIf { it.isNotBlank() }?.let { hls ->
        if (probeHlsManifestReachable(hls, headers)) {
          out += PvDirectStream(url = hls, headers = headers, sourceLabel = "PV YouTube")
        }
      }

      if (out.isEmpty()) {
        val mp4VideoCandidates =
          data.adaptiveFormats.filter {
            !it.url.isNullOrBlank() &&
              it.mimeType?.startsWith("video/mp4", true) == true &&
              (it.height ?: 720) in 360..1080
          }
        val bestVideo =
          (mp4VideoCandidates.filter { it.mimeType?.contains("avc1", true) == true }.ifEmpty {
            mp4VideoCandidates.filter { it.mimeType?.contains("av01", true) != true }
          }.ifEmpty { mp4VideoCandidates })
            .sortedBy { kotlin.math.abs((it.height ?: 720) - 720) }
            .firstOrNull()
        val bestAudio =
          data.adaptiveFormats
            .filter { !it.url.isNullOrBlank() && it.mimeType?.startsWith("audio/mp4", true) == true }
            .maxByOrNull { it.bitrate ?: 0L }

        if (bestVideo?.url != null &&
          probeStreamReachable(bestVideo.url, headers) &&
          (bestAudio?.url == null || probeStreamReachable(bestAudio.url, headers))
        ) {
          out +=
            PvDirectStream(
              url = bestVideo.url,
              audioUrl = bestAudio?.url,
              headers = headers,
              sourceLabel = "PV YouTube",
            )
        }
      }
      return out
    }
  }

  private fun probeStreamReachable(url: String, headers: Map<String, String>): Boolean {
    return runCatching {
      val rb = Request.Builder().url(url).header("Range", "bytes=0-1023").get()
      headers.forEach { (k, v) -> rb.header(k, v) }
      fastClient.newCall(rb.build()).execute().use { resp ->
        resp.code in listOf(200, 206)
      }
    }.getOrDefault(false)
  }

  private fun probeHlsManifestReachable(url: String, headers: Map<String, String>): Boolean {
    return runCatching {
      val rb = Request.Builder().url(url).get()
      headers.forEach { (k, v) -> rb.header(k, v) }
      fastClient.newCall(rb.build()).execute().use { resp ->
        if (!resp.isSuccessful) return@use false
        resp.body?.string()?.trimStart()?.startsWith("#EXTM3U") == true
      }
    }.getOrDefault(false)
  }

  private suspend fun fetchDailymotionTrailers(allTitles: List<String>): List<PvDirectStream> = coroutineScope {
    val cleanPrimary = allTitles.firstOrNull().orEmpty()
    val targetSeason = allTitles.firstNotNullOfOrNull { extractSeasonNumber(it) }
    val arcTokens = extractArcTokens(allTitles)
    val baseTitles = allTitles.map { extractBaseFranchiseTitle(it) }.filter { it.length >= 2 }.distinctBy { it.lowercase() }
    val baseTokens = baseTitles.flatMap { normalizeTokens(it) }.filter { it.length >= 3 }.toSet()

    val queries = mutableListOf<String>()
    allTitles.take(4).forEach { t ->
      queries += "$t trailer"
      queries += "$t PV"
    }
    if (targetSeason != null) {
      baseTitles.take(2).forEach { b ->
        queries += "$b Season $targetSeason trailer"
        queries += "$b ${ordinalSuffix(targetSeason)} Season PV"
      }
    } else if (arcTokens.isEmpty()) {
      baseTitles.take(2).forEach { b ->
        queries += "$b official trailer"
        queries += "$b PV"
      }
    }

    val searchResults =
      queries
        .distinctBy { it.lowercase() }
        .take(5)
        .map { q ->
          async {
            val enc = URLEncoder.encode(q, "UTF-8")
            val searchReq =
              Request.Builder()
                .url("https://api.dailymotion.com/videos?search=$enc&limit=8&fields=id,title,duration")
                .header("User-Agent", DESKTOP_UA)
                .header("Accept", "application/json")
                .get()
                .build()

            runCatching {
              fastClient.newCall(searchReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val raw = resp.body?.string().orEmpty()
                json.decodeFromString<DailymotionSearchDto>(raw).list
              }
            }.getOrDefault(emptyList())
          }
        }
        .awaitAll()
        .flatten()
        .distinctBy { it.id }

    val scoredCandidates =
      searchResults
        .mapNotNull { v ->
          val s = scoreDailymotionCandidate(v, targetSeason, arcTokens, baseTokens)
          if (s != null) Pair(v, s) else null
        }
        .sortedByDescending { it.second }
        .map { it.first }

    val out = mutableListOf<PvDirectStream>()
    val dmHeaders =
      mapOf(
        "User-Agent" to DESKTOP_UA,
        "Referer" to "https://www.dailymotion.com/",
        "Origin" to "https://www.dailymotion.com",
      )

    for (vid in scoredCandidates.take(4)) {
      val metaReq =
        Request.Builder()
          .url("https://www.dailymotion.com/player/metadata/video/${vid.id}")
          .header("User-Agent", DESKTOP_UA)
          .header("Accept", "application/json")
          .get()
          .build()

      val m3u8 =
        runCatching {
          fastClient.newCall(metaReq).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val raw = resp.body?.string().orEmpty()
            if (raw.contains("\"error\":")) return@use null
            val meta = json.decodeFromString<DailymotionMetadataDto>(raw)
            meta.qualities?.auto
              ?.firstOrNull { it.type.contains("mpegURL", ignoreCase = true) && it.url.startsWith("http") }
              ?.url
          }
        }.getOrNull() ?: continue

      val ok =
        runCatching {
          fastClient.newCall(
            Request.Builder()
              .url(m3u8)
              .header("User-Agent", DESKTOP_UA)
              .header("Referer", "https://www.dailymotion.com/")
              .get()
              .build(),
          ).execute().use { resp ->
            if (!resp.isSuccessful) return@use false
            val body = resp.body?.string().orEmpty()
            body.trimStart().startsWith("#EXTM3U")
          }
        }.getOrDefault(false)

      if (ok) {
        out += PvDirectStream(url = m3u8, headers = dmHeaders, sourceLabel = "PV Trailer")
        break
      }
    }
    if (out.isEmpty() && cleanPrimary.isNotBlank() && targetSeason == null && arcTokens.isEmpty()) {
      return@coroutineScope emptyList()
    }
    out
  }

  private fun scoreDailymotionCandidate(
    v: DailymotionVideoDto,
    targetSeason: Int?,
    arcTokens: Set<String>,
    baseTokens: Set<String>,
  ): Int? {
    if (v.id.isBlank() || v.duration !in 15..260) return null
    val low = v.title.lowercase()
    val junkKeywords = listOf("episode", "ep ", "eps ", "sub indo", "hindi", "reaction", "review", "explained", "recap", "instrumental", "amv", "full song")
    if (junkKeywords.any { low.contains(it) }) return null

    val isTrailer =
      low.contains("pv") ||
        low.contains("trailer") ||
        low.contains("tráiler") ||
        low.contains("teaser") ||
        low.contains("promo") ||
        low.contains("preview") ||
        low.contains("announcement")
    if (!isTrailer) return null

    val vTokens = normalizeTokens(v.title)
    val baseMatchCount = vTokens.count { it in baseTokens }
    val minRequiredBase = if (baseTokens.size >= 3) 2 else 1
    if (baseMatchCount < minRequiredBase) return null

    val candSeason = extractSeasonNumber(v.title)
    val arcMatches = vTokens.count { it in arcTokens }

    val seasonScore =
      when {
        targetSeason != null && targetSeason > 1 -> {
          when {
            candSeason == targetSeason -> 260
            candSeason != null && candSeason != targetSeason -> return null
            arcTokens.isNotEmpty() && arcMatches >= minOf(2, arcTokens.size) -> 200
            else -> return null
          }
        }
        arcTokens.isNotEmpty() -> {
          val needed = if (arcTokens.size <= 1) 1 else 2
          if (arcMatches >= needed) 220 + arcMatches * 25
          else return null
        }
        else -> {
          if (candSeason != null && candSeason > 1) return null
          if (candSeason == 1) 150 else 120
        }
      }

    var score = seasonScore + baseMatchCount * 15
    if (low.contains("official")) score += 25
    if (low.contains("trailer") || low.contains("tráiler") || low.contains("pv")) score += 15
    if (low.contains("teaser")) score += 8
    return score
  }

  private fun fetchSakugabooruClips(allTitles: List<String>): List<PvDirectStream> {
    val cleanPrimary = allTitles.firstOrNull().orEmpty()
    if (cleanPrimary.isBlank()) return emptyList()
    val targetSeason = allTitles.firstNotNullOfOrNull { extractSeasonNumber(it) }
    val arcTokens = extractArcTokens(allTitles)
    val isSequel = (targetSeason != null && targetSeason > 1) || arcTokens.isNotEmpty()

    val basePrimary = extractBaseFranchiseTitle(cleanPrimary)
    val candidateTagQueries =
      allTitles.take(3).flatMap { t ->
        listOf(
          t.lowercase().replace(" ", "_"),
          t.lowercase().replace(":", "").replace(" ", "_"),
        )
      }.let { exactTags ->
        if (isSequel) exactTags
        else exactTags + basePrimary.lowercase().replace(" ", "_")
      }.map { it.replace(Regex("[^a-z0-9_:\\-]"), "") }
        .filter { it.length >= 3 }
        .distinct()

    val resolvedTags = mutableListOf<String>()
    resolvedTags += candidateTagQueries

    val tagSearchSeed =
      basePrimary.lowercase().replace(Regex("[^a-z0-9\\s]"), "").trim().replace(Regex("\\s+"), "_")
    if (tagSearchSeed.length >= 3) {
      val encSeed = URLEncoder.encode(tagSearchSeed, "UTF-8")
      val tagReq =
        Request.Builder()
          .url("https://www.sakugabooru.com/tag.json?name=$encSeed&order=count&limit=10")
          .header("User-Agent", DESKTOP_UA)
          .header("Accept", "application/json")
          .get()
          .build()

      val tags =
        runCatching {
          fastClient.newCall(tagReq).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            json.decodeFromString<List<SakugaTagDto>>(resp.body?.string().orEmpty())
          }
        }.getOrDefault(emptyList())

      val targetNorms = allTitles.map { it.lowercase().replace(Regex("[^a-z0-9]"), "") }
      tags
        .filter { it.type == 3 && it.count > 0 }
        .filter { t ->
          val tagSeason = extractSeasonNumber(t.name.replace("_", " "))
          val tagTokens = normalizeTokens(t.name.replace("_", " "))
          if (isSequel) {
            val matchesSeason = targetSeason != null && tagSeason == targetSeason
            val matchesArc = arcTokens.isNotEmpty() && tagTokens.any { it in arcTokens }
            matchesSeason || matchesArc
          } else {
            tagSeason == null || tagSeason == 1
          }
        }
        .sortedByDescending { t ->
          val tn = t.name.lowercase().replace(Regex("[^a-z0-9]"), "")
          when {
            targetNorms.any { tn == it } -> 1000 + t.count
            targetNorms.any { it.contains(tn) || tn.contains(it) } -> 500 + t.count
            else -> t.count
          }
        }
        .forEach { t -> resolvedTags += t.name }
    }

    for (tag in resolvedTags.distinct().take(4)) {
      val encTag = URLEncoder.encode("$tag rating:s", "UTF-8")
      val postReq =
        Request.Builder()
          .url("https://www.sakugabooru.com/post.json?tags=$encTag&limit=12")
          .header("User-Agent", DESKTOP_UA)
          .header("Accept", "application/json")
          .get()
          .build()

      val posts =
        runCatching {
          fastClient.newCall(postReq).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            json.decodeFromString<List<SakugaPostDto>>(resp.body?.string().orEmpty())
          }
        }.getOrDefault(emptyList())

      val clips =
        posts
          .filter {
            it.rating.equals("s", true) &&
              it.fileUrl.startsWith("http") &&
              (it.fileExt.equals("mp4", true) || it.fileExt.equals("webm", true)) &&
              it.fileSize in 250_000L..35_000_000L
          }
          .sortedWith(
            compareByDescending<SakugaPostDto> {
              if (it.fileExt.equals("mp4", true)) 1 else 0
            }.thenByDescending {
              if (it.tags.contains("pv", true) || it.tags.contains("opening", true)) 1 else 0
            }.thenByDescending { it.score },
          )
          .take(3)
          .map { post ->
            PvDirectStream(
              url = post.fileUrl,
              headers = mapOf("User-Agent" to DESKTOP_UA),
              sourceLabel = "Preview Anime",
            )
          }
      if (clips.isNotEmpty()) {
        return clips
      }
    }
    return emptyList()
  }

  private fun extractSeasonNumber(raw: String): Int? {
    val m1 = Regex("(?:season|s|part|cour)\\s*(\\d+)", RegexOption.IGNORE_CASE).find(raw)
    if (m1 != null) return m1.groupValues[1].toIntOrNull()
    val m2 = Regex("(\\d+)(?:st|nd|rd|th)\\s*(?:season|part|cour)", RegexOption.IGNORE_CASE).find(raw)
    if (m2 != null) return m2.groupValues[1].toIntOrNull()
    val mRoman = Regex("(?:^|\\s)(II|III|IV|V)(?:$|\\s|:|-)", RegexOption.IGNORE_CASE).find(raw)
    if (mRoman != null) {
      return when (mRoman.groupValues[1].uppercase()) {
        "II" -> 2
        "III" -> 3
        "IV" -> 4
        "V" -> 5
        else -> null
      }
    }
    return null
  }

  private fun ordinalSuffix(n: Int): String =
    when (n) {
      1 -> "1st"
      2 -> "2nd"
      3 -> "3rd"
      else -> "${n}th"
    }

  private fun extractArcTokens(titles: List<String>): Set<String> {
    val stop = setOf("season", "part", "cour", "arc", "hen", "the", "of", "and", "no", "ga", "wa", "wo", "ni", "final", "movie", "special", "tv")
    return titles
      .flatMap { title ->
        val afterColon =
          Regex("[:\\-–]\\s*(.+)$").find(title)?.groupValues?.getOrNull(1).orEmpty()
        normalizeTokens(afterColon)
      }
      .filter { it.length >= 3 && it !in stop && it.toIntOrNull() == null }
      .toSet()
  }

  private fun extractBaseFranchiseTitle(raw: String): String {
    return raw
      .replace(Regex("[:\\-–].*$"), "")
      .replace(
        Regex(
          "\\b(\\d+(?:st|nd|rd|th)?\\s*season|season\\s*\\d+|part\\s*\\d+|cour\\s*\\d+|final\\s*season)\\b",
          RegexOption.IGNORE_CASE,
        ),
        "",
      )
      .replace(Regex("\\s+(II|III|IV|V)$", RegexOption.IGNORE_CASE), "")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun normalizeTokens(raw: String): List<String> {
    return raw.lowercase()
      .replace(Regex("[^a-z0-9\\s]"), " ")
      .split(Regex("\\s+"))
      .filter { it.isNotBlank() }
  }

  companion object {
    private const val CACHE_TTL_MS = 30 * 60 * 1000L
    private const val VISITOR_TTL_MS = 45 * 60 * 1000L
    private const val INNERTUBE_PLAYER_URL = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
    private const val INNERTUBE_VISITOR_URL = "https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false"
    private const val IOS_UA = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)"
    private const val DESKTOP_UA =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
  }
}
