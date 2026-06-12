package com.example.kpappercutting.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.data.PrefsHelper
import com.example.kpappercutting.data.UserSession
import com.example.kpappercutting.data.network.ApiService
import com.example.kpappercutting.data.model.CultureEra
import com.example.kpappercutting.data.model.CulturePattern
import com.example.kpappercutting.data.model.CultureTechnique
import com.example.kpappercutting.data.model.OfficialInfoItem
import com.example.kpappercutting.data.model.Post
import com.example.kpappercutting.data.model.UserProfile
import com.example.kpappercutting.ui.features.login.LoginScreen
import com.example.kpappercutting.ui.navigation.CreateNavButton
import com.example.kpappercutting.ui.navigation.SteeringBottomBar
import com.example.kpappercutting.ui.features.community.CommunityScreen
import com.example.kpappercutting.ui.features.community.CommunityViewModel
import com.example.kpappercutting.ui.features.community.PostDetailScreen
import com.example.kpappercutting.ui.features.community.PublishPostScreen
import com.example.kpappercutting.ui.features.creation.CreateRoute
import com.example.kpappercutting.ui.features.creation.CreateSessionMemoryStore
import com.example.kpappercutting.ui.features.culture.*
import com.example.kpappercutting.ui.features.culture.jianzhishi.HistoryDetailScreen
import com.example.kpappercutting.ui.features.culture.jingdianwenyang.PatternDetailScreen
import com.example.kpappercutting.ui.features.culture.jingdianwenyang.PatternListScreen
import com.example.kpappercutting.ui.features.home.HomeScreen
import com.example.kpappercutting.ui.features.home.NotificationMessageScreen
import com.example.kpappercutting.ui.features.home.OfficialInfoDetailScreen
import com.example.kpappercutting.ui.features.home.OfficialTextureVideoView
import com.example.kpappercutting.ui.features.home.OfficialVideoFullscreenDialog
import com.example.kpappercutting.ui.features.home.OfficialVideoPlaybackState
import com.example.kpappercutting.ui.features.home.SearchPostScreen
import com.example.kpappercutting.ui.features.home.jiefu.JieFuScreen
import com.example.kpappercutting.ui.features.home.kepu.KePuCollectionScreen
import com.example.kpappercutting.ui.features.home.kepu.KePuScreen
import com.example.kpappercutting.ui.features.home.kepu.KePuViewModel
import com.example.kpappercutting.ui.features.home.miaoxiang.MiaoXiangScreen
import com.example.kpappercutting.ui.features.home.tiaozhan.ChallengeScreen
import com.example.kpappercutting.ui.features.login.RegisterScreen
import com.example.kpappercutting.ui.features.profile.ChangePasswordScreen
import com.example.kpappercutting.ui.features.profile.DraftBoxScreen
import com.example.kpappercutting.ui.features.profile.EditProfileScreen
import com.example.kpappercutting.ui.features.profile.FollowListScreen
import com.example.kpappercutting.ui.features.profile.FollowListTab
import com.example.kpappercutting.ui.features.profile.ProfileScreen
import com.example.kpappercutting.ui.features.profile.SettingsScreen
import com.example.kpappercutting.ui.features.profile.UserProfileScreen
import com.example.kpappercutting.ui.theme.PaperRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen {
    Home, Culture, Create, Community, Profile, JieFu, MiaoXiang, KePu, KePuCollection, Challenge,
    HistoryDetail, PatternDetail, PatternList,
    OfficialInfoDetail,
    EditProfile,
    Settings,
    ChangePassword,
    PublishPost,
    PostDetail,
    UserProfile,
    FollowList,
    DraftBox,
    Notifications,
    Search
}

