package com.example.kpappercutting.data.draft

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DraftRepository private constructor(
    context: Context,
    private val draftDao: DraftDao,
    private val zipManager: DraftZipManager = DraftZipManager()
) {
    private val appContext = context.applicationContext
    private val draftsRoot = File(appContext.filesDir, DRAFTS_DIR)

    suspend fun listDrafts(): List<DraftEntity> {
        return draftDao.getAll()
    }

    suspend fun saveDraft(
        state: PaperDraftStateDto,
        title: String? = null,
        thumbnail: Bitmap? = null
    ): DraftEntity {
        val now = System.currentTimeMillis()
        val draftId = UUID.randomUUID().toString()
        val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: defaultTitle(now)
        return writeDraftEntity(
            draftId = draftId,
            title = resolvedTitle,
            createdAt = now,
            updatedAt = now,
            state = state,
            thumbnail = thumbnail
        )
    }

    suspend fun updateDraft(
        draftId: String,
        state: PaperDraftStateDto,
        title: String? = null,
        thumbnail: Bitmap? = null
    ): DraftEntity {
        val existing = requireNotNull(draftDao.getById(draftId)) {
            "Draft $draftId does not exist"
        }
        val now = System.currentTimeMillis()
        val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: existing.title
        return writeDraftEntity(
            draftId = draftId,
            title = resolvedTitle,
            createdAt = existing.createdAt,
            updatedAt = now,
            state = state,
            thumbnail = thumbnail
        )
    }

    suspend fun renameDraft(
        draftId: String,
        title: String
    ): DraftEntity {
        val existing = requireNotNull(draftDao.getById(draftId)) {
            "Draft $draftId does not exist"
        }
        val resolvedTitle = title.trim().takeIf { it.isNotBlank() } ?: existing.title
        val entity = existing.copy(
            title = resolvedTitle,
            updatedAt = System.currentTimeMillis()
        )
        draftDao.upsert(entity)
        return entity
    }

    private suspend fun writeDraftEntity(
        draftId: String,
        title: String,
        createdAt: Long,
        updatedAt: Long,
        state: PaperDraftStateDto,
        thumbnail: Bitmap?
    ): DraftEntity {
        val draftDir = File(draftsRoot, draftId)
        val draftFile = File(draftDir, DRAFT_ZIP)
        val thumbnailFile = File(draftDir, THUMBNAIL_PNG)
        val manifest = DraftManifest(
            draftId = draftId,
            title = title,
            createdAt = createdAt,
            updatedAt = updatedAt,
            canvasWidth = state.canvasWidth,
            canvasHeight = state.canvasHeight,
            selectedShape = state.selectedShape,
            selectedPaperColor = state.selectedPaperColor,
            foldMode = state.foldMode,
            selectedCanvasMode = state.selectedCanvasMode,
            isFolded = state.isFolded,
            transformValues = state.transformValues,
            manualCrease = state.manualCrease,
            manualFoldActiveCount = state.manualFoldActiveCount,
            usesExpandedFoldSnapshot = state.usesExpandedFoldSnapshot
        )
        zipManager.writeDraft(
            draftFile = draftFile,
            thumbnailFile = thumbnailFile,
            manifest = manifest,
            state = state,
            thumbnail = thumbnail
        )
        val entity = DraftEntity(
            draftId = draftId,
            title = title,
            thumbnailPath = thumbnailFile.absolutePath,
            draftFilePath = draftFile.absolutePath,
            createdAt = createdAt,
            updatedAt = updatedAt,
            paperColor = state.selectedPaperColor,
            foldMode = state.foldMode.name,
            canvasMode = state.selectedCanvasMode.name,
            isFolded = state.isFolded
        )
        draftDao.upsert(entity)
        return entity
    }

    suspend fun openDraft(draftId: String): PaperDraftStateDto {
        val entity = requireNotNull(draftDao.getById(draftId)) {
            "Draft $draftId does not exist"
        }
        return zipManager.readDraft(File(entity.draftFilePath))
    }

    suspend fun deleteDraft(draftId: String) {
        val entity = draftDao.getById(draftId)
        draftDao.deleteById(draftId)
        val draftDir = entity?.draftFilePath
            ?.let(::File)
            ?.parentFile
            ?: File(draftsRoot, draftId)
        draftDir.deleteRecursively()
    }

    private fun defaultTitle(timestamp: Long): String {
        val formatted = SimpleDateFormat("yyyyMMdd HH:mm", Locale.getDefault()).format(Date(timestamp))
        return "草稿 $formatted"
    }

    companion object {
        private const val DRAFTS_DIR = "drafts"
        private const val DRAFT_ZIP = "draft.zip"
        private const val THUMBNAIL_PNG = "thumbnail.png"

        @Volatile
        private var instance: DraftRepository? = null

        fun getInstance(context: Context): DraftRepository {
            return instance ?: synchronized(this) {
                instance ?: DraftRepository(
                    context = context.applicationContext,
                    draftDao = DraftDatabase.getInstance(context).draftDao()
                ).also { instance = it }
            }
        }
    }
}
