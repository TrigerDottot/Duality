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
import kotlinx.coroutines.flow.Flow

/**
 * Room Quote entity storing curated and user-saved quotes locally for offline browsing,
 * widget cycling, and filtering by category (Focus, Mindfulness, Productivity, Resilience)
 * and Hero/Villain persona side (isHero = true for Hero, false for Villain).
 */
@Entity(tableName = "quotes")
data class Quote(
    @PrimaryKey val id: String,
    val text: String,
    val author: String,
    val category: String,
    val isHero: Boolean,
    val medium: String = "PHILOSOPHY",
    val sourceTitle: String = "",
    val archetypeId: String = "",
    val aiGenerated: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_personas")
data class CustomPersonaEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val mode: String,
    val toneDescription: String,
    val systemDirective: String,
    val signatureStyle: String,
    val sampleQuote: String,
    val defaultCategory: String,
    val intensity: Float,
    val aiGenerated: Boolean,
    val clonedFromPostId: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_quotes")
data class FavoriteQuoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val text: String,
    val author: String,
    val category: String,
    val mode: String,
    val archetype: String,
    val customRewritten: Boolean = false,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_quotes")
data class CustomQuoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val text: String,
    val author: String,
    val category: String,
    val mode: String,
    val archetype: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "campaigns")
data class CampaignEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val quoteId: String,
    val quoteText: String,
    val author: String,
    val mode: String,
    val durationDays: Int,
    val intervalHours: Int,
    val weekdaysOnly: Boolean,
    val smartCalendarTrigger: Boolean,
    val smartHealthTrigger: Boolean,
    val active: Boolean,
    val completedCheckIns: Int,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_checkins")
data class HabitCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val campaignId: String,
    val mode: String,
    val triggerSource: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes ORDER BY createdAtMillis ASC")
    fun observeAllQuotes(): Flow<List<Quote>>

    @Query("SELECT * FROM quotes WHERE isHero = :isHero ORDER BY createdAtMillis ASC")
    fun observeQuotesByPersona(isHero: Boolean): Flow<List<Quote>>

    @Query("SELECT * FROM quotes ORDER BY createdAtMillis ASC")
    suspend fun getAllQuotesOnce(): List<Quote>

    @Query("SELECT COUNT(*) FROM quotes")
    suspend fun countQuotes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(quote: Quote)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(quotes: List<Quote>)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CustomPersonaDao {
    @Query("SELECT * FROM custom_personas WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observePersonas(userId: String): Flow<List<CustomPersonaEntity>>

    @Query("SELECT * FROM custom_personas WHERE userId = :userId")
    suspend fun getPersonasOnce(userId: String): List<CustomPersonaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomPersonaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CustomPersonaEntity>)

    @Query("DELETE FROM custom_personas WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface FavoriteQuoteDao {
    @Query("SELECT * FROM favorite_quotes WHERE userId = :userId ORDER BY savedAtMillis DESC")
    fun observeFavorites(userId: String): Flow<List<FavoriteQuoteEntity>>

    @Query("SELECT * FROM favorite_quotes WHERE userId = :userId ORDER BY savedAtMillis DESC")
    suspend fun getFavoritesOnce(userId: String): List<FavoriteQuoteEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_quotes WHERE userId = :userId AND id = :id)")
    suspend fun isFavorited(userId: String, id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteQuoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<FavoriteQuoteEntity>)

    @Query("DELETE FROM favorite_quotes WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface CustomQuoteDao {
    @Query("SELECT * FROM custom_quotes WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeCustomQuotes(userId: String): Flow<List<CustomQuoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomQuoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CustomQuoteEntity>)

    @Query("DELETE FROM custom_quotes WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface CampaignDao {
    @Query("SELECT * FROM campaigns WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeCampaigns(userId: String): Flow<List<CampaignEntity>>

    @Query("SELECT * FROM campaigns WHERE active = 1 ORDER BY createdAtMillis DESC")
    suspend fun getAllActiveCampaignsOnce(): List<CampaignEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CampaignEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CampaignEntity>)

    @Query("DELETE FROM campaigns WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)
}

@Dao
interface HabitCheckInDao {
    @Query("SELECT * FROM habit_checkins WHERE userId = :userId ORDER BY timestampMillis DESC LIMIT 50")
    fun observeRecentCheckIns(userId: String): Flow<List<HabitCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HabitCheckInEntity)
}

@Database(
    entities = [
        Quote::class,
        CustomPersonaEntity::class,
        FavoriteQuoteEntity::class,
        CustomQuoteEntity::class,
        CampaignEntity::class,
        HabitCheckInEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class DualityDatabase : RoomDatabase() {
    abstract fun quoteDao(): QuoteDao
    abstract fun customPersonaDao(): CustomPersonaDao
    abstract fun favoriteQuoteDao(): FavoriteQuoteDao
    abstract fun customQuoteDao(): CustomQuoteDao
    abstract fun campaignDao(): CampaignDao
    abstract fun habitCheckInDao(): HabitCheckInDao

    companion object {
        @Volatile
        private var INSTANCE: DualityDatabase? = null

        fun getInstance(context: Context): DualityDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DualityDatabase::class.java,
                    "duality_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
