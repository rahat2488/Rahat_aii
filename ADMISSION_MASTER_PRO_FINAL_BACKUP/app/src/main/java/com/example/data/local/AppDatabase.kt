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
import com.example.data.model.VocabEntry
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "vocab_entries")
data class VocabEntity(
    @PrimaryKey val id: String,
    val serial: Int,
    val dayNumber: Int,
    val category: String,
    val word: String,
    val meaning: String,
    val errata: String = "",
    val isCustom: Boolean = false
) {
    fun toDomain(): VocabEntry = VocabEntry(
        id = id,
        serial = serial,
        dayNumber = dayNumber,
        category = category,
        word = word,
        meaning = meaning,
        errata = errata,
        isCustom = isCustom
    )
}

@Dao
interface VocabDao {
    @Query("SELECT * FROM vocab_entries ORDER BY serial ASC")
    fun observeAll(): Flow<List<VocabEntity>>

    @Query("SELECT * FROM vocab_entries WHERE dayNumber = :day ORDER BY serial ASC")
    fun observeByDay(day: Int): Flow<List<VocabEntity>>

    @Query("SELECT COUNT(*) FROM vocab_entries WHERE isCustom = 0")
    suspend fun seedCount(): Int

    @Query("SELECT COALESCE(MAX(serial), 1094) FROM vocab_entries")
    suspend fun maxSerial(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VocabEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VocabEntity)

    @Query("DELETE FROM vocab_entries WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomById(id: String)

    @Query("DELETE FROM vocab_entries WHERE isCustom = 1")
    suspend fun clearCustom()
}

@Database(
    entities = [VocabEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vocabDao(): VocabDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rahat_ai_cache.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
