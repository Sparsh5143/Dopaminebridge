package com.dopaminebridge.app.data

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
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_progress")
data class UserProgress(
    @PrimaryKey val id: Int = 1,
    val energyCores: Int = 0,
    val totalDeepFocusMinutes: Int = 0,
    val unlockedThemes: String = "DEFAULT_CYAN",
    val unlockedAudioProfiles: String = "CRYSTAL_CHIMES",
    val unlockedSoundscapes: String = "DEEP_BROWN_NOISE",
    val activeTheme: String = "DEFAULT_CYAN",
    val activeAudioProfile: String = "CRYSTAL_CHIMES",
    val activeSoundscape: String = "DEEP_BROWN_NOISE",
    val hapticIntensity: String = "CRISP",
    val lastTargetText: String = ""
)

@Dao
interface UserProgressDao {
    @Query("SELECT * FROM user_progress WHERE id = 1 LIMIT 1")
    fun observe(): Flow<UserProgress?>

    @Query("SELECT * FROM user_progress WHERE id = 1 LIMIT 1")
    suspend fun getOnce(): UserProgress?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(progress: UserProgress)

    @Update
    suspend fun update(progress: UserProgress)
}

@Database(entities = [UserProgress::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProgressDao(): UserProgressDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "dopamine_bridge.db"
                )
                    .fallbackToDestructiveMigration()
                    .build().also { instance = it }
            }
    }
}
