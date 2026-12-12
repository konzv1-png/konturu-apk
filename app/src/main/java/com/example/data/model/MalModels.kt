package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class MalStatus(val apiValue: String, val labelId: String) {
  WATCHING("watching", "Sedang Ditonton"),
  COMPLETED("completed", "Selesai Ditonton"),
  ON_HOLD("on_hold", "Ditunda"),
  DROPPED("dropped", "Dihentikan"),
  PLAN_TO_WATCH("plan_to_watch", "Rencana Nonton");

  companion object {
    fun fromApiValue(value: String?): MalStatus {
      return entries.find { it.apiValue.equals(value, ignoreCase = true) } ?: WATCHING
    }
  }
}

@Serializable
data class MalAuthSession(
  val accessToken: String,
  val refreshToken: String,
  val expiresAtMs: Long,
  val username: String,
  val pictureUrl: String = "",
  val watchingCount: Int = 0,
  val completedCount: Int = 0,
  val totalEntries: Int = 0,
)

@Serializable
data class MalAnimeCandidate(
  val malId: Int,
  val title: String,
  val alternativeTitles: List<String> = emptyList(),
  val posterUrl: String = "",
  val numEpisodes: Int = 0,
  val meanScore: Double? = null,
  val mediaType: String = "",
  val airingStatus: String = "",
  val myStatus: MalStatus? = null,
  val myWatchedEpisodes: Int = 0,
  val myScore: Int = 0,
)

@Serializable
data class MalSyncLink(
  val kuramaAnimeId: String,
  val malId: Int,
  val malTitle: String,
  val malPosterUrl: String = "",
  val totalEpisodes: Int = 0,
  val syncedStatus: MalStatus = MalStatus.WATCHING,
  val syncedWatchedEpisodes: Int = 0,
  val syncedScore: Int = 0,
  val lastSyncedAtMs: Long = System.currentTimeMillis(),
)

data class MalBatchSyncSummary(
  val syncedCount: Int,
  val skippedCount: Int,
  val failedCount: Int,
  val syncedTitles: List<String> = emptyList(),
  val failedMessages: List<String> = emptyList(),
)

@Serializable
data class MalPromoVideo(
  val title: String,
  val youtubeId: String,
  val videoUrl: String,
  val embedUrl: String,
  val thumbnailUrl: String = "",
)

@Serializable
data class MalCharacterVoicePair(
  val characterId: Int,
  val characterName: String,
  val characterImageUrl: String,
  val role: String = "",
  val characterFavorites: Int = 0,
  val voiceActorId: Int? = null,
  val voiceActorName: String = "",
  val voiceActorImageUrl: String = "",
  val voiceActorLanguage: String = "Japanese",
  val voiceActorFavorites: Int = 0,
)

@Serializable
data class MalAnimeExtendedInfo(
  val malId: Int,
  val malUrl: String = "",
  val title: String = "",
  val englishTitle: String = "",
  val synonyms: List<String> = emptyList(),
  val japaneseTitle: String = "",
  val type: String = "",
  val episodes: String = "",
  val status: String = "",
  val aired: String = "",
  val premiered: String = "",
  val broadcast: String = "",
  val producers: List<String> = emptyList(),
  val licensors: List<String> = emptyList(),
  val studios: List<String> = emptyList(),
  val source: String = "",
  val genres: List<String> = emptyList(),
  val themes: List<String> = emptyList(),
  val demographics: List<String> = emptyList(),
  val duration: String = "",
  val rating: String = "",
  val score: String = "",
  val rank: Int? = null,
  val popularity: Int? = null,
  val bannerImageUrl: String = "",
  val promoVideos: List<MalPromoVideo> = emptyList(),
  val characters: List<MalCharacterVoicePair> = emptyList(),
)

@Serializable
data class PvDirectStream(
  val url: String,
  val audioUrl: String? = null,
  val headers: Map<String, String> = emptyMap(),
  val sourceLabel: String = "",
)

