package com.hikmat.familytree.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hikmat.familytree.data.db.FamilyTreeDatabase
import com.hikmat.familytree.data.export.ExportFormat
import com.hikmat.familytree.data.export.ExportScopeMode
import com.hikmat.familytree.data.export.FamilyTreeExporter
import com.hikmat.familytree.data.model.FamilyMember
import com.hikmat.familytree.data.repository.FamilyTreeRepository
import com.hikmat.familytree.ui.components.descendantIdsOf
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
    assertEquals(sample.size, imported.added)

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

  @Test
  fun `importing the same package twice updates instead of duplicating`() = runTest {
    val json = FamilyTreeExporter.generateExport(
      FamilyTreeDatabase.getInitialSeedData(), ExportScopeMode.FULL_UNREDACTED, ExportFormat.JSON_PACKAGE
    ).content
    val first = repo.importMembers(FamilyTreeExporter.parseImportJson(json))
    val second = repo.importMembers(FamilyTreeExporter.parseImportJson(json))
    assertEquals(8, first.added)
    assertEquals(0, second.added)
    assertEquals(8, second.updated)
    assertEquals(8, db.familyMemberDao().getAllMembersOnce().size)
  }

  @Test
  fun `a redacted import never erases details already stored locally`() = runTest {
    db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData())
    val json = FamilyTreeExporter.generateExport(
      FamilyTreeDatabase.getInitialSeedData(), ExportScopeMode.ALL_NECESSARY_ONLY, ExportFormat.JSON_PACKAGE
    ).content
    val summary = repo.importMembers(FamilyTreeExporter.parseImportJson(json))
    assertEquals(0, summary.added)
    val arthur = db.familyMemberDao().getMemberById(1)!!
    assertEquals("1945-03-12", arthur.dob)
    assertTrue(arthur.contactPhone.isNotBlank() || arthur.lifeNotes.isNotBlank())
  }

  @Test
  fun `legacy packages without uuids are matched by name and date of birth`() = runTest {
    db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData())
    val legacy = """{"app":"FamilyTreeRecords","members":[
      {"id":1,"fullName":"Arthur Pendelton","dob":"1945-03-12","gender":"Male","occupation":"Retired"},
      {"id":2,"fullName":"New Cousin","dob":"2001-01-01","gender":"Female","fatherId":1}]}"""
    val summary = repo.importMembers(FamilyTreeExporter.parseImportJson(legacy))
    assertEquals(1, summary.added)
    assertEquals(1, summary.updated)
    val cousin = db.familyMemberDao().getAllMembersOnce().single { it.fullName == "New Cousin" }
    assertEquals(1L, cousin.fatherId)
    assertEquals(2, cousin.generation) // derived from Arthur (generation 1)
  }

  @Test
  fun `undo restores a deleted person and every link to them`() = runTest {
    db.familyMemberDao().insertAll(FamilyTreeDatabase.getInitialSeedData())
    val robert = db.familyMemberDao().getMemberById(3)!!
    val snapshot = repo.deleteMember(robert)
    repo.restoreDeleted(snapshot)
    assertEquals(robert, db.familyMemberDao().getMemberById(3))
    assertEquals(3L, db.familyMemberDao().getMemberById(6)!!.fatherId)
    assertEquals(3L, db.familyMemberDao().getMemberById(4)!!.spouseId)
  }

  @Test
  fun `editing keeps the permanent uuid`() = runTest {
    val id = repo.saveMember(FamilyMember(fullName = "A", dob = "1980-01-01"))
    val before = repo.getMemberById(id)!!
    repo.saveMember(before.copy(fullName = "A B"))
    assertEquals(before.uuid, repo.getMemberById(id)!!.uuid)
  }

  @Test
  fun `demo family can be removed without touching your own records`() = runTest {
    repo.saveMember(FamilyMember(fullName = "Me", dob = "1990-01-01"))
    repo.loadDemoFamily()
    assertEquals(9, db.familyMemberDao().getAllMembersOnce().size)
    assertEquals(8, repo.removeDemoFamily())
    assertEquals(listOf("Me"), db.familyMemberDao().getAllMembersOnce().map { it.fullName })
  }

  @Test
  fun `pdf export writes a valid pdf`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val result = FamilyTreeExporter.generateExport(
      FamilyTreeDatabase.getInitialSeedData(), ExportScopeMode.ALL_NECESSARY_ONLY, ExportFormat.PRINTABLE_PDF
    )
    val file = java.io.File(context.cacheDir, "t.pdf")
    com.hikmat.familytree.data.export.PdfExporter.write(file, result.evaluated, result.content)
    assertTrue(file.length() > 1000)
    assertEquals("%PDF", file.readBytes().copyOfRange(0, 4).toString(Charsets.US_ASCII))
  }
}
