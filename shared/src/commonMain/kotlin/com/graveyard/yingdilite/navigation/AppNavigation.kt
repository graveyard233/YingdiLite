package com.graveyard.yingdilite.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import com.graveyard.feature.news.navigation.LocalNewsPresentation
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.graveyard.core.data.network.yingdiOriginalImageUrl
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.media.ImageGalleryPage
import com.graveyard.core.designsystem.media.imageGalleryDialogProperties
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.core.designsystem.navigation.rememberNavigationState
import com.graveyard.core.designsystem.navigation.toEntries
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthFlowState
import com.graveyard.core.designsystem.navigation.auth.AuthRequest
import com.graveyard.core.designsystem.navigation.auth.AuthRequiredDialog
import com.graveyard.core.designsystem.navigation.auth.rememberAuthFlowState
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.local.preferences.UserSettings
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.news.TagInfo
import com.graveyard.feature.cards.navigation.CardDetailRoute
import com.graveyard.feature.cards.navigation.CardsChildRoute
import com.graveyard.feature.cards.navigation.CardsRoute
import com.graveyard.feature.cards.navigation.DeckDetailRoute
import com.graveyard.feature.cards.ui.CardsChildScreen
import com.graveyard.feature.cards.ui.CardsScreen
import com.graveyard.feature.cards.ui.cardDetail.screen.CardDetailRouteScreen
import com.graveyard.feature.cards.ui.deckDetail.screen.DeckDetailRouteScreen
import com.graveyard.feature.community.navigation.CommunityChildRoute
import com.graveyard.feature.community.navigation.CommunityCommentVoteAuthAction
import com.graveyard.feature.community.navigation.CommunityPostAuthAction
import com.graveyard.feature.community.navigation.CommunityPostRepliesRoute
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityRoute
import com.graveyard.feature.community.ui.CommunityChildScreen
import com.graveyard.feature.mine.navigation.MineLoginRoute
import com.graveyard.feature.mine.navigation.MineAgreementRoute
import com.graveyard.feature.mine.navigation.MineRoute
import com.graveyard.feature.mine.navigation.LocalBlocklistRoute
import com.graveyard.feature.mine.navigation.ReadHistoryRoute
import com.graveyard.feature.mine.ui.agreement.screen.MineAgreementScreen
import com.graveyard.feature.mine.ui.login.screen.MineLoginRouteScreen
import com.graveyard.feature.mine.ui.effect.MineLoginFeedback
import com.graveyard.feature.mine.ui.mine.screen.MineRouteScreen
import com.graveyard.feature.mine.ui.localBlocklist.screen.LocalBlocklistRouteScreen
import com.graveyard.feature.mine.ui.readHistory.ReadHistoryRouteScreen
import com.graveyard.feature.news.navigation.ArticleRoute
import com.graveyard.feature.news.navigation.ArticleAuthAction
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.core.designsystem.navigation.auth.OpenCommentEditorAuthAction
import com.graveyard.feature.news.navigation.ArticleRepliesRoute
import com.graveyard.feature.news.navigation.NewsRoute
import com.graveyard.feature.news.ui.articleDetail.screen.ArticleRouteScreen
import com.graveyard.feature.news.ui.articleDetail.screen.ArticleRepliesRouteScreen
import com.graveyard.feature.news.ui.newsList.screen.NewsRouteScreen
import com.graveyard.yingdilite.navigation.auth.LoginRoute
import com.graveyard.yingdilite.navigation.auth.LoginAgreementRoute
import com.graveyard.yingdilite.navigation.auth.closeLogin
import com.graveyard.yingdilite.navigation.auth.closeLoginAgreement
import com.graveyard.yingdilite.navigation.auth.createAuthSceneStrategy
import com.graveyard.yingdilite.navigation.auth.finishLogin
import com.graveyard.yingdilite.navigation.auth.isLoginAgreementPaneChange
import com.graveyard.yingdilite.navigation.auth.normaliseLegacyLogin
import com.graveyard.yingdilite.navigation.auth.openLogin
import com.graveyard.yingdilite.navigation.auth.openLoginAgreement
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.graveyard.feature.news.viewmodel.ArticleViewModel
import com.graveyard.yingdilite.navigation.news.NewsSceneStrategy
import com.graveyard.yingdilite.navigation.news.calculateNewsLayout
import com.graveyard.yingdilite.navigation.news.calculateNewsSingleLayout
import com.graveyard.yingdilite.navigation.news.openArticleFromCurrentStack
import com.graveyard.yingdilite.navigation.news.openLinkedArticle
import com.graveyard.yingdilite.navigation.news.openReplies
import com.graveyard.yingdilite.navigation.news.canInteractWithArticle
import com.graveyard.yingdilite.navigation.news.isRepliesPaneChange
import com.graveyard.yingdilite.navigation.news.selectArticle
import com.graveyard.yingdilite.navigation.community.CommunityAppNavEntry
import com.graveyard.yingdilite.navigation.community.createCommunitySceneStrategy
import com.graveyard.yingdilite.navigation.community.contentKey
import com.graveyard.yingdilite.navigation.community.openCommunityPostFromCurrentStack
import com.graveyard.yingdilite.navigation.community.isCommunityRepliesPaneChange
import com.graveyard.yingdilite.navigation.cards.CardDetailSceneStrategy
import com.graveyard.yingdilite.navigation.cards.openCard
import com.graveyard.yingdilite.navigation.cards.openDeck
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.json.Json
import kotlin.uuid.Uuid

