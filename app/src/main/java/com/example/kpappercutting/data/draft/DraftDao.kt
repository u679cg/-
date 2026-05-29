package com.example.kpappercutting.data.draft

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DraftDao {
    @Query("SELECT * FROM drafts ORDER BY updatedAt DESC")
    suspend fun getAll(): List<DraftEntity>

    @Query("SELECT * FROM drafts WHERE draftId = :draftId LIMIT 1")
    suspend fun getById(draftId: String): DraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DraftEntity)

    @Query("DELETE FROM drafts WHERE draftId = :draftId")
    suspend fun deleteById(draftId: String)
}
