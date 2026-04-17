package com.example.kpappercutting.ui.features.creation

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

interface AiPortraitGenerationRepository {
    suspend fun generatePreview(request: AiPortraitGenerationRequest): Result<AiPortraitPreviewResult>
}

class StubAiPortraitGenerationRepository(
    private val context: Context
) : AiPortraitGenerationRepository {

    override suspend fun generatePreview(
        request: AiPortraitGenerationRequest
    ): Result<AiPortraitPreviewResult> {
        return runCatching {
            val upload = uploadReferenceImage(request.referenceImageUri)
            delay(650)
            val previewBitmap = decodeBitmap(context.contentResolver, upload.localCacheUri)
            AiPortraitPreviewResult(
                previewBitmap = previewBitmap,
                upload = upload,
                requestEcho = request,
                usedStub = true,
                statusMessage = "当前为客户端调试链路，已完成选图、上传、生成请求与结果回填流程，待接入真实 AI 服务。"
            )
        }
    }

    private fun uploadReferenceImage(uri: Uri): AiUploadedReference {
        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
        val extension = when {
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            else -> "jpg"
        }
        val uploadId = UUID.randomUUID().toString()
        val outputFile = File(context.cacheDir, "ai_upload_$uploadId.$extension")
        contentResolver.openInputStream(uri)?.use { input ->
            outputFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("无法读取参考图片。")
        return AiUploadedReference(
            uploadId = uploadId,
            fileName = outputFile.name,
            mimeType = mimeType,
            localCacheUri = Uri.fromFile(outputFile)
        )
    }

    private fun decodeBitmap(
        contentResolver: ContentResolver,
        uri: Uri
    ): Bitmap {
        val source = ImageDecoder.createSource(contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
}
