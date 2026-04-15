package com.example.kpappercutting.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import com.example.kpappercutting.ui.navigation.CreateNavButton
import com.example.kpappercutting.ui.navigation.SteeringBottomBar
import com.example.kpappercutting.ui.features.community.CommunityScreen
import com.example.kpappercutting.ui.features.creation.CreateRoute
import com.example.kpappercutting.ui.features.culture.CultureEraUiModel
import com.example.kpappercutting.ui.features.culture.CulturePatternUiModel
import com.example.kpappercutting.ui.features.culture.CultureScreen
import com.example.kpappercutting.ui.features.culture.jianzhishi.HistoryDetailScreen
import com.example.kpappercutting.ui.features.culture.jingdianwenyang.PatternDetailScreen
import com.example.kpappercutting.ui.features.home.HomeScreen
import com.example.kpappercutting.ui.features.home.jiefu.JieFuScreen
import com.example.kpappercutting.ui.features.home.kepu.KePuScreen
import com.example.kpappercutting.ui.features.home.miaoxiang.MiaoXiangScreen
import com.example.kpappercutting.ui.features.home.tiaozhan.ChallengeScreen
import com.example.kpappercutting.ui.features.profile.ProfileScreen

enum class Screen {
    Home, Culture, Create, Community, Profile, JieFu, MiaoXiang, KePu, Challenge,
    HistoryDetail, // <-- 新增详情页路由
    PatternDetail // <-- 新增经典纹样详情页路由
}

@Composable
fun AppSkeleton() {
    var currentScreen by remember { mutableStateOf(Screen.Home) }
    var previousScreen by remember { mutableStateOf(Screen.Home) }

    // <-- 新增：用于临时保存被点击的朝代数据，以便传递给详情页
    var selectedHistoryEraData by remember { mutableStateOf<CultureEraUiModel?>(null) }

    // 2. 新增：用于临时保存被点击的【纹样】数据
    var selectedPatternData by remember { mutableStateOf<CulturePatternUiModel?>(null) }

//默认页面都加tab，哪个页面不加tab，就在这一行补充currentScreen !=
    val showBottomBar = currentScreen != Screen.Create &&
            currentScreen != Screen.JieFu && currentScreen !=Screen.MiaoXiang && currentScreen != Screen.KePu && currentScreen != Screen.Challenge &&
            currentScreen != Screen.HistoryDetail && currentScreen != Screen.PatternDetail


    val cultureDrawBehindStatusBar = currentScreen == Screen.Culture ||
                                     currentScreen == Screen.HistoryDetail// Culture 页面不画在 StatusBar 下面的逻辑也要加上详情页（因为详情页自己有深色背景）


    fun navigateTo(screen: Screen) {
        if (screen == Screen.Create && currentScreen != Screen.Create) {
            previousScreen = currentScreen
        }
        currentScreen = screen
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (!cultureDrawBehindStatusBar) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.surface)
                    .align(Alignment.TopCenter)
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    val enterTransition = if (targetState == Screen.Create) {
                        slideInVertically(initialOffsetY = { it / 8 }) + fadeIn()
                    } else {
                        fadeIn()
                    }
                    val exitTransition = if (initialState == Screen.Create) {
                        slideOutVertically(targetOffsetY = { it / 8 }) + fadeOut()
                    } else {
                        fadeOut()
                    }
                    enterTransition togetherWith exitTransition
                },
                label = "screen_transition"
            ) { screen ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (screen == Screen.Culture) Modifier
                            else Modifier.statusBarsPadding()
                        )
//                        在外层框架 AppSkeleton.kt 中，还硬编码（写死）留出了 96dp 的空白高度给 Tab 栏。
//                        只要不是发布页 (Create......)，其他的页面统统在底部给我空出 96dp 的距离
                        .padding(bottom = if (screen == Screen.Create ||
                            screen == Screen.JieFu || screen == Screen.MiaoXiang || screen == Screen.KePu || screen == Screen.Challenge
                            || screen == Screen.HistoryDetail || screen == Screen.PatternDetail) 0.dp else 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (screen) {
                        Screen.Home -> HomeScreen(
                            onNavigateToJieFu = { navigateTo(Screen.JieFu) },
                            onNavigateToMiaoXiang = { navigateTo(Screen.MiaoXiang) }, // <-- 新增这行
                            onNavigateToKePu = { navigateTo(Screen.KePu) }, // <-- 新增这行
                            onNavigateToChallenge = { navigateTo(Screen.Challenge) } // <-- 新增这行

                        )
                        Screen.Culture -> {
                            // 4. 修改 CultureScreen 的调用，传入导航事件
                            CultureScreen(
                                onNavigateToDetail = { eraData ->
                                    selectedHistoryEraData = eraData
                                    navigateTo(Screen.HistoryDetail)
                                },
                                // 5. 补充前往纹样详情的回调
                                onNavigateToPatternDetail = { patternData ->
                                    selectedPatternData = patternData
                                    navigateTo(Screen.PatternDetail)
                                }
                            )
                        }


                        Screen.Create -> CreateRoute(
                            onBack = { currentScreen = previousScreen }
                        )
                        Screen.Community -> CommunityScreen()

                        Screen.Profile -> ProfileScreen()

                        Screen.JieFu -> JieFuScreen(
                            onBack = { currentScreen = Screen.Home }
                        )

                        // 新增妙想页面的路由，传入返回和去剪刻的回调
                        Screen.MiaoXiang -> MiaoXiangScreen(
                            onBack = { currentScreen = Screen.Home },
                            onNavigateToCreate = { navigateTo(Screen.Create) }
                        )

                        // 新增科普页面的路由,添加路由
                        Screen.KePu -> KePuScreen(
                            onBack = { currentScreen = Screen.Home }
                        )

                        // 新增挑战页面的路由
                        Screen.Challenge -> ChallengeScreen(
                            onBack = { currentScreen = Screen.Home }
                        )


                        // 5. 新增详情页的分发路由
                        Screen.HistoryDetail -> {
                            selectedHistoryEraData?.let { eraData ->
                                HistoryDetailScreen(
                                    eraData = eraData,
                                    onBack = { currentScreen = Screen.Culture } // 返回上一页
                                )
                            }
                        }

                        // 6. 新增纹样详情页分发
                        Screen.PatternDetail -> {
                            selectedPatternData?.let { patternData ->
                                PatternDetailScreen(
                                    patternData = patternData,
                                    onBack = { currentScreen = Screen.Culture } // 返回上一页
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            modifier = Modifier.align(Alignment.BottomCenter),
            visible = showBottomBar,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            SteeringBottomBar(currentScreen, onSelect = ::navigateTo)
        }

        AnimatedVisibility(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-44).dp),
            visible = showBottomBar,
            enter = fadeIn() + scaleIn(initialScale = 0.85f) + slideInVertically(initialOffsetY = { it / 3 }),
            exit = fadeOut() + scaleOut(targetScale = 0.85f) + slideOutVertically(targetOffsetY = { it / 3 })
        ) {
            CreateNavButton(onClick = { navigateTo(Screen.Create) })
        }
    }
}
