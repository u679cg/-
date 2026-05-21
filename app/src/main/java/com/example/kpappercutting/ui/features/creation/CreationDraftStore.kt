package com.example.kpappercutting.ui.features.creation

import android.content.Context
import com.google.gson.Gson
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SavedCreationDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val previewImageBase64: String? = null,
    val draft: PersistentCreationDraft = PersistentCreationDraft()
)

data class SavedCreationDraftSummary(
    val id: String,
    val title: String,
    val updatedAtMillis: Long,
    val previewImageBase64: String?
)

object CreationDraftStore {
    private const val DRAFT_DIR = "creation_drafts"
    private const val LEGACY_LATEST_DRAFT = "latest_draft.json"
    private val gson = Gson()
    private val titleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun listDrafts(context: Context): List<SavedCreationDraftSummary> {
        migrateLegacyLatestDraftIfNeeded(context)
        return draftDirectory(context)
            .listFiles { file -> file.isFile && file.extension == "json" && file.name != LEGACY_LATEST_DRAFT }
            .orEmpty()
            .mapNotNull { file -> readDraftFile(file) }
            .sortedByDescending { it.updatedAtMillis }
            .map { draft ->
                SavedCreationDraftSummary(
                    id = draft.id,
                    title = draft.title.ifBlank { defaultTitle(draft.updatedAtMillis) },
                    updatedAtMillis = draft.updatedAtMillis,
                    previewImageBase64 = draft.previewImageBase64
                )
            }
    }

    fun readDraft(context: Context, draftId: String): SavedCreationDraft? {
        migrateLegacyLatestDraftIfNeeded(context)
        return readDraftFile(draftFile(context, draftId))
    }

    fun saveDraft(
        context: Context,
        draft: PersistentCreationDraft,
        previewImageBase64: String?,
        existingDraftId: String? = null
    ): SavedCreationDraft {
        migrateLegacyLatestDraftIfNeeded(context)
        val now = System.currentTimeMillis()
        val existing = existingDraftId?.let { readDraft(context, it) }
        val savedDraft = SavedCreationDraft(
            id = existing?.id ?: existingDraftId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
            title = existing?.title?.takeIf { it.isNotBlank() } ?: defaultTitle(now),
            updatedAtMillis = now,
            previewImageBase64 = previewImageBase64,
            draft = draft
        )
        draftDirectory(context).mkdirs()
        draftFile(context, savedDraft.id).writeText(gson.toJson(savedDraft))
        return savedDraft
    }

    fun deleteDraft(context: Context, draftId: String): Boolean {
        migrateLegacyLatestDraftIfNeeded(context)
        val file = draftFile(context, draftId)
        return file.exists() && file.delete()
    }

    fun latestDraftId(context: Context): String? = listDrafts(context).firstOrNull()?.id

    private fun migrateLegacyLatestDraftIfNeeded(context: Context) {
        val legacyFile = File(draftDirectory(context), LEGACY_LATEST_DRAFT)
        if (!legacyFile.exists()) return
        val existingDrafts = draftDirectory(context)
            .listFiles { file -> file.isFile && file.extension == "json" && file.name != LEGACY_LATEST_DRAFT }
            .orEmpty()
        if (existingDrafts.isNotEmpty()) {
            legacyFile.delete()
            return
        }
        runCatching {
            val persistentDraft = gson.fromJson(legacyFile.readText(), PersistentCreationDraft::class.java)
            val now = System.currentTimeMillis()
            val savedDraft = SavedCreationDraft(
                title = defaultTitle(now),
                updatedAtMillis = now,
                previewImageBase64 = null,
                draft = persistentDraft
            )
            draftFile(context, savedDraft.id).writeText(gson.toJson(savedDraft))
            legacyFile.delete()
        }
    }

    private fun readDraftFile(file: File): SavedCreationDraft? {
        if (!file.exists()) return null
        return runCatching {
            gson.fromJson(file.readText(), SavedCreationDraft::class.java)
        }.getOrNull()
    }

    private fun draftFile(context: Context, draftId: String): File {
        val safeId = draftId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        return File(draftDirectory(context), "$safeId.json")
    }

    private fun draftDirectory(context: Context): File = File(context.filesDir, DRAFT_DIR)

    private fun defaultTitle(timestamp: Long): String {
        return "剪纸草稿 ${titleDateFormat.format(Date(timestamp))}"
    }
}
