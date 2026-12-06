package com.hikmat.familytree.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Calendar
import java.util.UUID

enum class ExportPrivacy(val label: String, val description: String) {
    ALL_DETAILS(
        label = "All Details",
        description = "Shares full DOB, contact details, residence, occupation, medical info, and life notes."
    ),
    NECESSARY_ONLY(
        label = "Necessary Only",
        description = "Shares name, birth year, place of birth, occupation and family links only; redacts exact DOB, phone, email, address, blood group and private notes."
    );

    companion object {
        fun fromString(value: String?): ExportPrivacy {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: NECESSARY_ONLY
        }
    }
}

@Entity(
    tableName = "family_members",
    indices = [Index(value = ["uuid"], unique = true)]
)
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
    val exportPrivacySetting: String = ExportPrivacy.NECESSARY_ONLY.name,
    /**
     * Permanent, globally unique identity that travels with exports. Lets an import recognise
     * "the same Arthur" across phones and update him instead of creating a duplicate.
     */
    @ColumnInfo(defaultValue = "''")
    val uuid: String = UUID.randomUUID().toString(),
    /** File name of the profile photo in the app's private photos folder, if one was chosen. */
    val photoPath: String? = null
) {
    val privacy: ExportPrivacy
        get() = ExportPrivacy.fromString(exportPrivacySetting)

    /** Approximate age (living) or lifespan (deceased), computed against today's date. */
    fun getDisplayAgeOrLifespan(today: Calendar = Calendar.getInstance()): String {
        val birth = DateUtils.parse(dob)
        val birthYear = birth?.year ?: dob.take(4).toIntOrNull() ?: return ""
        return if (isDeceased) {
            val death = DateUtils.parse(dateOfDeath)
            val deathYear = death?.year ?: dateOfDeath?.take(4)?.toIntOrNull()
            if (deathYear != null) {
                val age = if (birth != null && death != null) DateUtils.yearsBetween(birth, death)
                else deathYear - birthYear
                "Deceased ($birthYear–$deathYear, age ${age.coerceAtLeast(0)})"
            } else {
                "Deceased (b. $birthYear)"
            }
        } else {
            val now = DateUtils.Ymd(
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH) + 1,
                today.get(Calendar.DAY_OF_MONTH)
            )
            val age = if (birth != null) DateUtils.yearsBetween(birth, now) else now.year - birthYear
            "${age.coerceAtLeast(0)} years (b. $birthYear)"
        }
    }

    fun getBirthYear(): String = birthYearOrNull()?.toString() ?: "N/A"

    fun birthYearOrNull(): Int? =
        dob.trim().take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }?.toInt()
}

/** Lightweight date helpers that work on minSdk 24 without java.time desugaring. */
object DateUtils {
    data class Ymd(val year: Int, val month: Int, val day: Int)

    private val FULL = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")

    /** Parses "YYYY-MM-DD" (strict, calendar-valid). Returns null for anything else. */
    fun parse(value: String?): Ymd? {
        val m = FULL.matchEntire(value?.trim() ?: return null) ?: return null
        val (y, mo, d) = m.destructured
        val ymd = Ymd(y.toInt(), mo.toInt(), d.toInt())
        if (ymd.month !in 1..12 || ymd.day < 1) return null
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, ymd.year)
            set(Calendar.MONTH, ymd.month - 1)
        }
        if (ymd.day > cal.getActualMaximum(Calendar.DAY_OF_MONTH)) return null
        return ymd
    }

    /** Accepts either a full "YYYY-MM-DD" date or a bare 4-digit year. */
    fun isValidDateOrYear(value: String): Boolean {
        val v = value.trim()
        return parse(v) != null || (v.length == 4 && v.all(Char::isDigit))
    }

    fun yearsBetween(from: Ymd, to: Ymd): Int {
        var years = to.year - from.year
        if (to.month < from.month || (to.month == from.month && to.day < from.day)) years--
        return years
    }

    fun today(): Ymd {
        val c = Calendar.getInstance()
        return Ymd(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun compare(a: Ymd, b: Ymd): Int =
        compareValuesBy(a, b, Ymd::year, Ymd::month, Ymd::day)
}