private val topLevelDestinations = listOf(
    TopLevelDestination(NewsRoute, "新闻", icon = AppIcon.News, selectedIcon = AppIcon.NewsFill),
    TopLevelDestination(CommunityRoute, "社区", icon = AppIcon.Community, selectedIcon = AppIcon.CommunityFill),
    TopLevelDestination(CardsRoute, "卡片", icon = AppIcon.Cards, selectedIcon = AppIcon.CardsFill),
    TopLevelDestination(MineRoute, "我的", icon = AppIcon.AccountCircle, selectedIcon = AppIcon.AccountCircleFill),
)

private val topLevelKeys = topLevelDestinations.map(TopLevelDestination::key)

// 按路由类型决定是否显示应用导航，带参路由无需构造实例进行相等匹配。
private val hiddenNavigationRouteTypes = listOf(
    CardsChildRoute::class,
    DeckDetailRoute::class,
    CardDetailRoute::class,
    MineLoginRoute::class,
    MineAgreementRoute::class,
    LocalBlocklistRoute::class,
    ReadHistoryRoute::class,
    LoginRoute::class,
    LoginAgreementRoute::class,
    ArticleRoute::class,
    ArticleRepliesRoute::class,
    CommunityPostRoute::class,
    CommunityPostRepliesRoute::class,
    ImageGalleryRoute::class,
)

/** 进入、返回和预测返回必须采用相同的局部窗格切换规则。 */
private fun isPaneChange(initial: Scene<NavKey>, target: Scene<NavKey>): Boolean =
    isRepliesPaneChange(initial, target) || isCommunityRepliesPaneChange(initial, target) ||
        isLoginAgreementPaneChange(initial, target)

