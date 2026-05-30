package com.example.kpappercutting.ui.features.creation

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.draft.PathDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.UUID

class CustomPatternRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("custom_patterns", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val patternRoot = File(appContext.filesDir, "custom_patterns").apply { mkdirs() }

    fun loadForCurrentUser(): List<CustomPattern> {
        val json = prefs.getString(userKey(), null) ?: return emptyList()
        val type = object : TypeToken<List<StoredCustomPattern>>() {}.type
        return runCatching {
            gson.fromJson<List<StoredCustomPattern>>(json, type)
                .mapNotNull { stored ->
                    val path = stored.normalizedPath?.toPath() ?: return@mapNotNull null
                    CustomPattern(
                        id = stored.id,
                        displayName = stored.displayName,
                        uriString = stored.uriString,
                        thumbnailUriString = stored.thumbnailUriString,
                        normalizedPath = path
                    )
                }
        }.getOrElse { emptyList() }
    }

    fun saveForCurrentUser(pattern: CustomPattern): CustomPattern {
        val persistedPattern = pattern.copy(
            uriString = persistImageUri(pattern.uriString, pattern.id),
            thumbnailUriString = persistImageUri(pattern.thumbnailUriString, "${pattern.id}_thumb")
        )
        val stored = persistedPattern.toStored() ?: return persistedPattern
        val existing = loadStoredForCurrentUser()
            .filterNot { it.id == stored.id }
        saveStoredForCurrentUser(existing + stored)
        return persistedPattern
    }

    fun saveBitmapForCurrentUser(
        bitmap: Bitmap,
        pattern: CustomPattern
    ): CustomPattern {
        val imageUri = persistBitmap(bitmap, pattern.id)
        val persistedPattern = pattern.copy(
            uriString = imageUri,
            thumbnailUriString = imageUri
        )
        val stored = persistedPattern.toStored() ?: return persistedPattern
        val existing = loadStoredForCurrentUser()
            .filterNot { it.id == stored.id }
        saveStoredForCurrentUser(existing + stored)
        return persistedPattern
    }

    fun deleteForCurrentUser(patternId: String) {
        val remaining = loadStoredForCurrentUser().filterNot { it.id == patternId }
        saveStoredForCurrentUser(remaining)
        runCatching { File(patternRoot, "$patternId.png").delete() }
        runCatching { File(patternRoot, "${patternId}_thumb.png").delete() }
    }

    private fun loadStoredForCurrentUser(): List<StoredCustomPattern> {
        val json = prefs.getString(userKey(), null) ?: return emptyList()
        val type = object : TypeToken<List<StoredCustomPattern>>() {}.type
        return runCatching {
            gson.fromJson<List<StoredCustomPattern>>(json, type)
        }.getOrElse { emptyList() }
    }

    private fun saveStoredForCurrentUser(patterns: List<StoredCustomPattern>) {
        prefs.edit()
            .putString(userKey(), gson.toJson(patterns))
            .apply()
    }

    private fun persistImageUri(uriString: String, nameHint: String): String {
        val sourceUri = Uri.parse(uriString)
        val file = File(patternRoot, "$nameHint.png")
        return runCatching {
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return uriString
            Uri.fromFile(file).toString()
        }.getOrElse { uriString }
    }

    private fun persistBitmap(bitmap: Bitmap, nameHint: String): String {
        val file = File(patternRoot, "$nameHint.png")
        file.outputStream().use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IllegalStateException("图案图片保存失败")
            }
        }
        return Uri.fromFile(file).toString()
    }

    private fun userKey(): String {
        val userId = UserSession.currentUser?.id?.toString() ?: "guest"
        return "patterns_user_$userId"
    }

    private fun CustomPattern.toStored(): StoredCustomPattern? {
        val pathDto = PathDto.fromPath(normalizedPath) ?: return null
        return StoredCustomPattern(
            id = id.ifBlank { UUID.randomUUID().toString() },
            displayName = displayName,
            uriString = uriString,
            thumbnailUriString = thumbnailUriString,
            normalizedPath = pathDto,
            createdAt = System.currentTimeMillis()
        )
    }

    private data class StoredCustomPattern(
        val id: String,
        val displayName: String,
        val uriString: String,
        val thumbnailUriString: String,
        val normalizedPath: PathDto?,
        val createdAt: Long
    )
}
