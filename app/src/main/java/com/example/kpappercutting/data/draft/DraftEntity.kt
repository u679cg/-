package com.example.kpappercutting.data.draft

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "drafts")
data class DraftEntity(
    @PrimaryKey val draftId: String,
    val title: String,
    val thumbnailPath: String,
    val draftFilePath: String,
    val createdAt: Long,
    val updatedAt: Long,
    val paperColor: Int,
    val foldMode: String,
    val canvasMode: String,
    val isFolded: Boolean
)
