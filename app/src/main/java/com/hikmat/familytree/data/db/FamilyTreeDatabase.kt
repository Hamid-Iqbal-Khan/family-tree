package com.hikmat.familytree.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hikmat.familytree.data.model.ExportPrivacy
import com.hikmat.familytree.data.model.FamilyMember

@Database(entities = [FamilyMember::class], version = 2, exportSchema = true)
abstract class FamilyTreeDatabase : RoomDatabase() {
    abstract fun familyMemberDao(): FamilyMemberDao

    companion object {
        @Volatile
        private var INSTANCE: FamilyTreeDatabase? = null

        const val DATABASE_NAME = "family_tree_database"

        /**
         * v1 → v2: adds a permanent `uuid` per person (for duplicate-free merging on import) and an
         * optional `photoPath`. Existing rows get a random UUID; no data is lost.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `family_members` ADD COLUMN `uuid` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `family_members` ADD COLUMN `photoPath` TEXT")
                db.execSQL(
                    "UPDATE `family_members` SET `uuid` = lower(hex(randomblob(4)) || '-' || " +
                        "hex(randomblob(2)) || '-4' || substr(hex(randomblob(2)), 2) || '-' || " +
                        "substr('89ab', 1 + (abs(random()) % 4), 1) || substr(hex(randomblob(2)), 2) || '-' || " +
                        "hex(randomblob(6))) WHERE `uuid` = ''"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_family_members_uuid` ON `family_members` (`uuid`)")
            }
        }

        fun getInstance(context: Context): FamilyTreeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE?.let { return it }
                // New installs start empty and are guided through onboarding ("Add yourself").
                // The sample family is only loaded when the user taps "Explore demo family".
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FamilyTreeDatabase::class.java,
                    DATABASE_NAME
                )
                .addMigrations(MIGRATION_1_2)
                // Never silently wipe a user's family records on app upgrade. Schema changes must
                // ship a Migration (schemas are exported to app/schemas for this purpose).
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }

        /** Demo family. Fixed UUIDs make re-loading the demo merge instead of duplicating. */
        fun getInitialSeedData(): List<FamilyMember> =
            sampleMembers().map { it.copy(uuid = "${com.hikmat.familytree.data.repository.FamilyTreeRepository.DEMO_UUID_PREFIX}${it.id}") }

        private fun sampleMembers(): List<FamilyMember> {
            return listOf(
                // Generation 1: Grandparents
                FamilyMember(
                    id = 1,
                    fullName = "Arthur Pendelton",
                    dob = "1945-03-12",
                    gender = "Male",
                    avatarId = "elder_man_1",
                    generation = 1,
                    spouseId = 2,
                    placeOfBirth = "Edinburgh, Scotland",
                    contactPhone = "+44 131 496 0182",
                    contactEmail = "arthur.pendelton@familyheritage.org",
                    currentResidence = "Highland Manor, Edinburgh",
                    occupation = "Retired Botanist & Professor",
                    bloodGroup = "O+",
                    lifeNotes = "Founder of the Pendelton Alpine Flora archive. Passionate landscape painter and clockmaker.",
                    exportPrivacySetting = ExportPrivacy.NECESSARY_ONLY.name
                ),
                FamilyMember(
                    id = 2,
                    fullName = "Eleanor Pendelton",
                    dob = "1948-07-24",
                    gender = "Female",
                    avatarId = "elder_woman_1",
                    generation = 1,
                    spouseId = 1,
                    placeOfBirth = "Yorkshire, England",
                    contactPhone = "+44 131 496 0183",
                    contactEmail = "eleanor.p@familyheritage.org",
                    currentResidence = "Highland Manor, Edinburgh",
                    occupation = "Headmistress (Emerita)",
                    bloodGroup = "A+",
                    lifeNotes = "Pianist, choral society patron, and keeper of oral family recipes and historic photo scrapbooks.",
                    exportPrivacySetting = ExportPrivacy.ALL_DETAILS.name
                ),

                // Generation 2: Parents & Aunts/Uncles
                FamilyMember(
                    id = 3,
                    fullName = "Robert Pendelton",
                    dob = "1972-11-05",
                    gender = "Male",
                    avatarId = "adult_man_1",
                    fatherId = 1,
                    motherId = 2,
                    spouseId = 4,
                    generation = 2,
                    placeOfBirth = "London, UK",
                    contactPhone = "+44 7700 900142",
                    contactEmail = "robert.pendelton@archdesign.co.uk",
                    currentResidence = "Cambridge, UK",
                    occupation = "Architectural Historian & Lecturer",
                    bloodGroup = "O+",
                    lifeNotes = "Restores medieval stone masonry; loves marathon cycling across the Pennines.",
                    exportPrivacySetting = ExportPrivacy.ALL_DETAILS.name
                ),
                FamilyMember(
                    id = 4,
                    fullName = "Clara Vance-Pendelton",
                    dob = "1975-09-18",
                    gender = "Female",
                    avatarId = "adult_woman_1",
                    spouseId = 3,
                    generation = 2,
                    placeOfBirth = "Dublin, Ireland",
                    contactPhone = "+44 7700 900389",
                    contactEmail = "clara.pendelton@biomedresearch.ac.uk",
                    currentResidence = "Cambridge, UK",
                    occupation = "Genomics Research Fellow",
                    bloodGroup = "B+",
                    lifeNotes = "Enthusiastic cellist and organizer of the annual Cambridge community book drive.",
                    exportPrivacySetting = ExportPrivacy.NECESSARY_ONLY.name
                ),
                FamilyMember(
                    id = 5,
                    fullName = "David Pendelton",
                    dob = "1976-02-14",
                    gender = "Male",
                    avatarId = "adult_man_2",
                    fatherId = 1,
                    motherId = 2,
                    generation = 2,
                    placeOfBirth = "London, UK",
                    contactPhone = "+1 415 555 0194",
                    contactEmail = "david.p@aerodynamics.io",
                    currentResidence = "Seattle, WA, USA",
                    occupation = "Aeronautical Systems Engineer",
                    bloodGroup = "A+",
                    lifeNotes = "Private pilot license holder; builds radio-controlled gliders in his workshop.",
                    exportPrivacySetting = ExportPrivacy.NECESSARY_ONLY.name
                ),

                // Generation 3: Children / Grandchildren of Arthur & Eleanor
                FamilyMember(
                    id = 6,
                    fullName = "Maya Pendelton",
                    dob = "2002-05-10",
                    gender = "Female",
                    avatarId = "young_woman_1",
                    fatherId = 3,
                    motherId = 4,
                    generation = 3,
                    placeOfBirth = "Cambridge, UK",
                    contactPhone = "+44 7700 900821",
                    contactEmail = "maya.pendelton@oxford.ac.uk",
                    currentResidence = "Oxford, UK",
                    occupation = "Environmental Science Student",
                    bloodGroup = "O+",
                    lifeNotes = "Captain of the university rowing crew; conducting fieldwork on wetland ecology.",
                    exportPrivacySetting = ExportPrivacy.ALL_DETAILS.name
                ),
                FamilyMember(
                    id = 7,
                    fullName = "Lucas Pendelton",
                    dob = "2006-08-22",
                    gender = "Male",
                    avatarId = "young_man_1",
                    fatherId = 3,
                    motherId = 4,
                    generation = 3,
                    placeOfBirth = "Cambridge, UK",
                    contactPhone = "+44 7700 900456",
                    contactEmail = "lucas.pendelton@schoolmail.org",
                    currentResidence = "Cambridge, UK",
                    occupation = "High School Senior & Violinist",
                    bloodGroup = "B+",
                    lifeNotes = "Aspiring astrophotographer; builds DIY telescopes and stargazing timelapse cameras.",
                    exportPrivacySetting = ExportPrivacy.NECESSARY_ONLY.name
                ),
                FamilyMember(
                    id = 8,
                    fullName = "Emma Pendelton",
                    dob = "2010-12-03",
                    gender = "Female",
                    avatarId = "child_girl_1",
                    fatherId = 5,
                    generation = 3,
                    placeOfBirth = "Seattle, WA, USA",
                    contactPhone = "",
                    contactEmail = "",
                    currentResidence = "Seattle, WA, USA",
                    occupation = "Middle School Student",
                    bloodGroup = "A+",
                    lifeNotes = "Junior robotics competition winner and avid chess tournament player.",
                    exportPrivacySetting = ExportPrivacy.NECESSARY_ONLY.name
                )
            )
        }
    }
}
