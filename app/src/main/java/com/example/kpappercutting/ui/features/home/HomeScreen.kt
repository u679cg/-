package com.example.kpappercutting.ui.features.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.OfficialInfoCategories
import com.example.kpappercutting.data.model.OfficialInfoItem
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.theme.BackgroundCream
import com.example.kpappercutting.ui.theme.CreamYellow
import com.example.kpappercutting.ui.theme.PanmenFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 1. 修改 HomeScreen 签名，接收跳转函数
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onNavigateToJieFu: () -> Unit = {},
    onNavigateToMiaoXiang: () -> Unit = {}, // <-- 加上这个参数,首页图标绑定点击事件
    onNavigateToKePu: () -> Unit = {}, // <-- 加上参数
    onNavigateToChallenge: () -> Unit = {}, // <-- 加上参数
    onNavigateToOfficialInfoDetail: (OfficialInfoItem) -> Unit = {},
    hasUnreadNotifications: Boolean = false,
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {}

) {
    val uiState = viewModel.uiState
    var searchTransitionActive by rememberSaveable { mutableStateOf(false) }
    val homeScope = rememberCoroutineScope()
    // <-- 修改这里
    // 使用 Column 并开启纵向滚动
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundCream) // 对应图中的奶油色背景
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // 1. 顶部栏 (标题 + 搜索框 + 通知)
        TopSearchBar(
            hasUnreadNotifications = hasUnreadNotifications,
            searchTransitionActive = searchTransitionActive,
            onNotificationClick = onNavigateToNotifications,
            onSearchClick = {
                if (!searchTransitionActive) {
                    searchTransitionActive = true
                    homeScope.launch {
                        delay(260)
                        onNavigateToSearch()
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 2. 红色主横幅 (非遗剪纸 正在新生)
        PromotionCard(bannerUrls = uiState.bannerUrls)

        Spacer(modifier = Modifier.height(24.dp))


        // 3. 四个快捷功能入口
        // 在调用 QuickActionGrid 的地方，把函数传进去
        QuickActionGrid(onNavigateToJieFu = onNavigateToJieFu,
            onNavigateToMiaoXiang = onNavigateToMiaoXiang, // <-- 传进去
            onNavigateToKePu = onNavigateToKePu, // <-- 传进去
            onNavigateToChallenge = onNavigateToChallenge // <-- 传进去

            )

        Spacer(modifier = Modifier.height(20.dp))

        // 4. 官方资讯标题
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(1.dp)
                    .background(Color(0xFFD6D6D6))
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "官方资讯",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFB8B8B8)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(1.dp)
                    .background(Color(0xFFD6D6D6))
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        OfficialInfoSection(
            uiState = uiState,
            onCategorySelect = viewModel::selectOfficialInfoCategory,
            onInfoClick = onNavigateToOfficialInfoDetail
        )
        Spacer(modifier = Modifier.height(86.dp)) // 留出底部栏空间
    }
}

@Composable
private fun OfficialInfoSection(
    uiState: HomeUiState,
    onCategorySelect: (String) -> Unit,
    onInfoClick: (OfficialInfoItem) -> Unit
) {
    val selectedInfo = uiState.selectedOfficialInfo

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        OfficialInfoCategories.forEach { category ->
            val selected = category.key == uiState.selectedOfficialInfoCategory
            Surface(
                modifier = Modifier
//                    .weight(1f)
                    .width(72.dp)
                    .height(28.dp)
//                    .padding(horizontal = 8.dp)
                    .noRippleClickable { onCategorySelect(category.key) },
                shape = RoundedCornerShape(22.dp),
                color = if (selected) Color(0xFFAE2524) else Color(0xFFF9F1E5),
//                shadowElevation = 0.5.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = category.label,
                        color = if (selected) Color.White else Color(0xFF383838),
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    when {
        uiState.isLoadingOfficialInfo -> {
            OfficialInfoMessageCard("官方资讯加载中...")
        }
        selectedInfo != null -> {
            OfficialInfoCard(
                item = selectedInfo,
                onClick = { onInfoClick(selectedInfo) }
            )
        }
        else -> {
            OfficialInfoMessageCard(uiState.officialInfoError ?: "暂无官方资讯")
        }
    }
}

@Composable
private fun OfficialInfoMessageCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFF8F1E8)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color(0xFF8A7A68), fontSize = 15.sp)
    }
}

