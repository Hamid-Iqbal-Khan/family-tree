package com.example.data.repository

import com.example.data.db.FamilyMemberDao
import com.example.data.db.FamilyTreeDatabase
import com.example.data.model.FamilyMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FamilyTreeRepository(private val dao: FamilyMemberDao) {
    val allMembers: Flow<List<FamilyMember>> = dao.getAllMembers()

    suspend fun ensureInitialDataLoaded() {
        val current = dao.getAllMembers().first()
        if (current.isEmpty()) {
            dao.insertAll(FamilyTreeDatabase.getInitialSeedData())
        }
    }

    suspend fun getMemberById(id: Long): FamilyMember? {
        return dao.getMemberById(id)
    }

    fun getMemberByIdFlow(id: Long): Flow<FamilyMember?> {
        return dao.getMemberByIdFlow(id)
    }

    suspend fun insertMember(member: FamilyMember): Long {
        return dao.insertMember(member)
    }

    suspend fun insertAll(members: List<FamilyMember>) {
        dao.insertAll(members)
    }

    suspend fun updateMember(member: FamilyMember) {
        dao.updateMember(member)
    }

    suspend fun deleteMember(member: FamilyMember) {
        dao.deleteMember(member)
    }

    suspend fun deleteMemberById(id: Long) {
        dao.deleteMemberById(id)
    }

    suspend fun updatePrivacySetting(id: Long, privacy: String) {
        dao.updatePrivacySetting(id, privacy)
    }

    suspend fun resetToSampleData() {
        dao.clearAll()
        dao.insertAll(FamilyTreeDatabase.getInitialSeedData())
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
