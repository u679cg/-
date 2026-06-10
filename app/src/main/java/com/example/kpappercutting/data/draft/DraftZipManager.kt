package com.example.kpappercutting.data.draft

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class DraftZipManager(
    private val gson: Gson = Gson()
) {
    fun writeDraft(
        draftFile: File,
        thumbnailFile: File,
        manifest: DraftManifest,
        state: PaperDraftStateDto,
        thumbnail: Bitmap?
    ) {
        draftFile.parentFile?.mkdirs()
        thumbnailFile.parentFile?.mkdirs()
        val thumbnailBitmap = thumbnail?.asArgb8888()
            ?: state.sketchBitmap?.asArgb8888()
            ?: emptyBitmap(state.canvasWidth, state.canvasHeight)

        FileOutputStream(thumbnailFile).use { output ->
            thumbnailBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }

        ZipOutputStream(BufferedOutputStream(FileOutputStream(draftFile))).use { zip ->
            zip.writeJson(MANIFEST_JSON, manifest)
            zip.writeJson(MAIN_PATH_JSON, state.mainPath)
            zip.writeJson(PRE_FOLD_PATH_JSON, state.preFoldPaperPath ?: PathDto())
            zip.writeJson(FOLDED_BASE_PATH_JSON, state.foldedBasePath ?: PathDto())
            zip.writeJson(
                MANUAL_FOLD_STACK_JSON,
                ManualFoldStackArchive(
                    manualFoldedPath = state.manualFoldedPath,
                    manualUnfoldedPath = state.manualUnfoldedPath,
                    manualUnfoldedSketchFile = MANUAL_UNFOLDED_SKETCH_PNG,
                    records = state.manualFoldStack.mapIndexed { index, record ->
                        ManualCreaseFoldRecordArchive(
                            foldedPath = record.foldedPath,
                            unfoldedPath = record.unfoldedPath,
                            crease = record.crease,
                            direction = record.direction,
                            unfoldedSketchFile = manualStackSketchName(index),
                            foldedSketchFile = manualStackFoldedSketchName(index)
                        )
                    }
                )
            )
            zip.writeBitmap(SKETCH_PNG, state.sketchBitmap ?: emptyBitmap(state.canvasWidth, state.canvasHeight))
            zip.writeBitmap(
                PRE_FOLD_SKETCH_PNG,
                state.preFoldSketchBitmap ?: emptyBitmap(state.canvasWidth, state.canvasHeight)
            )
            zip.writeBitmap(
                FOLDED_BASE_SKETCH_PNG,
                state.foldedBaseSketchBitmap ?: emptyBitmap(state.canvasWidth, state.canvasHeight)
            )
            zip.writeBitmap(
                MANUAL_UNFOLDED_SKETCH_PNG,
                state.manualUnfoldedSketchBitmap ?: emptyBitmap(state.canvasWidth, state.canvasHeight)
            )
            state.manualFoldStack.forEachIndexed { index, record ->
                zip.writeBitmap(
                    manualStackSketchName(index),
                    record.unfoldedSketchBitmap ?: emptyBitmap(state.canvasWidth, state.canvasHeight)
                )
                zip.writeBitmap(
                    manualStackFoldedSketchName(index),
                    record.foldedSketchBitmap ?: emptyBitmap(state.canvasWidth, state.canvasHeight)
                )
            }
            zip.writeBitmap(THUMBNAIL_PNG, thumbnailBitmap)
        }
    }

    fun readDraft(draftFile: File): PaperDraftStateDto {
        ZipFile(draftFile).use { zip ->
            val manifest = zip.readJson<DraftManifest>(MANIFEST_JSON)
            val mainPath = zip.readJson<PathDto>(MAIN_PATH_JSON)
            val preFoldPath = zip.readJson<PathDto>(PRE_FOLD_PATH_JSON).takeIf { it.points.isNotEmpty() }
            val foldedBasePath = zip.readJson<PathDto>(FOLDED_BASE_PATH_JSON).takeIf { it.points.isNotEmpty() }
            val manualArchive = zip.readJson<ManualFoldStackArchive>(MANUAL_FOLD_STACK_JSON)
            return PaperDraftStateDto(
                canvasWidth = manifest.canvasWidth,
                canvasHeight = manifest.canvasHeight,
                selectedShape = manifest.selectedShape,
                selectedPaperColor = manifest.selectedPaperColor,
                foldMode = manifest.foldMode,
                selectedCanvasMode = manifest.selectedCanvasMode,
                isFolded = manifest.isFolded,
                transformValues = manifest.transformValues,
                mainPath = mainPath,
                sketchBitmap = zip.readBitmap(SKETCH_PNG),
                preFoldPaperPath = preFoldPath,
                preFoldSketchBitmap = zip.readBitmap(PRE_FOLD_SKETCH_PNG),
                foldedBasePath = foldedBasePath,
                foldedBaseSketchBitmap = zip.readBitmap(FOLDED_BASE_SKETCH_PNG),
                manualFoldedPath = manualArchive.manualFoldedPath,
                manualUnfoldedPath = manualArchive.manualUnfoldedPath,
                manualUnfoldedSketchBitmap = manualArchive.manualUnfoldedSketchFile?.let { zip.readBitmap(it) },
                manualCrease = manifest.manualCrease,
                manualFoldStack = manualArchive.records.map { record ->
                    ManualCreaseFoldRecordDto(
                        foldedPath = record.foldedPath,
                        unfoldedPath = record.unfoldedPath,
                        unfoldedSketchBitmap = record.unfoldedSketchFile?.let { zip.readBitmap(it) },
                        foldedSketchBitmap = record.foldedSketchFile?.let { zip.readBitmap(it) },
                        crease = record.crease,
                        direction = record.direction
                    )
                },
                manualFoldActiveCount = manifest.manualFoldActiveCount,
                usesExpandedFoldSnapshot = manifest.usesExpandedFoldSnapshot
            )
        }
    }

    private inline fun <reified T> ZipFile.readJson(entryName: String): T {
        val entry = requireNotNull(getEntry(entryName)) {
            "Draft archive is missing $entryName"
        }
        return getInputStream(entry).use { input ->
            val json = input.bufferedReader().use { it.readText() }
            gson.fromJson(json, object : TypeToken<T>() {}.type)
        }
    }

    private fun ZipFile.readBitmap(entryName: String): Bitmap? {
        val entry = getEntry(entryName) ?: return null
        return getInputStream(entry).use(BitmapFactory::decodeStream)?.asArgb8888()
    }

    private fun ZipOutputStream.writeJson(entryName: String, value: Any) {
        putNextEntry(ZipEntry(entryName))
        write(gson.toJson(value).toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun ZipOutputStream.writeBitmap(entryName: String, bitmap: Bitmap) {
        putNextEntry(ZipEntry(entryName))
        bitmap.asArgb8888().compress(Bitmap.CompressFormat.PNG, 100, this)
        closeEntry()
    }

    private fun Bitmap.asArgb8888(): Bitmap {
        return if (config == Bitmap.Config.ARGB_8888) {
            this
        } else {
            copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    private fun emptyBitmap(width: Int, height: Int): Bitmap {
        return Bitmap.createBitmap(
            width.coerceAtLeast(1),
            height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
    }

    private data class ManualFoldStackArchive(
        val manualFoldedPath: PathDto?,
        val manualUnfoldedPath: PathDto?,
        val manualUnfoldedSketchFile: String?,
        val records: List<ManualCreaseFoldRecordArchive>
    )

    private data class ManualCreaseFoldRecordArchive(
        val foldedPath: PathDto,
        val unfoldedPath: PathDto,
        val crease: FoldCreaseDto,
        val direction: com.example.kpappercutting.ui.features.creation.FoldDirection,
        val unfoldedSketchFile: String?,
        val foldedSketchFile: String? = null
    )

    companion object {
        const val MANIFEST_JSON = "manifest.json"
        const val MAIN_PATH_JSON = "main_path.json"
        const val PRE_FOLD_PATH_JSON = "pre_fold_path.json"
        const val FOLDED_BASE_PATH_JSON = "folded_base_path.json"
        const val MANUAL_FOLD_STACK_JSON = "manual_fold_stack.json"
        const val SKETCH_PNG = "sketch.png"
        const val PRE_FOLD_SKETCH_PNG = "pre_fold_sketch.png"
        const val FOLDED_BASE_SKETCH_PNG = "folded_base_sketch.png"
        const val MANUAL_UNFOLDED_SKETCH_PNG = "manual_unfolded_sketch.png"
        const val THUMBNAIL_PNG = "thumbnail.png"

        private fun manualStackSketchName(index: Int): String {
            return "manual_fold_stack_sketch_$index.png"
        }

        private fun manualStackFoldedSketchName(index: Int): String {
            return "manual_fold_stack_folded_sketch_$index.png"
        }
    }
}
