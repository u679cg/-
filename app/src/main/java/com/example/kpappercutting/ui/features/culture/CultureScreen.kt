package com.example.kpappercutting.ui.features.culture

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.CultureEra
import com.example.kpappercutting.data.model.CulturePattern
import com.example.kpappercutting.data.model.CultureTechnique
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.theme.BackgroundCream
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun CultureScreen(
    viewModel: CultureViewModel = viewModel(),
    onNavigateToDetail: (CultureEra) -> Unit = {},
    onNavigateToPatternDetail: (CulturePattern) -> Unit = {},
    onNavigateToPatternList: () -> Unit = {},
    onTechniqueVideoClick: (CultureTechnique) -> Unit = {}
) {
    CultureScreenContent(
        uiState = viewModel.uiState,
        onEraSettled = viewModel::selectEra,
        onNavigateToDetail = onNavigateToDetail,
        onNavigateToPatternDetail = onNavigateToPatternDetail,
        onNavigateToPatternList = onNavigateToPatternList,
        onTechniqueVideoClick = onTechniqueVideoClick
    )
}

@Composable
private fun CultureScreenContent(
    uiState: CultureUiState,
    onEraSettled: (Int) -> Unit,
    onNavigateToDetail: (CultureEra) -> Unit,
    onNavigateToPatternDetail: (CulturePattern) -> Unit,
    onNavigateToPatternList: () -> Unit,
    onTechniqueVideoClick: (CultureTechnique) -> Unit
) {
    val selectedEra = uiState.selectedEra ?: return
    val headerHeight = 200.dp
    val panelOverlap = 28.dp
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val immersiveHeaderHeight = headerHeight + statusBarHeight

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
    ) {
        if (uiState.bannerUrl != null) {
            AppAsyncImage(
                model = uiState.bannerUrl,
                contentDescription = null,
                error = painterResource(id = R.drawable.culture_header),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                contentScale = ContentScale.FillWidth
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.culture_header),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                contentScale = ContentScale.FillWidth
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .align(Alignment.TopCenter)
        ) {
            Spacer(modifier = Modifier.height(immersiveHeaderHeight - panelOverlap))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .ambientShadow(
                        elevation = 36.dp,
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFFFFFFFF))
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                PaperCutHistorySection(
                    eras = uiState.eras,
                    selectedEra = selectedEra,
                    initialSelectedIndex = uiState.selectedEraIndex,
                    onEraSettled = onEraSettled,
                    onNavigateToDetail = onNavigateToDetail
                )
                Spacer(modifier = Modifier.height(18.dp))
                SectionTitleWithMore(
                    title = "经典纹样",
                    onMoreClick = onNavigateToPatternList
                )
                Spacer(modifier = Modifier.height(18.dp))
                ClassicPatternsSection(
                    items = uiState.patterns.take(3),
                    onPatternClick = onNavigateToPatternDetail
                )
                Spacer(modifier = Modifier.height(34.dp))

                SectionTitle("剪纸技法")
                Spacer(modifier = Modifier.height(24.dp))
                TechniqueSection(
                    items = uiState.techniques,
                    onTechniqueClick = onTechniqueVideoClick
                )
                Spacer(modifier = Modifier.height(28.dp))
                BottomEndMark()
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun CultureHeader(
    modifier: Modifier = Modifier,
    bannerUrl: String? = null,
    headerHeight: androidx.compose.ui.unit.Dp = 200.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight)
            .clipToBounds()
    ) {
        if (bannerUrl != null) {
            AppAsyncImage(
                model = bannerUrl,
                contentDescription = "剪纸文化艺术头图",
                error = painterResource(id = R.drawable.culture_header),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                contentScale = ContentScale.FillWidth
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.culture_header),
                contentDescription = "剪纸文化艺术头图",
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                contentScale = ContentScale.FillWidth
            )
        }
    }
}

