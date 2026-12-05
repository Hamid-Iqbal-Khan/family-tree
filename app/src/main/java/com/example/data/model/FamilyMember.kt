package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ExportPrivacy(val label: String, val description: String) {
    ALL_DETAILS(
        label = "All Details",
        description = "Shares full DOB, contact details, residence, occupation, medical info, and life notes."
    ),
    NECESSARY_ONLY(
        label = "Necessary Only",
        description = "Shares name, photo, vital lineage & birth year only; redacts phone, email, full address, and private notes."
    );

    companion object {
        fun fromString(value: String?): ExportPrivacy {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: NECESSARY_ONLY
        }
    }
}

@Entity(tableName = "family_members")
data class FamilyMember(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fullName: String,
    val dob: String, // e.g. "1972-11-05"
    val gender: String = "Male", // "Male", "Female", "Other"
    val avatarId: String = "adult_man", // preset identifier
    val fatherId: Long? = null,
    val motherId: Long? = null,
    val spouseId: Long? = null,
    val generation: Int = 2, // 1: Ancestors/Grandparents, 2: Parents/Uncles, 3: Children, 4: Grandchildren
    val placeOfBirth: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val currentResidence: String = "",
    val occupation: String = "",
    val bloodGroup: String = "",
    val lifeNotes: String = "",
    val isDeceased: Boolean = false,
    val dateOfDeath: String? = null,
    val exportPrivacySetting: String = ExportPrivacy.NECESSARY_ONLY.name
) {
    val privacy: ExportPrivacy
        get() = ExportPrivacy.fromString(exportPrivacySetting)

    // Helper to calculate approximate age or lifespan
    fun getDisplayAgeOrLifespan(): String {
        val birthYear = dob.take(4).toIntOrNull() ?: return ""
        val deathYear = if (isDeceased) dateOfDeath?.take(4)?.toIntOrNull() else null
        return if (isDeceased) {
            if (deathYear != null) "Deceased ($birthYear–$deathYear, age ${deathYear - birthYear})"
            else "Deceased (b. $birthYear)"
        } else {
            val currentYear = 2026
            val age = (currentYear - birthYear).coerceAtLeast(0)
            "$age years (b. $birthYear)"
        }
    }

    fun getBirthYear(): String {
        return dob.take(4).ifEmpty { "N/A" }
    }
}