@Composable
fun AppNavigation(
    darkTheme: Boolean = isSystemInDarkTheme(),
) {
    val navigationSerializers = remember {
        SerializersModule {
            polymorphic(NavKey::class) {
                subclass(NewsRoute::class, NewsRoute.serializer())
                subclass(ArticleRoute::class, ArticleRoute.serializer())
                subclass(ArticleRepliesRoute::class, ArticleRepliesRoute.serializer())
                subclass(ImageGalleryRoute::class, ImageGalleryRoute.serializer())
                subclass(CommunityRoute::class, CommunityRoute.serializer())
                subclass(CommunityChildRoute::class, CommunityChildRoute.serializer())
                subclass(CommunityPostRoute::class, CommunityPostRoute.serializer())
                subclass(CommunityPostRepliesRoute::class, CommunityPostRepliesRoute.serializer())
                subclass(CardsRoute::class, CardsRoute.serializer())
                subclass(CardsChildRoute::class, CardsChildRoute.serializer())
                subclass(DeckDetailRoute::class, DeckDetailRoute.serializer())
                subclass(CardDetailRoute::class, CardDetailRoute.serializer())
                subclass(MineRoute::class, MineRoute.serializer())
                subclass(LocalBlocklistRoute::class, LocalBlocklistRoute.serializer())
                subclass(ReadHistoryRoute::class, ReadHistoryRoute.serializer())
                subclass(MineLoginRoute::class, MineLoginRoute.serializer())
                subclass(MineAgreementRoute::class, MineAgreementRoute.serializer())
                subclass(LoginRoute::class, LoginRoute.serializer())
                subclass(LoginAgreementRoute::class, LoginAgreementRoute.serializer())
            }
            polymorphic(AuthContinuation::class) {
                subclass(ArticleAuthAction.SetVote::class, ArticleAuthAction.SetVote.serializer())
                subclass(ArticleAuthAction.SetCollected::class, ArticleAuthAction.SetCollected.serializer())
                subclass(ArticleAuthAction.SetCommentVote::class, ArticleAuthAction.SetCommentVote.serializer())
                subclass(ArticleAuthAction.OpenCommentEditor::class, ArticleAuthAction.OpenCommentEditor.serializer())
                subclass(OpenCommentEditorAuthAction::class, OpenCommentEditorAuthAction.serializer())
                subclass(UserRelationshipAuthAction::class, UserRelationshipAuthAction.serializer())
                subclass(CommunityCommentVoteAuthAction::class, CommunityCommentVoteAuthAction.serializer())
                subclass(CommunityPostAuthAction.SetVote::class, CommunityPostAuthAction.SetVote.serializer())
                subclass(CommunityPostAuthAction.SetCollected::class, CommunityPostAuthAction.SetCollected.serializer())
            }
        }
    }
    val configuration = remember(navigationSerializers) {
        SavedStateConfiguration { serializersModule = navigationSerializers }
    }
    val authJson = remember(navigationSerializers) { Json { serializersModule = navigationSerializers } }
    val authFlow = rememberAuthFlowState(authJson)

    val navigationState = rememberNavigationState(
        configuration = configuration,
        startKey = NewsRoute,
        topLevelKeys = topLevelKeys,
    )
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val layoutType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val userSettings = koinInject<UserSettings>()
    var contentTags by remember(userSettings) { mutableStateOf(userSettings.getUserTagList()) }
    var savedContentTagId by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(userSettings) {
        userSettings.userTagList.collect { tags ->
            contentTags = tags
            // Validate restored IDs against the settings emission, which may arrive after the initial cache.
            if (tags.none { it.id == savedContentTagId }) savedContentTagId = tags.first().id
        }
    }
    val authRepository = koinInject<AuthRepository>()
    val authState by authRepository.state.collectAsState()
    val stacks = navigationState.subStacks.mapValues { it.value.toList() }
    LaunchedEffect(authState, stacks) {
        navigator.normaliseLegacyLogin()
        val currentAuth = authRepository.state.value
        authFlow.retainValid(
            stacks = navigationState.subStacks.mapValues { it.value.toList() },
            userId = (currentAuth as? AuthState.Authenticated)?.userId,
            restoring = currentAuth == AuthState.Restoring,
        )
        if (currentAuth is AuthState.Authenticated) navigator.finishLogin(currentAuth.userId, authFlow)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val galleryStrategy = remember { DialogSceneStrategy<NavKey>() }
    val gallery = navigationState.currentKey as? ImageGalleryRoute
    val overlayKey: NavKey? = gallery

    fun handleBack() {
        // A single dispatch can request several pops before the Dialog owns back handling.
        if (overlayKey != null && navigationState.currentKey != overlayKey) return
        if (navigationState.canGoBack) {
            navigator.goBack()
        }
    }

    var targetPresentation by remember { mutableStateOf(
        AppScenePresentation(
            showsApplicationNavigation = true,
            visibleEntryKeys = setOf(NewsRoute),
        )
    ) }
    val currentTargetPresentation by rememberUpdatedState(targetPresentation)
    var navigationSize by remember(layoutType) { mutableStateOf(IntSize.Zero) }
    val entries = navigationState.toEntries { key ->
        val ownerTabKey = navigationState.subStacks.entries.first { key in it.value }.key
        val galleryMetadata = if (key is ImageGalleryRoute) {
            DialogSceneStrategy.dialog(imageGalleryDialogProperties())
        } else emptyMap()
        NavEntry(
            key = key,
            contentKey = when (key) {
                is ImageGalleryRoute -> "image-gallery:${key.instanceId}"
                is ArticleRoute -> key.articleContentKey()
                is ArticleRepliesRoute -> "article-replies:${key.instanceId}"
                is CommunityPostRoute -> key.contentKey()
                is CommunityPostRepliesRoute -> "community-post-replies:${key.instanceId}"
                is DeckDetailRoute -> "deck-detail:${key.instanceId}"
                is CardDetailRoute -> "card-detail:${key.instanceId}"
                else -> key.toString()
            },
            metadata = galleryMetadata + mapOf(
                APP_NAVIGATION_SCENE_KEY to key.hasAppNavigation(),
                APP_ROUTE_KEY to key,
                APP_TOP_LEVEL_KEY to ownerTabKey,
            ),
        ) {
            val handlesInsets = key == NewsRoute || key == CommunityRoute || key == MineRoute || key == LocalBlocklistRoute ||
                key == ReadHistoryRoute || key is ArticleRoute || key is ArticleRepliesRoute ||
                key is CommunityPostRoute || key is CommunityPostRepliesRoute ||
                key is DeckDetailRoute || key is ImageGalleryRoute
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (handlesInsets) Modifier else Modifier.safeDrawingPadding()),
            ) {
                // 离场场景仍可能可见，但不能继续触发页面操作；弹层下的条目也可能暂时不可交互。
                // 按场景和条目集合共同判断，保留宽屏下多个 pane 同时交互的能力。
                val interactive = LocalSceneInteractive.current && key in currentTargetPresentation.interactiveEntryKeys &&
                    authFlow.snapshot.prompt == null
                val tags = contentTags
                val selectedTagId = savedContentTagId?.takeIf { id -> tags.any { it.id == id } }
                    ?: tags.first().id
                AppNavEntry(
                    key = key,
                    darkTheme = darkTheme,
                    ownerTabKey = ownerTabKey,
                    navigator = navigator,
                    authRepository = authRepository,
                    authState = authState,
                    authFlow = authFlow,
                    interactive = interactive,
                    contentTags = tags,
                    selectedContentTagId = selectedTagId,
                    onSelectContentTag = { tagId ->
                        if (interactive && navigationState.currentTopLevelKey == ownerTabKey &&
                            key in navigationState.currentSubStack &&
                            key in currentTargetPresentation.interactiveEntryKeys &&
                            authFlow.snapshot.prompt == null && contentTags.any { it.id == tagId }
                        ) {
                            savedContentTagId = tagId
                        }
                    },
                    canInteractNow = {
                        key in navigationState.currentSubStack && key in currentTargetPresentation.interactiveEntryKeys &&
                            authFlow.snapshot.prompt == null
                    },
                    onRequireLogin = { continuation, message ->
                        if (interactive && key in navigationState.currentSubStack &&
                            key in currentTargetPresentation.interactiveEntryKeys && authFlow.snapshot.prompt == null) {
                            authFlow.showPrompt(
                                AuthRequest(Uuid.random().toString(), navigationState.currentTopLevelKey, key, continuation),
                                message,
                            )
                        }
                    },
                    onShowMessage = { message ->
                        if (key in navigationState.currentSubStack && key in currentTargetPresentation.interactiveEntryKeys) {
                            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
                        }
                    },
                )
            }
        }
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            val density = LocalDensity.current
            val direction = LocalLayoutDirection.current
            val safeLeft = WindowInsets.safeDrawing.getLeft(density, direction) / density.density
            val isRail = layoutType.isRailLayout
            val railWidth = if (isRail) navigationSize.width / density.density else 0f
            val reservedRailWidth = if (isRail && railWidth == 0f) {
                layoutType.defaultRailWidthDp()
            } else {
                railWidth
            }
            val barHeight = if (layoutType.isBarLayout) navigationSize.height / density.density else 0f
            val hinges = adaptiveInfo.windowPosture.hingeList.filter { it.isSeparating || it.isOccluding }
            val vertical = hinges.filter { it.isVertical }.map {
                PaneBounds(
                    it.bounds.left / density.density - safeLeft, it.bounds.top / density.density,
                    it.bounds.width / density.density, it.bounds.height / density.density
                )
            }
            val horizontal = hinges.filter { !it.isVertical }.map {
                PaneBounds(
                    it.bounds.left / density.density - safeLeft, it.bounds.top / density.density,
                    it.bounds.width / density.density, it.bounds.height / density.density
                )
            }
            // Reserve the potential rail before choosing a mode to avoid hide/show oscillation.
            fun calculate(
                reading: Boolean,
                reserveNavigation: Boolean,
                includeList: Boolean = true,
            ) = calculateNewsLayout(
                width = maxWidth.value,
                height = maxHeight.value - if (reserveNavigation) barHeight else 0f,
                reading = reading,
                navigationWidth = if (reserveNavigation) reservedRailWidth else 0f,
                verticalHinges = if (direction == LayoutDirection.Rtl && reserveNavigation) {
                    vertical.map { it.copy(left = it.left + reservedRailWidth) }
                } else vertical,
                horizontalHinges = horizontal,
                includeList = includeList,
            )
            val feedLayout = calculate(reading = false, reserveNavigation = true)
            val candidate = calculate(reading = true, reserveNavigation = true)
            val readingLayout = if (candidate.showsNavigation) candidate else {
                // Reclaim rail space for the article; do not promote the single-pane decision.
                calculateNewsSingleLayout(maxWidth.value, maxHeight.value, vertical, horizontal)
            }
            val hostedCandidate = calculate(
                reading = true,
                reserveNavigation = true,
                includeList = false,
            )
            val hostedReadingLayout = if (hostedCandidate.showsNavigation) hostedCandidate else {
                calculateNewsSingleLayout(maxWidth.value, maxHeight.value, vertical, horizontal)
            }
            val newsStrategy = NewsSceneStrategy(feedLayout, readingLayout, hostedReadingLayout)
            val communityStrategy = createCommunitySceneStrategy(
                width = maxWidth.value,
                height = maxHeight.value,
                navigationWidth = reservedRailWidth,
                barHeight = barHeight,
                direction = direction,
                verticalHinges = vertical,
                horizontalHinges = horizontal,
            )
            val authStrategy = createAuthSceneStrategy(
                width = maxWidth.value,
                height = maxHeight.value,
                navigationWidth = reservedRailWidth,
                showsNavigation = isRail,
                direction = direction,
                verticalHinges = vertical,
                horizontalHinges = horizontal,
            )
            val cardDetailStrategy = CardDetailSceneStrategy(maxWidth.value, maxHeight.value, vertical, horizontal)
            val underlyingEntries = if (overlayKey != null) entries.dropLast(1) else entries
            val targetScene = authStrategy.createScene(underlyingEntries)
                ?: newsStrategy.createScene(underlyingEntries)
                ?: communityStrategy.createScene(underlyingEntries)
                ?: cardDetailStrategy.createScene(underlyingEntries)
            val basePresentation = targetScene?.let(::scenePresentation) ?: run {
                // 普通单页也以弹层下方的条目为准，不能用图库的导航栏配置替代它。
                val baseKey = underlyingEntries.lastOrNull()?.metadata?.get(APP_ROUTE_KEY) as? NavKey
                    ?: navigationState.currentKey
                AppScenePresentation(
                    showsApplicationNavigation = baseKey.hasAppNavigation(),
                    visibleEntryKeys = setOf(baseKey),
                )
            }
            // 覆盖路由保留下方自适应布局，只把交互权限交给当前弹层。
            val resolvedPresentation = if (overlayKey == null) basePresentation else basePresentation.copy(
                visibleEntryKeys = basePresentation.visibleEntryKeys + overlayKey,
                interactiveEntryKeys = setOf(overlayKey),
            )
            androidx.compose.runtime.SideEffect { targetPresentation = resolvedPresentation }
            LaunchedEffect(resolvedPresentation.interactiveEntryKeys) {
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            MineLoginFeedback(
                active = resolvedPresentation.interactiveEntryKeys.any {
                    it == MineRoute || it is LoginRoute || it is LoginAgreementRoute
                },
                onShowMessage = { snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short) },
            )
            SharedTransitionLayout(Modifier.fillMaxSize()) {
                val navigationSceneDecorator = rememberAppNavigationSceneDecoratorStrategy(
                    layoutType = layoutType,
                    targetHasNavigation = resolvedPresentation.showsApplicationNavigation,
                    onNavigationSizeChanged = { navigationSize = it },
                    navigationSuite = {
                        AppNavigationSuite(
                            currentKey = navigationState.currentTopLevelKey,
                            destinations = topLevelDestinations,
                            onNavigate = { destination ->
                                if (navigationState.currentKey !is ImageGalleryRoute && authFlow.snapshot.prompt == null) {
                                    navigator.navigate(destination)
                                }
                            },
                            layoutType = layoutType,
                        )
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    sharedTransitionScope = this,
                )
                NavDisplay(
                    entries = entries,
                    onBack = ::handleBack,
                    modifier = Modifier.fillMaxSize(),
                    sceneDecoratorStrategies = listOf(navigationSceneDecorator),
                    sceneStrategies = listOf(galleryStrategy, authStrategy, newsStrategy, communityStrategy, cardDetailStrategy),
                    sharedTransitionScope = this,
                    transitionSpec = {
                        if (isPaneChange(initialState, targetState)) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(NAVIGATION_TRANSITION_DURATION_MILLIS),
                        ) togetherWith slideOutHorizontally(
                            targetOffsetX = { -it },
                            animationSpec = tween(NAVIGATION_TRANSITION_DURATION_MILLIS),
                        )
                    },
                    popTransitionSpec = {
                        if (isPaneChange(initialState, targetState)) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else slideInHorizontally(
                            initialOffsetX = { -it },
                            animationSpec = tween(NAVIGATION_TRANSITION_DURATION_MILLIS),
                        ) togetherWith slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(NAVIGATION_TRANSITION_DURATION_MILLIS),
                        )
                    },
                    predictivePopTransitionSpec = {
                        if (isPaneChange(initialState, targetState)) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else slideInHorizontally(
                            initialOffsetX = { -it },
                            animationSpec = tween(NAVIGATION_TRANSITION_DURATION_MILLIS),
                        ) togetherWith slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(NAVIGATION_TRANSITION_DURATION_MILLIS),
                        )
                    },
                )
            }
            authFlow.snapshot.prompt?.let { prompt ->
                AuthRequiredDialog(
                    message = prompt.message,
                    onDismiss = authFlow::dismissPrompt,
                    onConfirm = {
                        // Ignore callbacks from a dismissed dialog and recheck both source and session.
                        if (authFlow.snapshot.prompt == prompt) {
                            val request = prompt.request
                            val valid = navigationState.currentTopLevelKey == request.ownerTabKey &&
                                request.sourceEntryKey in navigationState.currentSubStack &&
                                request.sourceEntryKey in currentTargetPresentation.interactiveEntryKeys
                            if (valid) when (val currentAuth = authRepository.state.value) {
                                is AuthState.Authenticated -> {
                                    authFlow.deliver(request, currentAuth.userId)
                                    authFlow.dismissPrompt()
                                }
                                AuthState.Guest -> {
                                    authFlow.dismissPrompt()
                                    navigator.openLogin(currentAuth, request)
                                }
                                AuthState.Restoring -> Unit
                            } else authFlow.dismissPrompt()
                        }
                    },
                )
            }
        }
    }
}
private fun ArticleRoute.articleContentKey(): String = "article:${instanceId.ifBlank { articleId }}"

