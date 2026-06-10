package com.example.kpappercutting.ui.features.creation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.kpappercutting.data.network.ApiService
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID

enum class AiImageGenerationMode {
    TEXT_TO_IMAGE,
    IMAGE_TO_IMAGE
}

enum class AiPaperCutTechnique(
    val serverValue: String,
    val displayName: String
) {
    YANG_CARVING("YANG_CARVING", "阳剪"),
    YIN_CUT("YIN_CUT", "阴剪");

    companion object {
        fun fromServerValue(value: String?, index: Int): AiPaperCutTechnique {
            return entries.firstOrNull { it.serverValue == value }
                ?: if (index == 1) YIN_CUT else YANG_CARVING
        }
    }
}

data class AiImageGenerationRequest(
    val prompt: String,
    val referenceImageUri: Uri?
) {
    val mode: AiImageGenerationMode
        get() = if (referenceImageUri == null) {
            AiImageGenerationMode.TEXT_TO_IMAGE
        } else {
            AiImageGenerationMode.IMAGE_TO_IMAGE
        }

    val count: Int
        get() = 2
}

data class GeneratedAiImage(
    val bitmap: Bitmap,
    val cacheUriString: String,
    val technique: AiPaperCutTechnique
)

class AiImageGenerationRepository(
    private val context: Context,
    private val apiService: ApiService = ApiService.create()
) {
    suspend fun generate(request: AiImageGenerationRequest): Result<List<GeneratedAiImage>> {
        return runCatching {
            val promptPart = request.prompt.toRequestBody("text/plain".toMediaTypeOrNull())
            val modePart = request.mode.name.toRequestBody("text/plain".toMediaTypeOrNull())
            val countPart = request.count.toString().toRequestBody("text/plain".toMediaTypeOrNull())
            val imagePart = request.referenceImageUri?.let(::buildImagePart)

            val response = apiService.generateAiImages(
                prompt = promptPart,
                mode = modePart,
                count = countPart,
                referenceImage = imagePart
            )
            if (!response.isSuccessful) {
                val message = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    ?: "AI 生图请求失败"
                error(message)
            }

            val body = response.body() ?: error("AI 生图响应为空")
            if (body.images.isEmpty()) error("AI 没有返回图片")
            body.images.mapIndexed { index, image ->
                val bitmap = decodeBase64Bitmap(image.b64Json)
                GeneratedAiImage(
                    bitmap = bitmap,
                    cacheUriString = saveBitmapToCache(bitmap).toString(),
                    technique = AiPaperCutTechnique.fromServerValue(image.technique, index)
                )
            }
        }
    }

    private fun buildImagePart(uri: Uri): MultipartBody.Part {
        val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        val extension = when {
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            else -> "jpg"
        }
        val file = File(context.cacheDir, "ai_reference_${UUID.randomUUID()}.$extension")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("无法读取参考图片")

        val requestFile = file.asRequestBody(mimeType.toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("referenceImage", file.name, requestFile)
    }

    private fun decodeBase64Bitmap(b64Json: String): Bitmap {
        val bytes = Base64.decode(b64Json, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: error("AI 图片解码失败")
    }

    private fun saveBitmapToCache(bitmap: Bitmap): Uri {
        val file = File(context.cacheDir, "ai_generated_${UUID.randomUUID()}.png")
        file.outputStream().use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                error("AI 图片缓存失败")
            }
        }
        return Uri.fromFile(file)
    }
}

