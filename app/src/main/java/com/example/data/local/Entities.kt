package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CalculatorModuleType {
    AGE,
    DATE_DIFF,
    ELIGIBILITY,
    RETIREMENT,
    DATE_ARITHMETIC,
    BIRTHDAY
}

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val moduleType: String,
    val title: String,
    val summaryLine: String,
    val detailReport: String,
    val inputPayload: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_profiles")
data class SavedProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dobIso: String,
    val dateOfJoiningIso: String? = null,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_birthdays")
data class SavedBirthdayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relationship: String = "",
    val dobIso: String,
    val reminderEnabled: Boolean = false,
    val reminderDaysBefore: Int = 0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