private fun NavKey.hasAppNavigation(): Boolean = this::class !in hiddenNavigationRouteTypes

internal val NavigationSuiteType.isRailLayout: Boolean
    get() = this == NavigationSuiteType.NavigationRail ||
        this == NavigationSuiteType.WideNavigationRailCollapsed ||
        this == NavigationSuiteType.WideNavigationRailExpanded

internal val NavigationSuiteType.isBarLayout: Boolean
    get() = this == NavigationSuiteType.NavigationBar ||
        this == NavigationSuiteType.ShortNavigationBarCompact ||
        this == NavigationSuiteType.ShortNavigationBarMedium

private fun NavigationSuiteType.defaultRailWidthDp(): Float = when (this) {
    NavigationSuiteType.NavigationRail -> LEGACY_NAVIGATION_RAIL_WIDTH_DP
    NavigationSuiteType.WideNavigationRailExpanded -> EXPANDED_WIDE_NAVIGATION_RAIL_MIN_WIDTH_DP
    else -> COLLAPSED_WIDE_NAVIGATION_RAIL_WIDTH_DP
}

private const val LEGACY_NAVIGATION_RAIL_WIDTH_DP = 80f
private const val COLLAPSED_WIDE_NAVIGATION_RAIL_WIDTH_DP = 96f
private const val EXPANDED_WIDE_NAVIGATION_RAIL_MIN_WIDTH_DP = 220f
private const val NAVIGATION_TRANSITION_DURATION_MILLIS = 300

