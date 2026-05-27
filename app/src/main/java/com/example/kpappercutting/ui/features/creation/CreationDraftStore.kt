package com.example.kpappercutting.ui.features.creation

import android.content.Context
import android.util.Base64
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CreationDraftFile(
    val schemaVersion: Int = 2,
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val previewImageBase64: String? = null,
    val draft: PersistentCreationDraft = PersistentCreationDraft(),
    val source: DraftSource = DraftSource.LOCAL
)

enum class DraftSource {
    LOCAL,
    SHARED,
    IMPORTED
}

data class SavedCreationDraftSummary(
    val id: String,
    val title: String,
    val updatedAtMillis: Long,
    val previewImageBase64: String?
)

sealed class DraftLoadResult {
    data class Success(val draftFile: CreationDraftFile) : DraftLoadResult()
    data class Invalid(val reason: String) : DraftLoadResult()
}

object CreationDraftStore {
    private const val DRAFT_DIR = "creation_drafts"
    private const val LEGACY_LATEST_DRAFT = "latest_draft.json"
    private const val CURRENT_DRAFT_VERSION = 1
    private const val CURRENT_FILE_SCHEMA_VERSION = 2
    private const val INVALID_DRAFT_MESSAGE = "草稿文件损坏或版本过旧"
    private val gson = CreationDraftJson.gson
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

    fun readDraft(context: Context, draftId: String): CreationDraftFile? {
        migrateLegacyLatestDraftIfNeeded(context)
        return readDraftFile(draftFile(context, draftId))
    }

    fun saveDraft(
        context: Context,
        draft: PersistentCreationDraft,
        previewImageBase64: String?,
        existingDraftId: String? = null
    ): CreationDraftFile {
        migrateLegacyLatestDraftIfNeeded(context)
        val now = System.currentTimeMillis()
        val existing = existingDraftId?.let { readDraft(context, it) }
        val savedDraft = CreationDraftFile(
            id = existing?.id ?: existingDraftId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
            title = existing?.title?.takeIf { it.isNotBlank() } ?: defaultTitle(now),
            updatedAtMillis = now,
            previewImageBase64 = previewImageBase64,
            draft = draft,
            source = DraftSource.LOCAL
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

    fun importDraftJson(json: String): DraftLoadResult {
        return loadDraftJson(json, fallbackSource = DraftSource.IMPORTED)
    }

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
            val result = loadDraftJson(legacyFile.readText(), fallbackSource = DraftSource.LOCAL)
            val loadedDraftFile = (result as? DraftLoadResult.Success)?.draftFile ?: return@runCatching Unit
            val now = System.currentTimeMillis()
            val savedDraft = CreationDraftFile(
                title = defaultTitle(now),
                updatedAtMillis = now,
                previewImageBase64 = null,
                draft = loadedDraftFile.draft,
                source = DraftSource.LOCAL
            )
            draftFile(context, savedDraft.id).writeText(gson.toJson(savedDraft))
            legacyFile.delete()
            Unit
        }
    }

    private fun readDraftFile(file: File): CreationDraftFile? {
        if (!file.exists()) return null
        val json = runCatching { file.readText() }.getOrNull() ?: return null
        return when (val result = loadDraftJson(json, fallbackSource = DraftSource.LOCAL)) {
            is DraftLoadResult.Success -> {
                if (needsNormalizedWrite(json)) {
                    runCatching { file.writeText(gson.toJson(result.draftFile)) }
                }
                result.draftFile
            }

            is DraftLoadResult.Invalid -> null
        }
    }

