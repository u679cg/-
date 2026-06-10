package com.example.kpappercutting.ui.features.home.jiefu

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.R
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.ui.components.AppAsyncImage
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.model.FortuneCardDto
import com.example.kpappercutting.ui.theme.PaperRed
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

private val BASE_CARD_WIDTH: Dp = 180.dp
private val BASE_CARD_HEIGHT: Dp = 250.dp
private const val BASE_CARD_ASPECT_RATIO = 180f / 250f

enum class CardState {
    FACE_DOWN,
    FLIPPING,
    FACE_UP,
    COLLECTED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JieFuScreen(
    onBack: () -> Unit,
    refreshKey: Int = 0,
    viewModel: JieFuViewModel = viewModel()
) {
    val uiState = viewModel.uiState
    val response = uiState.response
    val todayCard = response?.todayCard
    val collectedCards = response?.collectedCards.orEmpty()
    val context = LocalContext.current
    val userId = UserSession.currentUser?.id ?: 0L
    var cardState by remember { mutableStateOf(CardState.FACE_DOWN) }
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    val collectedCardBounds = remember { mutableStateMapOf<Long, FortuneCardBounds>() }
    var popupCard by remember { mutableStateOf<FortunePopupState?>(null) }

    val rotationAnim = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(refreshKey) {
        viewModel.refresh(showLoading = viewModel.uiState.response == null)
    }

    LaunchedEffect(todayCard?.id, todayCard?.displayDate, response?.isCollected) {
        val revealed = todayCard?.let { isFortuneRevealed(context, userId, it.displayDate) } == true
        cardState = when {
            todayCard == null -> CardState.FACE_DOWN
            response?.isCollected == true -> CardState.COLLECTED
            revealed -> CardState.FACE_UP
            else -> CardState.FACE_DOWN
        }
        rotationAnim.snapTo(if (cardState == CardState.FACE_DOWN) 0f else 900f)
    }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            val nextDate = LocalDate.now()
            if (nextDate != currentDate) {
                currentDate = nextDate
                viewModel.refresh()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                "揭福",
                                color = PaperRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                modifier = Modifier.padding(end = 48.dp)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(painter = painterResource(id = R.drawable.ic_back), contentDescription = "返回", tint = Color.Gray)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            containerColor = Color(0xFFFCF9F2)
        ) { paddingValues ->
            // 使用 Column 自顶向下布局，不再使用 weight 居中，确保上方元素不动！
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

            // 1. 卡牌与顶部标题栏的固定间距（你可以在这里微调上移的高度）
            Spacer(modifier = Modifier.height(20.dp))

            // 2. 核心卡牌 (尺寸调小，位置绝对固定)
            Box(
                modifier = Modifier
                    .size(width = 180.dp, height = 250.dp) // 更小更精致的比例
                    .graphicsLayer {
                        rotationY = rotationAnim.value
                        cameraDistance = 12f * density
                    }
                    .clickable(
                        enabled = cardState == CardState.FACE_DOWN && todayCard != null && !uiState.isLoading
                    ) {
                        cardState = CardState.FLIPPING
                        coroutineScope.launch {
                            markFortuneRevealed(context, userId, todayCard?.displayDate.orEmpty())
                            rotationAnim.animateTo(
                                targetValue = 900f,
                                animationSpec = tween(1500, easing = FastOutSlowInEasing)
                            )
                            cardState = CardState.FACE_UP
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (cardState == CardState.FACE_DOWN && todayCard != null) {
                    GlowingEffect()
                }
                val isFaceUp = (rotationAnim.value % 360) in 90f..270f
                if (!isFaceUp) {
                    CardFaceDown(
                        text = when {
                            uiState.isLoading -> "加载今日福运"
                            todayCard == null -> "暂时没有福运"
                            else -> "揭开今日福运"
                        }
                    )
                } else {
                    Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                        todayCard?.let { CardFaceUp(card = it) }
                    }
                }
            }

            // 3. 收集按钮区域 (负责动态撑开/收起，挤压下方的抽屉)
            // 注意：当状态变成 COLLECTED 时，这里会变成 false，触发 shrinkVertically 动画，抽屉就会被吸上来！
            AnimatedVisibility(
                visible = cardState == CardState.FACE_UP && todayCard != null && response?.isCollected != true,
                enter = expandVertically(tween(500)) + fadeIn(tween(500)),
                exit = shrinkVertically(tween(400)) + fadeOut(tween(200))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // 按钮距上方卡牌的距离
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            viewModel.collect(
                                onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                            )
                        },
                        enabled = !uiState.isCollecting,
                        colors = ButtonDefaults.buttonColors(containerColor = PaperRed),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(44.dp) // 按钮也稍微精致一点
                    ) {
                        Text(
                            if (uiState.isCollecting) "收集中..." else "点击收集",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 28.dp)
                        )
                    }
                }
            }

            // 4. 卡牌/按钮 与 抽屉之间的“保底”间距
            Spacer(modifier = Modifier.height(28.dp))

            // 5. 下半部分：收集网格（抽屉）
            // weight(1f) 会自动填满屏幕下方所有剩余空间，自然受到上方按钮的影响
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.0f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 抽屉的灰色小短横指示器
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 12.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0E0E0))
                    )

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val horizontalPadding = when {
                                maxWidth < 360.dp -> 20.dp
                                maxWidth < 430.dp -> 28.dp
                                else -> 36.dp
                            }
                            val cardMinWidth = when {
                                maxWidth < 360.dp -> 76.dp
                                maxWidth < 430.dp -> 88.dp
                                else -> 104.dp
                            }
                            val gridGap = when {
                                maxWidth < 360.dp -> 12.dp
                                maxWidth < 430.dp -> 16.dp
                                else -> 20.dp
                            }

                            // 抽屉内部内容区域，根据屏幕宽度调整留白、卡片宽度和列数
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = horizontalPadding, end = horizontalPadding, top = 8.dp, bottom = 0.dp)
                            ) {
                                Text(
                                    text = "我的剪纸历（${collectedCards.size}）",
                                    fontSize = 17.sp,
                                    color = Color(0xFF333333),
                                    modifier = Modifier.padding(bottom = gridGap)
                                )

                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = cardMinWidth),
                                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                                    verticalArrangement = Arrangement.spacedBy(gridGap),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(collectedCards, key = { it.id }) { card ->
                                        SlotItem(
                                            card = card,
                                            isSelectedForPopup = popupCard?.card?.id == card.id,
                                            onBoundsChanged = { bounds -> collectedCardBounds[card.id] = bounds },
                                            onClick = {
                                                val bounds = collectedCardBounds[card.id] ?: return@SlotItem
                                                popupCard = FortunePopupState(card, bounds)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        popupCard?.let { state ->
            FortuneCardPopupOverlay(
                state = state,
                onClosed = { popupCard = null }
            )
        }
    }
}

@Composable
fun GlowingEffect() {
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f, // 因为卡片小了，光晕也收敛一点
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .background(Color(0xFFFFD5D5), shape = RoundedCornerShape(20.dp))
    )
}

