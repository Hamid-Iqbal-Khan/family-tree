package com.hikmat.familytree.data.repository

import androidx.room.withTransaction
import com.hikmat.familytree.data.db.FamilyMemberDao
import com.hikmat.familytree.data.db.FamilyTreeDatabase
import com.hikmat.familytree.data.family.GenerationResolver
import com.hikmat.familytree.data.model.FamilyMember
import kotlinx.coroutines.flow.Flow

/** Result of an import: how many people were new and how many already existed and were updated. */
data class ImportSummary(val added: Int, val updated: Int) {
    val total get() = added + updated
}

/** Everything needed to put a deleted person back exactly as they were, links included. */
data class DeletedSnapshot(
    val member: FamilyMember,
    /** Other people as they were *before* their links to [member] were cleared. */
    val affected: List<FamilyMember>
)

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
     * links that would now be stale are cleared. Generations are then re-derived from the
     * parent links for the whole tree. Returns the member's id.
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
        syncGenerations()
        id
    }

    /** Stores derived generations so exports and sorting agree with what the app shows. */
    private suspend fun syncGenerations() {
        val all = dao.getAllMembersOnce()
        val derived = GenerationResolver.resolve(all)
        all.forEach { m -> derived[m.id]?.let { g -> if (g != m.generation) dao.setGeneration(m.id, g) } }
    }

    /**
     * Deletes a member and clears every parent/spouse reference that pointed at them.
     * Returns a snapshot that [restoreDeleted] can use to undo the delete.
     */
    suspend fun deleteMember(member: FamilyMember): DeletedSnapshot = database.withTransaction {
        val current = dao.getMemberById(member.id) ?: member
        val affected = dao.getAllMembersOnce().filter {
            it.id != member.id && (it.fatherId == member.id || it.motherId == member.id || it.spouseId == member.id)
        }
        dao.clearFatherReferences(member.id)
        dao.clearMotherReferences(member.id)
        dao.clearSpouseReferences(member.id)
        dao.deleteMemberById(member.id)
        DeletedSnapshot(current, affected)
    }

    /** Undo for [deleteMember]: re-inserts the person with the same id and restores their links. */
    suspend fun restoreDeleted(snapshot: DeletedSnapshot) = database.withTransaction {
        dao.insertMember(snapshot.member)
        snapshot.affected.forEach { before ->
            val now = dao.getMemberById(before.id) ?: return@forEach
            val id = snapshot.member.id
            dao.updateMember(
                now.copy(
                    fatherId = if (before.fatherId == id && now.fatherId == null) id else now.fatherId,
                    motherId = if (before.motherId == id && now.motherId == null) id else now.motherId,
                    spouseId = if (before.spouseId == id && now.spouseId == null) id else now.spouseId
                )
            )
        }
    }

    suspend fun updatePrivacySetting(id: Long, privacy: String) {
        dao.updatePrivacySetting(id, privacy)
    }

    suspend fun setPhotoPath(id: Long, photoPath: String?) {
        dao.setPhotoPath(id, photoPath)
    }

    /**
     * Imports records exported from another phone, merging instead of duplicating.
     *
     * - A record whose `uuid` already exists here updates that person. Incoming blank fields (for
     *   example redacted contact details) never erase information already stored locally.
     * - Older packages without UUIDs are matched on exact name + date of birth.
     * - Everyone else is added with a fresh local id.
     * - Each record carries the *sender's* ids in `fatherId`/`motherId`/`spouseId`; these are
     *   remapped to local ids. A link to someone not in the package is ignored, and an existing
     *   local link is never removed by an import.
     *
     * Runs in a single transaction: all-or-nothing.
     */
    suspend fun importMembers(records: List<FamilyMember>): ImportSummary = database.withTransaction {
        val existing = dao.getAllMembersOnce()
        val byUuid = existing.associateBy { it.uuid }
        val byNameDob = existing.groupBy { it.fullName.trim().lowercase() to it.dob.trim() }

        val idMap = HashMap<Long, Long>(records.size)
        var added = 0
        var updated = 0
        val resolved = records.map { record ->
            val match = record.uuid.takeIf { it.isNotBlank() }?.let(byUuid::get)
                ?: byNameDob[record.fullName.trim().lowercase() to record.dob.trim()]?.singleOrNull()
            val localId = if (match != null) {
                dao.updateMember(mergeInto(match, record))
                updated++
                match.id
            } else {
                added++
                dao.insertMember(
                    record.copy(
                        id = 0, fatherId = null, motherId = null, spouseId = null, photoPath = null,
                        uuid = record.uuid.takeIf { it.isNotBlank() && it !in byUuid }
                            ?: java.util.UUID.randomUUID().toString()
                    )
                )
            }
            if (record.id != 0L) idMap[record.id] = localId
            localId to record
        }

        resolved.forEach { (localId, record) ->
            val now = dao.getMemberById(localId) ?: return@forEach
            val father = record.fatherId?.let(idMap::get)
            val mother = record.motherId?.let(idMap::get)
            val spouse = record.spouseId?.let(idMap::get)
            val merged = now.copy(
                fatherId = now.fatherId ?: father,
                motherId = now.motherId ?: mother,
                spouseId = now.spouseId ?: spouse
            )
            if (merged != now) dao.updateMember(merged)
            if (merged.spouseId != null) {
                // Keep marriages symmetric when only one side was linked.
                dao.getMemberById(merged.spouseId)?.let { if (it.spouseId == null) dao.setSpouse(it.id, localId) }
            }
        }
        syncGenerations()
        ImportSummary(added, updated)
    }

    /** Local values are kept unless the incoming record has a non-blank value for that field. */
    private fun mergeInto(local: FamilyMember, incoming: FamilyMember): FamilyMember {
        fun pick(l: String, i: String) = i.ifBlank { l }
        // Prefer a full date over a bare year.
        val dob = if (incoming.dob.trim().length > local.dob.trim().length) incoming.dob else local.dob
        return local.copy(
            fullName = pick(local.fullName, incoming.fullName),
            dob = dob,
            gender = pick(local.gender, incoming.gender),
            placeOfBirth = pick(local.placeOfBirth, incoming.placeOfBirth),
            contactPhone = pick(local.contactPhone, incoming.contactPhone),
            contactEmail = pick(local.contactEmail, incoming.contactEmail),
            currentResidence = pick(local.currentResidence, incoming.currentResidence),
            occupation = pick(local.occupation, incoming.occupation),
            bloodGroup = pick(local.bloodGroup, incoming.bloodGroup),
            lifeNotes = pick(local.lifeNotes, incoming.lifeNotes),
            isDeceased = local.isDeceased || incoming.isDeceased,
            dateOfDeath = incoming.dateOfDeath?.takeIf { it.isNotBlank() } ?: local.dateOfDeath,
            uuid = local.uuid.ifBlank { incoming.uuid }
        )
    }

    /** Loads the demo family alongside (never instead of) the user's own records. */
    suspend fun loadDemoFamily(): ImportSummary =
        importMembers(FamilyTreeDatabase.getInitialSeedData())

    /** Removes only the demo people (and any links your own records had to them). */
    suspend fun removeDemoFamily(): Int = database.withTransaction {
        val demo = dao.getAllMembersOnce().filter { it.uuid.startsWith(DEMO_UUID_PREFIX) }
        demo.forEach { m ->
            dao.clearFatherReferences(m.id)
            dao.clearMotherReferences(m.id)
            dao.clearSpouseReferences(m.id)
            dao.deleteMemberById(m.id)
        }
        demo.size
    }

    companion object {
        const val DEMO_UUID_PREFIX = "demo-pendelton-"
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
