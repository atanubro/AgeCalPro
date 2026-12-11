package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [
        CalculationHistoryEntity::class,
        SavedProfileEntity::class,
        SavedBirthdayEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AgeCalcDatabase : RoomDatabase() {
    abstract fun ageCalcDao(): AgeCalcDao

    companion object {
        @Volatile
        private var INSTANCE: AgeCalcDatabase? = null

        fun getInstance(context: Context): AgeCalcDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgeCalcDatabase::class.java,
                    "agecalc_pro_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class AgeCalcRepository(private val dao: AgeCalcDao) {
    val historyFlow: Flow<List<CalculationHistoryEntity>> = dao.observeAllHistory()
    val profilesFlow: Flow<List<SavedProfileEntity>> = dao.observeAllProfiles()
    val birthdaysFlow: Flow<List<SavedBirthdayEntity>> = dao.observeAllBirthdays()

    suspend fun getAllHistorySnapshot(): List<CalculationHistoryEntity> = dao.getAllHistorySnapshot()

    suspend fun saveHistory(entry: CalculationHistoryEntity): Long = dao.insertHistory(entry)

    suspend fun updateHistory(entry: CalculationHistoryEntity) = dao.updateHistory(entry)

    suspend fun deleteHistory(id: Long) = dao.deleteHistoryById(id)

    suspend fun clearAllHistory() = dao.clearAllHistory()

    suspend fun saveProfile(profile: SavedProfileEntity): Long = dao.insertProfile(profile)

    suspend fun updateProfile(profile: SavedProfileEntity) = dao.updateProfile(profile)

    suspend fun deleteProfile(profile: SavedProfileEntity) = dao.deleteProfile(profile)

    suspend fun saveBirthday(birthday: SavedBirthdayEntity): Long = dao.insertBirthday(birthday)

    suspend fun updateBirthday(birthday: SavedBirthdayEntity) = dao.updateBirthday(birthday)

    suspend fun deleteBirthday(birthday: SavedBirthdayEntity) = dao.deleteBirthday(birthday)

    suspend fun getEnabledReminderBirthdays(): List<SavedBirthdayEntity> =
        dao.getEnabledReminderBirthdays()
}