@Composable
fun CardFaceDown(text: String) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp),
        color = PaperRed,
        border = BorderStroke(2.dp, Color(0xFFD9A05B))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text.toList().joinToString("\n"),
                color = Color.White,
                fontSize = 18.sp,
                lineHeight = 28.sp,
                letterSpacing = 4.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun CardFaceUp(card: FortuneCardDto) {
    FortuneCardFaceBase(
        card = card,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun FortuneCardFaceBase(
    card: FortuneCardDto,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(PaperRed, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (card.fullPatternImageUrl != null) {
                    AppAsyncImage(
                        model = card.fullPatternImageUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("图案", color = Color.White, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(card.lunarDate, fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(2.dp))

            // 解决换行问题：强行限制 1 行，并根据宽度自适应
            Text(
                text = "【${card.solarTerm}】",
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = PaperRed,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "宜：${card.suitableEvents}",
                fontSize = 12.sp,
                color = PaperRed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScaledFortuneCardFace(
    card: FortuneCardDto,
    width: Dp,
    modifier: Modifier = Modifier
) {
    val scale = width / BASE_CARD_WIDTH
    val height = width / BASE_CARD_ASPECT_RATIO

    Box(
        modifier = modifier.size(width = width, height = height),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = BASE_CARD_WIDTH, height = BASE_CARD_HEIGHT)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            FortuneCardFaceBase(
                card = card,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SlotItem(
    card: FortuneCardDto,
    isSelectedForPopup: Boolean,
    onBoundsChanged: (FortuneCardBounds) -> Unit,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                val size = coordinates.size
                onBoundsChanged(
                    FortuneCardBounds(
                        centerX = position.x + size.width / 2f,
                        centerY = position.y + size.height / 2f,
                        width = size.width.toFloat(),
                        height = size.height.toFloat()
                    )
                )
            }
            .graphicsLayer { alpha = if (isSelectedForPopup) 0f else 1f }
            .clickable(onClick = onClick)
    ) {
        CollectedCardImage(
            card = card,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CollectedCardImage(
    card: FortuneCardDto,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PaperRed,
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (card.fullPatternImageUrl != null) {
                AppAsyncImage(
                    model = card.fullPatternImageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text("图案", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun FortuneCardPopupOverlay(
    state: FortunePopupState,
    onClosed: () -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val progress = remember(state.card.id, state.origin) { Animatable(0f) }
    val pulse = remember(state.card.id, state.origin) { Animatable(1f) }
    var closing by remember(state.card.id, state.origin) { mutableStateOf(false) }
    var arrived by remember(state.card.id, state.origin) { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(state.card.id, state.origin) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = LinearEasing)
        )
        arrived = true
    }

    LaunchedEffect(arrived, closing) {
        if (arrived && !closing) {
            while (true) {
                pulse.animateTo(1.1f, animationSpec = tween(820, easing = FastOutSlowInEasing))
                pulse.animateTo(1f, animationSpec = tween(820, easing = FastOutSlowInEasing))
            }
        } else {
            pulse.animateTo(1f, animationSpec = tween(120, easing = FastOutSlowInEasing))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.34f * progress.value))
            .clickable {
                if (closing) return@clickable
                closing = true
                coroutineScope.launch {
                    progress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 360, easing = LinearEasing)
                    )
                    onClosed()
                }
            }
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val targetWidthPx = screenWidthPx * 0.5f
        val cardWidthPx = lerp(state.origin.width, targetWidthPx, progress.value)
        val cardHeightPx = cardWidthPx / BASE_CARD_ASPECT_RATIO
        val centerX = lerp(state.origin.centerX, screenWidthPx / 2f, progress.value)
        val centerY = lerp(state.origin.centerY, screenHeightPx / 2f, progress.value)
        val cardWidthDp = with(density) { cardWidthPx.toDp() }
        val cardHeightDp = with(density) { cardHeightPx.toDp() }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (centerX - cardWidthPx / 2f).roundToInt(),
                        y = (centerY - cardHeightPx / 2f).roundToInt()
                    )
                }
                .size(width = cardWidthDp, height = cardHeightDp)
                .graphicsLayer {
                    val popupPulse = if (arrived && !closing) pulse.value else 1f
                    scaleX = popupPulse
                    scaleY = popupPulse
                }
        ) {
            ScaledFortuneCardFace(
                card = state.card,
                width = cardWidthDp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

data class FortuneCardBounds(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float
)

data class FortunePopupState(
    val card: FortuneCardDto,
    val origin: FortuneCardBounds
)

private fun lerp(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

private fun fortunePrefs(context: Context) = context.getSharedPreferences("fortune_prefs", Context.MODE_PRIVATE)

private fun fortuneRevealKey(userId: Long, displayDate: String): String {
    return "revealed_${userId}_$displayDate"
}

private fun isFortuneRevealed(context: Context, userId: Long, displayDate: String): Boolean {
    if (displayDate.isBlank()) return false
    return fortunePrefs(context).getBoolean(fortuneRevealKey(userId, displayDate), false)
}

private fun markFortuneRevealed(context: Context, userId: Long, displayDate: String) {
    if (displayDate.isBlank()) return
    fortunePrefs(context).edit().putBoolean(fortuneRevealKey(userId, displayDate), true).apply()
}
