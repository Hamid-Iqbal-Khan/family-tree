package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.FamilyTreeDatabase
import com.example.data.export.ExportFormat
import com.example.data.export.ExportScopeMode
import com.example.data.export.FamilyTreeExporter
import com.example.data.model.FamilyMember
import com.example.data.repository.FamilyTreeRepository
import com.example.ui.components.descendantIdsOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImportExportTest {

  private lateinit var db: FamilyTreeDatabase
  private lateinit var repo: FamilyTreeRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, FamilyTreeDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = FamilyTreeRepository(db)
  }

  @After fun tearDown() = db.close()

  @Test
  fun `import remaps relationships to the new local ids`() = runTest {
    // An unrelated relative already occupies local id 1.
    repo.saveMember(FamilyMember(fullName = "Local Person", dob = "1960-01-01"))

    val sample = FamilyTreeDatabase.getInitialSeedData()
    val json = FamilyTreeExporter.generateExport(
      sample, ExportScopeMode.FULL_UNREDACTED, ExportFormat.JSON_PACKAGE
    ).content

    val imported = repo.importMembers(FamilyTreeExporter.parseImportJson(json))
    assertEquals(sample.size, imported)

    val all = db.familyMemberDao().getAllMembers().first()
    val byName = all.associateBy { it.fullName }
    val maya = byName.getValue("Maya Pendelton")
    assertEquals(byName.getValue("Robert Pendelton").id, maya.fatherId)
    assertEquals(byName.getValue("Clara Vance-Pendelton").id, maya.motherId)
    assertEquals(byName.getValue("Eleanor Pendelton").id, byName.getValue("Arthur Pendelton").spouseId)
    // Nothing imported may point at the pre-existing local relative.
    val local = byName.getValue("Local Person").id
    assertTrue(all.none { it.fatherId == local || it.motherId == local || it.spouseId == local })
  }

  @Test
  fun `redacted json export omits contact and medical details`() {
    val json = FamilyTreeExporter.generateExport(
      FamilyTreeDatabase.getInitialSeedData(), ExportScopeMode.ALL_NECESSARY_ONLY, ExportFormat.JSON_PACKAGE
    ).content
    assertFalse(json.contains("contactPhone"))
    assertFalse(json.contains("bloodGroup"))
    assertFalse(json.contains("lifeNotes"))
  }

  @Test
  fun `deleting a member clears links that pointed at them`() = runTest {
    db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData())
    val robert = db.familyMemberDao().getMemberById(3)!!
    repo.deleteMember(robert)
    assertNull(db.familyMemberDao().getMemberById(6)!!.fatherId) // Maya
    assertNull(db.familyMemberDao().getMemberById(4)!!.spouseId) // Clara
  }

  @Test
  fun `spouse links are kept symmetric`() = runTest {
    val a = repo.saveMember(FamilyMember(fullName = "A", dob = "1980-01-01"))
    val b = repo.saveMember(FamilyMember(fullName = "B", dob = "1980-01-01"))
    val c = repo.saveMember(FamilyMember(fullName = "C", dob = "1980-01-01"))
    repo.saveMember(repo.getMemberById(a)!!.copy(spouseId = b))
    assertEquals(a, repo.getMemberById(b)!!.spouseId)
    // A remarries C: B must no longer point at A.
    repo.saveMember(repo.getMemberById(a)!!.copy(spouseId = c))
    assertNull(repo.getMemberById(b)!!.spouseId)
    assertEquals(a, repo.getMemberById(c)!!.spouseId)
  }

  @Test
  fun `descendants are excluded so parents cannot form a cycle`() {
    val seed = FamilyTreeDatabase.getInitialSeedData()
    assertEquals(setOf(3L, 5L, 6L, 7L, 8L), descendantIdsOf(1L, seed))
  }
}
