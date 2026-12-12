package com.example.data.model

import kotlinx.serialization.Serializable

enum class HomeCategory(val label: String, val path: String) {
  FOR_YOU("Untukmu", "/"),
  ONGOING("Sedang Tayang", "/quick/ongoing"),
  COMPLETED("Selesai Tayang", "/quick/finished"),
  MOVIE("Movie", "/quick/movie"),
  DONGHUA("Donghua", "/anime?country=cn&order_by=updated"),
}

enum class ScheduleDay(val label: String, val queryParam: String) {
  ALL("Semua", "all"),
  MONDAY("Senin", "monday"),
  TUESDAY("Selasa", "tuesday"),
  WEDNESDAY("Rabu", "wednesday"),
  THURSDAY("Kamis", "thursday"),
  FRIDAY("Jumat", "friday"),
  SATURDAY("Sabtu", "saturday"),
  SUNDAY("Minggu", "sunday"),
}

enum class DecoderMode(val badgeLabel: String, val displayLabel: String) {
  HW("HW", "HW decoder"),
  HW_PLUS("HW+", "HW+ decoder"),
  SW("SW", "SW decoder"),
}

enum class AspectRatioMode(val label: String) {
  FIT("Fit"),
  FILL("Fill"),
  RATIO_16_9("16:9"),
  RATIO_4_3("4:3"),
  STRETCH("Stretch"),
}

enum class SubtitleFontPreset(val label: String, val subtitle: String) {
  ARIAL_ROUNDED("Arial Rounded MT Bold", "Default • Bulat & Tebal"),
  VARELA_ROUND("Varela Round", "Bulat Geometris"),
  OPEN_SANS("Open Sans Bold", "Bersih & Jelas"),
  OUTFIT("Outfit Bold", "Modern"),
  EXTERNAL("Font Eksternal", "Dari penyimpanan (.ttf / .otf)"),
}

@Serializable
data class AnimeItem(
  val id: String,
  val slug: String,
  val title: String,
  val posterUrl: String,
  val detailUrl: String,
  val episodeText: String = "",
  val badgeTopRight: String = "",
  val score: String = "",
  val quality: String = "HD",
  val type: String = "TV",
  val status: String = "",
  val genres: List<String> = emptyList(),
  val studio: String = "",
  val scheduleDay: String = "",
  val scheduleTime: String = "",
)

@Serializable
data class EpisodeItem(
  val number: Int,
  val label: String,
  val watchUrl: String,
  val isWatched: Boolean = false,
)

@Serializable
data class AnimeDetail(
  val id: String,
  val slug: String,
  val title: String,
  val alternativeTitle: String = "",
  val posterUrl: String,
  val detailUrl: String,
  val synopsis: String = "",
  val score: String = "",
  val status: String = "",
  val type: String = "",
  val totalEpisodes: String = "",
  val season: String = "",
  val studio: String = "",
  val aired: String = "",
  val duration: String = "",
  val genres: List<String> = emptyList(),
  val episodes: List<EpisodeItem> = emptyList(),
  val relatedAnime: List<AnimeItem> = emptyList(),
  val malIdHint: Int? = null,
)

enum class SmartEnhanceMode(
  val label: String,
  val description: String,
  val sharpness: Float,
  val contrast: Float,
  val saturation: Float,
  val brightness: Float,
) {
  STANDARD(
    label = "Standar",
    description = "Penajaman ringan dengan warna natural",
    sharpness = 0.38f,
    contrast = 1.06f,
    saturation = 1.06f,
    brightness = 0.01f,
  ),
  VIVID(
    label = "Vivid",
    description = "Warna lebih hidup, kontras & ketajaman tinggi",
    sharpness = 0.78f,
    contrast = 1.20f,
    saturation = 1.38f,
    brightness = 0.04f,
  ),
  CINEMATIC(
    label = "Sinematik",
    description = "Kontras dalam dan detail tajam sinematik",
    sharpness = 0.62f,
    contrast = 1.24f,
    saturation = 1.14f,
    brightness = -0.01f,
  ),
  CUSTOM(
    label = "Kustom",
    description = "Pengaturan manual sesuai seleramu",
    sharpness = 0.72f,
    contrast = 1.16f,
    saturation = 1.24f,
    brightness = 0.03f,
  ),
}

@Serializable
data class VideoSource(
  val serverName: String,
  val quality: String,
  val streamUrl: String,
  val isDirectStream: Boolean = false,
  val headers: Map<String, String> = emptyMap(),
  val subType: String = "",
  val formatLabel: String = "",
  val fileSize: String = "",
  val isDownloadMirror: Boolean = false,
)

@Serializable
data class EpisodeStreamResult(
  val animeTitle: String,
  val episodeLabel: String,
  val episodeNumber: Int,
  val watchPageUrl: String,
  val sources: List<VideoSource>,
  val prevEpisodeUrl: String? = null,
  val nextEpisodeUrl: String? = null,
  val subtitleLines: List<SubtitleCue> = emptyList(),
)

@Serializable
data class SubtitleCue(
  val startMs: Long,
  val endMs: Long,
  val text: String,
)

data class SmartEnhanceConfig(
  val enabled: Boolean = false,
  val mode: SmartEnhanceMode = SmartEnhanceMode.VIVID,
  val sharpness: Float = SmartEnhanceMode.VIVID.sharpness,
  val contrast: Float = SmartEnhanceMode.VIVID.contrast,
  val saturation: Float = SmartEnhanceMode.VIVID.saturation,
  val brightness: Float = SmartEnhanceMode.VIVID.brightness,
  val splitCompare: Boolean = false,
)

data class HomeCatalog(
  val heroItems: List<AnimeItem> = emptyList(),
  val gridItems: List<AnimeItem> = emptyList(),
  val ongoingRow: List<AnimeItem> = emptyList(),
  val completedRow: List<AnimeItem> = emptyList(),
  val movieRow: List<AnimeItem> = emptyList(),
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T, val isFromCache: Boolean = false) : UiState<T>

  data class Error(
    val message: String,
    val needsBrowserVerification: Boolean = false,
    val targetUrl: String = "",
  ) : UiState<Nothing>
}
