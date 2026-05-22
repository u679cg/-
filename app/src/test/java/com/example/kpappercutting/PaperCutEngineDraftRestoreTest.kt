package com.example.kpappercutting

import android.graphics.Path
import com.example.kpappercutting.ui.features.creation.PersistentPath
import com.example.kpappercutting.ui.features.creation.engine.PaperCutEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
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
    fun sharedFoldedDraftOpensAsPreviewMatchingExpandedPaper() {
        val sharedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            applyPatternCut(
                Path().apply {
                    addCircle(500f, 105f, 34f, Path.Direction.CW)
                }
            )
            requireNotNull(exportPersistentDraft(expandFoldedForSharing = true))
        }

        assertFalse(sharedDraft.isFolded)
        assertNull(sharedDraft.preFoldPaperPath)
        assertNull(sharedDraft.foldedBasePath)
        assertTrue(sharedDraft.mainPath.boundsWidth() > 800f)
        assertTrue(sharedDraft.mainPath.boundsHeight() > 800f)

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(sharedDraft)
        }
        val openedDraft = requireNotNull(restored.exportPersistentDraft())
        assertFalse(openedDraft.isFolded)
        assertTrue(openedDraft.mainPath.boundsWidth() > 800f)
        assertTrue(openedDraft.mainPath.boundsHeight() > 800f)

        restored.toggleFold()
        restored.toggleFold()
        val roundTrippedDraft = requireNotNull(restored.exportPersistentDraft())
        assertFalse(roundTrippedDraft.isFolded)
        assertTrue(roundTrippedDraft.mainPath.boundsWidth() > 800f)
        assertTrue(roundTrippedDraft.mainPath.boundsHeight() > 800f)
    }

    @Test
    fun foldedDraftWithStaleCutBaseIsRepairedBeforeExpanding() {
        val foldedDraft = PaperCutEngine().run {
            attachSize(1000, 1000)
            toggleFold()
            applyPatternCut(
                Path().apply {
                    addRect(0f, 0f, 1000f, 300f, Path.Direction.CW)
                }
            )
            requireNotNull(exportPersistentDraft())
        }
        val staleBaseDraft = foldedDraft.copy(foldedBasePath = foldedDraft.mainPath)

        val restored = PaperCutEngine().apply {
            restorePersistentDraft(staleBaseDraft)
        }
        val repairedFoldedDraft = requireNotNull(restored.exportPersistentDraft())

        assertTrue(repairedFoldedDraft.isFolded)
        assertNotNull(repairedFoldedDraft.foldedBasePath)

        restored.toggleFold()
        val expandedDraft = requireNotNull(restored.exportPersistentDraft())
        assertFalse(expandedDraft.isFolded)
        assertTrue(expandedDraft.mainPath.boundsWidth() > 800f)
        assertTrue(expandedDraft.mainPath.boundsHeight() > 800f)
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

    private fun PersistentPath.boundsWidth(): Float {
        val xs = contours.flatten().ifEmpty { points }.map { it.x }
        return (xs.maxOrNull() ?: 0f) - (xs.minOrNull() ?: 0f)
    }

    private fun PersistentPath.boundsHeight(): Float {
        val ys = contours.flatten().ifEmpty { points }.map { it.y }
        return (ys.maxOrNull() ?: 0f) - (ys.minOrNull() ?: 0f)
    }
}
