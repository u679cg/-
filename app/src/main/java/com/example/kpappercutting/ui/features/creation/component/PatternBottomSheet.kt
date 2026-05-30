package com.example.kpappercutting.ui.features.creation.component

import android.graphics.Paint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.kpappercutting.ui.features.creation.BuiltinPattern
import com.example.kpappercutting.ui.features.creation.CustomPattern
import com.example.kpappercutting.ui.features.creation.PatternCatalog
import com.example.kpappercutting.ui.features.creation.PatternDefaults
import com.example.kpappercutting.ui.features.creation.PatternSource
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.theme.PaperRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatternBottomSheet(
    builtinPatterns: List<BuiltinPattern>,
    customPatterns: List<CustomPattern>,
    onAddPatternClick: () -> Unit,
    onPatternSelected: (PatternSource) -> Unit,
    onCustomPatternLongPress: (CustomPattern) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xFFFFFBF7),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(5.dp)
                    .background(Color(0xFFD7D0C9), CircleShape)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "选择形状镂刻图案",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF252525),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(20.dp))
            val patternItems = buildList<PatternGridItem> {
                add(PatternGridItem.AddAction)
                builtinPatterns.forEach { add(PatternGridItem.SourceItem(it, true)) }
                customPatterns.forEach { add(PatternGridItem.SourceItem(it, it.isCuttable)) }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 58.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    count = patternItems.size,
                    key = { index ->
                        when (val item = patternItems[index]) {
                            PatternGridItem.AddAction -> "add_pattern"
                            is PatternGridItem.SourceItem -> item.source.id
                        }
                    }
                ) { index ->
                    when (val item = patternItems[index]) {
                        PatternGridItem.AddAction -> AddPatternCard(onClick = onAddPatternClick)
                        is PatternGridItem.SourceItem -> PatternSourceCard(
                            source = item.source,
                            enabled = item.enabled,
                            onClick = { onPatternSelected(item.source) },
                            onLongClick = {
                                (item.source as? CustomPattern)?.let(onCustomPatternLongPress)
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AddPatternCard(
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .ambientShadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(18.dp),
                clip = false
            )
            .noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                color = PaperRed,
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PatternSourceCard(
    source: PatternSource,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .ambientShadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(18.dp),
                clip = false
            )
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) Color.White else Color(0xFFF7F7F7)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            PatternPreview(source = source, enabled = enabled)
        }
    }
}

@Composable
private fun PatternPreview(
    source: PatternSource,
    enabled: Boolean = true
) {
    val previewPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (enabled) PatternDefaults.PREVIEW_COLOR else 0xFFBDB6AE.toInt()
            style = Paint.Style.FILL
        }
    }
    val path = remember(source) { PatternCatalog.unitPathFor(source) }

    Canvas(modifier = Modifier.size(30.dp)) {
        val previewPath = path ?: return@Canvas
        val matrix = android.graphics.Matrix().apply {
            postScale(size.width * 0.9f, size.height * 0.9f)
            postTranslate(size.width / 2f, size.height / 2f)
        }
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawPath(android.graphics.Path(previewPath).apply { transform(matrix) }, previewPaint)
        }
    }
}

private sealed interface PatternGridItem {
    data object AddAction : PatternGridItem
    data class SourceItem(
        val source: PatternSource,
        val enabled: Boolean
    ) : PatternGridItem
}

@Preview(showBackground = true, backgroundColor = 0xFFFDF8F2, device = "spec:width=1080px,height=2340px,dpi=440")
@Composable
private fun PatternBottomSheetPreview() {
    MaterialTheme {
        PatternBottomSheet(
            builtinPatterns = BuiltinPattern.entries,
            customPatterns = listOf(
                CustomPattern(displayName = "窗花", uriString = "content://pattern/1"),
                CustomPattern(displayName = "蝴蝶", uriString = "content://pattern/2"),
                CustomPattern(displayName = "团花", uriString = "content://pattern/3")
            ),
            onAddPatternClick = {},
            onPatternSelected = {},
            onCustomPatternLongPress = {},
            onDismissRequest = {}
        )
    }
}
