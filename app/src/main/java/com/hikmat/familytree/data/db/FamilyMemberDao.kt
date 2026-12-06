package com.hikmat.familytree.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hikmat.familytree.data.model.FamilyMember
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyMemberDao {
    @Query("SELECT * FROM family_members ORDER BY generation ASC, dob ASC, id ASC")
    fun getAllMembers(): Flow<List<FamilyMember>>

    @Query("SELECT * FROM family_members WHERE id = :id")
    suspend fun getMemberById(id: Long): FamilyMember?

    @Query("SELECT * FROM family_members")
    suspend fun getAllMembersOnce(): List<FamilyMember>

    @Query("SELECT * FROM family_members WHERE uuid = :uuid LIMIT 1")
    suspend fun getMemberByUuid(uuid: String): FamilyMember?

    @Query("UPDATE family_members SET generation = :generation WHERE id = :id")
    suspend fun setGeneration(id: Long, generation: Int)

    @Query("UPDATE family_members SET photoPath = :photoPath WHERE id = :id")
    suspend fun setPhotoPath(id: Long, photoPath: String?)

    @Query("SELECT * FROM family_members WHERE id = :id")
    fun getMemberByIdFlow(id: Long): Flow<FamilyMember?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: FamilyMember): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<FamilyMember>)

    @Update
    suspend fun updateMember(member: FamilyMember)

    @Delete
    suspend fun deleteMember(member: FamilyMember)

    @Query("DELETE FROM family_members WHERE id = :id")
    suspend fun deleteMemberById(id: Long)

    @Query("UPDATE family_members SET exportPrivacySetting = :privacy WHERE id = :id")
    suspend fun updatePrivacySetting(id: Long, privacy: String)

    /** Removes every reference to [id] so no record is left pointing at a deleted relative. */
    @Query("UPDATE family_members SET fatherId = NULL WHERE fatherId = :id")
    suspend fun clearFatherReferences(id: Long)

    @Query("UPDATE family_members SET motherId = NULL WHERE motherId = :id")
    suspend fun clearMotherReferences(id: Long)

    @Query("UPDATE family_members SET spouseId = NULL WHERE spouseId = :id")
    suspend fun clearSpouseReferences(id: Long)

    /** Clears the back-link of anyone (other than [exceptId]) who still lists [spouseOf] as spouse. */
    @Query("UPDATE family_members SET spouseId = NULL WHERE spouseId = :spouseOf AND id != :exceptId")
    suspend fun clearOtherSpouseLinks(spouseOf: Long, exceptId: Long)

    @Query("UPDATE family_members SET spouseId = :spouseId WHERE id = :id")
    suspend fun setSpouse(id: Long, spouseId: Long?)

    @Query("DELETE FROM family_members")
    suspend fun clearAll()
}
