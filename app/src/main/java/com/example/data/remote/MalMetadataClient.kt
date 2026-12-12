package com.example.data.remote

import com.example.data.model.MalAnimeExtendedInfo
import com.example.data.model.MalCharacterVoicePair
import com.example.data.model.MalPromoVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

// --- Jikan v4 DTOs ---

@Serializable
private data class JikanNamedItemDto(
  @SerialName("mal_id") val malId: Int = 0,
  val name: String = "",
)

@Serializable
private data class JikanAiredDto(val string: String? = null)

@Serializable
private data class JikanBroadcastDto(val string: String? = null)

@Serializable
private data class JikanTrailerImagesDto(
  @SerialName("image_url") val imageUrl: String? = null,
  @SerialName("small_image_url") val smallImageUrl: String? = null,
  @SerialName("medium_image_url") val mediumImageUrl: String? = null,
  @SerialName("large_image_url") val largeImageUrl: String? = null,
  @SerialName("maximum_image_url") val maximumImageUrl: String? = null,
)

@Serializable
private data class JikanTrailerDto(
  @SerialName("youtube_id") val youtubeId: String? = null,
  val url: String? = null,
  @SerialName("embed_url") val embedUrl: String? = null,
  val images: JikanTrailerImagesDto? = null,
)

@Serializable
private data class JikanAnimeFullDto(
  @SerialName("mal_id") val malId: Int = 0,
  val url: String? = null,
  val title: String? = null,
  @SerialName("title_english") val titleEnglish: String? = null,
  @SerialName("title_japanese") val titleJapanese: String? = null,
  @SerialName("title_synonyms") val titleSynonyms: List<String> = emptyList(),
  val type: String? = null,
  val source: String? = null,
  val episodes: Int? = null,
  val status: String? = null,
  val aired: JikanAiredDto? = null,
  val duration: String? = null,
  val rating: String? = null,
  val score: Double? = null,
  val rank: Int? = null,
  val popularity: Int? = null,
  val season: String? = null,
  val year: Int? = null,
  val broadcast: JikanBroadcastDto? = null,
  val producers: List<JikanNamedItemDto> = emptyList(),
  val licensors: List<JikanNamedItemDto> = emptyList(),
  val studios: List<JikanNamedItemDto> = emptyList(),
  val genres: List<JikanNamedItemDto> = emptyList(),
  val themes: List<JikanNamedItemDto> = emptyList(),
  val demographics: List<JikanNamedItemDto> = emptyList(),
  val trailer: JikanTrailerDto? = null,
)

@Serializable
private data class JikanAnimeFullResponseDto(val data: JikanAnimeFullDto? = null)

@Serializable
private data class JikanAnimeSearchResponseDto(val data: List<JikanAnimeFullDto> = emptyList())

@Serializable
private data class JikanPromoItemDto(val title: String? = null, val trailer: JikanTrailerDto? = null)

@Serializable
private data class JikanVideosDataDto(val promo: List<JikanPromoItemDto> = emptyList())

@Serializable
private data class JikanVideosResponseDto(val data: JikanVideosDataDto? = null)

@Serializable
private data class JikanImageSetDto(@SerialName("image_url") val imageUrl: String? = null)

@Serializable
private data class JikanImagesDto(val jpg: JikanImageSetDto? = null, val webp: JikanImageSetDto? = null)

@Serializable
private data class JikanCharacterMetaDto(
  @SerialName("mal_id") val malId: Int = 0,
  val name: String = "",
  val images: JikanImagesDto? = null,
)

@Serializable
private data class JikanPersonMetaDto(
  @SerialName("mal_id") val malId: Int = 0,
  val name: String = "",
  val images: JikanImagesDto? = null,
)

@Serializable
private data class JikanVoiceActorDto(
  val person: JikanPersonMetaDto? = null,
  val language: String = "",
)

@Serializable
private data class JikanCharacterEntryDto(
  val character: JikanCharacterMetaDto? = null,
  val role: String = "",
  val favorites: Int? = 0,
  @SerialName("voice_actors") val voiceActors: List<JikanVoiceActorDto> = emptyList(),
)

@Serializable
private data class JikanCharactersResponseDto(val data: List<JikanCharacterEntryDto> = emptyList())

// --- AniList GraphQL DTOs (fast single-request PV trailer + characters + metadata) ---

@Serializable
private data class AniListGraphQlRequest(
  val query: String,
  val variables: AniListVariables,
)

@Serializable
private data class AniListVariables(
  val idMal: Int? = null,
  val search: String? = null,
)

@Serializable
private data class AniListResponseDto(val data: AniListDataDto? = null)

@Serializable
private data class AniListDataDto(
  @SerialName("Page") val page: AniListPageDto? = null,
  @SerialName("Media") val media: AniListMediaDto? = null,
)

@Serializable
private data class AniListPageDto(val media: List<AniListMediaDto> = emptyList())

@Serializable
private data class AniListTitleDto(
  val romaji: String? = null,
  val english: String? = null,
  val native: String? = null,
)

@Serializable
private data class AniListDateDto(val year: Int? = null, val month: Int? = null, val day: Int? = null)

@Serializable
private data class AniListTrailerDto(
  val id: String? = null,
  val site: String? = null,
  val thumbnail: String? = null,
)

@Serializable
private data class AniListStudioEdgeDto(val name: String = "")

@Serializable
private data class AniListStudiosDto(val nodes: List<AniListStudioEdgeDto> = emptyList())

@Serializable
private data class AniListNameDto(val full: String? = null)

