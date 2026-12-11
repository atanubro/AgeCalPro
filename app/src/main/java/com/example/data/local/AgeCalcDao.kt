package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AgeCalcDao {

    // --- Calculation History ---
    @Query("SELECT * FROM calculation_history ORDER BY createdAtMillis DESC")
    fun observeAllHistory(): Flow<List<CalculationHistoryEntity>>

    @Query("SELECT * FROM calculation_history ORDER BY createdAtMillis DESC")
    suspend fun getAllHistorySnapshot(): List<CalculationHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: CalculationHistoryEntity): Long

    @Update
    suspend fun updateHistory(entry: CalculationHistoryEntity)

    @Query("DELETE FROM calculation_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM calculation_history")
    suspend fun clearAllHistory()

    // --- Saved Profiles ---
    @Query("SELECT * FROM saved_profiles ORDER BY name ASC")
    fun observeAllProfiles(): Flow<List<SavedProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: SavedProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: SavedProfileEntity)

    @Delete
    suspend fun deleteProfile(profile: SavedProfileEntity)

    // --- Saved Birthdays ---
    @Query("SELECT * FROM saved_birthdays ORDER BY name ASC")
    fun observeAllBirthdays(): Flow<List<SavedBirthdayEntity>>

    @Query("SELECT * FROM saved_birthdays WHERE reminderEnabled = 1")
    suspend fun getEnabledReminderBirthdays(): List<SavedBirthdayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBirthday(birthday: SavedBirthdayEntity): Long

    @Update
    suspend fun updateBirthday(birthday: SavedBirthdayEntity)

    @Delete
    suspend fun deleteBirthday(birthday: SavedBirthdayEntity)
}
