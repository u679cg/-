package com.example.kpappercutting.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.ui.features.login.LoginScreen
import com.example.kpappercutting.ui.navigation.CreateNavButton
import com.example.kpappercutting.ui.navigation.SteeringBottomBar
import com.example.kpappercutting.ui.features.community.CommunityScreen
import com.example.kpappercutting.ui.features.creation.CreateRoute
import com.example.kpappercutting.ui.features.culture.*
import com.example.kpappercutting.ui.features.culture.jianzhishi.HistoryDetailScreen
import com.example.kpappercutting.ui.features.culture.jingdianwenyang.PatternDetailScreen
import com.example.kpappercutting.ui.features.home.HomeScreen
import com.example.kpappercutting.ui.features.home.jiefu.JieFuScreen
import com.example.kpappercutting.ui.features.home.kepu.KePuScreen
import com.example.kpappercutting.ui.features.home.miaoxiang.MiaoXiangScreen
import com.example.kpappercutting.ui.features.home.tiaozhan.ChallengeScreen
import com.example.kpappercutting.ui.features.login.RegisterScreen
import com.example.kpappercutting.ui.features.profile.ProfileScreen

enum class Screen {
    Home, Culture, Create, Community, Profile, JieFu, MiaoXiang, KePu, Challenge,
    HistoryDetail, PatternDetail,
}

@Composable
fun AppSkeleton() {
    // --- 登录守卫逻辑 ---
    var isAuthenticated by remember { mutableStateOf(UserSession.isLoggedIn) }
    // 新增：门外的状态，决定是看登录页还是注册页
    var isRegistering by remember { mutableStateOf(false) }

    if (!isAuthenticated) {
        if (isRegistering) {
            // 显示注册页
            RegisterScreen(onBackToLogin = { isRegistering = false })
        } else {
            // 修改 LoginScreen 增加一个“去注册”的回调（如果你还没改 LoginScreen，下文会给）
            LoginScreen(
                onLoginSuccess = { isAuthenticated = true },
                onNavigateToRegister = { isRegistering = true }
            )
        }
    } else {
        // --- 主应用逻辑 ---
        var currentScreen by remember { mutableStateOf(Screen.Home) }
        var previousScreen by remember { mutableStateOf(Screen.Home) }
        var selectedHistoryEraData by remember { mutableStateOf<CultureEraUiModel?>(null) }
        var selectedPatternData by remember { mutableStateOf<CulturePatternUiModel?>(null) }

        val showBottomBar = currentScreen != Screen.Create &&
                currentScreen != Screen.JieFu && currentScreen != Screen.MiaoXiang &&
                currentScreen != Screen.KePu && currentScreen != Screen.Challenge &&
                currentScreen != Screen.HistoryDetail && currentScreen != Screen.PatternDetail

        val cultureDrawBehindStatusBar = currentScreen == Screen.Culture || currentScreen == Screen.HistoryDetail

        fun navigateTo(screen: Screen) {
            if (screen == Screen.Create && currentScreen != Screen.Create) {
                previousScreen = currentScreen
            }
            currentScreen = screen
        }

        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (!cultureDrawBehindStatusBar) {
                Box(modifier = Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.surface).align(Alignment.TopCenter))
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        val enter = if (targetState == Screen.Create) slideInVertically { it / 8 } + fadeIn() else fadeIn()
                        val exit = if (initialState == Screen.Create) slideOutVertically { it / 8 } + fadeOut() else fadeOut()
                        enter togetherWith exit
                    },
                    label = "screen_transition"
                ) { screen ->
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .then(if (screen == Screen.Culture) Modifier else Modifier.statusBarsPadding())
                            .padding(bottom = if (showBottomBar) 96.dp else 0.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (screen) {
                            Screen.Home -> HomeScreen(
                                onNavigateToJieFu = { navigateTo(Screen.JieFu) },
                                onNavigateToMiaoXiang = { navigateTo(Screen.MiaoXiang) },
                                onNavigateToKePu = { navigateTo(Screen.KePu) },
                                onNavigateToChallenge = { navigateTo(Screen.Challenge) }
                            )
                            Screen.Culture -> CultureScreen(
                                onNavigateToDetail = { era -> selectedHistoryEraData = era; navigateTo(Screen.HistoryDetail) },
                                onNavigateToPatternDetail = { pat -> selectedPatternData = pat; navigateTo(Screen.PatternDetail) }
                            )
                            Screen.Create -> CreateRoute(onBack = { currentScreen = previousScreen })
                            Screen.Community -> CommunityScreen()
                            Screen.Profile -> ProfileScreen()
                            Screen.JieFu -> JieFuScreen(onBack = { currentScreen = Screen.Home })
                            Screen.MiaoXiang -> MiaoXiangScreen(onBack = { currentScreen = Screen.Home }, onNavigateToCreate = { navigateTo(Screen.Create) })
                            Screen.KePu -> KePuScreen(onBack = { currentScreen = Screen.Home })
                            Screen.Challenge -> ChallengeScreen(onBack = { currentScreen = Screen.Home })
                            Screen.HistoryDetail -> selectedHistoryEraData?.let { HistoryDetailScreen(it, { currentScreen = Screen.Culture }) }
                            Screen.PatternDetail -> selectedPatternData?.let { PatternDetailScreen(it, { currentScreen = Screen.Culture }) }
                        }
                    }
                }
            }

            AnimatedVisibility(modifier = Modifier.align(Alignment.BottomCenter), visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                SteeringBottomBar(currentScreen, onSelect = ::navigateTo)
            }

            AnimatedVisibility(modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-44).dp), visible = showBottomBar,
                enter = fadeIn() + scaleIn(initialScale = 0.85f) + slideInVertically { it / 3 },
                exit = fadeOut() + scaleOut(targetScale = 0.85f) + slideOutVertically { it / 3 }) {
                CreateNavButton(onClick = { navigateTo(Screen.Create) })
            }
        }
    }
}