package com.example.kpappercutting.data.network

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object MediaResourceCache {
    private const val MAX_VIDEO_CACHE_BYTES = 500L * 1024L * 1024L
    private val downloadLocks = ConcurrentHashMap<String, Any>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    suspend fun resolveVideoUri(context: Context, url: String): Uri {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return Uri.parse(url)
        }
        val file = videoCacheFile(context, url)
        if (file.length() > 0L) {
            file.setLastModified(System.currentTimeMillis())
            return Uri.fromFile(file)
        }

        return withContext(Dispatchers.IO) {
            val lock = downloadLocks.getOrPut(url) { Any() }
            synchronized(lock) {
                if (file.length() <= 0L) {
                    downloadToFile(url, file)
                    trimVideoCache(file.parentFile)
                }
                file.setLastModified(System.currentTimeMillis())
                Uri.fromFile(file)
            }
        }
    }

    private fun videoCacheFile(context: Context, url: String): File {
        val directory = File(context.cacheDir, "media/video-cache").apply { mkdirs() }
        return File(directory, "${url.sha256()}.${url.videoExtension()}")
    }

    private fun downloadToFile(url: String, target: File) {
        val tempFile = File(target.parentFile, "${target.name}.download")
        tempFile.delete()
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Failed to cache video: HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty video response body")
            tempFile.outputStream().use { output ->
                body.byteStream().use { input ->
                    input.copyTo(output)
                }
            }
        }
        if (target.exists()) target.delete()
        tempFile.renameTo(target)
    }

    private fun trimVideoCache(directory: File?) {
        val files = directory
            ?.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".download") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        var totalBytes = files.sumOf { it.length() }
        files.asReversed().forEach { file ->
            if (totalBytes <= MAX_VIDEO_CACHE_BYTES) return
            val length = file.length()
            if (file.delete()) {
                totalBytes -= length
            }
        }
    }

    private fun String.videoExtension(): String {
        val cleanPath = substringBefore('?').substringBefore('#')
        val extension = cleanPath.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase()
            .filter { it.isLetterOrDigit() }
        return extension.takeIf { it in setOf("mp4", "m4v", "mov", "webm", "3gp") } ?: "mp4"
    }

    private fun String.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
