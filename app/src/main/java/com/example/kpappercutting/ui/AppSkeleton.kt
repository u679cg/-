package com.example.kpappercutting.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.kpappercutting.data.PrefsHelper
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
import com.example.kpappercutting.ui.features.profile.EditProfileScreen
import com.example.kpappercutting.ui.features.profile.ProfileScreen

enum class Screen {
    Home, Culture, Create, Community, Profile, JieFu, MiaoXiang, KePu, Challenge,
    HistoryDetail, PatternDetail,
    EditProfile
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppSkeleton() {

    val context = LocalContext.current
    val prefsHelper = remember { PrefsHelper(context) }
    // --- 登录守卫逻辑 ---
    // --- 修改：初始化时先读本地缓存 ---
    var isAuthenticated by remember {
        // 如果内存里没有，但磁盘里有，就恢复内存并标记已登录
        val cachedUser = prefsHelper.getUser()
        if (UserSession.currentUser == null && cachedUser != null) {
            UserSession.currentUser = cachedUser
            mutableStateOf(true)
        } else {
            mutableStateOf(UserSession.isLoggedIn)
        }
    }
    // 新增：门外的状态，决定是看登录页还是注册页
    var isRegistering by rememberSaveable { mutableStateOf(false) }

    if (!isAuthenticated) {
        if (isRegistering) {
            // --- 注册成功后，直接设 isAuthenticated 为 true，从而进入主页 ---
            RegisterScreen(
                onRegisterAndLogin = { isAuthenticated = true },
                onBackToLogin = { isRegistering = false }
            )
        } else {
            // 修改 LoginScreen 增加一个“去注册”的回调（如果你还没改 LoginScreen，下文会给）
            LoginScreen(
                onLoginSuccess = { isAuthenticated = true },
                onNavigateToRegister = { isRegistering = true }
            )
        }
    } else {
        // --- 主应用逻辑 ---
        var currentScreen by rememberSaveable { mutableStateOf(Screen.Home) }
        var previousScreen by rememberSaveable { mutableStateOf(Screen.Home) }
        var selectedHistoryEraIndex by rememberSaveable { mutableStateOf<Int?>(null) }
        var selectedPatternIndex by rememberSaveable { mutableStateOf<Int?>(null) }
        val stableStatusBarInsets = WindowInsets.statusBarsIgnoringVisibility

        val showBottomBar = currentScreen != Screen.Create &&
                currentScreen != Screen.JieFu && currentScreen != Screen.MiaoXiang &&
                currentScreen != Screen.KePu && currentScreen != Screen.Challenge &&
                currentScreen != Screen.HistoryDetail && currentScreen != Screen.PatternDetail &&
                currentScreen != Screen.EditProfile

        val cultureDrawBehindStatusBar = currentScreen == Screen.Culture || currentScreen == Screen.HistoryDetail

        fun navigateTo(screen: Screen) {
            if (screen == Screen.Create && currentScreen != Screen.Create) {
                previousScreen = currentScreen
            }
            currentScreen = screen
        }

        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (!cultureDrawBehindStatusBar) {
                Box(modifier = Modifier.fillMaxWidth().windowInsetsTopHeight(stableStatusBarInsets)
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
                            .then(
                                if (screen == Screen.Culture || screen == Screen.Profile) {
                                    Modifier
                                } else {
                                    Modifier.windowInsetsPadding(stableStatusBarInsets)
                                }
                            )
                            .padding(bottom = if (showBottomBar) 58.dp else 0.dp),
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
                                onNavigateToDetail = { era ->
                                    selectedHistoryEraIndex = defaultCultureEras.indexOf(era).takeIf { it >= 0 }
                                    navigateTo(Screen.HistoryDetail)
                                },
                                onNavigateToPatternDetail = { pat ->
                                    selectedPatternIndex = defaultCulturePatterns.indexOf(pat).takeIf { it >= 0 }
                                    navigateTo(Screen.PatternDetail)
                                }
                            )
                            Screen.Create -> CreateRoute(onBack = { currentScreen = previousScreen })
                            Screen.Community -> CommunityScreen()
                            Screen.Profile -> ProfileScreen(onNavigateToEdit = { navigateTo(Screen.EditProfile) })
                            Screen.JieFu -> JieFuScreen(onBack = { currentScreen = Screen.Home })
                            Screen.MiaoXiang -> MiaoXiangScreen(onBack = { currentScreen = Screen.Home }, onNavigateToCreate = { navigateTo(Screen.Create) })
                            Screen.KePu -> KePuScreen(onBack = { currentScreen = Screen.Home })
                            Screen.Challenge -> ChallengeScreen(onBack = { currentScreen = Screen.Home })
                            Screen.EditProfile -> EditProfileScreen (onBack = {currentScreen = Screen.Profile})
                            Screen.HistoryDetail -> selectedHistoryEraIndex
                                ?.let(defaultCultureEras::getOrNull)
                                ?.let { HistoryDetailScreen(it, { currentScreen = Screen.Culture }) }
                            Screen.PatternDetail -> selectedPatternIndex
                                ?.let(defaultCulturePatterns::getOrNull)
                                ?.let { PatternDetailScreen(it, { currentScreen = Screen.Culture }) }
                        }
                    }
                }
            }

            AnimatedVisibility(modifier = Modifier.align(Alignment.BottomCenter), visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                SteeringBottomBar(currentScreen, onSelect = ::navigateTo)
            }

            AnimatedVisibility(modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-36).dp), visible = showBottomBar,
                enter = fadeIn() + scaleIn(initialScale = 0.85f) + slideInVertically { it / 3 },
                exit = fadeOut() + scaleOut(targetScale = 0.85f) + slideOutVertically { it / 3 }) {
                CreateNavButton(onClick = { navigateTo(Screen.Create) })
            }
        }
    }
}