/**
 * 统一用应用层传入的交互权限保护页面导航回调；页面内滚动、输入等交互由页面自身管理。
 * Navigator 中的栈状态校验仍需保留，用于确认动作执行时的导航上下文是否合法。
 */
@Composable
private fun AppNavEntry(
    key: NavKey,
    darkTheme: Boolean,
    ownerTabKey: NavKey,
    navigator: Navigator,
    authRepository: AuthRepository,
    authState: AuthState,
    authFlow: AuthFlowState,
    interactive: Boolean,
    contentTags: List<TagInfo>,
    selectedContentTagId: Int,
    onSelectContentTag: (Int) -> Unit,
    canInteractNow: () -> Boolean,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    onShowMessage: suspend (String) -> Unit,
) {
    when (key) {
        // 新闻内部也使用交互权限控制手势等行为，仅在新闻条目内适配到它的展示状态。
        // copy 保留 NewsScene 提供的布局信息，其他功能不再依赖新闻的 CompositionLocal。
        NewsRoute -> CompositionLocalProvider(
            LocalNewsPresentation provides LocalNewsPresentation.current.copy(interactive = interactive),
        ) {
            NewsRouteScreen(
                categories = contentTags,
                selectedTagId = selectedContentTagId,
                onSelectTag = onSelectContentTag,
                onShowMessage = onShowMessage,
                onArticleClick = { articleId, articleTitle, replyNum, likeNum ->
                    if (interactive) navigator.selectArticle(articleId, articleTitle, replyNum, likeNum)
                },
            )
        }
        is ArticleRoute -> CompositionLocalProvider(
            LocalNewsPresentation provides LocalNewsPresentation.current.copy(interactive = interactive),
        ) {
            ArticleRouteScreen(
                actionsHost = commentActionsHost,
                editorHost = commentEditorHost,
                articleId = key.articleId,
                articleTitle = key.articleTitle,
                replyNum = key.replyNum,
                likeNum = key.likeNum,
                authState = authState,
                authResult = authFlow.resultFor(navigator.state.currentTopLevelKey, key),
                onTakeAuthResult = { result ->
                    val userId = (authRepository.state.value as? AuthState.Authenticated)?.userId
                    if (interactive && canInteractNow() && userId != null) {
                        authFlow.take(result.request.requestId, navigator.state.currentTopLevelKey, key, userId)
                    } else null
                },
                onRequireLogin = onRequireLogin,
                canInteractNow = canInteractNow,
                onDeckLinkClick = { type, game, id ->
                    val deckGame = when {
                        type?.equals("old", ignoreCase = true) == true &&
                            game?.equals("hearthstone", ignoreCase = true) == true -> Game.Hearthstone
                        else -> null
                    }
                    if (interactive && deckGame != null) {
                        id?.toLongOrNull()?.let { deckId ->
                            navigator.openDeck(deckGame, deckId, source = key)
                        }
                    }
                },
                onCommunityPostOpen = { id, title ->
                    if (interactive && canInteractNow()) {
                        navigator.openCommunityPostFromCurrentStack(id, title)
                    }
                },
                onBack = { if (interactive && navigator.canInteractWithArticle(key)) navigator.goBack() },
                onImageClick = { urls, index ->
                    if (interactive) navigator.openImages(urls, index, source = key)
                },
                onViewReplies = { commentId -> if (interactive) navigator.openReplies(key, commentId) },
                onCardOpen = { id, title ->
                    // Cards inside an article push another article on top of the reading scene, so
                    // back returns to the article that linked here.
                    if (interactive) navigator.openLinkedArticle(id, title, source = key)
                },
            )
        }
        is ArticleRepliesRoute -> CompositionLocalProvider(
            LocalNewsPresentation provides LocalNewsPresentation.current.copy(interactive = interactive),
        ) {
            val parentOwner = navigator.state.rememberEntryViewModelStoreOwner(
                ownerTabKey, key.article.articleContentKey(),
            )
            val articleViewModel = koinViewModel<ArticleViewModel>(viewModelStoreOwner = parentOwner) {
                parametersOf(key.article.articleId, key.article.articleTitle)
            }
            ArticleRepliesRouteScreen(
                actionsHost = commentActionsHost,
                editorHost = commentEditorHost,
                readingSession = articleViewModel.readingSession,
                articleId = key.article.articleId,
                commentId = key.commentId,
                authState = authState,
                authResult = authFlow.resultFor(navigator.state.currentTopLevelKey, key),
                onTakeAuthResult = { result ->
                    val userId = (authRepository.state.value as? AuthState.Authenticated)?.userId
                    if (interactive && canInteractNow() && userId != null) {
                        authFlow.take(result.request.requestId, navigator.state.currentTopLevelKey, key, userId)
                    } else null
                },
                onRequireLogin = onRequireLogin,
                canInteractNow = canInteractNow,
                onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
                onImageClick = { urls, index ->
                    if (interactive) navigator.openImages(urls, index, source = key)
                },
            )
        }
        is ImageGalleryRoute -> ImageGalleryPage(
            urls = key.urls,
            initialIndex = key.initialIndex,
            onClose = {
                if (interactive && navigator.state.currentKey == key) navigator.goBack()
            },
            resolveOriginalUrl = ::yingdiOriginalImageUrl,
        )
        CommunityRoute, is CommunityPostRoute, is CommunityPostRepliesRoute -> CommunityAppNavEntry(
            key = key,
            ownerTabKey = ownerTabKey,
            categories = contentTags,
            selectedTagId = selectedContentTagId,
            onSelectTag = onSelectContentTag,
            interactive = interactive,
            canInteractNow = canInteractNow,
            navigator = navigator,
            authState = authState,
            authResult = if (key is CommunityPostRoute || key is CommunityPostRepliesRoute) {
                authFlow.resultFor(ownerTabKey, key)
            } else null,
            onTakeAuthResult = { result ->
                val userId = (authRepository.state.value as? AuthState.Authenticated)?.userId
                if (userId != null && navigator.state.currentTopLevelKey == ownerTabKey) {
                    authFlow.take(result.request.requestId, ownerTabKey, key, userId)
                } else null
            },
            onRequireLogin = onRequireLogin,
        )
        // 单页返回还需核对当前路由，避免连续点击在重组前弹出其他页面；卡片子页同理。
        CommunityChildRoute -> CommunityChildScreen(
            onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
        )
        CardsRoute -> CardsScreen {
            if (interactive) navigator.navigate(CardsChildRoute)
        }
        CardsChildRoute -> CardsChildScreen(
            onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
        )
        is DeckDetailRoute -> DeckDetailRouteScreen(
            route = key,
            interactive = interactive,
            onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
            onOpenCard = { game, cardId ->
                if (interactive) navigator.openCard(game, cardId, source = key)
            },
        )
        is CardDetailRoute -> CardDetailRouteScreen(
            route = key,
            darkTheme = darkTheme,
            interactive = interactive,
            onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
            onOpenRelatedCard = { game, cardId ->
                if (interactive && canInteractNow()) navigator.openCard(game, cardId, source = key)
            },
        )
        MineRoute -> MineRouteScreen(
            onOpenLogin = { if (interactive) navigator.openLogin(authRepository.state.value) },
            onOpenLocalBlocklist = {
                if (interactive && navigator.state.currentKey == key) navigator.navigate(LocalBlocklistRoute)
            },
            onOpenReadHistory = {
                if (interactive && navigator.state.currentKey == key) navigator.navigate(ReadHistoryRoute)
            },
            onShowMessage = onShowMessage,
        )
        LocalBlocklistRoute -> LocalBlocklistRouteScreen(
            interactive = interactive,
            onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
            onShowMessage = onShowMessage,
        )
        ReadHistoryRoute -> ReadHistoryRouteScreen(
            interactive = interactive,
            onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
            onOpenNews = { articleId, articleTitle ->
                if (interactive && navigator.state.currentKey == key) {
                    navigator.openArticleFromCurrentStack(articleId, articleTitle)
                }
            },
            onOpenCommunityPost = { postId, postTitle ->
                if (interactive && navigator.state.currentKey == key) {
                    navigator.openCommunityPostFromCurrentStack(postId, postTitle)
                }
            },
        )
        is LoginRoute -> MineLoginRouteScreen(
            interactive = interactive,
            onBack = { if (interactive) navigator.closeLogin(key) },
            onOpenAgreement = { if (interactive) navigator.openLoginAgreement(key, it) },
        )
        is LoginAgreementRoute -> MineAgreementScreen(
            agreement = key.agreement,
            onBack = { if (interactive) navigator.closeLoginAgreement(key) },
        )
        // Legacy saved keys are normalised by the host before accepting interactions.
        MineLoginRoute, is MineAgreementRoute -> Unit
        else -> error("Unknown navigation key: $key")
    }
}
