package com.example.kpappercutting.ui.features.home.jiefu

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable
import kotlinx.coroutines.launch

enum class CardState {
    FACE_DOWN,
    FLIPPING,
    FACE_UP,
    COLLECTED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JieFuScreen(onBack: () -> Unit) {
    var cardState by rememberSaveable { mutableStateOf(CardState.FACE_DOWN) }
    var collectedCount by rememberSaveable { mutableStateOf(0) }

    val rotationAnim = remember { Animatable(if (cardState == CardState.FACE_DOWN) 0f else 180f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(cardState) {
        val targetRotation = if (cardState == CardState.FACE_DOWN) 0f else 180f
        if (rotationAnim.targetValue != targetRotation || rotationAnim.value != targetRotation) {
            rotationAnim.snapTo(targetRotation)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "揭福",
                            color = Color(0xFFB02621),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(end = 48.dp)
                        )
                    }
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = Color.Gray)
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
                    .size(width = 170.dp, height = 230.dp) // 更小更精致的比例
                    .graphicsLayer {
                        rotationY = rotationAnim.value
                        cameraDistance = 12f * density
                    }
                    .noRippleClickable(
                        enabled = cardState == CardState.FACE_DOWN
                    ) {
                        cardState = CardState.FLIPPING
                        coroutineScope.launch {
                            rotationAnim.animateTo(
                                targetValue = 180f,
                                animationSpec = tween(1500, easing = FastOutSlowInEasing)
                            )
                            cardState = CardState.FACE_UP
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (cardState == CardState.FACE_DOWN) {
                    GlowingEffect()
                }
                val isFaceUp = (rotationAnim.value % 360) in 90f..270f
                if (!isFaceUp) {
                    CardFaceDown()
                } else {
                    Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                        CardFaceUp()
                    }
                }
            }

            // 3. 收集按钮区域 (负责动态撑开/收起，挤压下方的抽屉)
            // 注意：当状态变成 COLLECTED 时，这里会变成 false，触发 shrinkVertically 动画，抽屉就会被吸上来！
            AnimatedVisibility(
                visible = cardState == CardState.FACE_UP,
                enter = expandVertically(tween(500)) + fadeIn(tween(500)),
                exit = shrinkVertically(tween(400)) + fadeOut(tween(200))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // 按钮距上方卡牌的距离
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            cardState = CardState.COLLECTED
                            collectedCount += 1
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621)),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(44.dp) // 按钮也稍微精致一点
                    ) {
                        Text(
                            "点击收集",
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 28.dp)
                        )
                    }
                }
            }

            // 4. 卡牌/按钮 与 抽屉之间的“保底”间距
            Spacer(modifier = Modifier.height(24.dp))

            // 5. 下半部分：收集网格（抽屉）
            // weight(1f) 会自动填满屏幕下方所有剩余空间，自然受到上方按钮的影响
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .ambientShadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    )
                    .weight(1.0f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
                shadowElevation = 0.dp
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

                    // 抽屉内部内容区域 (增加左右留白，增加元素间距，制造呼吸感)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 0.dp)
                    ) {
                        Text(
                            text = "我的剪纸历（12）",
                            fontSize = 17.sp,
                            color = Color(0xFF333333),
                            modifier = Modifier.padding(bottom = 20.dp)
                        )

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(20.dp), // 间距拉大，卡槽变小，增加呼吸感
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(12) { index ->
                                val isSlotFilled = index < collectedCount
                                SlotItem(isSlotFilled)
                            }
                        }
                    }
                }
            }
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
fun CardFaceDown() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFB02621),
        border = BorderStroke(2.dp, Color(0xFFD9A05B))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "点击揭开今日福运".toList().joinToString("\n"),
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
fun CardFaceUp() {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .ambientShadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 0.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp) // 图案再调小一点
                    .background(Color(0xFFB02621), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("图案", color = Color.White, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("庚子年 · 腊月初八", fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(8.dp))

            // 解决换行问题：强行限制 1 行，并根据宽度自适应
            Text(
                text = "【谷雨 · 喜鹊登梅】",
                fontSize = 15.sp, // 字体稍微减小
                maxLines = 1,     // 绝不换行
                overflow = TextOverflow.Ellipsis,
                color = Color(0xFFB02621),
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text("宜：祈福、纳财", fontSize = 12.sp, color = Color(0xFFB02621))
        }
    }
}

@Composable
fun SlotItem(isFilled: Boolean) {
    Box(
        modifier = Modifier
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFilled) Color(0xFFB02621) else Color(0xFFF3E9DD)),
        contentAlignment = Alignment.Center
    ) {
        if (isFilled) {
            Text("已集", color = Color.White, fontSize = 12.sp)
        }
    }
}

@Preview(showBackground = true, device = "spec:width=1080px,height=2340px,dpi=440")
@Composable
fun HomeScreenPreview() {
    // 这里包裹你的主题
    MaterialTheme {
        JieFuScreen { }
    }
}
