package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.FamilyMemberDao
import com.example.data.db.FamilyTreeDatabase
import com.example.data.model.FamilyMember
import kotlinx.coroutines.flow.Flow

class FamilyTreeRepository(
    private val database: FamilyTreeDatabase,
    private val dao: FamilyMemberDao = database.familyMemberDao()
) {
    val allMembers: Flow<List<FamilyMember>> = dao.getAllMembers()

    suspend fun getMemberById(id: Long): FamilyMember? = dao.getMemberById(id)

    fun getMemberByIdFlow(id: Long): Flow<FamilyMember?> = dao.getMemberByIdFlow(id)

    /**
     * Inserts or updates [member] and keeps spouse links symmetric:
     * if A marks B as spouse, B is marked as A's spouse, and any previous partner
     * links that would now be stale are cleared. Returns the member's id.
     */
    suspend fun saveMember(member: FamilyMember): Long = database.withTransaction {
        val previous = if (member.id != 0L) dao.getMemberById(member.id) else null
        val id = if (member.id == 0L) {
            dao.insertMember(member.copy(id = 0))
        } else {
            dao.updateMember(member)
            member.id
        }

        val oldSpouse = previous?.spouseId
        val newSpouse = member.spouseId
        if (oldSpouse != null && oldSpouse != newSpouse) {
            // The old partner should no longer point back at this member.
            dao.getMemberById(oldSpouse)?.let { if (it.spouseId == id) dao.setSpouse(oldSpouse, null) }
        }
        if (newSpouse != null && newSpouse != id) {
            // The new partner may have been married to someone else in the records; unlink that person.
            dao.getMemberById(newSpouse)?.spouseId?.let { theirOld ->
                if (theirOld != id) dao.setSpouse(theirOld, null)
            }
            dao.clearOtherSpouseLinks(spouseOf = id, exceptId = newSpouse)
            dao.setSpouse(newSpouse, id)
        } else {
            dao.clearOtherSpouseLinks(spouseOf = id, exceptId = -1)
        }
        id
    }

    /** Deletes a member and clears every parent/spouse reference that pointed at them. */
    suspend fun deleteMember(member: FamilyMember) = database.withTransaction {
        dao.clearFatherReferences(member.id)
        dao.clearMotherReferences(member.id)
        dao.clearSpouseReferences(member.id)
        dao.deleteMemberById(member.id)
    }

    suspend fun updatePrivacySetting(id: Long, privacy: String) {
        dao.updatePrivacySetting(id, privacy)
    }

    /**
     * Imports records exported from another device. Each record carries the *sender's* ids
     * in `id`, `fatherId`, `motherId` and `spouseId`. Those ids mean nothing in this database,
     * so every record gets a fresh id and all relationship links are remapped to the new ids.
     * Links to people who are not part of the import are dropped rather than pointed at an
     * unrelated local relative. Runs in a single transaction: all-or-nothing.
     */
    suspend fun importMembers(records: List<FamilyMember>): Int = database.withTransaction {
        val idMap = HashMap<Long, Long>(records.size)
        val inserted = records.map { record ->
            val newId = dao.insertMember(
                record.copy(id = 0, fatherId = null, motherId = null, spouseId = null)
            )
            if (record.id != 0L) idMap[record.id] = newId
            newId to record
        }
        inserted.forEach { (newId, record) ->
            val father = record.fatherId?.let(idMap::get)
            val mother = record.motherId?.let(idMap::get)
            val spouse = record.spouseId?.let(idMap::get)
            if (father != null || mother != null || spouse != null) {
                dao.updateMember(
                    record.copy(id = newId, fatherId = father, motherId = mother, spouseId = spouse)
                )
            }
        }
        inserted.size
    }

    suspend fun resetToSampleData() = database.withTransaction {
        dao.clearAll()
        dao.insertAll(FamilyTreeDatabase.getInitialSeedData())
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
