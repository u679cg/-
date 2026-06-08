package com.example.kpappercutting.data.draft

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.kpappercutting.data.SecureKeyValueStore
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.util.toCenteredScreenSquare
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DraftRepository private constructor(
    context: Context,
    private val draftDao: DraftDao,
    private val zipManager: DraftZipManager = DraftZipManager(),
    private val apiService: ApiService = ApiService.create()
) {
    private val appContext = context.applicationContext
    private val draftsRoot = File(appContext.filesDir, DRAFTS_DIR)
    private val secureIndexStore = SecureKeyValueStore(appContext, "secure_draft_index")

    suspend fun listDrafts(): List<DraftEntity> {
        val localDrafts = draftDao.getAll().map { it.toPlainEntity() }
        val userId = UserSession.currentUser?.id ?: return localDrafts
        return runCatching {
            val response = apiService.listDrafts(userId)
            if (!response.isSuccessful) return@runCatching localDrafts
            val remoteDrafts = response.body().orEmpty().map { it.toEntity() }
            remoteDrafts.forEach { draftDao.upsert(it.toSecureEntity()) }
            mergeDrafts(remoteDrafts, localDrafts)
        }.getOrElse {
            localDrafts
        }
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
        val existing = requireNotNull(draftDao.getById(draftId)?.toPlainEntity()) {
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
        val existing = requireNotNull(draftDao.getById(draftId)?.toPlainEntity()) {
            "Draft $draftId does not exist"
        }
        val resolvedTitle = title.trim().takeIf { it.isNotBlank() } ?: existing.title
        UserSession.currentUser?.id?.let { userId ->
            val remoteEntity = runCatching {
                val response = apiService.renameDraft(
                    draftId = draftId,
                    userId = userId,
                    title = resolvedTitle
                )
                if (!response.isSuccessful) {
                    throw IllegalStateException("服务器草稿重命名失败：${response.code()}")
                }
                requireNotNull(response.body()).toEntity()
            }.getOrNull()
            if (remoteEntity != null) {
                draftDao.upsert(remoteEntity.toSecureEntity())
                return remoteEntity
            }
        }
        val entity = existing.copy(
            title = resolvedTitle,
            updatedAt = System.currentTimeMillis()
        )
        draftDao.upsert(entity.toSecureEntity())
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
        draftDao.upsert(entity.toSecureEntity())
        UserSession.currentUser?.id?.let { userId ->
            return runCatching {
                val remoteEntity = uploadDraft(
                    userId = userId,
                    entity = entity,
                    draftFile = draftFile,
                    thumbnailFile = thumbnailFile
                )
                draftDao.upsert(remoteEntity.toSecureEntity())
                remoteEntity
            }.getOrElse {
                entity
            }
        }
        return entity
    }

    suspend fun openDraft(draftId: String): PaperDraftStateDto {
        val entity = draftDao.getById(draftId)?.toPlainEntity()
        val localDraftFile = localDraftFileFor(draftId, entity)
        val draftFile = if (UserSession.currentUser?.id != null) {
            runCatching {
                downloadDraftFile(
                    userId = requireNotNull(UserSession.currentUser?.id),
                    draftId = draftId
                )
            }.getOrElse { error ->
                localDraftFile ?: throw error
            }
        } else {
            localDraftFile ?: throw IllegalStateException("Draft $draftId does not exist")
        }
        return zipManager.readDraft(draftFile)
    }

    suspend fun openSharedDraft(draftUrl: String): PaperDraftStateDto {
        val fullDraftUrl = ApiService.getFullImageUrl(draftUrl) ?: draftUrl
        val draftFile = downloadUrlToFile(
            url = fullDraftUrl,
            destination = File(appContext.cacheDir, "shared_drafts/shared_${UUID.randomUUID()}.zip")
        )
        return zipManager.readDraft(draftFile)
    }

    suspend fun prepareDraftForSharing(draftId: String): DraftSharePackage {
        val entity = requireNotNull(draftDao.getById(draftId)?.toPlainEntity()) {
            "Draft $draftId does not exist"
        }
        val draftDir = File(draftsRoot, draftId).apply { mkdirs() }
        val localDraftFile = File(draftDir, DRAFT_ZIP)
        val localThumbnailFile = File(draftDir, THUMBNAIL_PNG)

        val draftFile = when {
            localDraftFile.exists() && localDraftFile.length() > 0L -> localDraftFile
            UserSession.currentUser?.id != null -> runCatching {
                downloadDraftFile(
                    userId = requireNotNull(UserSession.currentUser?.id),
                    draftId = draftId
                )
            }.getOrElse { error ->
                localDraftFileFor(draftId, entity) ?: throw error
            }
            entity.draftFilePath.startsWith("http") -> downloadUrlToFile(entity.draftFilePath, localDraftFile)
            else -> File(entity.draftFilePath).takeIf { it.exists() }
                ?: throw IllegalStateException("草稿文件不存在")
        }

        val thumbnailFile = when {
            localThumbnailFile.exists() && localThumbnailFile.length() > 0L -> localThumbnailFile
            entity.thumbnailPath.startsWith("http") -> downloadUrlToFile(entity.thumbnailPath, localThumbnailFile)
            else -> File(entity.thumbnailPath).takeIf { it.exists() }
                ?: throw IllegalStateException("草稿封面不存在")
        }

        return DraftSharePackage(
            draftFile = draftFile,
            thumbnailFile = thumbnailFile.toShareSquareThumbnail()
        )
    }

    suspend fun deleteDraft(draftId: String) {
        UserSession.currentUser?.id?.let { userId ->
            runCatching {
                val response = apiService.deleteDraft(draftId, userId)
                if (!response.isSuccessful) {
                    throw IllegalStateException("服务器草稿删除失败：${response.code()}")
                }
            }
        }
        val entity = draftDao.getById(draftId)?.toPlainEntity()
        draftDao.deleteById(draftId)
        val draftDir = entity?.draftFilePath
            ?.takeUnless { it.startsWith("http") }
            ?.let(::File)
            ?.parentFile
            ?: File(draftsRoot, draftId)
        draftDir.deleteRecursively()
    }

    private suspend fun uploadDraft(
        userId: Long,
        entity: DraftEntity,
        draftFile: File,
        thumbnailFile: File
    ): DraftEntity {
        val draftPart = MultipartBody.Part.createFormData(
            name = "draft",
            filename = DRAFT_ZIP,
            body = draftFile.asRequestBody("application/zip".toMediaTypeOrNull())
        )
        val thumbnailPart = MultipartBody.Part.createFormData(
            name = "thumbnail",
            filename = THUMBNAIL_PNG,
            body = thumbnailFile.asRequestBody("image/png".toMediaTypeOrNull())
        )
        val response = apiService.updateDraft(
            draftId = entity.draftId,
            userId = userId,
            title = entity.title.toRequestBody(TEXT_PLAIN),
            paperColor = entity.paperColor.toString().toRequestBody(TEXT_PLAIN),
            foldMode = entity.foldMode.toRequestBody(TEXT_PLAIN),
            canvasMode = entity.canvasMode.toRequestBody(TEXT_PLAIN),
            isFolded = entity.isFolded.toString().toRequestBody(TEXT_PLAIN),
            draft = draftPart,
            thumbnail = thumbnailPart
        )
        if (!response.isSuccessful) {
            throw IllegalStateException("服务器草稿保存失败：${response.code()}")
        }
        return requireNotNull(response.body()).toEntity()
    }

    private suspend fun downloadDraftFile(userId: Long, draftId: String): File {
        val response = apiService.downloadDraftFile(draftId, userId)
        if (!response.isSuccessful) {
            throw IllegalStateException("服务器草稿下载失败：${response.code()}")
        }
        val body = requireNotNull(response.body()) {
            "服务器草稿文件为空"
        }
        val draftDir = File(draftsRoot, draftId).apply { mkdirs() }
        val draftFile = File(draftDir, DRAFT_ZIP)
        body.byteStream().use { input ->
            FileOutputStream(draftFile).use { output ->
                input.copyTo(output)
            }
        }
        return draftFile
    }

    private suspend fun downloadUrlToFile(url: String, destination: File): File {
        val response = apiService.downloadFile(url)
        if (!response.isSuccessful) {
            throw IllegalStateException("服务器文件下载失败：${response.code()}")
        }
        val body = requireNotNull(response.body()) {
            "服务器文件为空"
        }
        destination.parentFile?.mkdirs()
        body.byteStream().use { input ->
            FileOutputStream(destination).use { output ->
                input.copyTo(output)
            }
        }
        return destination
    }

    private fun RemoteDraftDto.toEntity(): DraftEntity {
        return DraftEntity(
            draftId = draftId,
            title = title,
            thumbnailPath = ApiService.getFullImageUrl(thumbnailUrl) ?: thumbnailUrl,
            draftFilePath = ApiService.getFullImageUrl(draftUrl) ?: draftUrl,
            createdAt = createdAt,
            updatedAt = updatedAt,
            paperColor = paperColor,
            foldMode = foldMode,
            canvasMode = canvasMode,
            isFolded = isFolded
        )
    }

    private fun mergeDrafts(
        remoteDrafts: List<DraftEntity>,
        localDrafts: List<DraftEntity>
    ): List<DraftEntity> {
        return (remoteDrafts + localDrafts)
            .distinctBy { it.draftId }
            .sortedByDescending { it.updatedAt }
    }

    private fun localDraftFileFor(draftId: String, entity: DraftEntity?): File? {
        val cachedDraftFile = File(File(draftsRoot, draftId), DRAFT_ZIP)
            .takeIf { it.exists() && it.length() > 0L }
        val entityDraftFile = entity
            ?.draftFilePath
            ?.takeUnless { it.startsWith("http") }
            ?.let(::File)
            ?.takeIf { it.exists() && it.length() > 0L }
        return cachedDraftFile ?: entityDraftFile
    }

    private fun DraftEntity.toSecureEntity(): DraftEntity {
        return copy(
            title = secureIndexStore.encryptText(title),
            thumbnailPath = secureIndexStore.encryptText(thumbnailPath),
            draftFilePath = secureIndexStore.encryptText(draftFilePath),
            foldMode = secureIndexStore.encryptText(foldMode),
            canvasMode = secureIndexStore.encryptText(canvasMode)
        )
    }

    private fun DraftEntity.toPlainEntity(): DraftEntity {
        return copy(
            title = secureIndexStore.decryptText(title),
            thumbnailPath = secureIndexStore.decryptText(thumbnailPath),
            draftFilePath = secureIndexStore.decryptText(draftFilePath),
            foldMode = secureIndexStore.decryptText(foldMode),
            canvasMode = secureIndexStore.decryptText(canvasMode)
        )
    }

    private fun defaultTitle(timestamp: Long): String {
        val formatted = SimpleDateFormat("yyyyMMdd HH:mm", Locale.getDefault()).format(Date(timestamp))
        return "草稿 $formatted"
    }

    private fun File.toShareSquareThumbnail(): File {
        val bitmap = BitmapFactory.decodeFile(absolutePath) ?: return this
        val square = bitmap.toCenteredScreenSquare(appContext)
        val outputFile = File(appContext.cacheDir, "shared_drafts/thumbnail_${UUID.randomUUID()}.png")
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { output ->
            square.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        bitmap.recycle()
        if (square !== bitmap) {
            square.recycle()
        }
        return outputFile
    }

    companion object {
        private const val DRAFTS_DIR = "drafts"
        private const val DRAFT_ZIP = "draft.zip"
        private const val THUMBNAIL_PNG = "thumbnail.png"
        private val TEXT_PLAIN = "text/plain".toMediaTypeOrNull()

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

data class DraftSharePackage(
    val draftFile: File,
    val thumbnailFile: File
)
