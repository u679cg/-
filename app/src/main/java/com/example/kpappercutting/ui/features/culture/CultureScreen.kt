package com.example.kpappercutting.ui.features.culture

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.theme.BackgroundCream
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun CultureScreen(
    viewModel: CultureViewModel = viewModel(),
    onNavigateToDetail: (CultureEraUiModel) -> Unit = {}, // <-- 新增跳转回调
    onNavigateToPatternDetail: (CulturePatternUiModel) -> Unit = {} // <-- 新增, 在 CultureScreen 签名处接收回调
) {
    CultureScreenContent(
        uiState = viewModel.uiState,
        onEraSettled = viewModel::selectEra,
        onNavigateToDetail = onNavigateToDetail, // <-- 往下传
        onNavigateToPatternDetail = onNavigateToPatternDetail // <-- 往下传
    )
}

@Composable
private fun CultureScreenContent(
    uiState: CultureUiState,
    onEraSettled: (Int) -> Unit,
    onNavigateToDetail: (CultureEraUiModel) -> Unit, // <-- 接收
    onNavigateToPatternDetail: (CulturePatternUiModel) -> Unit // <-- 接收,依次往下传递给 CultureScreenContent -> 并在里面传给 ClassicPatternsSection
) {
    val headerHeight = 200.dp
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val immersiveHeaderHeight = headerHeight + statusBarHeight

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream)
    ) {
        CultureHeader(
            bannerResId = uiState.bannerResId,
            modifier = Modifier.align(Alignment.TopCenter),
            headerHeight = immersiveHeaderHeight
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = immersiveHeaderHeight)
                .ambientShadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFFFDFDFC))
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .align(Alignment.TopCenter)
        ) {
            PaperCutHistorySection(
                eras = uiState.eras,
                selectedEra = uiState.selectedEra,
                initialSelectedIndex = uiState.selectedEraIndex,
                onEraSettled = onEraSettled,
                onNavigateToDetail = onNavigateToDetail // <-- 继续传
            )
            Spacer(modifier = Modifier.height(18.dp))
            SectionTitle("剪纸技法")
            Spacer(modifier = Modifier.height(14.dp))
            TechniqueSection(uiState.techniques)
            Spacer(modifier = Modifier.height(18.dp))

            SectionTitle("经典纹样")
            Spacer(modifier = Modifier.height(4.dp))
            ClassicPatternsSection(
                items = uiState.patterns,
                onPatternClick = onNavigateToPatternDetail // <-- 传给经典纹样板块
            )
            Spacer(modifier = Modifier.height(16.dp))
            BottomEndMark()
        }
    }
}

@Composable
private fun CultureHeader(
    bannerResId: Int,
    modifier: Modifier = Modifier,
    headerHeight: androidx.compose.ui.unit.Dp = 200.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(headerHeight)
            .background(Color(0xFFF7DF9A))
    ) {
        Image(
            painter = painterResource(id = bannerResId),
            contentDescription = "剪纸文化 Banner",
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun PaperCutHistorySection(
    eras: List<CultureEraUiModel>,
    selectedEra: CultureEraUiModel,
    initialSelectedIndex: Int,
    onEraSettled: (Int) -> Unit,
    onNavigateToDetail: (CultureEraUiModel) -> Unit // <-- 接收
) {
    if (eras.isEmpty()) return

    val eraCount = eras.size
    val normalizedInitialIndex = initialSelectedIndex.coerceIn(0, eraCount - 1)
    val virtualPageCount = Int.MAX_VALUE
    val pageWidth = 64.dp
    val pageSpacing = 10.dp
    val cardHeight = 102.dp
    val availableSectionWidth = LocalConfiguration.current.screenWidthDp.dp - 32.dp
    val horizontalContentPadding = (availableSectionWidth - pageWidth) / 2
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

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            pageSize = PageSize.Fixed(pageWidth),
            pageSpacing = pageSpacing,
            beyondViewportPageCount = 1,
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
                        // 【修复点击逻辑】：判断被点击的页面索引是否等于当前 Pager 居中的索引
                        // 注意：这里的 page 是虚拟无限分页的索引，我们需要计算余数匹配
                        val currentCenteredIndex = pagerState.currentPage.floorMod(eraCount)
                        val clickedIndex = page.floorMod(eraCount)

                        if (currentCenteredIndex == clickedIndex) {
                            // 如果点击的是当前居中的卡片，则进入详情页
                            onNavigateToDetail(era)
                        } else {
                            // 如果点击的是两侧的卡片，则滑动让它居中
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
    items: List<CultureTechniqueUiModel>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items.forEach { item ->
            Card(
                modifier = Modifier
                    .weight(1f)
                    .ambientShadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(20.dp)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = item.iconResId),
                        contentDescription = item.title,
                        modifier = Modifier.size(60.dp),
                        contentScale = ContentScale.Fit
                    )
//                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.title,
                        fontSize = 15.sp,
                        color = Color(0xFF5A5A5A)
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassicPatternsSection(
    items: List<CulturePatternUiModel>,
    onPatternClick: (CulturePatternUiModel) -> Unit // <-- 接收点击事件
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp,0.dp),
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
//                Spacer(modifier = Modifier.height(10.dp))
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
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = Color(0xFF3D3D3D),
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold
    )
}

