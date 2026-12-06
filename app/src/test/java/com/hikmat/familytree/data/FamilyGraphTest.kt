package com.hikmat.familytree.data

import com.hikmat.familytree.data.db.FamilyTreeDatabase
import com.hikmat.familytree.data.family.GenerationResolver
import com.hikmat.familytree.data.family.RelationshipFinder
import com.hikmat.familytree.data.family.UpcomingDates
import com.hikmat.familytree.data.family.UpcomingEvent
import com.hikmat.familytree.data.model.DateUtils
import com.hikmat.familytree.data.model.FamilyMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FamilyGraphTest {

  // Demo family: Arthur(1)+Eleanor(2) → Robert(3, m. Clara 4), David(5)
  //              Robert+Clara → Maya(6), Lucas(7);  David → Emma(8)
  private val family = FamilyTreeDatabase.getInitialSeedData()
  private fun p(id: Long) = family.single { it.id == id }
  private fun rel(a: Long, b: Long) = RelationshipFinder.describe(p(a), p(b), family)

  @Test
  fun `direct line`() {
    assertEquals("father", rel(3, 6)!!.english)
    assertEquals("paternal grandfather", rel(1, 6)!!.english)
    assertEquals("Dada", rel(1, 6)!!.local)
    assertEquals("Dadi", rel(2, 6)!!.local)
    assertEquals("granddaughter", rel(6, 1)!!.english)
    assertEquals("Poti", rel(6, 1)!!.local) // via son Robert
  }

  @Test
  fun `siblings, uncles, nephews and cousins`() {
    assertEquals("sister", rel(6, 7)!!.english)
    assertEquals("Behan", rel(6, 7)!!.local)
    assertEquals("paternal uncle", rel(5, 6)!!.english)
    assertEquals("Chacha", rel(5, 6)!!.local) // David is younger than Robert
    assertEquals("niece", rel(8, 3)!!.english)
    assertEquals("Bhatiji", rel(8, 3)!!.local) // Emma is Robert's brother's daughter
    assertEquals("first cousin", rel(8, 6)!!.english)
    assertEquals("Chachazad behan", rel(8, 6)!!.local)
  }

  @Test
  fun `in-laws and marriage`() {
    assertEquals("wife", rel(4, 3)!!.english)
    assertEquals("daughter-in-law", rel(4, 1)!!.english)
    assertEquals("Bahu", rel(4, 1)!!.local)
    assertEquals("father-in-law", rel(1, 4)!!.english)
    assertEquals("Sasur", rel(1, 4)!!.local)
    assertEquals("brother-in-law", rel(5, 4)!!.english)
  }

  @Test
  fun `unrelated people return null`() {
    val stranger = FamilyMember(id = 99, fullName = "Stranger", dob = "1990-01-01")
    assertNull(RelationshipFinder.describe(stranger, p(1), family + stranger))
  }

  @Test
  fun `generations are derived from parents, not typed numbers`() {
    val wrong = family.map { if (it.id == 6L) it.copy(generation = 1) else it }
    assertEquals(3, GenerationResolver.resolve(wrong)[6L])
    // Clara has no parents recorded; she takes her husband's generation.
    assertEquals(2, GenerationResolver.resolve(family.map { if (it.id == 4L) it.copy(generation = 7) else it })[4L])
  }

  @Test
  fun `generation resolver survives a cycle`() {
    val a = FamilyMember(id = 1, fullName = "A", dob = "", fatherId = 2)
    val b = FamilyMember(id = 2, fullName = "B", dob = "", fatherId = 1)
    GenerationResolver.resolve(listOf(a, b)) // must not stack-overflow
  }

  @Test
  fun `upcoming birthdays and anniversaries`() {
    val people = listOf(
      FamilyMember(id = 1, fullName = "Ali", dob = "2000-12-10"),
      FamilyMember(id = 2, fullName = "Nana", dob = "1930-01-01", isDeceased = true, dateOfDeath = "2010-12-07"),
      FamilyMember(id = 3, fullName = "Far", dob = "1990-03-01"),
      FamilyMember(id = 4, fullName = "Leap", dob = "2004-02-29")
    )
    val events = UpcomingDates.compute(people, DateUtils.Ymd(2026, 12, 6), withinDays = 30)
    assertEquals(listOf("Nana", "Ali"), events.map { it.member.fullName })
    assertEquals(UpcomingEvent.Kind.DEATH_ANNIVERSARY, events[0].kind)
    assertEquals(1, events[0].daysUntil)
    assertEquals(16, events[0].years)
    assertEquals(26, events[1].years)
    // Feb 29 birthdays fall on Feb 28 in non-leap years.
    val leap = UpcomingDates.compute(people, DateUtils.Ymd(2027, 2, 20), withinDays = 30).single { it.member.id == 4L }
    assertEquals(DateUtils.Ymd(2027, 2, 28), leap.date)
  }

  @Test
  fun `days between handles month and year boundaries`() {
    assertEquals(1, UpcomingDates.daysBetween(DateUtils.Ymd(2026, 12, 31), DateUtils.Ymd(2027, 1, 1)))
    assertEquals(366, UpcomingDates.daysBetween(DateUtils.Ymd(2024, 1, 1), DateUtils.Ymd(2025, 1, 1)))
  }
}