@Composable
private fun OfficialInfoCard(
    item: OfficialInfoItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .ambientShadow(elevation = 10.dp, shape = RoundedCornerShape(22.dp))
            .noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(Color(0xFFEFE5D8)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = item.fullCoverImageUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // 红色渐变遮罩：从上到下逐渐透明
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(174, 37, 36).copy(alpha = 0.18f),
                                    Color(174, 37, 36).copy(alpha = 0f)
                                )
                            )
                        )
                )

                if (item.hasVideo) {
                    Surface(
                        modifier = Modifier.size(58.dp),
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFB82626)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = item.title,
                    color = Color(0xFF383838),
                    fontSize = 18.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.summary,
                    color = Color(0xFF474747),
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.publishDate,
                    color = Color(0xFF474747),
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

@Composable
fun TopSearchBar(
    hasUnreadNotifications: Boolean = false,
    searchTransitionActive: Boolean = false,
    onNotificationClick: () -> Unit = {},
    onSearchClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(42.dp), contentAlignment = Alignment.CenterStart) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !searchTransitionActive,
                enter = slideInHorizontally { -it } + fadeIn(),
                exit = slideOutHorizontally { -it * 2 } + fadeOut()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "指尖\n生花",
                        color = Color(0xFFAE2524),
                        fontSize = 16.sp,
                        fontFamily = PanmenFontFamily,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 15.sp,
                        letterSpacing = 0.sp
                    )
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = searchTransitionActive,
                enter = slideInHorizontally { -it * 2 } + fadeIn(),
                exit = slideOutHorizontally { -it * 2 } + fadeOut()
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_back),
                    contentDescription = null,
                    tint = Color(0xFF2A211D),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // 中间搜索栏
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .noRippleClickable(onClick = onSearchClick),
            color = Color(0xFFF3E9DD), // 浅米色
            shape = RoundedCornerShape(23.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "搜索模板和作品",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        AnimatedVisibility(
            visible = !searchTransitionActive,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it * 2 } + fadeOut()
        ) {
            Icon(
                painter = painterResource(
                    id = if (hasUnreadNotifications) {
                        R.drawable.ic_notification2
                    } else {
                        R.drawable.ic_notification
                    }
                ),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier
                    .size(24.dp)
                    .noRippleClickable(onClick = onNotificationClick),
            )
        }
    }
}

@Composable
fun PromotionCard(bannerUrls: List<String> = emptyList()) {
    val pageCount = bannerUrls.size.takeIf { it > 0 } ?: 1
    var savedPage by rememberSaveable { mutableStateOf(0) }
    val pagerState = rememberPagerState(
        initialPage = savedPage.coerceIn(0, pageCount - 1),
        pageCount = { pageCount }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        savedPage = pagerState.currentPage
    }

    LaunchedEffect(pagerState, pageCount) {
        if (pageCount <= 1) return@LaunchedEffect

        while (true) {
            delay(3500)
            if (!pagerState.isScrollInProgress) {
                val nextPage = (pagerState.currentPage + 1) % pageCount
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2.4f)
                .clip(RoundedCornerShape(20.dp))
                .background(CreamYellow)
        ) { page ->
            val remoteUrl = bannerUrls.getOrNull(page)
            if (remoteUrl != null) {
                AsyncImage(
                    model = remoteUrl,
                    contentDescription = "Promotion banner ${page + 1}",
                    error = painterResource(id = R.drawable.banner_1),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.banner_1),
                    contentDescription = "Promotion banner ${page + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { index ->
                val isSelected = index == pagerState.currentPage
                val indicatorWidth = animateDpAsState(
                    targetValue = if (isSelected) 16.dp else 6.dp,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "indicatorWidth"
                )
                val indicatorColor = animateColorAsState(
                    targetValue = if (isSelected) Color(0xFFAE2524) else Color(0xFFD8C9B8),
                    animationSpec = spring(
                        dampingRatio = 0.9f,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "indicatorColor"
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .noRippleClickable {
                            if (index != pagerState.currentPage) {
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            }
                        }
                        .background(indicatorColor.value)
                        .size(
                            width = indicatorWidth.value,
                            height = 6.dp
                        )
                )
            }
        }
    }
}

// 2. 修改 QuickActionGrid，传递点击事件
@Composable
fun QuickActionGrid(onNavigateToJieFu: () -> Unit,
                    onNavigateToMiaoXiang: () -> Unit, // <-- 加上这个参数
                    onNavigateToKePu: () -> Unit, // <-- 加上参数
                    onNavigateToChallenge: () -> Unit // <-- 加上参数

                    ) {
    // <-- 修改这里
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // 给揭福按钮加上 onClick
        ActionItem("揭福", "ic_game", onClick = onNavigateToJieFu) // 这里的字符串是占位符
        // 给妙想加上 onClick
        ActionItem("妙想", "ic_greatthink", onClick = onNavigateToMiaoXiang)
//      // 加点击
        ActionItem("科普", "ic_popscience", onClick = onNavigateToKePu)
        //加点击
        ActionItem("挑战", "ic_challenge", onClick = onNavigateToChallenge)
    }
}


// 3. 修改 ActionItem，让它支持被点击
@Composable
fun ActionItem(label: String, iconPlaceholder: String, onClick: () -> Unit = {}) {
    // <-- 增加 onClick 参数
    val iconRes = when (iconPlaceholder) {
        "ic_game" -> R.drawable.ic_game
        "ic_greatthink" -> R.drawable.ic_greatthink
        "ic_popscience" -> R.drawable.ic_popscience
        "ic_challenge" -> R.drawable.ic_challenge
        else -> R.drawable.ic_game
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.noRippleClickable(onClick = onClick)// <-- 添加点击修饰符
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
//            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = label,
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.Center),
                    contentScale = ContentScale.Fit
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color(0xFF383838)
        )
    }
}


@Preview(showBackground = true, device = "spec:width=1080px,height=2340px,dpi=440")
@Composable
fun HomeScreenPreview() {
    // 这里包裹你的主题
    MaterialTheme {
        HomeScreen()
    }
}

