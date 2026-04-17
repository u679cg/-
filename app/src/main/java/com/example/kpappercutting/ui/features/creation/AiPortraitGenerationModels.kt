package com.example.kpappercutting.ui.features.creation

import android.graphics.Bitmap
import android.net.Uri

enum class AiPortraitStylePreset(
    val label: String,
    val promptHint: String
) {
    PAPER_CUT(
        label = "剪纸海报",
        promptHint = "红白双色，中国剪纸海报风格，脸部与衬衫留白，保留关键五官与发丝结构。"
    ),
    CLEAN_STENCIL(
        label = "块面海报",
        promptHint = "高对比大块面，背景干净，减少碎细节，适合作为剪纸参考。"
    )
}

data class AiPortraitGenerationRequest(
    val referenceImageUri: Uri,
    val prompt: String,
    val stylePreset: AiPortraitStylePreset,
    val strength: Float
)

data class AiUploadedReference(
    val uploadId: String,
    val fileName: String,
    val mimeType: String,
    val localCacheUri: Uri
)

data class AiPortraitPreviewResult(
    val previewBitmap: Bitmap,
    val upload: AiUploadedReference,
    val requestEcho: AiPortraitGenerationRequest,
    val usedStub: Boolean,
    val statusMessage: String
)