@Composable
private fun PaperCutHistorySection(
    eras: List<CultureEra>,
    selectedEra: CultureEra,
    initialSelectedIndex: Int,
    onEraSettled: (Int) -> Unit,
    onNavigateToDetail: (CultureEra) -> Unit
) {
    if (eras.isEmpty()) return

    val eraCount = eras.size
    val normalizedInitialIndex = initialSelectedIndex.coerceIn(0, eraCount - 1)
    val virtualPageCount = Int.MAX_VALUE
    val visibleEraCount = 5
    val sideEraCount = visibleEraCount / 2
    val pageSpacing = 10.dp
    val cardHeight = 102.dp
    val startPage = remember(eraCount) {
        val midpoint = virtualPageCount / 2
        midpoint - (midpoint % eraCount) + normalizedInitialIndex
    }
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { virtualPageCount }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(pagerState, eraCount, onEraSettled) {
        snapshotFlow { pagerState.settledPage }
            .map { it.floorMod(eraCount) }
            .distinctUntilChanged()
            .collect(onEraSettled)
    }

    Column {
        SectionTitle("剪纸史")
        Spacer(modifier = Modifier.height(16.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val pageWidth = (maxWidth - pageSpacing * (visibleEraCount - 1)) / visibleEraCount
            val horizontalContentPadding = (pageWidth + pageSpacing) * sideEraCount

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight),
                pageSize = PageSize.Fixed(pageWidth),
                pageSpacing = pageSpacing,
                beyondViewportPageCount = sideEraCount,
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = horizontalContentPadding)
            ) { page ->
                val eraIndex = page.floorMod(eraCount)
                val era = eras[eraIndex]
                val pageOffset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                ).absoluteValue.coerceIn(0f, 1f)
                val selectedFraction = 1f - pageOffset
                val cardScale = leap(0.9f, 1.08f, selectedFraction)
                val cardAlpha = leap(0.72f, 1f, selectedFraction)
                val containerColor = lerp(Color.White, Color(0xFFFFF8F0), selectedFraction)
                val borderColor = lerp(Color(0xFF8E8E8E), Color(0xFFEBCB9C), selectedFraction)
                val textColor = lerp(Color(0xFF8E8E8E), Color(0xFF7F4E1E), selectedFraction)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                        }
                        .clickable {
                            val currentCenteredIndex = pagerState.currentPage.floorMod(eraCount)
                            val clickedIndex = page.floorMod(eraCount)

                            if (currentCenteredIndex == clickedIndex) {
                                onNavigateToDetail(era)
                            } else {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(page)
                                }
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = containerColor,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = era.title,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            fontWeight = if (selectedFraction > 0.6f) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = era.subtitle,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            color = textColor,
                            textAlign = TextAlign.Center,
                            fontWeight = if (selectedFraction > 0.6f) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
// 2. 给简介文字框加上点击事件，点击也可进入对应详情页
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp)) // 先 clip，保证点击水波纹不溢出圆角
                .clickable {
                    // 点击简介框，直接传入当前选中的 Era 数据进入详情页
                    onNavigateToDetail(selectedEra)
                },
            color = Color(0xFFF8F1E7),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = selectedEra.description,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                color = Color(0xFF8A7A67),
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

private fun Int.floorMod(other: Int): Int = ((this % other) + other) % other

private fun leap(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

@Composable
private fun TechniqueSection(
    items: List<CultureTechnique>,
    onTechniqueClick: (CultureTechnique) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .ambientShadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF8F1E7),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "中国民俗剪纸技法有哪些你知道吗？快来这里学习吧！",
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF3E3E3E),
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color(0xFFEBCB9C))
                ) {
                    Text(
                        text = "Video",
                        color = Color(0xFF8A5A2D),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "从基础的阴刻阳刻，到复杂的套色、立体剪纸，不同技法各有韵味，快来pick你最喜欢的学习方向吧！",
                color = Color(0xFF5F5144),
                fontSize = 12.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                items.forEach { item ->
                    TechniqueVideoRow(
                        item = item,
                        onClick = { onTechniqueClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TechniqueVideoRow(
    item: CultureTechnique,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .ambientShadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(8.dp)
            )
            .noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFEBCB9C)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color(0xFF7A4B23),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1
                )
                if (item.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.description,
                        color = Color(0xFF8A7A67),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 2
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = null,
                tint = Color(0xFF8A5A2D),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ClassicPatternsSection(
    items: List<CulturePattern>,
    onPatternClick: (CulturePattern) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        items.forEach { item ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                // 给每一列（或具体的Box）加上点击事件
                modifier = Modifier.clickable { onPatternClick(item) }
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = item.iconResId),
                        contentDescription = item.title,
                        modifier = Modifier.size(58.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Text(
                    text = item.title,
                    fontSize = 13.sp,
                    color = Color(0xFF616161)
                )
            }
        }
    }
}

@Composable
private fun BottomEndMark() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(1.dp)
                .background(Color(0xFFE0DED7))
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = "到底了呦",
            color = Color(0xFFBDB7AE),
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(1.dp)
                .background(Color(0xFFE0DED7))
        )
    }
}

@Composable
private fun SectionTitleWithMore(
    title: String,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionTitle(title)
        Spacer(modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .noRippleClickable(onClick = onMoreClick)
                .padding(horizontal = 2.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "更多",
                color = Color(0xFF8E8E8E),
                fontSize = 14.sp
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF8E8E8E),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = Color(0xFF3D3D3D),
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    )
}