    private fun loadDraftJson(json: String, fallbackSource: DraftSource): DraftLoadResult {
        return runCatching {
            val draftFile = parseDraftJson(json, fallbackSource)
            val errors = validatePersistentDraft(draftFile.draft)
            if (errors.isNotEmpty()) {
                DraftLoadResult.Invalid("$INVALID_DRAFT_MESSAGE：${errors.joinToString("；")}")
            } else {
                DraftLoadResult.Success(draftFile)
            }
        }.getOrElse { throwable ->
            DraftLoadResult.Invalid(
                throwable.message
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "$INVALID_DRAFT_MESSAGE：$it" }
                    ?: INVALID_DRAFT_MESSAGE
            )
        }
    }

    fun validatePersistentDraft(draft: PersistentCreationDraft): List<String> {
        return validatePersistentDraftIssues(draft)
            .filter { it.isFatal }
            .map { it.message }
    }

    private fun parseDraftJson(json: String, fallbackSource: DraftSource): CreationDraftFile {
        val jsonObject = JsonParser.parseString(json)
            .takeIf { it.isJsonObject }
            ?.asJsonObject
            ?: error("草稿文件格式不正确")
        return if (jsonObject.hasDraftObject()) {
            parseDraftFileObject(jsonObject, fallbackSource)
        } else {
            parseLegacyPersistentDraft(jsonObject, fallbackSource)
        }
    }

    private fun parseDraftFileObject(jsonObject: JsonObject, fallbackSource: DraftSource): CreationDraftFile {
        val draftObject = jsonObject.getAsJsonObject("draft")
        require(isLikelyPersistentDraft(draftObject)) {
            "草稿文件缺少有效的创作内容"
        }
        val schemaVersion = jsonObject.intOrDefault("schemaVersion", CURRENT_FILE_SCHEMA_VERSION)
            .takeIf { it > 0 } ?: CURRENT_FILE_SCHEMA_VERSION
        require(schemaVersion <= CURRENT_FILE_SCHEMA_VERSION) {
            "不支持的草稿外壳版本：$schemaVersion"
        }
        return CreationDraftFile(
            schemaVersion = schemaVersion,
            id = jsonObject.stringOrNull("id") ?: UUID.randomUUID().toString(),
            title = jsonObject.stringOrNull("title").orEmpty(),
            updatedAtMillis = jsonObject.longOrDefault(
                name = "updatedAtMillis",
                defaultValue = System.currentTimeMillis()
            ).takeIf { it > 0 } ?: System.currentTimeMillis(),
            previewImageBase64 = jsonObject.stringOrNull("previewImageBase64"),
            draft = gson.fromJson(draftObject, PersistentCreationDraft::class.java),
            source = jsonObject.enumOrNull("source") ?: fallbackSource
        )
    }

    private fun parseLegacyPersistentDraft(
        jsonObject: JsonObject,
        fallbackSource: DraftSource
    ): CreationDraftFile {
        require(isLikelyPersistentDraft(jsonObject)) {
            "草稿文件缺少有效的创作内容"
        }
        return CreationDraftFile(
            title = defaultTitle(System.currentTimeMillis()),
            draft = gson.fromJson(jsonObject, PersistentCreationDraft::class.java),
            source = fallbackSource
        )
    }

    private fun validatePersistentDraftIssues(draft: PersistentCreationDraft): List<DraftValidationIssue> {
        val issues = mutableListOf<DraftValidationIssue>()
        val storedFoldStateType: String? = draft.foldStateType
        if (storedFoldStateType != null && storedFoldStateType !in PersistentFoldStateType.all) {
            issues += DraftValidationIssue("折叠状态类型无效：$storedFoldStateType")
        }
        val foldStateType = draft.resolvedFoldStateType()
        if (draft.version !in 1..CURRENT_DRAFT_VERSION) {
            issues += DraftValidationIssue("不支持的草稿版本：${draft.version}")
        }
        if (draft.canvasWidth <= 0 || draft.canvasHeight <= 0) {
            issues += DraftValidationIssue("画布尺寸无效")
        }
        val documentWidth = draft.documentWidth?.takeIf { it > 0 } ?: draft.canvasWidth
        val documentHeight = draft.documentHeight?.takeIf { it > 0 } ?: draft.canvasHeight
        if (documentWidth <= 0 || documentHeight <= 0) {
            issues += DraftValidationIssue("文档尺寸无效")
        }
        if (draft.mainPath.contours.isEmpty() && draft.mainPath.points.isEmpty()) {
            issues += DraftValidationIssue("主纸张路径为空")
        }
        if (draft.manualFoldActiveCount !in 0..draft.manualFoldStack.size) {
            issues += DraftValidationIssue("手动折叠层级无效")
        }
        if (
            foldStateType == PersistentFoldStateType.TRADITIONAL &&
            draft.isFolded &&
            draft.foldMode != FoldMode.NONE &&
            draft.preFoldPaperPath == null
        ) {
            issues += DraftValidationIssue("折叠草稿缺少折叠前纸张路径", isFatal = false)
        }
        draft.sketchBitmapPngBase64.requireDecodableBitmap("当前草稿位图", issues)
        draft.preFoldSketchBitmapPngBase64.requireDecodableBitmap("折叠前草稿位图", issues)
        draft.foldedBaseSketchBitmapPngBase64.requireDecodableBitmap("折叠后底图位图", issues)
        draft.manualUnfoldedSketchBitmapPngBase64.requireDecodableBitmap("手动展开草稿位图", issues)
        draft.manualFoldedCompositeBitmapPngBase64.requireDecodableBitmap("手动折叠合成位图", issues)
        draft.manualFoldStack.forEachIndexed { index, record ->
            if (record.foldedPath.contours.isEmpty() && record.foldedPath.points.isEmpty()) {
                issues += DraftValidationIssue("第 ${index + 1} 个手动折叠记录缺少折叠路径")
            }
            if (record.unfoldedPath.contours.isEmpty() && record.unfoldedPath.points.isEmpty()) {
                issues += DraftValidationIssue("第 ${index + 1} 个手动折叠记录缺少展开路径")
            }
            record.unfoldedSketchBitmapPngBase64.requireDecodableBitmap(
                label = "第 ${index + 1} 个手动展开位图",
                issues = issues
            )
            record.foldedCompositeBitmapPngBase64.requireDecodableBitmap(
                label = "第 ${index + 1} 个手动折叠合成位图",
                issues = issues
            )
        }
        return issues
    }

    private fun String?.requireDecodableBitmap(
        label: String,
        issues: MutableList<DraftValidationIssue>
    ) {
        if (isNullOrBlank()) return
        if (!isDecodablePngBitmap()) {
            issues += DraftValidationIssue("$label 无法解码")
        }
    }

    private fun String.isDecodablePngBitmap(): Boolean {
        return runCatching {
            val bytes = Base64.decode(this, Base64.DEFAULT)
            bytes.hasPngSignature() && toBitmapOrNull() != null
        }.getOrDefault(false)
    }

    private fun ByteArray.hasPngSignature(): Boolean {
        val pngSignature = byteArrayOf(
            0x89.toByte(),
            0x50,
            0x4E,
            0x47,
            0x0D,
            0x0A,
            0x1A,
            0x0A
        )
        return size >= pngSignature.size && pngSignature.indices.all { this[it] == pngSignature[it] }
    }

    private data class DraftValidationIssue(
        val message: String,
        val isFatal: Boolean = true
    )

    private fun JsonObject.hasDraftObject(): Boolean {
        val draftElement = get("draft") ?: return false
        return draftElement.isJsonObject
    }

    private fun needsNormalizedWrite(json: String): Boolean {
        val jsonObject = runCatching {
            JsonParser.parseString(json).takeIf { it.isJsonObject }?.asJsonObject
        }.getOrNull() ?: return false
        return !jsonObject.hasDraftObject() ||
            !jsonObject.has("schemaVersion") ||
            !jsonObject.has("source")
    }

    private fun JsonObject.enumOrNull(name: String): DraftSource? {
        return runCatching {
            DraftSource.valueOf(get(name)?.asString.orEmpty())
        }.getOrNull()
    }

    private fun JsonObject.stringOrNull(name: String): String? {
        return runCatching { get(name)?.asString }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    private fun JsonObject.intOrDefault(name: String, defaultValue: Int): Int {
        return runCatching { get(name)?.asInt }.getOrNull() ?: defaultValue
    }

    private fun JsonObject.longOrDefault(name: String, defaultValue: Long): Long {
        return runCatching { get(name)?.asLong }.getOrNull() ?: defaultValue
    }

    private fun isLikelyPersistentDraft(jsonObject: JsonObject): Boolean {
        return persistentDraftFields.any(jsonObject::has)
    }

    private fun draftFile(context: Context, draftId: String): File {
        val safeId = draftId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        return File(draftDirectory(context), "$safeId.json")
    }

    private fun draftDirectory(context: Context): File = File(context.filesDir, DRAFT_DIR)

    private fun defaultTitle(timestamp: Long): String {
        return "剪纸草稿 ${titleDateFormat.format(Date(timestamp))}"
    }

    private val persistentDraftFields = setOf(
        "version",
        "canvasWidth",
        "canvasHeight",
        "documentWidth",
        "documentHeight",
        "selectedShape",
        "selectedTool",
        "selectedEraserSize",
        "selectedPaperColor",
        "foldMode",
        "foldType",
        "selectedCanvasMode",
        "continuousFoldLayerCount",
        "isFolded",
        "mainPath",
        "sketchBitmapPngBase64",
        "preFoldPaperPath",
        "preFoldSketchBitmapPngBase64",
        "foldedBasePath",
        "foldedBaseSketchBitmapPngBase64",
        "manualFoldedPath",
        "manualUnfoldedPath",
        "manualUnfoldedSketchBitmapPngBase64",
        "manualCrease",
        "manualFoldedCompositeBitmapPngBase64",
        "manualFoldStack",
        "manualFoldActiveCount",
        "foldStateType"
    )
}
