package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val streamId: String,
    val title: String,
    val mediaType: String, // "live" | "movie" | "series"
    val category: String,
    val streamUrl: String,
    val posterUrl: String = "",
    val seriesName: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val rating: String = "",
    val plot: String = "",
    val duration: String = "",
    val epgChannelId: String = ""
)

@Entity(tableName = "saved_sessions")
data class SavedSessionEntity(
    @PrimaryKey val id: String,
    val profileName: String,
    val authMode: String, // "xui_one" | "m3u_url" | "m3u_text"
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val accountStatus: String = "Ativo",
    val expiresAtEpochSec: Long = 0L,
    val maxConnections: Int = 1,
    val activeConnections: Int = 0,
    val isActive: Boolean = false,
    val lastSyncedAtMs: Long = 0L
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val streamId: String,
    val title: String,
    val mediaType: String,
    val streamUrl: String,
    val posterUrl: String,
    val category: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items WHERE sourceId = :sourceId ORDER BY title ASC")
    fun observeBySource(sourceId: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items ORDER BY title ASC LIMIT 5000")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_items WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: String)

    @Query("DELETE FROM media_items")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAllItems(items: List<MediaItemEntity>) {
        clearAll()
        if (items.isNotEmpty()) {
            insertAll(items)
        }
    }
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM saved_sessions ORDER BY lastSyncedAtMs DESC")
    fun observeSessions(): Flow<List<SavedSessionEntity>>

    @Query("SELECT * FROM saved_sessions WHERE isActive = 1 LIMIT 1")
    fun observeActiveSession(): Flow<SavedSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SavedSessionEntity)

    @Query("UPDATE saved_sessions SET isActive = 0")
    suspend fun deactivateAll()

    @Transaction
    suspend fun setActiveSession(session: SavedSessionEntity) {
        deactivateAll()
        upsertSession(session.copy(isActive = true))
    }

    @Query("DELETE FROM saved_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAtMs DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(fav: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE streamId = :streamId")
    suspend fun deleteFavorite(streamId: String)
}

@Database(
    entities = [MediaItemEntity::class, SavedSessionEntity::class, FavoriteEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SuperPlayDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun sessionDao(): SessionDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var INSTANCE: SuperPlayDatabase? = null

        fun getInstance(context: Context): SuperPlayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SuperPlayDatabase::class.java,
                    "superplay_player.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