@Composable
fun AppSkeleton() {

    val context = LocalContext.current
    val prefsHelper = remember { PrefsHelper(context) }
    // --- 登录守卫逻辑 ---
    // --- 修改：初始化时先读本地缓存 ---
    var isAuthenticated by remember {
        // 如果内存里没有，但磁盘里有，就恢复内存并标记已登录
        val cachedUser = prefsHelper.getUser()
        val cachedToken = prefsHelper.getToken()
        if (UserSession.authToken.isNullOrBlank() && !cachedToken.isNullOrBlank()) {
            UserSession.authToken = cachedToken
        }
        if (UserSession.currentUser == null && cachedUser != null) {
            UserSession.currentUser = cachedUser
        }
        mutableStateOf(UserSession.isLoggedIn)
    }
    // 新增：门外的状态，决定是看登录页还是注册页
    var isRegistering by remember { mutableStateOf(false) }

    if (!isAuthenticated) {
        StatusBarIconColorEffect(useDarkIcons = true)
        if (isRegistering) {
            BackHandler {
                isRegistering = false
            }

            // --- 注册成功后，直接设 isAuthenticated 为 true，从而进入主页 ---
            RegisterScreen(
                onRegisterAndLogin = { isAuthenticated = true },
                onBackToLogin = { isRegistering = false }
            )
        } else {
            // 修改 LoginScreen 增加一个“去注册”的回调
            LoginScreen(
                onLoginSuccess = { isAuthenticated = true },
                onNavigateToRegister = { isRegistering = true }
            )
        }
    } else {
        // --- 主应用逻辑 ---
        val backStack = remember { mutableStateListOf(Screen.Home) }
        val currentScreen = backStack.last()
        var selectedHistoryEraData by remember { mutableStateOf<CultureEra?>(null) }
        var selectedPatternData by remember { mutableStateOf<CulturePattern?>(null) }
        var selectedOfficialInfo by remember { mutableStateOf<OfficialInfoItem?>(null) }
        var selectedPost by remember { mutableStateOf<Post?>(null) }
        var selectedTargetCommentId by remember { mutableStateOf<Long?>(null) }
        var shouldFocusPostDetailCommentInput by remember { mutableStateOf(false) }
        var selectedUserProfile by remember { mutableStateOf<UserProfile?>(null) }
        var selectedFollowListUser by remember { mutableStateOf<UserProfile?>(null) }
        var selectedFollowListTab by remember { mutableStateOf(FollowListTab.Following) }
        var selectedDraftId by remember { mutableStateOf<String?>(null) }
        var selectedSharedDraftUrl by remember { mutableStateOf<String?>(null) }
        var pendingPublishImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
        var pendingPublishDraftUri by remember { mutableStateOf<Uri?>(null) }
        var freshCreateEntryKey by remember { mutableIntStateOf(0) }
        var relationRefreshKey by remember { mutableIntStateOf(0) }
        var jieFuRefreshKey by remember { mutableIntStateOf(0) }
        var challengeRefreshKey by remember { mutableIntStateOf(0) }
        var hasUnreadNotifications by remember { mutableStateOf(false) }
        var techniqueVideoUrl by remember { mutableStateOf("") }
        var techniqueVideoPlaybackState by remember { mutableStateOf(OfficialVideoPlaybackState.IDLE) }
        var techniqueVideoPositionMs by remember { mutableStateOf(0L) }
        var techniqueVideoDurationMs by remember { mutableStateOf(0L) }
        val isDraftSaving = CreateSessionMemoryStore.isSavingDraft
        val blockingOverlayProgress = CreateSessionMemoryStore.blockingOverlayProgress
        val blockingOverlayMessage = CreateSessionMemoryStore.blockingOverlayMessage
            ?: if (isDraftSaving) "保存草稿中" else null
        val appScope = rememberCoroutineScope()
        val apiService = remember { ApiService.create() }
        val techniqueVideoPlayerView = remember(techniqueVideoUrl) {
            techniqueVideoUrl
                .takeIf { it.isNotBlank() }
                ?.let { url ->
                    OfficialTextureVideoView(context).apply {
                        stateListener = { techniqueVideoPlaybackState = it }
                        preload(url)
                    }
                }
        }

        // 【新增】：在父层统一创建 CommunityViewModel，由列表页和详情页共享
        val communityViewModel: CommunityViewModel = viewModel()
        val kePuViewModel: KePuViewModel = viewModel()

        DisposableEffect(techniqueVideoPlayerView) {
            onDispose {
                techniqueVideoPlayerView?.release()
            }
        }

        LaunchedEffect(techniqueVideoUrl, techniqueVideoPlayerView) {
            if (techniqueVideoUrl.isNotBlank()) {
                techniqueVideoPlayerView?.play(techniqueVideoUrl)
            }
        }

        LaunchedEffect(techniqueVideoPlayerView, techniqueVideoPlaybackState) {
            while (techniqueVideoPlayerView != null) {
                techniqueVideoPositionMs = techniqueVideoPlayerView.currentPositionMs()
                techniqueVideoDurationMs = techniqueVideoPlayerView.durationMs()
                delay(250)
            }
        }

        StatusBarIconColorEffect(
            useDarkIcons = blockingOverlayMessage == null &&
                currentScreen != Screen.Profile &&
                currentScreen != Screen.UserProfile
        )

        val showBottomBar = currentScreen != Screen.Create &&
                currentScreen != Screen.JieFu && currentScreen != Screen.MiaoXiang &&
                currentScreen != Screen.KePu && currentScreen != Screen.KePuCollection && currentScreen != Screen.Challenge &&
                currentScreen != Screen.HistoryDetail && currentScreen != Screen.PatternDetail &&
                currentScreen != Screen.PatternList &&
                currentScreen != Screen.OfficialInfoDetail &&
                currentScreen != Screen.EditProfile &&
                currentScreen != Screen.Settings &&
                currentScreen != Screen.ChangePassword &&
                currentScreen != Screen.PublishPost &&
                currentScreen != Screen.PostDetail &&
                currentScreen != Screen.UserProfile &&
                currentScreen != Screen.FollowList &&
                currentScreen != Screen.DraftBox &&
                currentScreen != Screen.Notifications &&
                currentScreen != Screen.Search // 详情页不显示底部导航栏

        //顶部有一块明显的白色遮挡（状态栏区域），这是因为没有开启“沉浸式”
        val cultureDrawBehindStatusBar = currentScreen == Screen.Home ||
                currentScreen == Screen.Culture ||
                currentScreen == Screen.HistoryDetail ||
                currentScreen == Screen.PatternList ||
                currentScreen == Screen.Settings ||
                currentScreen == Screen.Profile ||
                currentScreen == Screen.UserProfile ||
                currentScreen == Screen.FollowList ||
                currentScreen == Screen.DraftBox ||
                currentScreen == Screen.Notifications ||
                currentScreen == Screen.Search

        fun refreshUnreadNotifications() {
            val userId = UserSession.currentUser?.id ?: return
            appScope.launch {
                runCatching {
                    apiService.getUnreadNotificationCount(userId)
                }.onSuccess { response ->
                    if (response.isSuccessful) {
                        hasUnreadNotifications = (response.body()?.get("count") ?: 0L) > 0L
                    }
                }
            }
        }

        LaunchedEffect(UserSession.currentUser?.id, currentScreen) {
            if (currentScreen == Screen.Home) {
                refreshUnreadNotifications()
            }
        }

        LaunchedEffect(currentScreen, UserSession.currentUser?.id, UserSession.authToken) {
            when (currentScreen) {
                Screen.KePu -> kePuViewModel.refreshKnowledge()
                Screen.KePuCollection -> kePuViewModel.refreshCollections()
                else -> Unit
            }
        }

        fun navigateBack() {
            if (currentScreen == Screen.PublishPost) {
                pendingPublishImageUris = emptyList()
                pendingPublishDraftUri = null
            }
            if (backStack.size > 1) {
                backStack.removeAt(backStack.lastIndex)
            } else if (currentScreen == Screen.Home) {
                context.findActivity()?.finish()
            } else {
                backStack.clear()
                backStack.add(Screen.Home)
            }
        }

        BackHandler {
            navigateBack()
        }

        fun navigateTo(screen: Screen) {
            if (screen == currentScreen) return
            backStack.add(screen)
        }

        fun navigateToPrimary(screen: Screen) {
            backStack.clear()
            backStack.add(Screen.Home)
            if (screen != Screen.Home) {
                backStack.add(screen)
            }
        }

        fun navigateToUserProfile(user: UserProfile) {
            selectedUserProfile = user
            navigateTo(Screen.UserProfile)
        }

        fun navigateToFollowList(user: UserProfile, tab: FollowListTab) {
            selectedFollowListUser = user
            selectedFollowListTab = tab
            navigateTo(Screen.FollowList)
        }

        fun navigateToPostDetail(
            post: Post,
            targetCommentId: Long? = null,
            focusCommentInput: Boolean = false
        ) {
            selectedPost = post
            selectedTargetCommentId = targetCommentId
            shouldFocusPostDetailCommentInput = focusCommentInput
            navigateTo(Screen.PostDetail)
        }

        fun showDraftOpeningOverlay() {
            CreateSessionMemoryStore.blockingOverlayMessage = "打开草稿中"
            CreateSessionMemoryStore.blockingOverlayProgress = 0f
        }

        fun openTechniqueVideo(technique: CultureTechnique) {
            val videoUrl = technique.fullVideoUrl.ifBlank { technique.videoUrl }
            if (videoUrl.isBlank()) {
                Toast.makeText(context, "视频地址待配置", Toast.LENGTH_SHORT).show()
                return
            }
            techniqueVideoUrl = videoUrl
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
                        val spaceAnimationSpec = tween<IntOffset>(
                            durationMillis = 360,
                            easing = FastOutSlowInEasing
                        )
                        val spaceFadeSpec = tween<Float>(
                            durationMillis = 360,
                            easing = FastOutSlowInEasing
                        )
                        val isCommunityForwardTransition =
                            (initialState == Screen.Community && targetState == Screen.PostDetail) ||
                                    (initialState == Screen.Community && targetState == Screen.UserProfile) ||
                                    (initialState == Screen.PostDetail && targetState == Screen.UserProfile)
                        val isCommunityBackTransition =
                            (initialState == Screen.PostDetail && targetState == Screen.Community) ||
                                    (initialState == Screen.UserProfile && targetState == Screen.Community) ||
                                    (initialState == Screen.UserProfile && targetState == Screen.PostDetail)

                        val enter = when {
                            isCommunityForwardTransition -> {
                                slideInHorizontally(
                                    animationSpec = spaceAnimationSpec,
                                    initialOffsetX = { it }
                                )
                            }
                            isCommunityBackTransition -> {
                                slideInHorizontally(
                                    animationSpec = spaceAnimationSpec,
                                    initialOffsetX = { -it / 10 }
                                ) + scaleIn(
                                    animationSpec = spaceFadeSpec,
                                    initialScale = 0.92f
                                )
                            }
                            targetState == Screen.Create -> slideInVertically { it / 8 } + fadeIn()
                            else -> fadeIn()
                        }
                        val exit = when {
                            isCommunityForwardTransition -> {
                                slideOutHorizontally(
                                    animationSpec = spaceAnimationSpec,
                                    targetOffsetX = { -it / 10 }
                                ) + scaleOut(
                                    animationSpec = spaceFadeSpec,
                                    targetScale = 0.92f
                                ) + fadeOut(
                                    animationSpec = spaceFadeSpec,
                                    targetAlpha = 0.65f
                                )
                            }
                            isCommunityBackTransition -> {
                                slideOutHorizontally(
                                    animationSpec = spaceAnimationSpec,
                                    targetOffsetX = { it }
                                )
                            }
                            initialState == Screen.Create -> slideOutVertically { it / 8 } + fadeOut()
                            else -> fadeOut()
                        }
                        (enter togetherWith exit).apply {
                            targetContentZIndex = when {
                                isCommunityForwardTransition -> 1f
                                isCommunityBackTransition -> -1f
                                else -> 0f
                            }
                        }
                    },
                    label = "screen_transition"
                ) { screen ->
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .then(
                                if (screen == Screen.Culture || screen == Screen.PatternList ||
                                    screen == Screen.Profile || screen == Screen.UserProfile ||
                                    screen == Screen.DraftBox ||
                                    screen == Screen.Notifications ||
                                    screen == Screen.Search
                                ) {
                                    Modifier
                                } else {
                                    Modifier.statusBarsPadding()
                                }
                            )
                            .padding(bottom = if (showBottomBar) 58.dp else 0.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (screen) {
                            Screen.Home -> HomeScreen(
                                onNavigateToJieFu = {
                                    jieFuRefreshKey++
                                    navigateTo(Screen.JieFu)
                                },
                                onNavigateToMiaoXiang = { navigateTo(Screen.MiaoXiang) },
                                onNavigateToKePu = {
                                    navigateTo(Screen.KePu)
                                },
                                onNavigateToChallenge = {
                                    challengeRefreshKey++
                                    navigateTo(Screen.Challenge)
                                },
                                onNavigateToOfficialInfoDetail = { info ->
                                    selectedOfficialInfo = info
                                    navigateTo(Screen.OfficialInfoDetail)
                                },
                                hasUnreadNotifications = hasUnreadNotifications,
                                onNavigateToNotifications = { navigateTo(Screen.Notifications) },
                                onNavigateToSearch = { navigateTo(Screen.Search) }
                            )
                            Screen.Search -> SearchPostScreen(
                                onBack = ::navigateBack,
                                onNavigateToDetail = { post -> navigateToPostDetail(post) },
                                onAuthorClick = ::navigateToUserProfile,
                                onOpenDraftPost = { post ->
                                    val draftUrl = post.draftUrl
                                    if (draftUrl.isNullOrBlank()) {
                                        Toast.makeText(context, "该动态没有可编辑草稿", Toast.LENGTH_SHORT).show()
                                    } else {
                                        selectedDraftId = null
                                        selectedSharedDraftUrl = draftUrl
                                        showDraftOpeningOverlay()
                                        navigateTo(Screen.Create)
                                    }
                                }
                            )
                            Screen.Culture -> CultureScreen(
                                onNavigateToDetail = { era -> selectedHistoryEraData = era; navigateTo(Screen.HistoryDetail) },
                                onNavigateToPatternDetail = { pat -> selectedPatternData = pat; navigateTo(Screen.PatternDetail) },
                                onNavigateToPatternList = { navigateTo(Screen.PatternList) },
                                onTechniqueVideoClick = ::openTechniqueVideo
                            )
                            Screen.Create -> CreateRoute(
                                onBack = ::navigateBack,
                                onShareEditableDraft = { draftUri, coverUri ->
                                    pendingPublishDraftUri = draftUri
                                    pendingPublishImageUris = listOf(coverUri)
                                    navigateTo(Screen.PublishPost)
                                },
                                initialSharedDraftUrl = selectedSharedDraftUrl,
                                initialDraftId = selectedDraftId,
                                freshEntryKey = freshCreateEntryKey
                            )

                            // 【修改点】：传递统一的 communityViewModel 和跳转回调参数
                            Screen.Community -> CommunityScreen(
                                viewModel = communityViewModel,// 这里保证了使用的是同一个存有 scrollState 的实例
                                onNavigateToPublish = {
                                    pendingPublishImageUris = emptyList()
                                    pendingPublishDraftUri = null
                                    navigateTo(Screen.PublishPost)
                                },
                                onNavigateToDetail = { post -> navigateToPostDetail(post) },
                                onNavigateToComment = { post ->
                                    navigateToPostDetail(post, focusCommentInput = true)
                                },
                                onOpenDraftPost = { post ->
                                    val draftUrl = post.draftUrl
                                    if (draftUrl.isNullOrBlank()) {
                                        Toast.makeText(context, "该动态没有可编辑草稿", Toast.LENGTH_SHORT).show()
                                    } else {
                                        selectedDraftId = null
                                        selectedSharedDraftUrl = draftUrl
                                        showDraftOpeningOverlay()
                                        navigateTo(Screen.Create)
                                    }
                                },
                                onAuthorClick = ::navigateToUserProfile
                            )

                            Screen.PublishPost -> PublishPostScreen(
                                viewModel = communityViewModel,
                                initialImageUris = pendingPublishImageUris,
                                initialDraftUri = pendingPublishDraftUri,
                                onBack = {
                                    pendingPublishImageUris = emptyList()
                                    pendingPublishDraftUri = null
                                    navigateBack()
                                },
                                onPublished = {
                                    pendingPublishImageUris = emptyList()
                                    pendingPublishDraftUri = null
                                    communityViewModel.refreshPosts()
                                    navigateToPrimary(Screen.Community)
                                }
                            )

                            // 【修改点】：正确配置 PostDetailScreen 的 ViewModel 传参
                            Screen.PostDetail -> selectedPost?.let { post ->
                                PostDetailScreen(
                                    post = post,
                                    viewModel = communityViewModel,
                                    onBack = ::navigateBack,
                                    onOpenDraftPost = { draftPost ->
                                        val draftUrl = draftPost.draftUrl
                                        if (draftUrl.isNullOrBlank()) {
                                            Toast.makeText(context, "该动态没有可编辑草稿", Toast.LENGTH_SHORT).show()
                                        } else {
                                            selectedDraftId = null
                                            selectedSharedDraftUrl = draftUrl
                                            showDraftOpeningOverlay()
                                            navigateTo(Screen.Create)
                                        }
                                    },
                                    targetCommentId = selectedTargetCommentId,
                                    onAuthorClick = ::navigateToUserProfile,
                                    autoFocusCommentInput = shouldFocusPostDetailCommentInput,
                                    onCommentInputFocusHandled = {
                                        shouldFocusPostDetailCommentInput = false
                                    }
                                )
                            }

                            Screen.Profile -> ProfileScreen(
                                onNavigateToEdit = { navigateTo(Screen.EditProfile) },
                                onNavigateToSettings = { navigateTo(Screen.Settings) },
                                onNavigateToFollowList = { tab ->
                                    UserSession.currentUser?.let { currentUser ->
                                        navigateToFollowList(currentUser, tab)
                                    }
                                },
                                onNavigateToDraftBox = { navigateTo(Screen.DraftBox) },
                                onNavigateToDetail = { post -> navigateToPostDetail(post) },
                                onToggleLike = { post -> communityViewModel.toggleLike(post) },
                                refreshKey = communityViewModel.dataVersion + relationRefreshKey
                            )
                            Screen.DraftBox -> DraftBoxScreen(
                                onBack = ::navigateBack,
                                onOpenDraft = { draftId ->
                                    selectedDraftId = draftId
                                    selectedSharedDraftUrl = null
                                    showDraftOpeningOverlay()
                                    navigateTo(Screen.Create)
                                },
                                onShareDraft = { draftUri, coverUri ->
                                    pendingPublishDraftUri = draftUri
                                    pendingPublishImageUris = listOf(coverUri)
                                    navigateTo(Screen.PublishPost)
                                }
                            )
                            Screen.Notifications -> NotificationMessageScreen(
                                onBack = ::navigateBack,
                                onReadStateChanged = {
                                    hasUnreadNotifications = false
                                },
                                onNotificationClick = { message ->
                                    val postId = message.postId
                                    if (postId == null) {
                                        Toast.makeText(context, "这条消息缺少作品信息", Toast.LENGTH_SHORT).show()
                                    } else {
                                        appScope.launch {
                                            runCatching {
                                                apiService.getPostDetail(postId, UserSession.currentUser?.id)
                                            }.onSuccess { response ->
                                                val post = response.body()
                                                if (response.isSuccessful && post != null) {
                                                    navigateToPostDetail(post, message.commentId ?: message.parentCommentId)
                                                } else {
                                                    Toast.makeText(context, "作品已下架或不存在", Toast.LENGTH_SHORT).show()
                                                }
                                            }.onFailure {
                                                Toast.makeText(context, "打开消息失败，请稍后重试", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            )
                            Screen.UserProfile -> selectedUserProfile?.let { user ->
                                UserProfileScreen(
                                    user = user,
                                    onBack = ::navigateBack,
                                    onNavigateToDetail = { post -> navigateToPostDetail(post) },
                                    onAuthorClick = ::navigateToUserProfile,
                                    onNavigateToFollowList = ::navigateToFollowList,
                                    onToggleLike = { post -> communityViewModel.toggleLike(post) },
                                    postRefreshKey = communityViewModel.dataVersion + relationRefreshKey,
                                    resolvePost = communityViewModel::resolvePost
                                )
                            }
                            Screen.FollowList -> selectedFollowListUser?.let { user ->
                                FollowListScreen(
                                    profileUser = user,
                                    initialTab = selectedFollowListTab,
                                    onBack = ::navigateBack,
                                    onUserClick = ::navigateToUserProfile,
                                    onRelationsChanged = { relationRefreshKey++ }
                                )
                            }
                            Screen.JieFu -> JieFuScreen(
                                onBack = ::navigateBack,
                                refreshKey = jieFuRefreshKey
                            )
                            Screen.MiaoXiang -> MiaoXiangScreen(
                                onBack = ::navigateBack,
                                onNavigateToCreate = {
                                    selectedDraftId = null
                                    selectedSharedDraftUrl = null
                                    navigateTo(Screen.Create)
                                }
                            )
                            Screen.KePu -> KePuScreen(
                                uiState = kePuViewModel.uiState, // 【新增传参】
                                knowledgeList = kePuViewModel.knowledgeList,
                                isLoading = kePuViewModel.uiState.isLoadingKnowledge,
                                onBack = ::navigateBack,
                                onNavigateToCollection = {
                                    navigateTo(Screen.KePuCollection)
                                },
                                onKnowledgeClick = kePuViewModel::openKnowledge,
                                onAnswerKnowledge = kePuViewModel::answerKnowledge,
                                onCollectKnowledge = kePuViewModel::collectKnowledge,
                                onClearError = kePuViewModel::clearError
                            )
                            Screen.KePuCollection -> KePuCollectionScreen(
                                collectionList = kePuViewModel.collectionList, // 【修改点】传入独立的收集列表
                                submissionList = kePuViewModel.submissionList,
                                isLoading = kePuViewModel.uiState.isLoadingCollections,
                                isSubmitting = kePuViewModel.uiState.isSubmitting,
                                onBack = ::navigateBack,
                                onSubmitKnowledge = { category, title, content, questionType, questionText, optionsJson, answer, answerExplanation, imageUris, onDone ->
                                    kePuViewModel.submitKnowledge(
                                        context = context,
                                        category = category,
                                        title = title,
                                        content = content,
                                        questionType = questionType,
                                        questionText = questionText,
                                        optionsJson = optionsJson,
                                        answer = answer,
                                        answerExplanation = answerExplanation,
                                        imageUris = imageUris,
                                        onDone = onDone
                                    )
                                },
                                onDeleteSubmission = kePuViewModel::deleteSubmission
                            )

                            Screen.Challenge -> ChallengeScreen(
                                onBack = ::navigateBack,
                                refreshKey = challengeRefreshKey,
                                onNavigateToCreate = {
                                    selectedDraftId = null
                                    selectedSharedDraftUrl = null
                                    CreateSessionMemoryStore.clearSavedSession()
                                    freshCreateEntryKey++
                                    navigateTo(Screen.Create)
                                }
                            )
                            Screen.EditProfile -> EditProfileScreen(onBack = ::navigateBack)
                            Screen.HistoryDetail -> selectedHistoryEraData?.let { HistoryDetailScreen(it, ::navigateBack) }
                            Screen.PatternDetail -> selectedPatternData?.let { PatternDetailScreen(it, ::navigateBack) }
                            Screen.PatternList -> PatternListScreen(
                                onBack = ::navigateBack,
                                onPatternClick = { pat ->
                                    selectedPatternData = pat
                                    navigateTo(Screen.PatternDetail)
                                }
                            )
                            Screen.OfficialInfoDetail -> selectedOfficialInfo?.let { info ->
                                OfficialInfoDetailScreen(
                                    item = info,
                                    onBack = ::navigateBack
                                )
                            }

                            Screen.Settings -> SettingsScreen(
                                onBack = ::navigateBack,
                                onLogout = {
                                    UserSession.logout()
                                    prefsHelper.clear()
                                    isAuthenticated = false
                                    backStack.clear()
                                    backStack.add(Screen.Home)
                                },
                                onNavigateToChangePassword = { navigateTo(Screen.ChangePassword) } // 【新增】传递跳转指令
                            )

                            Screen.ChangePassword -> ChangePasswordScreen(
                                onBack = ::navigateBack
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(modifier = Modifier.align(Alignment.BottomCenter), visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                SteeringBottomBar(
                    current = currentScreen,
                    onSelect = { screen ->
                        if (screen == Screen.Community) {
                            communityViewModel.refreshPosts()
                        }
                        if (screen != currentScreen) {
                            navigateToPrimary(screen)
                        }
                    }
                )
            }

            AnimatedVisibility(modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-29).dp), visible = showBottomBar,
                enter = fadeIn() + scaleIn(initialScale = 0.85f) + slideInVertically { it / 3 },
                exit = fadeOut() + scaleOut(targetScale = 0.85f) + slideOutVertically { it / 3 }) {
                CreateNavButton(onClick = {
                    selectedDraftId = null
                    selectedSharedDraftUrl = null
                    CreateSessionMemoryStore.clearSavedSession()
                    freshCreateEntryKey++
                    navigateTo(Screen.Create)
                })
            }

            blockingOverlayMessage?.let { message ->
                DraftSavingOverlay(
                    message = message,
                    progress = blockingOverlayProgress
                )
            }

            techniqueVideoPlayerView?.let { playerView ->
                OfficialVideoFullscreenDialog(
                    playerView = playerView,
                    playbackState = techniqueVideoPlaybackState,
                    positionMs = techniqueVideoPositionMs,
                    durationMs = techniqueVideoDurationMs,
                    onTogglePlayPause = { playerView.togglePlayPause() },
                    onSeek = { positionMs -> playerView.seekTo(positionMs) },
                    onDismiss = {
                        techniqueVideoUrl = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun DraftSavingOverlay(
    message: String,
    progress: Float? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { change -> change.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (progress == null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(42.dp),
                    color = Color.White,
                    strokeWidth = 4.dp
                )
            } else {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .width(184.dp)
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.24f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = message,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StatusBarIconColorEffect(useDarkIcons: Boolean) {
    val view = LocalView.current

    SideEffect {
        val activity = view.context.findActivity() ?: return@SideEffect
        WindowCompat.getInsetsController(activity.window, view).isAppearanceLightStatusBars = useDarkIcons
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
