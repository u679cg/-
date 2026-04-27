package com.example.kpappercutting.ui.features.home.kepu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.ambientShadow
import com.example.kpappercutting.ui.noRippleClickable

// 知识卡片的数据模型
data class KnowledgeItem(
    val id: Int,
    val title: String,
    val content: String,
    val isRead: Boolean = false // 是否被点击过
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KePuScreen(onBack: () -> Unit) {
    val initialKnowledgeList = remember {
        listOf(
            KnowledgeItem(1, "剪纸指路", "陕北、山西一带，过去窑洞门上贴不同剪纸，外人一看就知道：这家是新婚、生子、祝寿，还是办丧事，相当于古代的“家庭状态公告牌”。", false),
            KnowledgeItem(2, "生肖信仰", "剪纸中最常见的题材之一是十二生肖。古人相信把生肖剪出来贴在窗户上，能祈求风调雨顺、辟邪消灾。", false),
            KnowledgeItem(3, "水传剪纸", "有一种罕见的“水传剪纸”，是将剪好的图案放在水面上，利用水的张力让它展开，极具观赏性。", false),
            KnowledgeItem(4, "非遗传承", "中国剪纸在2009年被联合国教科文组织列入《人类非物质文化遗产代表作名录》。", false),
            KnowledgeItem(5, "占位知识", "这是科普内容的详细描述...", false),
            KnowledgeItem(6, "占位知识", "这是科普内容的详细描述...", false),
            KnowledgeItem(7, "占位知识", "这是科普内容的详细描述...", false),
            KnowledgeItem(8, "占位知识", "这是科普内容的详细描述...", false),
            KnowledgeItem(9, "占位知识", "这是科普内容的详细描述...", false),
            KnowledgeItem(10, "占位知识", "这是科普内容的详细描述...", false),
            KnowledgeItem(11, "占位知识", "这是科普内容的详细描述...", false),
            KnowledgeItem(12, "占位知识", "这是科普内容的详细描述...", false)
        )
    }

    // 模拟数据：生成 12 个小知识，前几个有真实数据，后面的作为占位
    // 使用 mutableStateListOf 以便点击时能够触发 UI 更新
    val knowledgeList = rememberSaveable(
        saver = listSaver(
            save = { state -> state.map(KnowledgeItem::isRead) },
            restore = { readStates ->
                mutableStateListOf<KnowledgeItem>().apply {
                    initialKnowledgeList.forEachIndexed { index, item ->
                        add(item.copy(isRead = readStates.getOrNull(index) as? Boolean ?: false))
                    }
                }
            }
        )
    ) {
        mutableStateListOf<KnowledgeItem>().apply {
            addAll(initialKnowledgeList)
        }
    }

    // 状态：当前正在展示弹窗的知识项（为 null 时不显示弹窗）
    var selectedItemId by rememberSaveable { mutableStateOf<Int?>(null) }
    // 状态：是否显示“我的阅览”提示（简易实现）
    var showHistoryDialog by rememberSaveable { mutableStateOf(false) }

    // 计算已点亮的数量
    val readCount = knowledgeList.count { it.isRead }
    val totalCount = knowledgeList.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "科普",
                            color = Color(0xFFB02621),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = Color.Gray)
                    }
                },
                actions = {
                    // 右上角的收藏星星
                    NoRippleIconButton(onClick = { showHistoryDialog = true }) {
                        Icon(Icons.Filled.Star, contentDescription = "我的阅览", tint = Color(0xFFFFD54F), modifier = Modifier.size(28.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color(0xFFFCF9F2) // 奶油底色
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // 1. 进度条区域
            Text(
                text = "已点亮${readCount}个剪纸小知识",
                fontSize = 14.sp,
                color = Color(0xFF777777),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            // 自定义圆角双色进度条
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF3E9DD)) // 进度条底色
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (totalCount > 0) readCount.toFloat() / totalCount else 0f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Color(0xFFB02621)) // 进度条激活颜色
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 2. 小卡网格区域
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(knowledgeList) { index, item ->
                    KnowledgeCard(
                        item = item,
                        onClick = {
                            // 标记为已读，并保存回列表
                            knowledgeList[index] = item.copy(isRead = true)
                            // 触发弹窗
                            selectedItemId = knowledgeList[index].id
                        }
                    )
                }
            }
        }
    }

    // 3. 点击小卡的详情弹窗 (利用 Compose 的 Dialog 组件)
    val selectedItem = knowledgeList.firstOrNull { it.id == selectedItemId }
    if (selectedItem != null) {
        KnowledgeDetailDialog(
            item = selectedItem,
            onDismiss = { selectedItemId = null }
        )
    }

    // 4. 点击星星的“我的阅览”简易弹窗
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("我的阅览") },
            text = { Text("您今天一共点亮了 ${readCount} 个小知识！\n(第二天将重新刷新)") },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("知道了", color = Color(0xFFB02621))
                }
            },
            containerColor = Color(0xFFFCF9F2)
        )
    }
}

// 网格里的小卡组件
@Composable
fun KnowledgeCard(
    item: KnowledgeItem,
    onClick: () -> Unit
) {
    // 根据状态决定颜色
    val bgColor = if (item.isRead) Color(0xFFF0EBE1) else Color(0xFFFCF4E6)
    val borderColor = if (item.isRead) Color.Transparent else Color(0xFFFFE0A3) // 未读有黄边
    val textColor = if (item.isRead) Color(0xFFAAAAAA) else Color(0xFF8B5A2B) // 未读字深，已读字浅

    Surface(
        modifier = Modifier
            .aspectRatio(0.75f) // 卡片比例
            .noRippleClickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            // 如果是未读状态，且有标题，展示图案和文字
            if (!item.isRead && item.title != "占位知识") {
                // 模拟红色中国结图案
                Text(
                    text = "❀",
                    color = Color(0xFFB02621),
                    fontSize = 36.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    color = textColor,
                    fontWeight = FontWeight.Medium
                )
            } else if (item.isRead && item.title != "占位知识") {
                // 已读状态，图案和文字变灰暗
                Text(
                    text = "❀",
                    color = Color(0xFFD6C8B8),
                    fontSize = 36.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    color = textColor
                )
            }
        }
    }
}

// 科普详情弹窗 (完全还原图2效果：上方是卡片，下方是独立的X按钮)
@Composable
fun KnowledgeDetailDialog(
    item: KnowledgeItem,
    onDismiss: () -> Unit
) {
    // Dialog 自动处理背景变暗和拦截点击事件
    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // 弹窗主内容区
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFFF9F5EC), // 偏黄的温馨底色
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.title,
                        color = Color(0xFFB02621), // 剪纸红
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                    Text(
                        text = item.content,
                        color = Color(0xFF333333),
                        fontSize = 16.sp,
                        lineHeight = 26.sp,
                        textAlign = TextAlign.Justify
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 独立的关闭 X 按钮
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(56.dp)
                    .ambientShadow(
                        elevation = 4.dp,
                        shape = CircleShape
                    )
                    .noRippleClickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = Color.Black,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