@Serializable
private data class AniListImageDto(val large: String? = null, val medium: String? = null)

@Serializable
private data class AniListPersonDto(
  val id: Int = 0,
  val name: AniListNameDto? = null,
  val image: AniListImageDto? = null,
  val favourites: Int? = 0,
)

@Serializable
private data class AniListCharacterEdgeDto(
  val role: String? = null,
  val node: AniListPersonDto? = null,
  val voiceActors: List<AniListPersonDto> = emptyList(),
)

@Serializable
private data class AniListCharactersConnectionDto(val edges: List<AniListCharacterEdgeDto> = emptyList())

@Serializable
private data class AniListMediaDto(
  val id: Int = 0,
  val idMal: Int? = null,
  val title: AniListTitleDto? = null,
  val synonyms: List<String> = emptyList(),
  val format: String? = null,
  val episodes: Int? = null,
  val status: String? = null,
  val startDate: AniListDateDto? = null,
  val endDate: AniListDateDto? = null,
  val season: String? = null,
  val seasonYear: Int? = null,
  val duration: Int? = null,
  val source: String? = null,
  val genres: List<String> = emptyList(),
  val averageScore: Int? = null,
  val bannerImage: String? = null,
  val trailer: AniListTrailerDto? = null,
  val studios: AniListStudiosDto? = null,
  val characters: AniListCharactersConnectionDto? = null,
)

