package com.hikmat.familytree.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.hikmat.familytree.data.db.FamilyTreeDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A v1.1 user upgrading to v1.2 must keep every record, and each must get a unique uuid. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MigrationTest {

  @Test
  fun `v1 database migrates to v2 without losing data`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val name = FamilyTreeDatabase.DATABASE_NAME
    context.deleteDatabase(name)

    // Exactly the table Room generated for schema version 1.
    SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).apply { parentFile?.mkdirs() }, null).use { db ->
      db.execSQL(
        "CREATE TABLE IF NOT EXISTS `family_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`fullName` TEXT NOT NULL, `dob` TEXT NOT NULL, `gender` TEXT NOT NULL, `avatarId` TEXT NOT NULL, " +
          "`fatherId` INTEGER, `motherId` INTEGER, `spouseId` INTEGER, `generation` INTEGER NOT NULL, " +
          "`placeOfBirth` TEXT NOT NULL, `contactPhone` TEXT NOT NULL, `contactEmail` TEXT NOT NULL, " +
          "`currentResidence` TEXT NOT NULL, `occupation` TEXT NOT NULL, `bloodGroup` TEXT NOT NULL, " +
          "`lifeNotes` TEXT NOT NULL, `isDeceased` INTEGER NOT NULL, `dateOfDeath` TEXT, " +
          "`exportPrivacySetting` TEXT NOT NULL)"
      )
      listOf("Grandpa" to null, "Dad" to 1L, "Me" to 2L).forEach { (n, father) ->
        db.execSQL(
          "INSERT INTO family_members (fullName, dob, gender, avatarId, fatherId, generation, placeOfBirth, " +
            "contactPhone, contactEmail, currentResidence, occupation, bloodGroup, lifeNotes, isDeceased, " +
            "exportPrivacySetting) VALUES (?, '1950-01-01', 'Male', 'adult_man_1', ?, 1, '', '', '', '', '', '', '', 0, 'NECESSARY_ONLY')",
          arrayOf(n, father)
        )
      }
      db.version = 1
    }

    val room = androidx.room.Room.databaseBuilder(context, FamilyTreeDatabase::class.java, name)
      .addMigrations(FamilyTreeDatabase.MIGRATION_1_2)
      .allowMainThreadQueries()
      .build()
    val rows = room.familyMemberDao().getAllMembersOnce()
    assertEquals(listOf("Grandpa", "Dad", "Me"), rows.sortedBy { it.id }.map { it.fullName })
    assertEquals(2L, rows.single { it.fullName == "Me" }.fatherId)
    assertEquals(3, rows.map { it.uuid }.toSet().size)
    assertTrue(rows.all { it.uuid.length == 36 && it.photoPath == null })
    room.close()
    context.deleteDatabase(name)
  }
}
