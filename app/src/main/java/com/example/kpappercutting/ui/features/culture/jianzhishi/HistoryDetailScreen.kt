package com.example.kpappercutting.ui.features.culture.jianzhishi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kpappercutting.data.model.CultureEra
import com.example.kpappercutting.R
@Composable
fun HistoryDetailScreen(
    eraData: CultureEra,
    onBack: () -> Unit
) {
    val darkRedBgColor = Color(0xFF4A1010) // 提取的深红背景色
    val scrollBgColor = Color(0xFFF7F2E8)  // 画卷奶油色
    val titleColor = Color(0xFF6A4E36)     // 竖排标题的棕色
    val textColor = Color(0xFF2C221A)      // 正文深褐色

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp

    // 1. 布局高度控制：画卷高度占屏幕的 70%，绝对不会遮挡顶部的返回按钮
    val scrollBoxHeight = screenHeight * 0.7f
    val verticalPadding = 48.dp // 画卷上下留白
    val contentMaxHeight = scrollBoxHeight - (verticalPadding * 2) // 正文和分割线的严格最高限制

    // 2. 正文文字样式配置
    val columnWidth = 280.dp // 每一列正文的固定宽度
    val bodyTextStyle = TextStyle(
        fontSize = 16.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Normal,
        color = textColor,
        textAlign = TextAlign.Justify // 两端对齐，排版更像古籍
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(darkRedBgColor)
    ) {
        // --- 核心区：中间的横向画卷 ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(scrollBoxHeight)
                .align(Alignment.Center)
                .background(scrollBgColor)
        ) {
            val scrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState) // 正常的从左往右滑动
                    .padding(vertical = verticalPadding, horizontal = 40.dp),
                verticalAlignment = Alignment.Top // 所有内容严格顶对齐
            ) {

                if (eraData.scrollSections.isEmpty()) {
                    Text("内容暂未开放", color = titleColor, modifier = Modifier.align(Alignment.CenterVertically))
                }

                val fullTitle = eraData.title + eraData.subtitle

                // 遍历每一个大段落 (简介、开篇等)
                eraData.scrollSections.forEachIndexed { index, section ->

                    // 【板块 1】：左侧的竖排大标题和括号Tag
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(end = 24.dp)
                    ) {
                        // 竖排标题 (如: 隋唐至五代)
                        VerticalTitle(text = fullTitle, color = titleColor)
                        Spacer(modifier = Modifier.height(24.dp))
                        // 竖排带括号的 Tag (如: (简介))
                        VerticalTag(tag = section.tag, color = titleColor)
                    }

                    // 【板块 2】：垂直分割线
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(contentMaxHeight) // 严格遵循最大高度
                            .background(titleColor.copy(alpha = 0.3f))
                    )

                    Spacer(modifier = Modifier.width(32.dp))

                    // 【板块 3】：核心科技 -> 正常横向排版，超出高度自动去右边分列！
                    MultiColumnTextLayout(
                        text = section.content,
                        textStyle = bodyTextStyle,
                        columnWidth = columnWidth,
                        maxHeight = contentMaxHeight
                    )

                    // 段落与段落之间留出大片距
                    if (index < eraData.scrollSections.lastIndex) {
                        Spacer(modifier = Modifier.width(60.dp))
                    }
                }

                // 画卷最右侧的留白
                Spacer(modifier = Modifier.width(40.dp))
            }
        }

        // --- 顶部返回按钮 (无遮挡) ---
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.15f))
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back),
                contentDescription = "返回",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * 【真正的神器】：智能多列文本排版器
 * 原理：利用 Compose 底层的 TextMeasurer，提前测算这段文本排版需要多高。
 * 根据每一行的高度坐标，计算出在这段规定的 contentMaxHeight 里能塞下几行。
 * 塞不下的字，直接截断，丢到下一个 Text 组件（即新的一列）里去排版。
 */
@Composable
fun MultiColumnTextLayout(
    text: String,
    textStyle: TextStyle,
    columnWidth: Dp,
    maxHeight: Dp
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    // 使用 TextMeasurer 测算分列数据
    val pages = remember(text, columnWidth, maxHeight, density, textStyle) {
        val columnWidthPx = with(density) { columnWidth.roundToPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }

        // 1. 先用设定的宽度，对全文进行一次虚拟排版，获取所有的行信息
        val textLayoutResult = textMeasurer.measure(
            text = AnnotatedString(text),
            style = textStyle,
            constraints = Constraints(maxWidth = columnWidthPx)
        )

        val pageStrings = mutableListOf<String>()
        var currentStartIndex = 0
        var currentStartY = 0f

        // 2. 遍历全文的每一行，判断这一行的底部有没有超出给定的高度底线
        for (i in 0 until textLayoutResult.lineCount) {
            val lineBottom = textLayoutResult.getLineBottom(i)

            // 如果这一行的底部坐标，减去当前列的起始Y坐标，大于了允许的最大高度 -> 说明该分页了！
            if (lineBottom - currentStartY > maxHeightPx && i > 0) {
                // 截取属于上一页的文字
                val endOffset = textLayoutResult.getLineEnd(i - 1)
                pageStrings.add(text.substring(currentStartIndex, endOffset))

                // 为下一页重置起点
                currentStartIndex = textLayoutResult.getLineStart(i)
                currentStartY = textLayoutResult.getLineTop(i)
            }
        }

        // 3. 把最后剩下的一点文字塞进最后一页
        if (currentStartIndex < text.length) {
            pageStrings.add(text.substring(currentStartIndex))
        }

        pageStrings
    }

    // 将算好的页面(列)，使用正常的横排 Text 渲染出来，中间加 Spacer
    Row(verticalAlignment = Alignment.Top) {
        pages.forEachIndexed { index, pageText ->
            Text(
                text = pageText,
                style = textStyle,
                modifier = Modifier
                    .width(columnWidth)
                    .height(maxHeight) // 限制统一高度
            )

            // 如果这一大段还没排完（还有下一列），列与列之间给间距
            if (index < pages.lastIndex) {
                Spacer(modifier = Modifier.width(32.dp))
            }
        }
    }
}

// --- 辅助组件：竖排大标题 ---
@Composable
private fun VerticalTitle(text: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        text.forEach { char ->
            Text(
                text = char.toString(),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                lineHeight = 32.sp
            )
        }
    }
}

// --- 辅助组件：竖排带括号的小Tag ---
@Composable
private fun VerticalTag(tag: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("(", fontSize = 14.sp, color = color)
        Spacer(modifier = Modifier.height(4.dp))
        tag.replace(" ", "").forEach { char ->
            Text(
                text = char.toString(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = color,
                lineHeight = 18.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(")", fontSize = 14.sp, color = color)
    }
}
