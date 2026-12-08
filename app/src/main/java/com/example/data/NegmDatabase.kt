package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val modeName: String,
    val victory: Boolean,
    val kills: Int,
    val deaths: Int,
    val damageDealt: Int,
    val accuracyPercent: Int,
    val survivalSeconds: Int,
    val isLanMatch: Boolean,
    val timestampMs: Long = System.currentTimeMillis(),
)

@Dao
interface MatchRecordDao {
    @Query("SELECT * FROM match_records ORDER BY timestampMs DESC LIMIT 30")
    fun getRecentMatches(): Flow<List<MatchRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(record: MatchRecordEntity)
}

@Database(entities = [MatchRecordEntity::class], version = 1, exportSchema = false)
abstract class NegmDatabase : RoomDatabase() {
    abstract fun matchRecordDao(): MatchRecordDao
}
