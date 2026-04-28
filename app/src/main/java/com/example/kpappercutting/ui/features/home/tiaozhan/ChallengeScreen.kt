package com.example.kpappercutting.ui.features.home.tiaozhan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.ambientShadow

@Composable
fun ChallengeScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    Scaffold(
        // 🚨 核心改动：不再使用 topBar 插槽！自己手动管理返回按钮图层！
        topBar = { },
        bottomBar = {
            // ================= 吸底悬浮栏（保持在最顶层） =================
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFFE0E0E0))
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambientShadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(0.dp)
                        ),
                    color = Color.White,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { /* TODO: 跳转社区发布页 */ },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB02621)),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .height(48.dp)
                                .width(160.dp)
                        ) {
                            Text("参与挑战", fontSize = 16.sp, color = Color.White)
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFFCF9F2)
    ) { paddingValues ->
        // 使用 Box 堆叠图层
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues) // 保留底部 padding 防吸底栏遮挡
        ) {
            // 返回按钮需要位于滚动白卡之上，否则透明滚动区域会拦截点击。
            NoRippleIconButton(
                onClick = onBack,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 12.dp, top = 8.dp)
                    .zIndex(2f)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = Color.Gray)
            }

            // ================= 1. 底层图层：返回按钮 + 背景内容 (zIndex 默认较低) =================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 适配系统状态栏的高度，防止返回按钮顶到时间显示区域
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(68.dp))

                Surface(
                    color = Color(0xFFB02621),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Text(
                        text = "限时挑战 · 节气篇",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "春分 · 剪燕",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFB02621),
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .width(32.dp + 20.dp + 20.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFD6D6D6))
                                .border(2.dp, Color(0xFFFCF9F2), CircleShape).align(Alignment.CenterStart).zIndex(3f)
                        )
                        Box(
                            modifier = Modifier.size(32.dp).offset(x = 20.dp).clip(CircleShape).background(Color(0xFFC4C4C4))
                                .border(2.dp, Color(0xFFFCF9F2), CircleShape).zIndex(2f)
                        )
                        Box(
                            modifier = Modifier.size(32.dp).offset(x = 40.dp).clip(CircleShape).background(Color(0xFFE0E0E0))
                                .border(2.dp, Color(0xFFFCF9F2), CircleShape).zIndex(1f)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    Text("100+人已参与挑战", fontSize = 13.sp, color = Color(0xFF888888))
                }
            }

            // ================= 2. 顶层图层：可覆盖滑动的白卡 (zIndex 更高) =================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f) // 🚨 强制设置为顶层！
                    .verticalScroll(rememberScrollState())
            ) {
                // 透明占位区：高度设置为 260dp (因为加入了返回按钮，背景变高了，占位也要变高)
                Spacer(modifier = Modifier.height(280.dp))

                // 白卡本体
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambientShadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                        ),
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    shadowElevation = 0.dp // 白卡的阴影会盖在后面的内容上
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                    ) {
                        // ---- 顶部提示滑动的小短横 ----
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE0E0E0))
                            )
                        }

                        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                            // ---- 主题介绍区块 ----
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(22.dp)
                                        .background(Color(0xFFB02621))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("主题", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB02621))
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "春分至，燕归来。春分是剪纸艺人心中最灵动的时刻。我们邀请你用指尖划过红纸，裁出一双归家衔泥的轻燕，或是柳梢头的一抹新绿。",
                                fontSize = 16.sp,
                                color = Color(0xFF555555),
                                lineHeight = 26.sp,
                                textAlign = TextAlign.Justify,
                                modifier = Modifier.padding(start = 15.dp)
                            )

                            Spacer(modifier = Modifier.height(40.dp))

                            // ---- 灵感素材区块 ----
                            Text("灵感素材", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB02621), modifier = Modifier.padding(bottom = 16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f).aspectRatio(0.85f).clip(RoundedCornerShape(12.dp)).background(Color(0xFFDCEBCA)), contentAlignment = Alignment.Center) {
                                    Text("灵感参考 1", color = Color(0xFF7A9E58))
                                }
                                Box(modifier = Modifier.weight(1f).aspectRatio(0.85f).clip(RoundedCornerShape(12.dp)).background(Color(0xFFDCEBCA)), contentAlignment = Alignment.Center) {
                                    Text("灵感参考 2", color = Color(0xFF7A9E58))
                                }
                            }

                            Spacer(modifier = Modifier.height(40.dp))

                            // ---- “到底了呦” 分割线 ----
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFEAEAEE)))
                                Text(
                                    text = "到底了呦",
                                    fontSize = 12.sp,
                                    color = Color(0xFFBBBBBB),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFEAEAEE)))
                            }
                        }
                    }
                }
            }
        }
    }
}
