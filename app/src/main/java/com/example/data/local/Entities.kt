package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey val id: String,
  val slug: String,
  val title: String,
  val posterUrl: String,
  val detailUrl: String,
  val episodeText: String,
  val score: String,
  val status: String,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watch_history")
data class HistoryEntity(
  @PrimaryKey val animeId: String,
  val slug: String,
  val animeTitle: String,
  val posterUrl: String,
  val detailUrl: String,
  val episodeNumber: Int,
  val episodeLabel: String,
  val watchUrl: String,
  val positionMs: Long,
  val durationMs: Long,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads")
data class DownloadEntity(
  @PrimaryKey val downloadKey: String,
  val animeId: String,
  val slug: String,
  val animeTitle: String,
  val posterUrl: String,
  val episodeNumber: Int,
  val episodeLabel: String,
  val sourceUrl: String,
  val localFilePath: String,
  val status: String, // QUEUED, DOWNLOADING, COMPLETED, FAILED
  val progress: Int = 0,
  val totalBytes: Long = 0L,
  val downloadedBytes: Long = 0L,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_anime")
data class CachedAnimeEntity(
  @PrimaryKey val cacheKey: String,
  val category: String,
  val id: String,
  val slug: String,
  val title: String,
  val posterUrl: String,
  val detailUrl: String,
  val episodeText: String,
  val badgeTopRight: String,
  val score: String,
  val quality: String,
  val type: String,
  val status: String,
  val genresCsv: String,
  val studio: String,
  val scheduleDay: String,
  val scheduleTime: String,
  val cachedAt: Long = System.currentTimeMillis(),
)
