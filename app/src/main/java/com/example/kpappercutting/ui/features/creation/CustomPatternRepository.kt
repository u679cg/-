package com.example.kpappercutting.ui.features.creation

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.kpappercutting.data.SecureKeyValueStore
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.draft.PathDto
import com.example.kpappercutting.data.model.RemoteCustomPatternDto
import com.example.kpappercutting.data.network.ApiService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID

class CustomPatternRepository(
    context: Context,
    private val apiService: ApiService = ApiService.create()
) {
    private val appContext = context.applicationContext
    private val securePrefs = SecureKeyValueStore(appContext, "secure_custom_patterns")
    private val legacyPrefs = appContext.getSharedPreferences("custom_patterns", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val patternRoot = File(appContext.filesDir, "custom_patterns").apply { mkdirs() }

    suspend fun loadForCurrentUser(): List<CustomPattern> {
        val localPatterns = loadLocalPatterns()
        if (localPatterns.isNotEmpty()) {
            return localPatterns
        }
        return refreshFromRemoteForCurrentUser(force = true) ?: localPatterns
    }

    suspend fun refreshFromRemoteForCurrentUser(force: Boolean = false): List<CustomPattern>? {
        if (!force && !isRemoteRefreshDue()) return null
        val userId = UserSession.currentUser?.id
        if (userId != null) {
            val remotePatterns = loadRemotePatterns(userId)
            if (remotePatterns != null) {
                saveStoredForCurrentUser(remotePatterns.mapNotNull { it.toStored() })
                markRemoteRefreshNow()
                return remotePatterns
            }
        }
        return null
    }

    fun loadLocalPatterns(): List<CustomPattern> {
        val json = readStoredJson() ?: return emptyList()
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

    suspend fun saveForCurrentUser(pattern: CustomPattern): CustomPattern {
        val persistedPattern = pattern.copy(
            uriString = persistImageUri(pattern.uriString, pattern.id),
            thumbnailUriString = persistImageUri(pattern.thumbnailUriString, "${pattern.id}_thumb")
        )
        return saveLocalAndRemote(persistedPattern)
    }

    suspend fun saveBitmapForCurrentUser(
        bitmap: Bitmap,
        pattern: CustomPattern
    ): CustomPattern {
        val imageUri = persistBitmap(bitmap, pattern.id)
        val persistedPattern = pattern.copy(
            uriString = imageUri,
            thumbnailUriString = imageUri
        )
        return saveLocalAndRemote(persistedPattern, imageOverrideUriString = imageUri)
    }

    suspend fun deleteForCurrentUser(patternId: String) {
        UserSession.currentUser?.id?.let { userId ->
            runCatching { apiService.deleteCustomPattern(patternId, userId) }
        }
        val remaining = loadStoredForCurrentUser().filterNot { it.id == patternId }
        saveStoredForCurrentUser(remaining)
        markRemoteRefreshNow()
        runCatching { File(patternRoot, "$patternId.png").delete() }
        runCatching { File(patternRoot, "${patternId}_thumb.png").delete() }
    }

    private suspend fun saveLocalAndRemote(
        persistedPattern: CustomPattern,
        imageOverrideUriString: String? = null
    ): CustomPattern {
        val stored = persistedPattern.toStored() ?: return persistedPattern
        val existing = loadStoredForCurrentUser()
            .filterNot { it.id == stored.id }
        saveStoredForCurrentUser(existing + stored)

        val userId = UserSession.currentUser?.id ?: return persistedPattern
        val remotePattern = uploadRemotePattern(
            userId = userId,
            pattern = persistedPattern,
            imageUriString = imageOverrideUriString ?: persistedPattern.uriString
        ) ?: return persistedPattern
        val remoteStored = remotePattern.toStored() ?: return remotePattern
        saveStoredForCurrentUser(
            loadStoredForCurrentUser()
                .filterNot { it.id == remoteStored.id } + remoteStored
        )
        markRemoteRefreshNow()
        return remotePattern
    }

    private suspend fun loadRemotePatterns(userId: Long): List<CustomPattern>? {
        return runCatching {
            val response = apiService.listCustomPatterns(userId)
            if (!response.isSuccessful) return null
            response.body()?.mapNotNull { it.toCustomPattern() }
        }.getOrNull()
    }

    private suspend fun uploadRemotePattern(
        userId: Long,
        pattern: CustomPattern,
        imageUriString: String
    ): CustomPattern? {
        val pathDto = PathDto.fromPath(pattern.normalizedPath) ?: return null
        return runCatching {
            val response = apiService.saveCustomPattern(
                userId = userId,
                patternId = pattern.id.toRequestBody("text/plain".toMediaTypeOrNull()),
                displayName = pattern.displayName.toRequestBody("text/plain".toMediaTypeOrNull()),
                normalizedPathJson = gson.toJson(pathDto).toRequestBody("text/plain".toMediaTypeOrNull()),
                image = buildImagePart(imageUriString)
            )
            if (!response.isSuccessful) return null
            response.body()?.toCustomPattern()
        }.getOrNull()
    }

    private fun loadStoredForCurrentUser(): List<StoredCustomPattern> {
        val json = readStoredJson() ?: return emptyList()
        val type = object : TypeToken<List<StoredCustomPattern>>() {}.type
        return runCatching {
            gson.fromJson<List<StoredCustomPattern>>(json, type)
        }.getOrElse { emptyList() }
    }

    private fun saveStoredForCurrentUser(patterns: List<StoredCustomPattern>) {
        val key = userKey()
        securePrefs.putString(key, gson.toJson(patterns))
        legacyPrefs.edit().remove(key).apply()
    }

    private fun readStoredJson(): String? {
        val key = userKey()
        securePrefs.getString(key)?.let { return it }
        val legacyJson = legacyPrefs.getString(key, null) ?: return null
        securePrefs.putString(key, legacyJson)
        legacyPrefs.edit().remove(key).apply()
        return legacyJson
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

    private fun buildImagePart(uriString: String): MultipartBody.Part? {
        val uri = Uri.parse(uriString)
        val mimeType = appContext.contentResolver.getType(uri) ?: "image/png"
        val extension = when {
            mimeType.contains("webp") -> "webp"
            mimeType.contains("jpeg") || mimeType.contains("jpg") -> "jpg"
            else -> "png"
        }
        val sourceFile = if (uri.scheme == "file") {
            File(requireNotNull(uri.path))
        } else {
            val file = File(patternRoot, "upload_${UUID.randomUUID()}.$extension")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            file
        }
        if (!sourceFile.exists()) return null
        return MultipartBody.Part.createFormData(
            name = "image",
            filename = sourceFile.name,
            body = sourceFile.asRequestBody(mimeType.toMediaTypeOrNull())
        )
    }

    private fun userKey(): String {
        val userId = UserSession.currentUser?.id?.toString() ?: "guest"
        return "patterns_user_$userId"
    }

    private fun refreshTimestampKey(): String {
        return "${userKey()}_last_remote_refresh"
    }

    private fun isRemoteRefreshDue(): Boolean {
        val lastRefresh = securePrefs.getString(refreshTimestampKey())?.toLongOrNull() ?: return true
        return System.currentTimeMillis() - lastRefresh >= REMOTE_REFRESH_INTERVAL_MS
    }

    private fun markRemoteRefreshNow() {
        securePrefs.putString(refreshTimestampKey(), System.currentTimeMillis().toString())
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

    private fun RemoteCustomPatternDto.toCustomPattern(): CustomPattern? {
        val pathDto = runCatching {
            gson.fromJson(normalizedPathJson, PathDto::class.java)
        }.getOrNull() ?: return null
        val image = ApiService.getFullImageUrl(imageUrl) ?: imageUrl
        val thumbnail = ApiService.getFullImageUrl(thumbnailUrl) ?: image
        return CustomPattern(
            id = patternId,
            displayName = displayName,
            uriString = image,
            thumbnailUriString = thumbnail,
            normalizedPath = pathDto.toPath()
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

    companion object {
        private const val REMOTE_REFRESH_INTERVAL_MS = 10L * 60L * 1000L
    }
}
