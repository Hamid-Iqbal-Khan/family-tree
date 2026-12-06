package com.hikmat.familytree.data.model

import android.icu.util.GregorianCalendar
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone

/** Converts Gregorian dates to the Hijri (Umm al-Qura) calendar using Android's built-in ICU. */
object HijriDate {
    private val MONTHS = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"
    )

    /** e.g. "12 Rabi al-Awwal 1405 AH", or null if [gregorian] isn't a full YYYY-MM-DD date. */
    fun format(gregorian: String?): String? {
        val d = DateUtils.parse(gregorian) ?: return null
        return runCatching {
            val utc = TimeZone.getTimeZone("UTC")
            val g = GregorianCalendar(utc).apply {
                clear()
                set(d.year, d.month - 1, d.day, 12, 0)
            }
            val h = IslamicCalendar(utc).apply {
                setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA)
                timeInMillis = g.timeInMillis
            }
            "${h.get(IslamicCalendar.DAY_OF_MONTH)} ${MONTHS[h.get(IslamicCalendar.MONTH)]} ${h.get(IslamicCalendar.YEAR)} AH"
        }.getOrNull()
    }
}
