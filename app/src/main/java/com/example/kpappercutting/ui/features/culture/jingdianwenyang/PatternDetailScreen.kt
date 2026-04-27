package com.example.kpappercutting.ui.features.culture.jingdianwenyang

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.ui.features.culture.CulturePatternUiModel
import com.example.kpappercutting.ui.noRippleClickable

import com.example.kpappercutting.ui.features.culture.PatternStep

@Composable
fun PatternDetailScreen(
    patternData: CulturePatternUiModel,
    onBack: () -> Unit
) {
    val bgColor = Color(0xFFFAFAFA) // 整体背景色
    val titleColor = Color(0xFF333333)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
    ) {
        // --- 1. 顶部导航栏 ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "返回",
                tint = Color.Gray,
                modifier = Modifier
                    .size(28.dp)
                    .noRippleClickable { onBack() }
            )
            Text(
                text = patternData.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.size(28.dp)) // 占位保持标题绝对居中
        }

        // --- 核心滚动内容区 ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // 没有数据时的空状态保护
            if (patternData.steps.isEmpty()) {
                Text("暂无教程数据", modifier = Modifier.padding(top = 40.dp))
                return@Column
            }

            // --- 2. 折剪教学模块 ---
            Text("折剪教学", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Spacer(modifier = Modifier.height(16.dp))
            TutorialCard(patternData)

            Spacer(modifier = Modifier.height(32.dp))

            // --- 3. 掌握练习模块 (互动小游戏) ---
            Text("掌握练习", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Spacer(modifier = Modifier.height(16.dp))
            PracticeCard(patternData)

            Spacer(modifier = Modifier.height(40.dp)) // 底部留白
        }
    }
}

// --- 折剪教学卡片 ---
@Composable
private fun TutorialCard(patternData: CulturePatternUiModel) {
    val cardBgColor = Color(0xFFFDFBF7)
    val cardBorderColor = Color(0xFFEFE6D5)

    val pagerState = rememberPagerState(pageCount = { patternData.steps.size })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cardBorderColor, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(cardBgColor)
            .padding(vertical = 24.dp)
    ) {
        // Pager 轮播区域
        HorizontalPager(state = pagerState) { page ->
            val step = patternData.steps[page]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 步骤口诀
                val circleNumber = arrayOf("①", "②", "③", "④", "⑤").getOrElse(page) { "${page+1}" }
                Text(
                    text = "$circleNumber${step.instruction}",
                    color = Color(0xFF8B7765),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                // 步骤配图
                Image(
                    painter = painterResource(id = step.imageResId),
                    contentDescription = null,
                    modifier = Modifier
                        .size(160.dp)
                        .background(Color(0xFFF4EFE6)), // 配图底色
                    contentScale = ContentScale.Fit
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 自定义指示器 (圆点/长条)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(patternData.steps.size) { iteration ->
                val isSelected = pagerState.currentPage == iteration
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isSelected) Color(0xFFC4A482) else Color(0xFFE6DBCB))
                        .size(if (isSelected) 16.dp else 6.dp, 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 总介绍文本
        Text(
            text = patternData.generalDescription,
            fontSize = 13.sp,
            color = Color(0xFF666666),
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

// --- 掌握练习卡片 (互动排序游戏) ---
@Composable
private fun PracticeCard(patternData: CulturePatternUiModel) {
    val context = LocalContext.current
    val cardBgColor = Color(0xFFFDFBF7)
    val cardBorderColor = Color(0xFFEFE6D5)
    val emptyBoxBg = Color(0xFFF4EFE6)

    // 初始化时打乱图片顺序 (保存打乱后的 step 对象)
    val shuffledStepNumbers by rememberSaveable(patternData.title) {
        mutableStateOf(patternData.steps.shuffled().map(PatternStep::stepNumber))
    }
    val shuffledSteps = remember(patternData.steps, shuffledStepNumbers) {
        shuffledStepNumbers.mapNotNull { stepNumber ->
            patternData.steps.firstOrNull { it.stepNumber == stepNumber }
        }
    }

    // 用户当前放置在上方目标框里的项 (存的是 shuffledSteps 中的对象)
    var targetSlotNumbers by rememberSaveable(patternData.title) { mutableStateOf(emptyList<Int>()) }
    val targetSlots = remember(patternData.steps, targetSlotNumbers) {
        targetSlotNumbers.mapNotNull { stepNumber ->
            patternData.steps.firstOrNull { it.stepNumber == stepNumber }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cardBorderColor, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(cardBgColor)
            .padding(20.dp)
    ) {
        Text("请点击下方图片按正确步骤排序", color = Color(0xFF8B7765), fontSize = 15.sp)
        Spacer(modifier = Modifier.height(24.dp))

        // 1. 上排：目标放置框 (空框或已选择的图片)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 0 until patternData.steps.size) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(emptyBoxBg)
                        .noRippleClickable {
                            // 点击上方已放置的图片，将其退回下方
                            if (i < targetSlots.size) {
                                val itemToRemove = targetSlots[i]
                                targetSlotNumbers = targetSlotNumbers - itemToRemove.stepNumber
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (i < targetSlots.size) {
                        Image(
                            painter = painterResource(id = targetSlots[i].imageResId),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 2. 下排：源图片框 (带序号背景的供选择项)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            shuffledSteps.forEachIndexed { index, step ->
                val isSelected = targetSlots.contains(step)
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(if (isSelected) Color.Transparent else Color(0xFFF3E7DD))
                        .noRippleClickable(enabled = !isSelected) {
                            // 点击下方未被选择的图片，将其按顺序放入上方框中
                            if (targetSlots.size < patternData.steps.size) {
                                targetSlotNumbers = targetSlotNumbers + step.stepNumber
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!isSelected) {
                        Image(
                            painter = painterResource(id = step.imageResId),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            alpha = 0.8f // 源图片稍微透明一点，或者根据你的UI直接全显
                        )
                        // 下方的 ①②③④ 序号装饰 (可根据需求保留或去掉)
                        val circleNumber = arrayOf("①", "②", "③", "④").getOrElse(index) { "${index+1}" }
                        Text(text = circleNumber, color = Color(0xFFA37059), fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 3. 提交检查按钮
        Button(
            onClick = {
                if (targetSlots.size < patternData.steps.size) {
                    Toast.makeText(context, "请先完成排序喔~", Toast.LENGTH_SHORT).show()
                } else {
                    // 判断排序是否正确
                    val isCorrect = targetSlots == patternData.steps
                    if (isCorrect) {
                        Toast.makeText(context, "太棒了！排序完全正确！", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "哎呀，顺序不对，再试一次吧！", Toast.LENGTH_SHORT).show()
                        targetSlotNumbers = emptyList() // 错误的话自动清空重来
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA82B2A)), // 深红色
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text("提交检查", fontSize = 16.sp, color = Color.White)
        }
    }
}
