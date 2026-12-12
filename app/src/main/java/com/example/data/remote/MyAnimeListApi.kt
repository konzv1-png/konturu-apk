package com.example.data.remote

import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import com.example.data.model.MalAnimeCandidate
import com.example.data.model.MalStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class MalUnauthorizedException(message: String) : IOException(message)

class MalApiException(message: String) : IOException(message)

@Serializable
data class MalTokenResponse(
  @SerialName("token_type") val tokenType: String = "Bearer",
  @SerialName("expires_in") val expiresIn: Long = 3600L,
  @SerialName("access_token") val accessToken: String,
  @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class MalUserProfile(
  val id: Long = 0L,
  val name: String = "",
  val picture: String = "",
  @SerialName("anime_statistics") val animeStatistics: MalAnimeStatistics? = null,
)

@Serializable
data class MalAnimeStatistics(
  @SerialName("num_items_watching") val numWatching: Int = 0,
  @SerialName("num_items_completed") val numCompleted: Int = 0,
  @SerialName("num_items") val numItems: Int = 0,
)

@Serializable
data class MalMyListStatusDto(
  val status: String = "watching",
  val score: Int = 0,
  @SerialName("num_episodes_watched") val numEpisodesWatched: Int = 0,
)

@Serializable
private data class MalPictureDto(
  val medium: String = "",
  val large: String = "",
)

@Serializable
private data class MalAltTitlesDto(
  val synonyms: List<String> = emptyList(),
  val en: String = "",
  val ja: String = "",
)

@Serializable
private data class MalAnimeNodeDto(
  val id: Int,
  val title: String,
  @SerialName("main_picture") val mainPicture: MalPictureDto? = null,
  @SerialName("alternative_titles") val alternativeTitles: MalAltTitlesDto? = null,
  @SerialName("num_episodes") val numEpisodes: Int = 0,
  @SerialName("media_type") val mediaType: String = "",
  val mean: Double? = null,
  val status: String = "",
  @SerialName("my_list_status") val myListStatus: MalMyListStatusDto? = null,
)

@Serializable
private data class MalSearchItemDto(
  val node: MalAnimeNodeDto,
)

@Serializable
private data class MalSearchResponseDto(
  val data: List<MalSearchItemDto> = emptyList(),
)

class MyAnimeListApi {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  // Dedicated clean HTTP client with no token/credential logging
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .build()

  private val secureRandom = SecureRandom()

  fun isClientConfigured(): Boolean {
    val id = BuildConfig.MAL_CLIENT_ID.trim()
    return id.isNotBlank() && id != PLACEHOLDER_CLIENT_ID
  }

  private fun requireClientId(): String {
    val id = BuildConfig.MAL_CLIENT_ID.trim()
    if (id.isBlank() || id == PLACEHOLDER_CLIENT_ID) {
      throw MalApiException(
        "MAL_CLIENT_ID belum dikonfigurasi. Tambahkan Client ID MyAnimeList di panel Secrets AI Studio.",
      )
    }
    return id
  }

  fun generateCodeVerifier(): String {
    val charset = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
    return buildString(64) {
      repeat(64) {
        append(charset[secureRandom.nextInt(charset.length)])
      }
    }
  }

  fun generateState(): String {
    val bytes = ByteArray(24)
    secureRandom.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
  }

  fun buildAuthorizeUri(codeVerifier: String, state: String): Uri {
    val clientId = requireClientId()
    return Uri.parse(OAUTH_AUTHORIZE_URL)
      .buildUpon()
      .appendQueryParameter("response_type", "code")
      .appendQueryParameter("client_id", clientId)
      .appendQueryParameter("code_challenge", codeVerifier)
      .appendQueryParameter("code_challenge_method", "plain")
      .appendQueryParameter("state", state)
      .appendQueryParameter("redirect_uri", REDIRECT_URI)
      .build()
  }

  suspend fun exchangeAuthorizationCode(code: String, codeVerifier: String): MalTokenResponse =
    withContext(Dispatchers.IO) {
      val clientId = requireClientId()
      val body =
        FormBody.Builder()
          .add("client_id", clientId)
          .add("code", code)
          .add("code_verifier", codeVerifier)
          .add("grant_type", "authorization_code")
          .add("redirect_uri", REDIRECT_URI)
          .build()

      val request = Request.Builder().url(OAUTH_TOKEN_URL).post(body).build()
      executeTokenRequest(request)
    }

  suspend fun refreshAccessToken(refreshToken: String): MalTokenResponse =
    withContext(Dispatchers.IO) {
      val clientId = requireClientId()
      val body =
        FormBody.Builder()
          .add("client_id", clientId)
          .add("refresh_token", refreshToken)
          .add("grant_type", "refresh_token")
          .build()

      val request = Request.Builder().url(OAUTH_TOKEN_URL).post(body).build()
      executeTokenRequest(request)
    }

  private fun executeTokenRequest(request: Request): MalTokenResponse {
    client.newCall(request).execute().use { response ->
      val raw = response.body?.string().orEmpty()
      if (response.code == 401) {
        throw MalUnauthorizedException("Sesi MyAnimeList kedaluwarsa. Silakan login ulang.")
      }
      if (!response.isSuccessful) {
        throw MalApiException("Otorisasi MyAnimeList gagal (HTTP ${response.code}).")
      }
      return json.decodeFromString<MalTokenResponse>(raw)
    }
  }

  suspend fun fetchCurrentUser(accessToken: String): MalUserProfile =
    withContext(Dispatchers.IO) {
      val request =
        Request.Builder()
          .url("$API_BASE/users/@me?fields=anime_statistics")
          .header("Authorization", "Bearer $accessToken")
          .get()
          .build()

      client.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        handleErrorStatus(response.code, "Gagal mengambil profil MyAnimeList")
        json.decodeFromString<MalUserProfile>(raw)
      }
    }

  suspend fun searchAnime(
    accessToken: String,
    query: String,
    limit: Int = 8,
  ): List<MalAnimeCandidate> =
    withContext(Dispatchers.IO) {
      val cleanQuery = sanitizeSearchQuery(query)
      if (cleanQuery.isBlank()) return@withContext emptyList()
      val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
      val url =
        "$API_BASE/anime?q=$encoded&limit=${limit.coerceIn(1, 20)}" +
          "&fields=id,title,alternative_titles,num_episodes,main_picture,media_type,mean,status,my_list_status"
      val request =
        Request.Builder()
          .url(url)
          .header("Authorization", "Bearer $accessToken")
          .get()
          .build()

      client.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        handleErrorStatus(response.code, "Gagal mencari anime di MyAnimeList")
        val dto = json.decodeFromString<MalSearchResponseDto>(raw)
        dto.data.map { it.node.toDomain() }
      }
    }

  suspend fun getAnimeById(accessToken: String, malId: Int): MalAnimeCandidate =
    withContext(Dispatchers.IO) {
      val url =
        "$API_BASE/anime/$malId" +
          "?fields=id,title,alternative_titles,num_episodes,main_picture,media_type,mean,status,my_list_status"
      val request =
        Request.Builder()
          .url(url)
          .header("Authorization", "Bearer $accessToken")
          .get()
          .build()

      client.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        handleErrorStatus(response.code, "Gagal memuat data anime MyAnimeList")
        json.decodeFromString<MalAnimeNodeDto>(raw).toDomain()
      }
    }

  suspend fun updateMyListStatus(
    accessToken: String,
    malId: Int,
    status: MalStatus,
    watchedEpisodes: Int,
    score: Int? = null,
  ): MalMyListStatusDto =
    withContext(Dispatchers.IO) {
      val formBuilder =
        FormBody.Builder()
          .add("status", status.apiValue)
          .add("num_watched_episodes", watchedEpisodes.coerceAtLeast(0).toString())
      if (score != null && score in 0..10) {
        formBuilder.add("score", score.toString())
      }

      val request =
        Request.Builder()
          .url("$API_BASE/anime/$malId/my_list_status")
          .header("Authorization", "Bearer $accessToken")
          .patch(formBuilder.build())
          .build()

      client.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        handleErrorStatus(response.code, "Gagal menyinkronkan status ke MyAnimeList")
        json.decodeFromString<MalMyListStatusDto>(raw)
      }
    }

  private fun handleErrorStatus(code: Int, contextMessage: String) {
    when (code) {
      in 200..299 -> Unit
      401 -> throw MalUnauthorizedException("Sesi MyAnimeList kedaluwarsa. Silakan login ulang.")
      403 -> throw MalApiException("$contextMessage: akses ditolak oleh MyAnimeList.")
      404 -> throw MalApiException("$contextMessage: judul anime tidak ditemukan di MyAnimeList.")
      429 -> throw MalApiException("Terlalu banyak permintaan ke MyAnimeList. Coba beberapa saat lagi.")
      else -> throw MalApiException("$contextMessage (HTTP $code).")
    }
  }

  private fun MalAnimeNodeDto.toDomain(): MalAnimeCandidate {
    val altList =
      buildList {
        alternativeTitles?.en?.takeIf { it.isNotBlank() }?.let { add(it) }
        alternativeTitles?.ja?.takeIf { it.isNotBlank() }?.let { add(it) }
        alternativeTitles?.synonyms?.filter { it.isNotBlank() }?.let { addAll(it) }
      }.distinct()
    return MalAnimeCandidate(
      malId = id,
      title = title,
      alternativeTitles = altList,
      posterUrl = mainPicture?.large?.ifBlank { mainPicture.medium }.orEmpty(),
      numEpisodes = numEpisodes,
      meanScore = mean,
      mediaType = mediaType,
      airingStatus = status,
      myStatus = myListStatus?.let { MalStatus.fromApiValue(it.status) },
      myWatchedEpisodes = myListStatus?.numEpisodesWatched ?: 0,
      myScore = myListStatus?.score ?: 0,
    )
  }

  companion object {
    const val REDIRECT_URI = "kuramanime://mal/callback"
    private const val PLACEHOLDER_CLIENT_ID = "MY_MAL_CLIENT_ID"
    private const val OAUTH_AUTHORIZE_URL = "https://myanimelist.net/v1/oauth2/authorize"
    private const val OAUTH_TOKEN_URL = "https://myanimelist.net/v1/oauth2/token"
    private const val API_BASE = "https://api.myanimelist.net/v2"

    fun stripTitleTags(rawTitle: String): String {
      return rawTitle
        .replace(
          Regex(
            "\\[\\s*(?:\\d+\\s*\\+|r-?\\d+|nsfw|adult|hentai|ecchi|uncensored|censored|batch|bd|blu-?ray|dvd|ova|ona|specials?|sub\\s*indo|indo\\s*sub|ongoing|completed|tamat|end|tv|movie|raw|repack|remastered)[^\\]]*\\]",
            RegexOption.IGNORE_CASE,
          ),
          " ",
        )
        .replace(
          Regex(
            "\\(\\s*(?:\\d+\\s*\\+|r-?\\d+|nsfw|adult|hentai|ecchi|uncensored|censored|batch|bd|blu-?ray|dvd|ova|ona|specials?|sub\\s*indo|indo\\s*sub|ongoing|completed|tamat|end|tv|movie|raw)\\s*\\)",
            RegexOption.IGNORE_CASE,
          ),
          " ",
        )
        .replace(Regex("\\s+"), " ")
        .trim()
        .trimStart(',', '-', ':', ';', ' ')
        .trimEnd(',', '-', ':', ';', ' ')
    }

    fun sanitizeSearchQuery(rawTitle: String): String {
      var clean = stripTitleTags(rawTitle)
      // MAL search query max length is 64 chars
      if (clean.length > 64) {
        clean = clean.take(64).substringBeforeLast(' ', clean.take(64)).trimEnd(',', '-', ':', ';', ' ')
      }
      return clean
    }
  }
}
