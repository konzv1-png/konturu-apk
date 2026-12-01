package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface KuramanimeDao {
  @Query("SELECT * FROM bookmarks ORDER BY addedAt DESC")
  fun observeBookmarks(): Flow<List<BookmarkEntity>>

  @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE id = :id)")
  fun observeIsBookmarked(id: String): Flow<Boolean>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE id = :id")
  suspend fun deleteBookmark(id: String)

  @Query("SELECT * FROM watch_history ORDER BY updatedAt DESC")
  fun observeHistory(): Flow<List<HistoryEntity>>

  @Query("SELECT * FROM watch_history WHERE animeId = :animeId LIMIT 1")
  suspend fun getHistoryForAnime(animeId: String): HistoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHistory(history: HistoryEntity)

  @Query("DELETE FROM watch_history")
  suspend fun clearHistory()

  @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
  fun observeDownloads(): Flow<List<DownloadEntity>>

  @Query("SELECT * FROM downloads WHERE downloadKey = :key LIMIT 1")
  suspend fun getDownloadByKey(key: String): DownloadEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownload(download: DownloadEntity)

  @Query(
    "UPDATE downloads SET status = :status, progress = :progress, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, localFilePath = :localPath WHERE downloadKey = :key"
  )
  suspend fun updateDownloadProgress(
    key: String,
    status: String,
    progress: Int,
    downloadedBytes: Long,
    totalBytes: Long,
    localPath: String,
  )

  @Query("DELETE FROM downloads WHERE downloadKey = :key")
  suspend fun deleteDownload(key: String)

  @Query("SELECT * FROM cached_anime WHERE category = :category ORDER BY cachedAt DESC")
  suspend fun getCachedByCategory(category: String): List<CachedAnimeEntity>

  @Query("DELETE FROM cached_anime WHERE category = :category")
  suspend fun clearCategoryCache(category: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCachedAnime(items: List<CachedAnimeEntity>)
}

@Database(
  entities =
    [
      BookmarkEntity::class,
      HistoryEntity::class,
      DownloadEntity::class,
      CachedAnimeEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun kuramanimeDao(): KuramanimeDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "kuramanime_local.db",
              )
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
