package com.example.kpappercutting

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Path
import android.graphics.PathMeasure
import com.example.kpappercutting.ui.features.creation.CreationDraftFile
import com.example.kpappercutting.ui.features.creation.CreationDraftJson
import com.example.kpappercutting.ui.features.creation.CreationDraftStore
import com.example.kpappercutting.ui.features.creation.DraftSource
import com.example.kpappercutting.ui.features.creation.DraftLoadResult
import com.example.kpappercutting.ui.features.creation.FoldMode
import com.example.kpappercutting.ui.features.creation.FoldCanvasRegistry
import com.example.kpappercutting.ui.features.creation.PersistentContour
import com.example.kpappercutting.ui.features.creation.PersistentCreationDraft
import com.example.kpappercutting.ui.features.creation.PersistentFoldStateType
import com.example.kpappercutting.ui.features.creation.PersistentManualCreaseFoldRecord
import com.example.kpappercutting.ui.features.creation.PersistentPath
import com.example.kpappercutting.ui.features.creation.PersistentPoint
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine
import com.example.kpappercutting.ui.features.creation.toBitmapOrNull
import com.example.kpappercutting.ui.features.creation.toPngBase64
import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PaperCutEngineDraftRestoreTest {
    @Test
    fun expandedSixPartDraftRestoresAsFullPaper() {
        val engine = PaperCutEngine().apply {
            attachSize(1000, 1000)
        }

        val draft = requireNotNull(engine.exportPersistentDraft())
        assertFalse(draft.isFolded)
        assertNull(draft.preFoldPaperPath)
        assertNull(draft.foldedBasePath)

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(draft)
        }
        val restoredDraft = requireNotNull(restored.exportPersistentDraft())

        assertFalse(restoredDraft.isFolded)
        assertNull(restoredDraft.preFoldPaperPath)
        assertNull(restoredDraft.foldedBasePath)
        assertTrue(restoredDraft.mainPath.boundsWidth() > 800f)
        assertTrue(restoredDraft.mainPath.boundsHeight() > 800f)
    }

    @Test
    fun exportedDraftStoresDocumentSizeFromCurrentCanvas() {
        val draft = PaperCutEngine().run {
            attachSize(900, 700)
            requireNotNull(exportPersistentDraft())
        }

        assertEquals(900, draft.canvasWidth)
        assertEquals(700, draft.canvasHeight)
        assertEquals(900, draft.documentWidth)
        assertEquals(700, draft.documentHeight)
    }

    @Test
    fun restoreDraftUsesDocumentSizeAndFallsBackToLegacyCanvasSize() {
        val sourceDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            requireNotNull(exportPersistentDraft())
        }
        val migratedDraft = sourceDraft.copy(
            canvasWidth = 360,
            canvasHeight = 640,
            documentWidth = 1000,
            documentHeight = 1000
        )
        val restoredMigratedDraft = PaperCutEngine().run {
            restorePersistentDraft(migratedDraft)
            requireNotNull(exportPersistentDraft())
        }

        assertEquals(1000, restoredMigratedDraft.canvasWidth)
        assertEquals(1000, restoredMigratedDraft.canvasHeight)
        assertEquals(1000, restoredMigratedDraft.documentWidth)
        assertEquals(1000, restoredMigratedDraft.documentHeight)

        val legacyDraft = sourceDraft.copy(
            canvasWidth = 800,
            canvasHeight = 600,
            documentWidth = null,
            documentHeight = null
        )
        val restoredLegacyDraft = PaperCutEngine().run {
            restorePersistentDraft(legacyDraft)
            requireNotNull(exportPersistentDraft())
        }

        assertEquals(800, restoredLegacyDraft.canvasWidth)
        assertEquals(600, restoredLegacyDraft.canvasHeight)
        assertEquals(800, restoredLegacyDraft.documentWidth)
        assertEquals(600, restoredLegacyDraft.documentHeight)
    }

    @Test
    fun foldedSixPartDraftRestoresAndExpandsBackToFullPaper() {
        val engine = PaperCutEngine().apply {
            attachSize(1000, 1000)
            toggleFold()
        }

        val foldedDraft = requireNotNull(engine.exportPersistentDraft())
        assertTrue(foldedDraft.isFolded)
        assertNotNull(foldedDraft.preFoldPaperPath)
        assertNotNull(foldedDraft.foldedBasePath)
        assertTrue(foldedDraft.mainPath.boundsWidth() < foldedDraft.preFoldPaperPath!!.boundsWidth())

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(foldedDraft)
        }
        val restoredFoldedDraft = requireNotNull(restored.exportPersistentDraft())
        assertTrue(restoredFoldedDraft.isFolded)
        assertNotNull(restoredFoldedDraft.preFoldPaperPath)
        assertNotNull(restoredFoldedDraft.foldedBasePath)

        restored.toggleFold()
        val expandedDraft = requireNotNull(restored.exportPersistentDraft())
        assertFalse(expandedDraft.isFolded)
        assertNull(expandedDraft.preFoldPaperPath)
        assertNull(expandedDraft.foldedBasePath)
        assertTrue(expandedDraft.mainPath.boundsWidth() > 800f)
        assertTrue(expandedDraft.mainPath.boundsHeight() > 800f)
    }

    @Test
    fun sharedFoldedDraftPreservesEditableFoldState() {
        val sharedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            applyPatternCut(
                Path().apply {
                    addCircle(500f, 105f, 34f, Path.Direction.CW)
                }
            )
            requireNotNull(exportPersistentDraft())
        }

        assertTrue(sharedDraft.isFolded)
        assertNotNull(sharedDraft.preFoldPaperPath)
        assertNotNull(sharedDraft.foldedBasePath)
        assertTrue(sharedDraft.mainPath.boundsWidth() < sharedDraft.preFoldPaperPath!!.boundsWidth())

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(sharedDraft)
        }
        val openedDraft = requireNotNull(restored.exportPersistentDraft())
        assertTrue(openedDraft.isFolded)
        assertNotNull(openedDraft.preFoldPaperPath)
        assertNotNull(openedDraft.foldedBasePath)
        assertTrue(openedDraft.mainPath.boundsWidth() < openedDraft.preFoldPaperPath!!.boundsWidth())

        restored.toggleFold()
        val expandedDraft = requireNotNull(restored.exportPersistentDraft())
        assertFalse(expandedDraft.isFolded)
        assertNull(expandedDraft.preFoldPaperPath)
        assertNull(expandedDraft.foldedBasePath)
        assertTrue(expandedDraft.mainPath.boundsWidth() > 800f)
        assertTrue(expandedDraft.mainPath.boundsHeight() > 800f)
    }

    @Test
    fun foldedDraftRestoreNormalizesLegacyFullFoldedBasePath() {
        val foldedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            applyPatternCut(
                Path().apply {
                    addCircle(500f, 260f, 36f, Path.Direction.CW)
                }
            )
            toggleFold()
            requireNotNull(exportPersistentDraft())
        }
        val legacyFullFoldedBasePath = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            requireNotNull(exportPersistentDraft()).foldedBasePath
        }
        val legacyDraft = foldedDraft.copy(foldedBasePath = legacyFullFoldedBasePath)

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(legacyDraft)
        }
        val restoredDraft = requireNotNull(restored.exportPersistentDraft())
        val restoredFoldedBasePath = requireNotNull(restoredDraft.foldedBasePath)

        assertTrue(restoredDraft.isFolded)
        assertPersistentPathsEquivalent(requireNotNull(foldedDraft.foldedBasePath), restoredFoldedBasePath)
        assertPersistentPathsEquivalent(foldedDraft.mainPath, restoredDraft.mainPath)

        restored.toggleFold()
        val expandedDraft = requireNotNull(restored.exportPersistentDraft())
        assertFalse(expandedDraft.isFolded)
        assertPersistentPathsEquivalent(requireNotNull(restoredDraft.preFoldPaperPath), expandedDraft.mainPath)

        repeat(10) {
            restored.toggleFold()
            assertPersistentPathsEquivalent(restoredDraft.mainPath, requireNotNull(restored.exportPersistentDraft()).mainPath)
            restored.toggleFold()
            assertPersistentPathsEquivalent(expandedDraft.mainPath, requireNotNull(restored.exportPersistentDraft()).mainPath)
        }
    }

    @Test
    fun foldedDraftRestoreDoesNotRepeatPreFoldCutsAfterNewFoldedCut() {
        val foldedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            applyPatternCut(
                Path().apply {
                    addCircle(500f, 260f, 36f, Path.Direction.CW)
                }
            )
            toggleFold()
            requireNotNull(exportPersistentDraft())
        }
        val legacyFullFoldedBasePath = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            requireNotNull(exportPersistentDraft()).foldedBasePath
        }
        val restored = PaperCutEngine().apply {
            restorePersistentDraft(foldedDraft.copy(foldedBasePath = legacyFullFoldedBasePath))
            applyPatternCut(
                Path().apply {
                    addCircle(500f, 145f, 28f, Path.Direction.CW)
                }
            )
        }

        restored.toggleFold()
        val expandedAfterFoldedCut = requireNotNull(restored.exportPersistentDraft()).mainPath
        assertFalse(persistentPathsEquivalent(requireNotNull(foldedDraft.preFoldPaperPath), expandedAfterFoldedCut))

        repeat(10) {
            restored.toggleFold()
            restored.toggleFold()
            assertPersistentPathsEquivalent(expandedAfterFoldedCut, requireNotNull(restored.exportPersistentDraft()).mainPath)
        }
    }

    @Test
    fun continuousHalfFoldLegacyDraftRestoreIsStableAcrossToggleCycles() {
        val foldedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            setFoldCanvasSpec(FoldCanvasRegistry.getContinuousHalfFoldSpec(4))
            applyPatternCut(
                Path().apply {
                    addCircle(500f, 260f, 36f, Path.Direction.CW)
                }
            )
            toggleFold()
            requireNotNull(exportPersistentDraft())
        }
        val legacyFullFoldedBasePath = PaperCutEngine().run {
            attachSize(1000, 1000)
            setFoldCanvasSpec(FoldCanvasRegistry.getContinuousHalfFoldSpec(4))
            toggleFold()
            requireNotNull(exportPersistentDraft()).foldedBasePath
        }
        val restored = PaperCutEngine().apply {
            restorePersistentDraft(foldedDraft.copy(foldedBasePath = legacyFullFoldedBasePath))
        }
        val restoredDraft = requireNotNull(restored.exportPersistentDraft())

        assertPersistentPathsEquivalent(requireNotNull(foldedDraft.foldedBasePath), requireNotNull(restoredDraft.foldedBasePath))

        restored.toggleFold()
        val expandedDraft = requireNotNull(restored.exportPersistentDraft())
        assertPersistentPathsEquivalent(requireNotNull(restoredDraft.preFoldPaperPath), expandedDraft.mainPath)

        repeat(10) {
            restored.toggleFold()
            assertPersistentPathsEquivalent(restoredDraft.mainPath, requireNotNull(restored.exportPersistentDraft()).mainPath)
            restored.toggleFold()
            assertPersistentPathsEquivalent(expandedDraft.mainPath, requireNotNull(restored.exportPersistentDraft()).mainPath)
        }
    }

    @Test
    fun foldedDraftWithMissingFoldArtifactsRestoresCompatibilityFallbacks() {
        val foldedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            requireNotNull(exportPersistentDraft())
        }
        val missingArtifactsDraft = foldedDraft.copy(
            preFoldPaperPath = null,
            preFoldSketchBitmapPngBase64 = null,
            foldedBasePath = null,
            foldedBaseSketchBitmapPngBase64 = null
        )

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(missingArtifactsDraft)
        }
        val restoredDraft = requireNotNull(restored.exportPersistentDraft())
        val restoredPreFoldPaperPath = requireNotNull(restoredDraft.preFoldPaperPath)
        val restoredFoldedBasePath = requireNotNull(restoredDraft.foldedBasePath)

        assertTrue(restoredDraft.isFolded)
        assertTrue(restoredPreFoldPaperPath.pointCount > 0)
        assertTrue(restoredFoldedBasePath.pointCount > 0)
        assertTrue(restoredPreFoldPaperPath.boundsWidth() > restoredDraft.mainPath.boundsWidth())
        assertEquals(
            requireNotNull(foldedDraft.foldedBasePath).boundsWidth(),
            restoredFoldedBasePath.boundsWidth(),
            0.01f
        )
        assertEquals(
            foldedDraft.foldedBasePath!!.boundsHeight(),
            restoredFoldedBasePath.boundsHeight(),
            0.01f
        )
        assertNotNull(restoredDraft.preFoldSketchBitmapPngBase64)
        assertNotNull(restoredDraft.foldedBaseSketchBitmapPngBase64)

        val emptyBaseRestored = PaperCutEngine().apply {
            restorePersistentDraft(foldedDraft.copy(foldedBasePath = PersistentPath()))
        }
        val emptyBaseRestoredDraft = requireNotNull(emptyBaseRestored.exportPersistentDraft())
        assertTrue(requireNotNull(emptyBaseRestoredDraft.foldedBasePath).pointCount > 0)
    }

    @Test
    fun foldedDraftRestorePreservesSavedFoldBitmaps() {
        val foldedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            requireNotNull(exportPersistentDraft())
        }
        val savedPreFoldSketch = coloredPngBase64(Color.RED)
        val savedFoldedBaseSketch = coloredPngBase64(Color.BLUE)
        val draftWithSavedBitmaps = foldedDraft.copy(
            preFoldSketchBitmapPngBase64 = savedPreFoldSketch,
            foldedBaseSketchBitmapPngBase64 = savedFoldedBaseSketch
        )

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(draftWithSavedBitmaps)
        }
        val restoredDraft = requireNotNull(restored.exportPersistentDraft())
        val restoredPreFoldSketch = requireNotNull(restoredDraft.preFoldSketchBitmapPngBase64.toBitmapOrNull())
        val restoredFoldedBaseSketch = requireNotNull(restoredDraft.foldedBaseSketchBitmapPngBase64.toBitmapOrNull())

        assertEquals(Color.RED, restoredPreFoldSketch.getPixel(0, 0))
        assertEquals(Color.RED, restoredFoldedBaseSketch.getPixel(500, 500))
    }

    @Test
    fun restoreDraftScalesSavedBitmapLayersToCanvasSize() {
        val smallSketch = coloredPngBase64(Color.GREEN, width = 3, height = 2)
        val foldedDraft = PaperCutEngine().run {
            attachSize(100, 80)
            toggleFold()
            requireNotNull(exportPersistentDraft())
        }
        val restoredTraditionalDraft = PaperCutEngine().run {
            restorePersistentDraft(
                foldedDraft.copy(
                    sketchBitmapPngBase64 = smallSketch,
                    preFoldSketchBitmapPngBase64 = smallSketch,
                    foldedBaseSketchBitmapPngBase64 = smallSketch
                )
            )
            requireNotNull(exportPersistentDraft())
        }

        assertBitmapSize(restoredTraditionalDraft.sketchBitmapPngBase64, width = 100, height = 80)
        assertBitmapSize(restoredTraditionalDraft.preFoldSketchBitmapPngBase64, width = 100, height = 80)
        assertBitmapSize(restoredTraditionalDraft.foldedBaseSketchBitmapPngBase64, width = 100, height = 80)

        val manualPath = requireNotNull(
            PersistentPath.from(
                Path().apply {
                    addRect(0f, 0f, 100f, 80f, Path.Direction.CW)
                }
            )
        )
        val manualDraft = PersistentCreationDraft(
            canvasWidth = 100,
            canvasHeight = 80,
            isFolded = true,
            mainPath = manualPath,
            sketchBitmapPngBase64 = smallSketch,
            manualFoldedPath = manualPath,
            manualUnfoldedPath = manualPath,
            manualUnfoldedSketchBitmapPngBase64 = smallSketch,
            manualFoldedCompositeBitmapPngBase64 = smallSketch,
            manualFoldStack = listOf(
                PersistentManualCreaseFoldRecord(
                    foldedPath = manualPath,
                    unfoldedPath = manualPath,
                    unfoldedSketchBitmapPngBase64 = smallSketch,
                    foldedCompositeBitmapPngBase64 = smallSketch
                )
            ),
            manualFoldActiveCount = 1
        )
        val restoredManualDraft = PaperCutEngine().run {
            restorePersistentDraft(manualDraft)
            requireNotNull(exportPersistentDraft())
        }

        assertBitmapSize(restoredManualDraft.manualUnfoldedSketchBitmapPngBase64, width = 100, height = 80)
        assertBitmapSize(restoredManualDraft.manualFoldedCompositeBitmapPngBase64, width = 100, height = 80)
        val restoredManualRecord = restoredManualDraft.manualFoldStack.single()
        assertBitmapSize(restoredManualRecord.unfoldedSketchBitmapPngBase64, width = 100, height = 80)
        assertBitmapSize(restoredManualRecord.foldedCompositeBitmapPngBase64, width = 100, height = 80)
    }

    @Test
    fun staleExpandedDraftWithFoldArtifactsIsRepairedToFullPaper() {
        val foldedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            requireNotNull(exportPersistentDraft())
        }
        val staleDraft = foldedDraft.copy(isFolded = false)

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(staleDraft)
        }
        val repairedDraft = requireNotNull(restored.exportPersistentDraft())

        assertFalse(repairedDraft.isFolded)
        assertNull(repairedDraft.preFoldPaperPath)
        assertNull(repairedDraft.foldedBasePath)
        assertTrue(repairedDraft.mainPath.boundsWidth() > 800f)
        assertTrue(repairedDraft.mainPath.boundsHeight() > 800f)
    }

    @Test
    fun persistentPathFromStoresFillTypeBoundsAndPointCount() {
        val source = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addRect(10f, 20f, 110f, 220f, Path.Direction.CW)
        }

        val persistentPath = requireNotNull(PersistentPath.from(source))

        assertEquals(Path.FillType.EVEN_ODD.name, persistentPath.fillType)
        val bounds = requireNotNull(persistentPath.bounds)
        assertEquals(10f, bounds.left, 0.01f)
        assertEquals(20f, bounds.top, 0.01f)
        assertEquals(110f, bounds.right, 0.01f)
        assertEquals(220f, bounds.bottom, 0.01f)
        assertEquals(persistentPath.contours.sumOf { it.points.size }, persistentPath.pointCount)
        assertTrue(persistentPath.pointCount > 0)
    }

    @Test
    fun persistentPathToPathRestoresFillTypeAndContourClosedState() {
        val contourPoints = listOf(
            PersistentPoint(0f, 0f),
            PersistentPoint(10f, 0f),
            PersistentPoint(10f, 10f)
        )
        val closedPath = PersistentPath(
            fillType = Path.FillType.EVEN_ODD.name,
            contours = listOf(
                PersistentContour(
                    points = contourPoints,
                    closed = true
                )
            )
        ).toPath()
        val openPath = PersistentPath(
            fillType = Path.FillType.EVEN_ODD.name,
            contours = listOf(
                PersistentContour(
                    points = contourPoints,
                    closed = false
                )
            )
        ).toPath()
        val closedMeasure = PathMeasure(closedPath, false)
        val openMeasure = PathMeasure(openPath, false)

        assertEquals(Path.FillType.EVEN_ODD, closedPath.fillType)
        assertEquals(Path.FillType.EVEN_ODD, openPath.fillType)
        assertTrue(closedMeasure.length > openMeasure.length)
    }

    @Test
    fun creationDraftJsonReadsLegacyPersistentPathPoints() {
        val json = """
            {
              "mainPath": {
                "points": [
                  { "x": 0.0, "y": 0.0 },
                  { "x": 12.0, "y": 0.0 },
                  { "x": 12.0, "y": 12.0 }
                ],
                "closed": false
              }
            }
        """.trimIndent()

        val draft = CreationDraftJson.gson.fromJson(json, PersistentCreationDraft::class.java)
        val restoredPath = draft.mainPath.toPath()
        val measure = PathMeasure(restoredPath, false)

        assertEquals(3, draft.mainPath.points.size)
        assertEquals(1, draft.mainPath.contours.size)
        assertFalse(draft.mainPath.contours.first().closed)
        assertFalse(measure.isClosed)
    }

    @Test
    fun creationDraftJsonReadsLegacyPersistentPathContourArrays() {
        val json = """
            {
              "mainPath": {
                "contours": [
                  [
                    { "x": 0.0, "y": 0.0 },
                    { "x": 8.0, "y": 0.0 },
                    { "x": 8.0, "y": 8.0 }
                  ],
                  [
                    { "x": 20.0, "y": 20.0 },
                    { "x": 28.0, "y": 20.0 },
                    { "x": 28.0, "y": 28.0 }
                  ]
                ],
                "closed": true
              }
            }
        """.trimIndent()

        val draft = CreationDraftJson.gson.fromJson(json, PersistentCreationDraft::class.java)

        assertEquals(2, draft.mainPath.contours.size)
        assertTrue(draft.mainPath.contours.all { it.closed })
        assertEquals(3, draft.mainPath.points.size)
    }

    @Test
    fun importDraftJsonReadsCreationDraftFile() {
        val draft = validPersistentDraft(width = 800, height = 600)
        val draftFile = CreationDraftFile(
            id = "shared-draft",
            title = "Shared draft",
            updatedAtMillis = 1234L,
            previewImageBase64 = "preview",
            draft = draft,
            source = DraftSource.SHARED
        )
        val json = CreationDraftJson.gson.toJson(draftFile)

        val imported = assertValidImport(json)

        assertEquals(2, imported.schemaVersion)
        assertEquals("shared-draft", imported.id)
        assertEquals("Shared draft", imported.title)
        assertEquals(1234L, imported.updatedAtMillis)
        assertEquals("preview", imported.previewImageBase64)
        assertEquals(DraftSource.SHARED, imported.source)
        assertEquals(800, imported.draft.canvasWidth)
        assertEquals(600, imported.draft.canvasHeight)
    }

    @Test
    fun importDraftJsonWrapsLegacySavedCreationDraft() {
        val json = """
            {
              "id": "legacy-saved",
              "title": "Legacy saved",
              "updatedAtMillis": 5678,
              "previewImageBase64": "legacy-preview",
              "draft": {
                "version": 1,
                "canvasWidth": 640,
                "canvasHeight": 480,
                ${validPathJson()}
              }
            }
        """.trimIndent()

        val imported = assertValidImport(json)

        assertEquals(2, imported.schemaVersion)
        assertEquals("legacy-saved", imported.id)
        assertEquals("Legacy saved", imported.title)
        assertEquals(5678L, imported.updatedAtMillis)
        assertEquals("legacy-preview", imported.previewImageBase64)
        assertEquals(DraftSource.IMPORTED, imported.source)
        assertEquals(640, imported.draft.canvasWidth)
        assertEquals(480, imported.draft.canvasHeight)
    }

    @Test
    fun importDraftJsonWrapsLegacyPersistentCreationDraft() {
        val json = """
            {
              "version": 1,
              "canvasWidth": 320,
              "canvasHeight": 240,
              ${validPathJson()}
            }
        """.trimIndent()

        val imported = assertValidImport(json)

        assertEquals(2, imported.schemaVersion)
        assertTrue(imported.id.isNotBlank())
        assertTrue(imported.title.isNotBlank())
        assertEquals(DraftSource.IMPORTED, imported.source)
        assertEquals(320, imported.draft.canvasWidth)
        assertEquals(240, imported.draft.canvasHeight)
    }

    @Test
    fun readDraftMigratesLegacySavedCreationDraftFile() {
        val context = RuntimeEnvironment.getApplication()
        val draftDirectory = File(context.filesDir, "creation_drafts").apply { mkdirs() }
        val draftFile = File(draftDirectory, "legacy-local.json")
        draftFile.writeText(
            """
                {
                  "id": "legacy-local",
                  "title": "Legacy local",
                  "updatedAtMillis": 9012,
                  "previewImageBase64": "local-preview",
                  "draft": {
                    "version": 1,
                    "canvasWidth": 500,
                    "canvasHeight": 300,
                    ${validPathJson()}
                  }
                }
            """.trimIndent()
        )

        val imported = requireNotNull(CreationDraftStore.readDraft(context, "legacy-local"))
        val normalizedJson = JsonParser.parseString(draftFile.readText()).asJsonObject

        assertEquals(DraftSource.LOCAL, imported.source)
        assertEquals(500, imported.draft.canvasWidth)
        assertTrue(normalizedJson.has("schemaVersion"))
        assertTrue(normalizedJson.has("source"))
        assertEquals("LOCAL", normalizedJson.get("source").asString)

        draftFile.delete()
    }

    @Test
    fun sharedDraftFileJsonHasUnifiedTopLevelEnvelope() {
        val draftFile = CreationDraftFile(
            draft = validPersistentDraft(width = 100, height = 200),
            previewImageBase64 = "preview",
            source = DraftSource.SHARED
        )

        val jsonObject = JsonParser.parseString(CreationDraftJson.gson.toJson(draftFile)).asJsonObject

        assertTrue(jsonObject.has("schemaVersion"))
        assertTrue(jsonObject.has("id"))
        assertTrue(jsonObject.has("title"))
        assertTrue(jsonObject.has("updatedAtMillis"))
        assertTrue(jsonObject.has("previewImageBase64"))
        assertTrue(jsonObject.has("draft"))
        assertTrue(jsonObject.has("source"))
        assertEquals("SHARED", jsonObject.get("source").asString)
        assertEquals(100, jsonObject.getAsJsonObject("draft").get("canvasWidth").asInt)
        assertEquals(200, jsonObject.getAsJsonObject("draft").get("canvasHeight").asInt)
        assertEquals(
            PersistentFoldStateType.TRADITIONAL,
            jsonObject.getAsJsonObject("draft").get("foldStateType").asString
        )
    }

    @Test
    fun exportedDraftStoresFoldStateType() {
        val traditionalDraft = PaperCutEngine().run {
            attachSize(100, 100)
            requireNotNull(exportPersistentDraft())
        }
        val freeDraft = PersistentCreationDraft(
            canvasWidth = 320,
            canvasHeight = 240,
            foldMode = FoldMode.NONE,
            mainPath = validPersistentPath()
        )
        val manualDraft = PersistentCreationDraft(
            canvasWidth = 320,
            canvasHeight = 240,
            mainPath = validPersistentPath(),
            manualFoldStack = listOf(
                PersistentManualCreaseFoldRecord(
                    foldedPath = validPersistentPath(),
                    unfoldedPath = validPersistentPath()
                )
            )
        )

        assertEquals(PersistentFoldStateType.TRADITIONAL, traditionalDraft.foldStateType)
        assertEquals(PersistentFoldStateType.NONE, freeDraft.foldStateType)
        assertEquals(PersistentFoldStateType.MANUAL, manualDraft.foldStateType)
    }

    @Test
    fun legacyManualDraftInfersFoldStateTypeAndSkipsTraditionalRepair() {
        val manualPath = validPersistentPath()
        val legacyManualDraft = validPersistentDraft().copy(
            isFolded = false,
            preFoldPaperPath = manualPath,
            foldedBasePath = manualPath,
            manualFoldStack = listOf(
                PersistentManualCreaseFoldRecord(
                    foldedPath = manualPath,
                    unfoldedPath = manualPath
                )
            ),
            manualFoldActiveCount = 0
        )
        val legacyJsonObject = JsonParser.parseString(
            CreationDraftJson.gson.toJson(legacyManualDraft)
        ).asJsonObject.apply {
            remove("foldStateType")
        }
        val decodedLegacyDraft = CreationDraftJson.gson.fromJson(
            legacyJsonObject,
            PersistentCreationDraft::class.java
        )

        val restoredDraft = PaperCutEngine().run {
            restorePersistentDraft(decodedLegacyDraft)
            requireNotNull(exportPersistentDraft())
        }

        assertEquals(PersistentFoldStateType.MANUAL, restoredDraft.foldStateType)
        assertFalse(restoredDraft.isFolded)
        assertNull(restoredDraft.preFoldPaperPath)
        assertNull(restoredDraft.foldedBasePath)
        assertEquals(1, restoredDraft.manualFoldStack.size)
    }

    @Test
    fun explicitNoneFoldStateClearsMixedFoldArtifacts() {
        val manualPath = validPersistentPath()
        val mixedDraft = validPersistentDraft().copy(
            foldMode = FoldMode.NONE,
            isFolded = true,
            preFoldPaperPath = manualPath,
            foldedBasePath = manualPath,
            manualFoldStack = listOf(
                PersistentManualCreaseFoldRecord(
                    foldedPath = manualPath,
                    unfoldedPath = manualPath
                )
            ),
            manualFoldActiveCount = 1,
            foldStateType = PersistentFoldStateType.NONE
        )

        val restoredDraft = PaperCutEngine().run {
            restorePersistentDraft(mixedDraft)
            requireNotNull(exportPersistentDraft())
        }

        assertEquals(PersistentFoldStateType.NONE, restoredDraft.foldStateType)
        assertFalse(restoredDraft.isFolded)
        assertNull(restoredDraft.preFoldPaperPath)
        assertNull(restoredDraft.foldedBasePath)
        assertTrue(restoredDraft.manualFoldStack.isEmpty())
    }

    @Test
    fun validatePersistentDraftRejectsEmptyMainPath() {
        val errors = CreationDraftStore.validatePersistentDraft(
            PersistentCreationDraft(canvasWidth = 100, canvasHeight = 100)
        )

        assertTrue(errors.any { it.contains("主纸张路径为空") })
    }

    @Test
    fun importDraftJsonRejectsInvalidBitmap() {
        val json = CreationDraftJson.gson.toJson(
            validPersistentDraft().copy(sketchBitmapPngBase64 = "not-a-png")
        )

        val result = CreationDraftStore.importDraftJson(json)

        assertTrue(result is DraftLoadResult.Invalid)
        assertTrue((result as DraftLoadResult.Invalid).reason.contains("草稿文件损坏或版本过旧"))
    }

    private fun PersistentPath.boundsWidth(): Float {
        val xs = contours.flatMap { it.points }.ifEmpty { points }.map { it.x }
        return (xs.maxOrNull() ?: 0f) - (xs.minOrNull() ?: 0f)
    }

    private fun PersistentPath.boundsHeight(): Float {
        val ys = contours.flatMap { it.points }.ifEmpty { points }.map { it.y }
        return (ys.maxOrNull() ?: 0f) - (ys.minOrNull() ?: 0f)
    }

    private fun assertPersistentPathsEquivalent(expected: PersistentPath, actual: PersistentPath) {
        assertTrue(persistentPathsEquivalent(expected, actual))
    }

    private fun persistentPathsEquivalent(expected: PersistentPath, actual: PersistentPath): Boolean {
        val expectedPath = expected.toPath()
        val actualPath = actual.toPath()
        val expectedOnly = Path(expectedPath).apply {
            op(actualPath, Path.Op.DIFFERENCE)
        }
        val actualOnly = Path(actualPath).apply {
            op(expectedPath, Path.Op.DIFFERENCE)
        }
        return expectedOnly.isEmpty && actualOnly.isEmpty
    }

    private fun coloredPngBase64(
        color: Int,
        width: Int = 2,
        height: Int = 2
    ): String {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        return requireNotNull(bitmap.toPngBase64())
    }

    private fun assertBitmapSize(
        bitmapPngBase64: String?,
        width: Int,
        height: Int
    ) {
        val bitmap = requireNotNull(bitmapPngBase64.toBitmapOrNull())
        assertEquals(width, bitmap.width)
        assertEquals(height, bitmap.height)
    }

    private fun assertValidImport(json: String): CreationDraftFile {
        val result = CreationDraftStore.importDraftJson(json)
        assertTrue(result.toString(), result is DraftLoadResult.Success)
        return (result as DraftLoadResult.Success).draftFile
    }

    private fun validPersistentDraft(
        width: Int = 320,
        height: Int = 240
    ): PersistentCreationDraft {
        return PersistentCreationDraft(
            canvasWidth = width,
            canvasHeight = height,
            mainPath = validPersistentPath()
        )
    }

    private fun validPersistentPath(): PersistentPath {
        val points = listOf(
            PersistentPoint(0f, 0f),
            PersistentPoint(10f, 0f),
            PersistentPoint(10f, 10f),
            PersistentPoint(0f, 10f)
        )
        return PersistentPath(
            points = points,
            contours = listOf(PersistentContour(points = points, closed = true)),
            closed = true,
            pointCount = points.size
        )
    }

    private fun validPathJson(): String {
        return """
            "mainPath": {
              "points": [
                { "x": 0.0, "y": 0.0 },
                { "x": 10.0, "y": 0.0 },
                { "x": 10.0, "y": 10.0 },
                { "x": 0.0, "y": 10.0 }
              ],
              "contours": [
                {
                  "points": [
                    { "x": 0.0, "y": 0.0 },
                    { "x": 10.0, "y": 0.0 },
                    { "x": 10.0, "y": 10.0 },
                    { "x": 0.0, "y": 10.0 }
                  ],
                  "closed": true
                }
              ],
              "closed": true,
              "pointCount": 4
            }
        """.trimIndent()
    }
}
