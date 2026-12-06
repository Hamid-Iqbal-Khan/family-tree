package com.hikmat.familytree.data

import com.hikmat.familytree.data.model.DateUtils
import com.hikmat.familytree.data.model.FamilyMember
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsTest {

  private fun cal(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, d) }

  @Test
  fun `parses only real calendar dates`() {
    assertEquals(DateUtils.Ymd(1990, 2, 28), DateUtils.parse("1990-02-28"))
    assertNull(DateUtils.parse("1990-02-30"))
    assertNull(DateUtils.parse("1990-13-01"))
    assertNull(DateUtils.parse("1990/01/01"))
    assertTrue(DateUtils.isValidDateOrYear("1975"))
    assertFalse(DateUtils.isValidDateOrYear("75"))
  }

  @Test
  fun `age is computed from today, not a hardcoded year`() {
    val m = FamilyMember(fullName = "A", dob = "2000-06-15")
    assertEquals("29 years (b. 2000)", m.getDisplayAgeOrLifespan(cal(2030, 6, 14)))
    assertEquals("30 years (b. 2000)", m.getDisplayAgeOrLifespan(cal(2030, 6, 15)))
  }

  @Test
  fun `lifespan uses exact dates when available`() {
    val m = FamilyMember(fullName = "B", dob = "1940-12-01", isDeceased = true, dateOfDeath = "2000-11-30")
    assertEquals("Deceased (1940–2000, age 59)", m.getDisplayAgeOrLifespan())
  }
}