class MalMetadataClient {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = false
  }

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(12, TimeUnit.SECONDS)
      .build()

  private val infoCache = ConcurrentHashMap<Int, MalAnimeExtendedInfo>()
  private val titleToIdCache = ConcurrentHashMap<String, Int>()

  fun streamExtendedInfo(
    title: String,
    altTitle: String = "",
    malIdHint: Int? = null,
  ): Flow<MalAnimeExtendedInfo> =
    flow {
      val cacheKey = "${title.lowercase().trim()}|${altTitle.lowercase().trim()}"
      var resolvedId = malIdHint?.takeIf { it > 0 } ?: titleToIdCache[cacheKey]

      resolvedId?.let { cachedId ->
        infoCache[cachedId]?.let { cached ->
          if (cached.characters.isNotEmpty() || cached.aired.isNotBlank()) {
            emit(cached)
            return@flow
          }
        }
      }

      // Stage 1 (Fastest <0.5s): AniList GraphQL gives PV trailer, Characters & Seiyuu, and MAL ID in 1 call!
      val aniListMedia =
        runCatching {
          fetchFromAniList(malId = resolvedId, title = title, altTitle = altTitle)
        }.getOrNull()

      if (resolvedId == null && aniListMedia?.idMal != null && aniListMedia.idMal > 0) {
        resolvedId = aniListMedia.idMal
        titleToIdCache[cacheKey] = resolvedId
      }

      var currentInfo: MalAnimeExtendedInfo? = aniListMedia?.toExtendedInfo()
      if (currentInfo != null) {
        emit(currentInfo)
      }

      // If AniList didn't resolve MAL ID, search Jikan cleanly
      if (resolvedId == null) {
        resolvedId = findMalIdByTitle(title = title, altTitle = altTitle)
      }

      if (resolvedId == null) {
        return@flow
      }

      infoCache[resolvedId]?.let { cached ->
        val mergedCached = mergeInfo(cached, currentInfo) ?: cached
        emit(mergedCached)
        return@flow
      }

      // Stage 2: Jikan /full for exact MAL Information fields (Broadcast, Producers, Licensors, Themes, Rating, Synonyms)
      val fullDto =
        runCatching {
          getJsonWithRetry("$JIKAN_BASE/anime/$resolvedId/full")?.let {
            json.decodeFromString<JikanAnimeFullResponseDto>(it).data
          }
        }.getOrNull()

      if (fullDto != null) {
        val jikanFullInfo =
          fullDto.toExtendedInfo(
            promos = buildPromoList(fullDto.trailer, emptyList()),
            characters = emptyList(),
          )
        currentInfo = mergeInfo(jikanFullInfo, currentInfo)
        currentInfo?.let { emit(it) }
      }

      // Stage 3: Jikan /characters (with safe 450ms spacing to avoid Jikan 429 burst limit)
      delay(450L)
      val charactersFromJikan =
        runCatching {
          getJsonWithRetry("$JIKAN_BASE/anime/$resolvedId/characters")?.let { raw ->
            parseJikanCharacters(json.decodeFromString<JikanCharactersResponseDto>(raw).data)
          }.orEmpty()
        }.getOrDefault(emptyList())

      if (charactersFromJikan.isNotEmpty()) {
        val base = currentInfo ?: MalAnimeExtendedInfo(malId = resolvedId, malUrl = "$MAL_WEB_BASE/anime/$resolvedId")
        val existingCharMap = base.characters.associateBy { it.characterName.lowercase() }
        val mergedChars =
          charactersFromJikan.map { jc ->
            val aniMatch = existingCharMap[jc.characterName.lowercase()]
            if (aniMatch != null) {
              jc.copy(voiceActorFavorites = maxOf(jc.voiceActorFavorites, aniMatch.voiceActorFavorites))
            } else jc
          }
        currentInfo = base.copy(characters = mergedChars)
        emit(currentInfo)
      }

      // Stage 4: Jikan /videos for extra PVs (PV 1, PV 2)
      delay(450L)
      val promoListFromVideos =
        runCatching {
          getJsonWithRetry("$JIKAN_BASE/anime/$resolvedId/videos")?.let { raw ->
            json.decodeFromString<JikanVideosResponseDto>(raw).data?.promo.orEmpty()
          }.orEmpty()
        }.getOrDefault(emptyList())

      if (promoListFromVideos.isNotEmpty()) {
        val jikanPromos = buildPromoList(fullDto?.trailer, promoListFromVideos)
        if (jikanPromos.isNotEmpty()) {
          val base = currentInfo ?: MalAnimeExtendedInfo(malId = resolvedId, malUrl = "$MAL_WEB_BASE/anime/$resolvedId")
          val combinedPromos = (base.promoVideos + jikanPromos).distinctBy { it.youtubeId }
          currentInfo = base.copy(promoVideos = combinedPromos)
          emit(currentInfo)
        }
      }

      // Stage 5: Only hit MAL webpage directly if PV, characters, or core info is STILL missing
      val needsMalWeb =
        currentInfo == null ||
          currentInfo.promoVideos.isEmpty() ||
          currentInfo.aired.isBlank() ||
          currentInfo.characters.isEmpty()

      if (needsMalWeb) {
        val malWebInfo = runCatching { fetchMalWebAnimeInfo(resolvedId) }.getOrNull()
        val merged = mergeInfo(currentInfo, malWebInfo)
        if (merged != null) {
          currentInfo = merged
          emit(merged)
        }
      }

      if (currentInfo != null && currentInfo.promoVideos.isEmpty()) {
        val extraPromos = runCatching { fetchMalWebPromoVideosTab(resolvedId) }.getOrDefault(emptyList())
        if (extraPromos.isNotEmpty()) {
          currentInfo = currentInfo.copy(promoVideos = extraPromos)
          emit(currentInfo)
        }
      }

      currentInfo?.let { infoCache[resolvedId] = it }
    }.flowOn(Dispatchers.IO)

  private fun fetchFromAniList(
    malId: Int?,
    title: String,
    altTitle: String,
  ): AniListMediaDto? {
    if (malId != null && malId > 0) {
      val byIdQuery =
        """
        query (${'$'}idMal: Int) {
          Media(idMal: ${'$'}idMal, type: ANIME) {
            $ANILIST_MEDIA_FIELDS
          }
        }
        """.trimIndent()
      val media = executeAniListQuery(byIdQuery, AniListVariables(idMal = malId))?.media
      if (media != null) return media
    }

    val queries = buildSearchQueries(title, altTitle)
    val searchQuery =
      """
      query (${'$'}search: String) {
        Page(page: 1, perPage: 8) {
          media(search: ${'$'}search, type: ANIME, sort: SEARCH_MATCH) {
            $ANILIST_MEDIA_FIELDS
          }
        }
      }
      """.trimIndent()

    for (q in queries) {
      val items = executeAniListQuery(searchQuery, AniListVariables(search = q))?.page?.media.orEmpty()
      val best = pickBestAniListMatch(title, altTitle, items)
      if (best != null) return best
    }

    return null
  }

  private fun executeAniListQuery(query: String, variables: AniListVariables): AniListDataDto? {
    val payload = json.encodeToString(AniListGraphQlRequest(query = query, variables = variables))
    val req =
      Request.Builder()
        .url(ANILIST_GRAPHQL_URL)
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return null
      val raw = resp.body?.string().orEmpty()
      if (raw.isBlank()) return null
      return json.decodeFromString<AniListResponseDto>(raw).data
    }
  }

  private fun AniListMediaDto.toExtendedInfo(): MalAnimeExtendedInfo {
    val promos = mutableListOf<MalPromoVideo>()
    if (trailer != null && trailer.site.equals("youtube", true) && !trailer.id.isNullOrBlank()) {
      promos +=
        createPromoVideo(
          title = "PV Trailer",
          youtubeId = trailer.id,
          thumb = trailer.thumbnail.orEmpty(),
        )
    }

    val charPairs =
      characters?.edges.orEmpty().mapNotNull { edge ->
        val node = edge.node ?: return@mapNotNull null
        val name = node.name?.full?.trim().orEmpty()
        if (name.isBlank()) return@mapNotNull null
        val va = edge.voiceActors.firstOrNull()
        MalCharacterVoicePair(
          characterId = node.id,
          characterName = name,
          characterImageUrl = node.image?.large?.ifBlank { node.image.medium.orEmpty() }.orEmpty(),
          role =
            when (edge.role?.uppercase()) {
              "MAIN" -> "Main"
              "SUPPORTING" -> "Supporting"
              else -> edge.role.orEmpty()
            },
          characterFavorites = node.favourites ?: 0,
          voiceActorId = va?.id,
          voiceActorName = va?.name?.full.orEmpty(),
          voiceActorImageUrl = va?.image?.large?.ifBlank { va.image.medium.orEmpty() }.orEmpty(),
          voiceActorLanguage = "Japanese",
          voiceActorFavorites = va?.favourites ?: 0,
        )
      }

    val premieredStr =
      listOfNotNull(
        season?.lowercase()?.replaceFirstChar { it.uppercase() },
        seasonYear?.takeIf { it > 0 }?.toString(),
      ).joinToString(" ")

    val airedStr =
      listOfNotNull(
        formatAniListDate(startDate),
        formatAniListDate(endDate),
      ).joinToString(" to ")

    return MalAnimeExtendedInfo(
      malId = idMal ?: 0,
      malUrl = idMal?.takeIf { it > 0 }?.let { "$MAL_WEB_BASE/anime/$it" }.orEmpty(),
      title = title?.romaji?.ifBlank { title.english.orEmpty() }.orEmpty(),
      englishTitle = title?.english.orEmpty(),
      synonyms = synonyms.filter { it.isNotBlank() },
      japaneseTitle = title?.native.orEmpty(),
      type = format.orEmpty().replace("_", " "),
      episodes = episodes?.takeIf { it > 0 }?.toString().orEmpty(),
      status =
        when (status?.uppercase()) {
          "RELEASING" -> "Currently Airing"
          "FINISHED" -> "Finished Airing"
          "NOT_YET_RELEASED" -> "Not yet aired"
          else -> status.orEmpty()
        },
      aired = airedStr,
      premiered = premieredStr,
      studios = studios?.nodes.orEmpty().map { it.name }.filter { it.isNotBlank() },
      source = source.orEmpty().lowercase().replace("_", " ").replaceFirstChar { it.uppercase() },
      genres = genres.filter { it.isNotBlank() },
      duration = duration?.takeIf { it > 0 }?.let { "$it min. per ep." }.orEmpty(),
      score = averageScore?.takeIf { it > 0 }?.let { String.format("%.2f", it / 10.0) }.orEmpty(),
      bannerImageUrl = bannerImage.orEmpty(),
      promoVideos = promos,
      characters = charPairs,
    )
  }

  private fun formatAniListDate(d: AniListDateDto?): String? {
    if (d == null || d.year == null) return null
    val months = arrayOf("", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val m = d.month?.takeIf { it in 1..12 }?.let { months[it] }
    return when {
      m != null && d.day != null -> "$m ${d.day}, ${d.year}"
      m != null -> "$m ${d.year}"
      else -> d.year.toString()
    }
  }

  suspend fun findMalIdByTitle(title: String, altTitle: String = ""): Int? =
    withContext(Dispatchers.IO) {
      val cacheKey = "${title.lowercase().trim()}|${altTitle.lowercase().trim()}"
      titleToIdCache[cacheKey]?.let { return@withContext it }

      val queries = buildSearchQueries(title, altTitle)
      for (q in queries.take(3)) {
        val candidates = searchJikan(q)
        val best = pickBestMatch(title, altTitle, candidates)
        if (best != null && best.malId > 0) {
          titleToIdCache[cacheKey] = best.malId
          return@withContext best.malId
        }
      }

      val webId = searchMalWebForId(title, altTitle)
      if (webId != null && webId > 0) {
        titleToIdCache[cacheKey] = webId
      }
      webId
    }

  private fun sanitizeForMalSearch(raw: String): String {
    return MyAnimeListApi.stripTitleTags(raw)
      .replace(Regex("\\(\\s*tv\\s*\\)", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
      .trimEnd(',', '-', ':', ';', ' ')
  }

  private fun buildSearchQueries(title: String, altTitle: String): List<String> {
    val cleanPrimary = sanitizeForMalSearch(title)
    val cleanAlts =
      altTitle.split(",", ";", "|")
        .map { sanitizeForMalSearch(it) }
        .filter { it.length >= 3 && !it.equals(cleanPrimary, ignoreCase = true) }
        .take(2)

    val out = mutableListOf<String>()
    if (cleanPrimary.isNotBlank()) out += cleanPrimary
    out += cleanAlts

    val words = cleanPrimary.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.size >= 6) {
      out += words.take(5).joinToString(" ").trimEnd(',', '-', ':', ';', ' ')
    }
    if (words.size >= 8) {
      out += words.take(4).joinToString(" ").trimEnd(',', '-', ':', ';', ' ')
    }

    val simplified =
      cleanPrimary
        .replace(Regex("\\b(\\d+(?:st|nd|rd|th)?\\s*season|season\\s*\\d+|part\\s*\\d+)\\b", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (simplified.length >= 3 && !simplified.equals(cleanPrimary, ignoreCase = true)) {
      out += simplified
    }

    return out.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
  }

  private suspend fun searchJikan(query: String): List<JikanAnimeFullDto> {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val raw =
      runCatching { getJsonWithRetry("$JIKAN_BASE/anime?q=$encoded&limit=10") }.getOrNull()
        ?: return emptyList()
    return runCatching { json.decodeFromString<JikanAnimeSearchResponseDto>(raw).data }
      .getOrDefault(emptyList())
  }

  private suspend fun getJsonWithRetry(url: String): String? {
    repeat(3) { attempt ->
      val req =
        Request.Builder()
          .url(url)
          .header("Accept", "application/json")
          .header("User-Agent", DESKTOP_UA)
          .get()
          .build()
      client.newCall(req).execute().use { resp ->
        if (resp.code == 429 && attempt < 2) {
          delay(1100L * (attempt + 1))
          return@use
        }
        if (!resp.isSuccessful) return null
        return resp.body?.string()
      }
    }
    return null
  }

  private fun fetchHtml(url: String): Document? {
    val req =
      Request.Builder()
        .url(url)
        .header("User-Agent", DESKTOP_UA)
        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        .header("Accept-Language", "en-US,en;q=0.9")
        .get()
        .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) return null
      val body = resp.body?.string().orEmpty()
      if (body.isBlank()) return null
      return Jsoup.parse(body, url)
    }
  }

  private fun searchMalWebForId(title: String, altTitle: String = ""): Int? {
    val queries = buildSearchQueries(title, altTitle).take(3)
    for (q in queries) {
      val encoded = URLEncoder.encode(q, "UTF-8")
      val doc = runCatching { fetchHtml("$MAL_WEB_BASE/anime.php?q=$encoded&cat=anime") }.getOrNull() ?: continue
      val candidates =
        doc.select("div.js-categories-seasonal table tr a.hoverinfo_trigger[href*=/anime/], div#content table tr td a.hoverinfo_trigger[href*=/anime/], div#content table tr td a[href*=/anime/]")
          .mapNotNull { a ->
            val candTitle = a.text().trim()
            if (candTitle.isBlank()) return@mapNotNull null
            val id = Regex("myanimelist\\.net/anime/(\\d+)").find(a.attr("href"))?.groupValues?.getOrNull(1)?.toIntOrNull()
              ?: return@mapNotNull null
            id to candTitle
          }
          .distinctBy { it.first }

      val best =
        candidates
          .map { (id, candTitle) -> id to scoreTitleCandidate(title, altTitle, listOf(candTitle)) }
          .filter { (_, score) -> score >= MIN_MATCH_SCORE }
          .maxByOrNull { (_, score) -> score }

      if (best != null) return best.first
    }
    return null
  }

  private fun fetchMalWebAnimeInfo(malId: Int): MalAnimeExtendedInfo? {
    val url = "$MAL_WEB_BASE/anime/$malId"
    val doc = fetchHtml(url) ?: return null

    val title = doc.selectFirst("h1.title-name, h1 span[itemprop=name]")?.text()?.trim().orEmpty()
    val infoFields = mutableMapOf<String, String>()
    val infoLinks = mutableMapOf<String, List<String>>()

    doc.select("div.leftside div.spaceit_pad").forEach { div ->
      val labelEl = div.selectFirst("span.dark_text") ?: return@forEach
      val key = labelEl.text().replace(":", "").trim().lowercase()
      if (key.isBlank()) return@forEach

      val links =
        div.select("a")
          .map { it.text().trim() }
          .filter { it.isNotBlank() && !it.equals("add some", true) }

      val cloned = div.clone()
      cloned.select("span.dark_text").remove()
      cloned.select("sup").remove()
      val rawText =
        cloned.text()
          .replace(Regex("\\s+"), " ")
          .trim()

      if (rawText.isNotBlank() && !rawText.contains("add some", ignoreCase = true)) {
        infoFields[key] = rawText
      }
      if (links.isNotEmpty()) {
        infoLinks[key] = links
      }
    }

    val promoVideos = mutableListOf<MalPromoVideo>()
    doc.select("div.video-promotion a.iframe, a.js-fancybox-video[href*=youtube]").forEachIndexed { idx, el ->
      val href = el.attr("href").trim()
      val ytId = extractYoutubeId(href)
      if (!ytId.isNullOrBlank()) {
        val label =
          el.selectFirst("span.title")?.text()?.trim()?.takeIf { it.isNotBlank() }
            ?: "PV ${idx + 1}"
        val styleAttr = el.attr("style")
        val thumbFromStyle = Regex("url\\(['\"]?(https?://[^'\")]+)['\"]?\\)").find(styleAttr)?.groupValues?.getOrNull(1).orEmpty()
        promoVideos += createPromoVideo(label, ytId, thumbFromStyle)
      }
    }

    val characters = mutableListOf<MalCharacterVoicePair>()
    doc.select("div.detail-characters-list table").forEach { table ->
      val tds = table.select("tbody > tr > td")
      if (tds.size >= 2) {
        val charImgEl = tds.getOrNull(0)?.selectFirst("img")
        val charLink = tds.getOrNull(1)?.selectFirst("a[href*=/character/]") ?: return@forEach
        val charId = Regex("/character/(\\d+)").find(charLink.attr("href"))?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val charName = charLink.text().trim()
        val charRole = tds.getOrNull(1)?.selectFirst("small")?.text()?.trim().orEmpty()
        val charImg = extractMalImg(charImgEl)

        val vaCell = tds.lastOrNull()
        val vaImgEl = vaCell?.selectFirst("img")
        val vaTdInfo = if (tds.size >= 3) tds[tds.size - 2] else null
        val vaLink = vaTdInfo?.selectFirst("a[href*=/people/]") ?: table.selectFirst("td.va-t a[href*=/people/]")
        val vaId = vaLink?.attr("href")?.let { Regex("/people/(\\d+)").find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }
        val vaName = vaLink?.text()?.trim().orEmpty()
        val vaLang = vaTdInfo?.selectFirst("small")?.text()?.trim().orEmpty().ifBlank { "Japanese" }
        val vaImg = extractMalImg(vaImgEl)

        if (charName.isNotBlank()) {
          characters +=
            MalCharacterVoicePair(
              characterId = charId,
              characterName = charName,
              characterImageUrl = charImg,
              role = charRole,
              voiceActorId = vaId,
              voiceActorName = vaName,
              voiceActorImageUrl = vaImg,
              voiceActorLanguage = vaLang,
            )
        }
      }
    }

    val synonyms =
      infoFields["synonyms"]
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotBlank() }
        .orEmpty()

    return MalAnimeExtendedInfo(
      malId = malId,
      malUrl = url,
      title = title,
      englishTitle = infoFields["english"].orEmpty(),
      synonyms = synonyms,
      japaneseTitle = infoFields["japanese"].orEmpty(),
      type = infoFields["type"].orEmpty(),
      episodes = infoFields["episodes"].orEmpty(),
      status = infoFields["status"].orEmpty(),
      aired = infoFields["aired"].orEmpty(),
      premiered = infoFields["premiered"].orEmpty(),
      broadcast = infoFields["broadcast"].orEmpty(),
      producers = infoLinks["producers"] ?: splitCsvClean(infoFields["producers"]),
      licensors = infoLinks["licensors"] ?: splitCsvClean(infoFields["licensors"]),
      studios = infoLinks["studios"] ?: splitCsvClean(infoFields["studios"]),
      source = infoFields["source"].orEmpty(),
      genres = infoLinks["genres"] ?: infoLinks["genre"] ?: splitCsvClean(infoFields["genres"] ?: infoFields["genre"]),
      themes = infoLinks["themes"] ?: infoLinks["theme"] ?: splitCsvClean(infoFields["themes"] ?: infoFields["theme"]),
      demographics = infoLinks["demographic"] ?: infoLinks["demographics"] ?: splitCsvClean(infoFields["demographic"] ?: infoFields["demographics"]),
      duration = infoFields["duration"].orEmpty(),
      rating = infoFields["rating"].orEmpty(),
      promoVideos = promoVideos.distinctBy { it.youtubeId },
      characters = characters.distinctBy { it.characterId.takeIf { id -> id > 0 } ?: it.characterName }.take(24),
    )
  }

  private fun fetchMalWebPromoVideosTab(malId: Int): List<MalPromoVideo> {
    val doc = fetchHtml("$MAL_WEB_BASE/anime/$malId/_/video") ?: return emptyList()
    val list = mutableListOf<MalPromoVideo>()
    doc.select("a.iframe[href*=youtube], a.video-list[href*=youtube]").forEachIndexed { idx, el ->
      val ytId = extractYoutubeId(el.attr("href"))
      if (!ytId.isNullOrBlank()) {
        val title =
          el.selectFirst(".info-container .title, .title")?.text()?.trim()?.takeIf { it.isNotBlank() }
            ?: "PV ${idx + 1}"
        val thumb = el.selectFirst("img")?.let { extractMalImg(it) }.orEmpty()
        list += createPromoVideo(title, ytId, thumb)
      }
    }
    return list.distinctBy { it.youtubeId }
  }

  private fun extractMalImg(img: org.jsoup.nodes.Element?): String {
    if (img == null) return ""
    return img.attr("data-src")
      .ifBlank { img.attr("data-lazy-src") }
      .ifBlank { img.attr("src") }
      .trim()
      .replace("r/42x62/", "")
      .replace("r/21x32/", "")
  }

  private fun parseJikanCharacters(entries: List<JikanCharacterEntryDto>): List<MalCharacterVoicePair> {
    return entries
      .sortedWith(
        compareByDescending<JikanCharacterEntryDto> { it.favorites ?: 0 }
          .thenBy { if (it.role.equals("Main", true)) 0 else 1 },
      )
      .take(24)
      .mapNotNull { entry ->
        val charMeta = entry.character ?: return@mapNotNull null
        val charImg =
          charMeta.images?.jpg?.imageUrl?.takeIf { it.isNotBlank() }
            ?: charMeta.images?.webp?.imageUrl
            ?: ""
        val va =
          entry.voiceActors.firstOrNull { it.language.equals("Japanese", true) }
            ?: entry.voiceActors.firstOrNull()
        val vaImg =
          va?.person?.images?.jpg?.imageUrl?.takeIf { it.isNotBlank() }
            ?: va?.person?.images?.webp?.imageUrl
            ?: ""
        MalCharacterVoicePair(
          characterId = charMeta.malId,
          characterName = charMeta.name,
          characterImageUrl = charImg,
          role = entry.role,
          characterFavorites = entry.favorites ?: 0,
          voiceActorId = va?.person?.malId,
          voiceActorName = va?.person?.name.orEmpty(),
          voiceActorImageUrl = vaImg,
          voiceActorLanguage = va?.language.orEmpty().ifBlank { "Japanese" },
        )
      }
  }

  private fun buildPromoList(
    primaryTrailer: JikanTrailerDto?,
    promoItems: List<JikanPromoItemDto>,
  ): List<MalPromoVideo> {
    val result = mutableListOf<MalPromoVideo>()
    promoItems.forEachIndexed { idx, promo ->
      val t = promo.trailer ?: return@forEachIndexed
      val ytId =
        t.youtubeId?.takeIf { it.isNotBlank() }
          ?: extractYoutubeId(t.embedUrl)
          ?: extractYoutubeId(t.url)
      if (!ytId.isNullOrBlank()) {
        val thumb =
          t.images?.maximumImageUrl
            ?: t.images?.largeImageUrl
            ?: t.images?.mediumImageUrl
            ?: t.images?.imageUrl
            ?: ""
        val cleanTitle = promo.title?.trim()?.takeIf { it.isNotBlank() } ?: "PV ${idx + 1}"
        result += createPromoVideo(cleanTitle, ytId, thumb)
      }
    }

    if (primaryTrailer != null) {
      val ytId =
        primaryTrailer.youtubeId?.takeIf { it.isNotBlank() }
          ?: extractYoutubeId(primaryTrailer.embedUrl)
          ?: extractYoutubeId(primaryTrailer.url)
      if (!ytId.isNullOrBlank() && result.none { it.youtubeId == ytId }) {
        val thumb =
          primaryTrailer.images?.maximumImageUrl
            ?: primaryTrailer.images?.largeImageUrl
            ?: primaryTrailer.images?.mediumImageUrl
            ?: primaryTrailer.images?.imageUrl
            ?: ""
        result.add(0, createPromoVideo("PV Utama", ytId, thumb))
      }
    }

    return result
      .distinctBy { it.youtubeId }
      .sortedBy { promo ->
        val low = promo.title.lowercase()
        when {
          low.contains("pv 1") || low.contains("pv1") || low.contains("trailer") || low.contains("utama") -> 0
          low.contains("pv") -> 1
          low.contains("teaser") -> 2
          else -> 3
        }
      }
  }

  private fun createPromoVideo(title: String, youtubeId: String, thumb: String): MalPromoVideo {
    return MalPromoVideo(
      title = title,
      youtubeId = youtubeId,
      videoUrl = "https://www.youtube.com/watch?v=$youtubeId",
      embedUrl = "https://www.youtube.com/embed/$youtubeId",
      thumbnailUrl = thumb.ifBlank { "https://img.youtube.com/vi/$youtubeId/hqdefault.jpg" },
    )
  }

  private fun JikanAnimeFullDto.toExtendedInfo(
    promos: List<MalPromoVideo>,
    characters: List<MalCharacterVoicePair>,
  ): MalAnimeExtendedInfo {
    val premieredFormatted =
      listOfNotNull(
        season?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
        year?.takeIf { it > 0 }?.toString(),
      ).joinToString(" ")

    return MalAnimeExtendedInfo(
      malId = malId,
      malUrl = url.orEmpty().ifBlank { "$MAL_WEB_BASE/anime/$malId" },
      title = title.orEmpty(),
      englishTitle = titleEnglish.orEmpty(),
      synonyms = titleSynonyms.filter { it.isNotBlank() },
      japaneseTitle = titleJapanese.orEmpty(),
      type = type.orEmpty(),
      episodes = episodes?.takeIf { it > 0 }?.toString().orEmpty(),
      status = status.orEmpty(),
      aired = aired?.string.orEmpty(),
      premiered = premieredFormatted,
      broadcast = broadcast?.string.orEmpty(),
      producers = producers.map { it.name }.filter { it.isNotBlank() },
      licensors = licensors.map { it.name }.filter { it.isNotBlank() },
      studios = studios.map { it.name }.filter { it.isNotBlank() },
      source = source.orEmpty(),
      genres = genres.map { it.name }.filter { it.isNotBlank() },
      themes = themes.map { it.name }.filter { it.isNotBlank() },
      demographics = demographics.map { it.name }.filter { it.isNotBlank() },
      duration = duration.orEmpty(),
      rating = rating.orEmpty(),
      score = score?.takeIf { it > 0.0 }?.let { String.format("%.2f", it) }.orEmpty(),
      rank = rank?.takeIf { it > 0 },
      popularity = popularity?.takeIf { it > 0 },
      promoVideos = promos,
      characters = characters,
    )
  }

  private fun mergeInfo(
    primary: MalAnimeExtendedInfo?,
    supplement: MalAnimeExtendedInfo?,
  ): MalAnimeExtendedInfo? {
    if (primary == null) return supplement
    if (supplement == null) return primary

    val mergedChars =
      if (primary.characters.isNotEmpty()) {
        val supMap = supplement.characters.associateBy { it.characterName.lowercase() }
        primary.characters.map { ch ->
          val s = supMap[ch.characterName.lowercase()]
          if (s != null) {
            ch.copy(
              characterImageUrl = ch.characterImageUrl.ifBlank { s.characterImageUrl },
              voiceActorName = ch.voiceActorName.ifBlank { s.voiceActorName },
              voiceActorImageUrl = ch.voiceActorImageUrl.ifBlank { s.voiceActorImageUrl },
              voiceActorFavorites = maxOf(ch.voiceActorFavorites, s.voiceActorFavorites),
            )
          } else ch
        }
      } else {
        supplement.characters
      }

    return primary.copy(
      malId = primary.malId.takeIf { it > 0 } ?: supplement.malId,
      malUrl = primary.malUrl.ifBlank { supplement.malUrl },
      title = primary.title.ifBlank { supplement.title },
      englishTitle = primary.englishTitle.ifBlank { supplement.englishTitle },
      synonyms = primary.synonyms.ifEmpty { supplement.synonyms },
      japaneseTitle = primary.japaneseTitle.ifBlank { supplement.japaneseTitle },
      type = primary.type.ifBlank { supplement.type },
      episodes = primary.episodes.ifBlank { supplement.episodes },
      status = primary.status.ifBlank { supplement.status },
      aired = primary.aired.ifBlank { supplement.aired },
      premiered = primary.premiered.ifBlank { supplement.premiered },
      broadcast = primary.broadcast.ifBlank { supplement.broadcast },
      producers = primary.producers.ifEmpty { supplement.producers },
      licensors = primary.licensors.ifEmpty { supplement.licensors },
      studios = primary.studios.ifEmpty { supplement.studios },
      source = primary.source.ifBlank { supplement.source },
      genres = primary.genres.ifEmpty { supplement.genres },
      themes = primary.themes.ifEmpty { supplement.themes },
      demographics = primary.demographics.ifEmpty { supplement.demographics },
      duration = primary.duration.ifBlank { supplement.duration },
      rating = primary.rating.ifBlank { supplement.rating },
      score = primary.score.ifBlank { supplement.score },
      bannerImageUrl = primary.bannerImageUrl.ifBlank { supplement.bannerImageUrl },
      promoVideos = (primary.promoVideos + supplement.promoVideos).distinctBy { it.youtubeId },
      characters = mergedChars,
    )
  }

  private fun splitCsvClean(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    if (raw.equals("Unknown", true) || raw.contains("none found", true)) return emptyList()
    return raw.split(",").map { it.trim() }.filter { it.isNotBlank() && !it.equals("Unknown", true) }
  }

  private fun pickBestAniListMatch(
    targetTitle: String,
    altTitle: String,
    candidates: List<AniListMediaDto>,
  ): AniListMediaDto? {
    if (candidates.isEmpty()) return null
    return candidates
      .map { cand ->
        val candTitles = listOfNotNull(cand.title?.romaji, cand.title?.english, cand.title?.native) + cand.synonyms
        cand to scoreTitleCandidate(targetTitle, altTitle, candTitles)
      }
      .filter { (_, score) -> score >= MIN_MATCH_SCORE }
      .maxByOrNull { (_, score) -> score }
      ?.first
  }

  private fun pickBestMatch(
    targetTitle: String,
    altTitle: String,
    candidates: List<JikanAnimeFullDto>,
  ): JikanAnimeFullDto? {
    if (candidates.isEmpty()) return null
    return candidates
      .map { cand ->
        val candTitles = listOfNotNull(cand.title, cand.titleEnglish, cand.titleJapanese) + cand.titleSynonyms
        cand to scoreTitleCandidate(targetTitle, altTitle, candTitles)
      }
      .filter { (_, score) -> score >= MIN_MATCH_SCORE }
      .maxByOrNull { (_, score) -> score }
      ?.first
  }

  private fun scoreTitleCandidate(
    targetTitle: String,
    altTitle: String,
    candTitlesRaw: List<String>,
  ): Double {
    val targetNorms =
      (listOf(targetTitle) + altTitle.split(",", ";", "|"))
        .map { normalize(it) }
        .filter { it.isNotBlank() }
        .distinct()
    val candTitles = candTitlesRaw.map { normalize(it) }.filter { it.isNotBlank() }.distinct()
    if (targetNorms.isEmpty() || candTitles.isEmpty()) return -1000.0

    val targetTokens = targetNorms.flatMap { it.split(' ') }.filter { it.length >= 2 }.toSet()
    val sigTargetTokens = targetTokens.filter { it.length >= 3 }.toSet()
    val candTokens = candTitles.flatMap { it.split(' ') }.filter { it.length >= 2 }.toSet()
    val targetSeasonNum = extractSeasonNumber(targetTitle) ?: extractSeasonNumber(altTitle)

    var score = 0.0
    var hasStrongStringMatch = false
    for (ct in candTitles) {
      for (tt in targetNorms) {
        if (ct == tt) {
          score = maxOf(score, 120.0)
          hasStrongStringMatch = true
        } else if (minOf(ct.length, tt.length) >= 6 && (ct.contains(tt) || tt.contains(ct))) {
          score = maxOf(score, 75.0)
          hasStrongStringMatch = true
        }
      }
    }

    val sharedSig = sigTargetTokens.intersect(candTokens).size
    if (!hasStrongStringMatch) {
      if (sigTargetTokens.isNotEmpty() && sharedSig == 0) return -500.0
      if (sigTargetTokens.size >= 4 && sharedSig < 2) return -500.0
    }

    if (targetTokens.isNotEmpty()) {
      val intersection = targetTokens.intersect(candTokens).size
      val union = targetTokens.union(candTokens).size.coerceAtLeast(1)
      score += (intersection.toDouble() / union.toDouble()) * 55.0
    }

    val candSeason = candTitlesRaw.firstNotNullOfOrNull { extractSeasonNumber(it) }
    if (targetSeasonNum != null) {
      if (candSeason == targetSeasonNum) score += 45.0
      else if (candSeason != null && candSeason != targetSeasonNum) score -= 80.0
      else score -= 15.0
    } else if (candSeason != null && candSeason > 1) {
      score -= 35.0
    }
    return score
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

  private fun normalize(raw: String): String {
    return MyAnimeListApi.stripTitleTags(raw)
      .lowercase()
      .replace(Regex("[^a-z0-9\\s]"), " ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  companion object {
    private const val MIN_MATCH_SCORE = 20.0
    private const val JIKAN_BASE = "https://api.jikan.moe/v4"
    private const val MAL_WEB_BASE = "https://myanimelist.net"
    private const val ANILIST_GRAPHQL_URL = "https://graphql.anilist.co"
    private const val DESKTOP_UA =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val ANILIST_MEDIA_FIELDS =
      """
      id
      idMal
      title { romaji english native }
      synonyms
      format
      episodes
      status
      startDate { year month day }
      endDate { year month day }
      season
      seasonYear
      duration
      source
      genres
      averageScore
      bannerImage
      trailer { id site thumbnail }
      studios(isMain: true) { nodes { name } }
      characters(sort: [FAVOURITES_DESC, ROLE], perPage: 20) {
        edges {
          role
          node { id name { full } image { large medium } favourites }
          voiceActors(language: JAPANESE, sort: [FAVOURITES_DESC]) {
            id name { full } image { large medium } favourites
          }
        }
      }
      """.trimIndent()

    fun extractYoutubeId(url: String?): String? {
      if (url.isNullOrBlank()) return null
      val patterns =
        listOf(
          Regex("youtube(?:-nocookie)?\\.com/embed/([A-Za-z0-9_-]{11})"),
          Regex("[?&]v=([A-Za-z0-9_-]{11})"),
          Regex("youtu\\.be/([A-Za-z0-9_-]{11})"),
        )
      for (p in patterns) {
        val m = p.find(url)
        if (m != null) return m.groupValues[1]
      }
      return null
    }
  }
}
