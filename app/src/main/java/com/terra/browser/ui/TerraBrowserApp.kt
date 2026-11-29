package com.terra.browser.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.terra.browser.model.BrowserLayoutClassifier
import com.terra.browser.model.BrowserLayoutProfile
import com.terra.browser.model.BrowserSafeAreaCalculator
import com.terra.browser.model.BrowserTab
import com.terra.browser.model.BrowserTopVeilCalculator
import com.terra.browser.model.DarkModePreference
import com.terra.browser.model.LibraryTab
import com.terra.browser.model.SiteDarkMode
import com.terra.browser.model.TabBarMode
import com.terra.browser.reader.SafariReaderOverlay
import com.terra.browser.state.StartPagePosition
import com.terra.browser.state.TerraBrowserState
import com.terra.browser.webview.PixelCopyCaptureSpec
import com.terra.browser.webview.TabSnapshotMeta
import com.terra.browser.webview.TerraWebViewHost
import com.terra.browser.webview.TerraWebViewPool
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import io.liquidkit.LiquidKitGlassSurface
import io.liquidkit.LiquidKitHaptic
import io.liquidkit.LiquidKitOverscrollScope
import io.liquidkit.LiquidKitRoot
import io.liquidkit.LiquidKitSpring
import io.liquidkit.LiquidKitSymbol
import io.liquidkit.LiquidKitToast
import io.liquidkit.LiquidKitToastAlignment
import io.liquidkit.LocalLiquidKitSymbolRenderer
import io.liquidkit.liquidKitBackdrop
import io.liquidkit.liquidKitColors
import io.liquidkit.rememberLiquidKitBackdrop
import io.liquidkit.rememberLiquidKitHaptics
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

private data class LiftCardGeometry(
    val rect: Rect,
    val cornerDp: Float,
    val progress: Float = 0f,
)

private fun computeEffectiveLiftP(
    curX: Float,
    curY: Float,
    rootH: Float,
    liftDeadzonePx: Float,
): Float {
    val adaptiveDeadzone = maxOf(liftDeadzonePx, abs(curX) * 0.45f)
    val excessUp = (-curY - adaptiveDeadzone).coerceAtLeast(0f)
    return (excessUp / (rootH * 0.48f).coerceAtLeast(1f)).coerceIn(0f, 1f)
}

private fun computeDragLiftGeometry(
    curX: Float,
    curY: Float,
    rootW: Float,
    rootH: Float,
    swipeGapPx: Float,
    liftDeadzonePx: Float,
    cardAspectRatio: Float,
): LiftCardGeometry {
    val adaptiveDeadzone = maxOf(liftDeadzonePx, abs(curX) * 0.45f)
    val excessUp = (-curY - adaptiveDeadzone).coerceAtLeast(0f)
    val swipeStep = (rootW + swipeGapPx).coerceAtLeast(1f)
    val horizP = (abs(curX) / swipeStep).coerceIn(0f, 1f)
    val horizCornerDp = addressSwipeCornerDp(horizP)

    if (excessUp <= 0.5f) {
        return LiftCardGeometry(
            rect = Rect(curX, 0f, curX + rootW, rootH),
            cornerDp = horizCornerDp,
        )
    }

    val rawLift = (excessUp / (rootH * 0.48f).coerceAtLeast(1f)).coerceAtLeast(0f)
    val clampedLift = rawLift.coerceIn(0f, 1f)
    val widthScale = lerp(1f, 0.50f, clampedLift)
    val curW = (rootW * widthScale).coerceAtLeast(1f)
    val fullScaledH = (rootH * widthScale).coerceAtLeast(1f)
    val cardRatioH = (curW / cardAspectRatio.coerceAtLeast(0.4f)).coerceAtMost(fullScaledH)
    val cropT = 1f - (1f - clampedLift) * (1f - clampedLift)
    val curH = lerp(fullScaledH, cardRatioH, cropT)
    val extraUp = if (rawLift > 1f) rubberBand(rawLift - 1f, 0.14f) * rootH * 0.22f else 0f
    val bottomY = (rootH - excessUp * 0.85f - extraUp).coerceAtLeast(curH + rootH * 0.12f)
    val topY = bottomY - curH
    val centerX = rootW * 0.5f + curX * lerp(1f, 0.78f, clampedLift)
    val liftCornerDp = if (clampedLift < 0.06f) {
        lerp(0f, 32f, clampedLift / 0.06f)
    } else {
        lerp(32f, 22f, ((clampedLift - 0.06f) / 0.94f).coerceIn(0f, 1f))
    }
    val cornerDp = maxOf(horizCornerDp * (1f - clampedLift), liftCornerDp)
    return LiftCardGeometry(
        rect = Rect(
            left = centerX - curW * 0.5f,
            top = topY,
            right = centerX + curW * 0.5f,
            bottom = bottomY,
        ),
        cornerDp = cornerDp,
        progress = clampedLift,
    )
}

private fun rubberBand(over: Float, limit: Float): Float {
    if (over == 0f || limit <= 0f) return 0f
    val a = abs(over)
    return (1f - 1f / (a * 0.55f / limit + 1f)) * limit * sign(over)
}

private fun addressSwipeCornerDp(fraction: Float): Float =
    60f * (minOf(fraction, 1f - fraction) / 0.10f).coerceIn(0f, 1f)

internal fun addressBarPageTravel(fingerTravel: Float, deadZone: Float, gain: Float): Float =
    sign(fingerTravel) * (abs(fingerTravel) - deadZone).coerceAtLeast(0f) * gain

internal fun addressBarTabDelta(
    offsetPx: Float,
    velocityPxPerSecond: Float,
    pageStridePx: Float,
    commitDistancePx: Float,
): Int {
    if (pageStridePx <= 0f) return 0
    val position = offsetPx / pageStridePx
    if (abs(position) < 0.085f) return 0
    val velocity = (velocityPxPerSecond / pageStridePx).coerceIn(-4.5f, 4.5f)
    val projected = position + velocity * 0.20f
    val threshold = (commitDistancePx / pageStridePx).coerceAtMost(0.5f)
    return when {
        position < 0f && projected <= -threshold -> 1
        position > 0f && projected >= threshold -> -1
        else -> 0
    }
}

@Composable
fun TerraBrowserApp(
    state: TerraBrowserState,
    pool: TerraWebViewPool,
) {
    val systemDark = isSystemInDarkTheme()
    val appDark = when (state.darkModePreference) {
        DarkModePreference.SYSTEM -> systemDark
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }

    TerraLiquidKitRoot(
        modifier = Modifier.fillMaxSize(),
        opacity = state.glassOpacity,
        dark = appDark,
        edgeToEdgeSystemBars = true,
    ) {
        val colors = liquidKitColors(appDark)
        val pageBackdrop = rememberLiquidKitBackdrop()
        val scope = rememberCoroutineScope()
        val density = LocalDensity.current

        val cardBoundsMap = remember { HashMap<String, Rect>() }
        val viewport = remember(state) { OverviewGridViewport() }
        LaunchedEffect(state.tabGroups.map { it.id }) { viewport.retainGroups(state.tabGroups.map { it.id }.toSet()) }
        val overviewProgress = remember { Animatable(if (state.isOverviewOpen) 1f else 0f, visibilityThreshold = 0.004f) }
        var pinchPose by remember { mutableStateOf<OverviewPagePose?>(null) }
        var pinchPageId by remember { mutableStateOf<String?>(null) }
        var expandingTab by remember { mutableStateOf<ExpandingTab?>(null) }
        var spreadReturn by remember { mutableStateOf<Job?>(null) }
        var liveDragX by remember { mutableFloatStateOf(0f) }
        var rawDragX by remember { mutableFloatStateOf(0f) }
        var dragOriginX by remember { mutableFloatStateOf(0f) }
        var horizontalDragGain by remember { mutableFloatStateOf(1f) }
        var horizontalBarSwipe by remember { mutableStateOf(false) }
        var barGestureTabId by remember { mutableStateOf<String?>(null) }
        var liveDragY by remember { mutableFloatStateOf(0f) }
        var isBarDragging by remember { mutableStateOf(false) }
        val settleDragX = remember { Animatable(0f) }
        val settleDragY = remember { Animatable(0f) }
        var isSettlingBarDrag by remember { mutableStateOf(false) }
        var barGestureJob by remember { mutableStateOf<Job?>(null) }
        var releaseStartRect by remember { mutableStateOf<Rect?>(null) }
        var releaseStartCornerDp by remember { mutableFloatStateOf(24f) }
        var releaseStartP by remember { mutableFloatStateOf(0f) }
        var releaseLiftFraction by remember { mutableFloatStateOf(0f) }
        var pendingReleaseVelocity by remember { mutableFloatStateOf(0f) }
        var morphTargetRectOverride by remember { mutableStateOf<Rect?>(null) }
        var closingOverrideRect by remember { mutableStateOf<Rect?>(null) }
        var closingOverrideCornerDp by remember { mutableFloatStateOf(18f) }
        var closingOverrideP by remember { mutableFloatStateOf(1f) }
        val addressEditProgress = remember { Animatable(if (state.isAddressEditing) 1f else 0f) }
        val heroOpenSpring = remember { LiquidKitSpring.swiftUI(0.34f, 0.95f) }
        val heroCloseSpring = remember { LiquidKitSpring.swiftUI(0.36f, 1.0f) }
        val editSpring = remember { LiquidKitSpring.swiftUI(0.32f, 0.86f) }
        var lastGridLayout by remember { mutableStateOf<OverviewGridLayout?>(null) }

        LaunchedEffect(state.isOverviewOpen, state.activeGroupId) {
            if (!state.isOverviewOpen || expandingTab?.tab?.groupId != state.activeGroupId) {
                spreadReturn?.cancel()
                expandingTab = null
            }
        }

        LaunchedEffect(state.isOverviewOpen) {
            if (state.isOverviewOpen) {
                val curTab = state.activeTab
                if (viewport.landingFor(curTab.id) == null) lastGridLayout?.let { viewport.prepare(state, curTab.id, it) }
                closingOverrideRect = null
                val vel = if (releaseStartRect != null) {
                    pendingReleaseVelocity.also { pendingReleaseVelocity = 0f }
                } else {
                    overviewProgress.velocity.coerceIn(-8f, 8f)
                }
                if (abs(overviewProgress.value - 1f) > 0.001f) {
                    try {
                        overviewProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = heroOpenSpring.spec,
                            initialVelocity = vel,
                        )
                    } finally {
                        if (coroutineContext.isActive) {
                            releaseStartRect = null
                            morphTargetRectOverride = null
                            viewport.finish()
                        }
                    }
                } else {
                    releaseStartRect = null
                    morphTargetRectOverride = null
                    viewport.finish()
                }
                pinchPageId = null
            } else {
                val activeId = state.activeTab.id
                if (overviewProgress.value >= 0.96f && morphTargetRectOverride == null) {
                    morphTargetRectOverride = cardBoundsMap[activeId]?.takeIf { viewport.isVisible(state.activeGroupId, activeId) }
                    if (morphTargetRectOverride == null) lastGridLayout?.let { viewport.prepare(state, activeId, it) }
                }
                val curReleaseStart = releaseStartRect
                if (curReleaseStart != null && overviewProgress.value < 0.99f) {
                    val targetRect = morphTargetRectOverride ?: viewport.landingFor(activeId) ?: cardBoundsMap[activeId] ?: curReleaseStart
                    val t = ((overviewProgress.value - releaseStartP) / (1f - releaseStartP).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                    closingOverrideRect = androidx.compose.ui.geometry.lerp(curReleaseStart, targetRect, t)
                    closingOverrideCornerDp = lerp(releaseStartCornerDp, 18f, t)
                    closingOverrideP = overviewProgress.value.coerceAtLeast(0.01f)
                } else if (overviewProgress.value >= 0.96f) {
                    closingOverrideRect = null
                }
                releaseStartRect = null
                pendingReleaseVelocity = 0f

                if (abs(overviewProgress.value) > 0.001f) {
                    try {
                        overviewProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = heroCloseSpring.spec,
                            initialVelocity = overviewProgress.velocity.coerceIn(-8f, 8f),
                        )
                    } finally {
                        if (coroutineContext.isActive) {
                            closingOverrideRect = null
                            morphTargetRectOverride = null
                            viewport.finish()
                        }
                    }
                } else {
                    closingOverrideRect = null
                    morphTargetRectOverride = null
                    viewport.finish()
                }
            }
        }

        LaunchedEffect(state.isAddressEditing) {
            val target = if (state.isAddressEditing) 1f else 0f
            if (abs(addressEditProgress.value - target) > 0.001f) {
                addressEditProgress.animateTo(target, editSpring.spec)
            }
        }

        val triggerHaptic = rememberLiquidKitHaptics()
        val activeTab = state.activeTab
        val startList = if (activeTab.isStartPage) key(activeTab.id) {
            val position = remember { state.startPagePositions[activeTab.id] }
            rememberLazyListState(position?.index ?: 0, position?.offset ?: 0)
        } else null
        val saveStartPosition = {
            if (startList != null && state.tabs.any { it.id == activeTab.id }) {
                state.startPagePositions[activeTab.id] = StartPagePosition(
                    startList.firstVisibleItemIndex, startList.firstVisibleItemScrollOffset,
                )
            }
        }
        DisposableEffect(startList) { onDispose { saveStartPosition() } }
        val hostActivity = LocalContext.current as? android.app.Activity
        val hostView = LocalView.current
        val photo = LocalStartBackground.current.artwork
        val statusBarDarkSurface = appDark ||
            (state.activeGroup.isPrivate && !state.isOverviewOpen && activeTab.isStartPage) ||
            ((state.isOverviewOpen || activeTab.isStartPage) && photo?.wantsLightText(appDark) == true)
        SideEffect {
            val win = hostActivity?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(win, hostView)
            controller.isAppearanceLightStatusBars = !statusBarDarkSurface
            controller.isAppearanceLightNavigationBars = !statusBarDarkSurface
        }

        BackHandler(enabled = !state.showSettingsSheet) {
            when {
                state.onBackDismissChromeMenu?.invoke() == true -> Unit
                state.activeContextHit != null -> state.activeContextHit = null
                state.showNewGroupAlert -> {
                    state.showNewGroupAlert = false
                    state.newGroupDraft = ""
                }
                state.showManageGroupsSheet -> state.showManageGroupsSheet = false
                state.showCustomizeMenuSheet -> state.showCustomizeMenuSheet = false
                state.showZoomSheet -> state.showZoomSheet = false
                state.pageZoomControlTabId != null -> state.pageZoomControlTabId = null
                state.showPrivacyReportSheet -> state.showPrivacyReportSheet = false
                state.showShareSheet -> state.showShareSheet = false
                state.showLibrarySheet -> state.showLibrarySheet = false
                state.isAddressEditing -> state.isAddressEditing = false
                state.findInPageVisible -> {
                    state.findInPageVisible = false
                    state.findQuery = ""
                    pool.clearFind(activeTab.id)
                }
                state.activeReaderArticle != null && state.activeReaderTabId == activeTab.id -> state.closeReader()
                state.isOverviewSearchActive -> {
                    state.isOverviewSearchActive = false
                    state.overviewSearchQuery = ""
                }
                state.isOverviewOpen -> state.isOverviewOpen = false
                state.isTabletSidebarOpen -> state.isTabletSidebarOpen = false
                !activeTab.isStartPage && activeTab.canGoBack && pool.goBack(activeTab.id) -> Unit
                !activeTab.isStartPage -> state.navigateToStartPage()
                else -> hostActivity?.moveTaskToBack(true)
            }
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val layoutProfile = BrowserLayoutClassifier.classify(maxWidth.value, maxHeight.value)
            val showTabletSidebar by remember(layoutProfile) {
                derivedStateOf {
                    layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE &&
                        state.isTabletSidebarOpen &&
                        !state.isOverviewOpen &&
                        overviewProgress.value < 0.05f
                }
            }

            val topBarExtra by animateDpAsState(
                targetValue = when {
                    layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE -> if (state.isToolbarHidden) {
                        0.dp
                    } else if (state.isToolbarMinimized) {
                        44.dp
                    } else if (state.showTabletTabBar) {
                        92.dp
                    } else {
                        54.dp
                    }
                    layoutProfile != BrowserLayoutProfile.PHONE_LANDSCAPE &&
                        state.tabBarMode == TabBarMode.TOP &&
                        !state.isToolbarHidden -> {
                        if (state.isToolbarMinimized) 42.dp else 62.dp
                    }
                    else -> 0.dp
                },
                animationSpec = LiquidKitSpring.swiftUI(0.32f, 0.86f).dpSpec,
                label = "TopBarExtra",
            )
            val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().value
            val topSafeInsetPx = with(density) { (statusBarTopDp + topBarExtra).toPx() }
            val dockBottomClearanceDp = BrowserSafeAreaCalculator.bottomSafeInsetDp(
                layoutProfile = layoutProfile,
                tabBarMode = state.tabBarMode,
                isToolbarHidden = state.isToolbarHidden,
                isToolbarMinimized = false,
                navigationBarBottomDp = navBarBottomDp,
            )

            val tabMinimizedState = remember { mutableMapOf<String, Boolean>() }
            val initialTopOffsetPx = remember(activeTab.id) {
                pool.currentTopSafeOffsetPx(activeTab.id, topSafeInsetPx)
            }
            var dragTopSafeOffsetPx by remember(activeTab.id) { mutableFloatStateOf(initialTopOffsetPx) }
            var dragPullRefreshPx by remember(activeTab.id) { mutableFloatStateOf(0f) }
            val topSafeOffsetAnim = remember(activeTab.id) { Animatable(initialTopOffsetPx) }
            val pullRefreshAnim = remember(activeTab.id) { Animatable(0f) }
            val refreshHoldAnim = remember(activeTab.id) { Animatable(0f) }
            var topInteractionJob by remember(activeTab.id) { mutableStateOf<Job?>(null) }
            var isTopDragging by remember(activeTab.id) { mutableStateOf(false) }
            var isPullRefreshing by remember(activeTab.id) { mutableStateOf(false) }
            val toolbarMotion = remember(activeTab.id, density.density) {
                ToolbarScrollMotion(tabMinimizedState[activeTab.id] == true && !activeTab.isStartPage, density.density, scope) { minimized ->
                    if (state.activeTab.id == activeTab.id) state.isToolbarMinimized = minimized
                }
            }
            DisposableEffect(toolbarMotion) { onDispose { toolbarMotion.dispose() } }
            val currentToolbarMotion by rememberUpdatedState(toolbarMotion)
            val collapseState = remember { derivedStateOf { currentToolbarMotion.value } }

            LaunchedEffect(activeTab.id) {
                val restoredOffset = pool.currentTopSafeOffsetPx(activeTab.id, topSafeInsetPx)
                dragTopSafeOffsetPx = restoredOffset
                topSafeOffsetAnim.snapTo(restoredOffset)
                state.isToolbarMinimized = if (activeTab.isStartPage) false else (tabMinimizedState[activeTab.id] ?: false)
            }
            LaunchedEffect(topSafeInsetPx) {
                if (!isTopDragging && topSafeOffsetAnim.value > 1f && dragPullRefreshPx <= 0.5f &&
                    pool.currentTopSafeOffsetPx(activeTab.id, topSafeInsetPx) > 1f
                ) {
                    dragTopSafeOffsetPx = topSafeInsetPx
                    topSafeOffsetAnim.snapTo(topSafeInsetPx)
                }
            }
            LaunchedEffect(toolbarMotion) {
                snapshotFlow { state.isToolbarMinimized to state.isOverviewOpen }.collect { (minimized, overviewOpen) ->
                    if (!overviewOpen && !activeTab.isStartPage) {
                        tabMinimizedState[activeTab.id] = minimized
                    }
                    toolbarMotion.sync(minimized)
                }
            }
            LaunchedEffect(isPullRefreshing) {
                refreshHoldAnim.animateTo(
                    targetValue = if (isPullRefreshing) with(density) { 44.dp.toPx() } else 0f,
                    animationSpec = LiquidKitSpring.swiftUI(0.32f, 0.86f).spec,
                )
            }
            LaunchedEffect(isPullRefreshing, activeTab.id) {
                if (isPullRefreshing) {
                    delay(380)
                    if (state.activeTab.id == activeTab.id && state.activeTab.isLoading) {
                        withTimeoutOrNull(1400L) {
                            snapshotFlow { state.activeTab.isLoading }.first { !it }
                        }
                    }
                    isPullRefreshing = false
                }
            }

            Row(Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = showTabletSidebar,
                    enter = fadeIn(tween(180)) + expandHorizontally(expandFrom = Alignment.Start, animationSpec = tween(200)),
                    exit = fadeOut(tween(150)) + shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(180)),
                ) {
                    TabletSidebar(
                        state = state,
                        pool = pool,
                        onCloseSidebar = { state.isTabletSidebarOpen = false },
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    val rootWidthDp = maxWidth
                    val rootHeightDp = maxHeight
                    val rootWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val rootHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                    val statusBarTopPx = with(density) { statusBarTopDp.toPx() }
                    val cutoutTopDp = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
                    val topSafePx = with(density) { maxOf(statusBarTopDp, cutoutTopDp).toPx() }
                    val cutoutPadding = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal).asPaddingValues()
                    val cutoutStartPx = with(density) { cutoutPadding.calculateLeftPadding(LayoutDirection.Ltr).toPx() }
                    val cutoutEndPx = with(density) { cutoutPadding.calculateRightPadding(LayoutDirection.Ltr).toPx() }
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val gridLayout = remember(layoutProfile, rootWidthPx, rootHeightPx, density, topSafePx, navBarBottomDp, cutoutStartPx, cutoutEndPx, rtl) {
                OverviewGridLayout(
                    profile = layoutProfile, width = rootWidthPx, height = rootHeightPx, density = density.density,
                    topInset = topSafePx, bottomInset = with(density) { navBarBottomDp.dp.toPx() },
                    leftInset = cutoutStartPx, rightInset = cutoutEndPx, rtl = rtl,
                    labelHeight = with(density) { maxOf(16.dp.toPx(), 12.sp.toPx() * 1.2f).roundToInt().toFloat() },
                )
            }
            SideEffect { lastGridLayout = gridLayout }

            val swipeGapPx = with(density) { AddressSwipeGap.toPx() }
            val liftDeadzonePx = with(density) { 20.dp.toPx() }
            val swipeStepPx = rootWidthPx + swipeGapPx
            val activeGesture by remember { derivedStateOf { isBarDragging || isSettlingBarDrag } }
            val horizontalPaging by remember { derivedStateOf { activeGesture && horizontalBarSwipe } }
            LaunchedEffect(activeTab.id) {
                if (barGestureTabId != null && barGestureTabId != activeTab.id) {
                    barGestureJob?.cancel()
                    isBarDragging = false
                    isSettlingBarDrag = false
                    horizontalBarSwipe = false
                    barGestureTabId = null
                    settleDragX.snapTo(0f)
                    settleDragY.snapTo(0f)
                }
            }
            val canSwipeToNewTab = state.peekAdjacentTab(+1) == null && !activeTab.isStartPage
            val overviewCardAspectRatio = overviewCardAspectRatio(layoutProfile, maxWidth.value, maxHeight.value)
            var overviewWarmed by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(450L)
                overviewWarmed = true
            }
            val effectiveOverviewPProvider: () -> Float = {
                val dragX = if (isBarDragging) liveDragX else settleDragX.value
                val dragY = if (isBarDragging) liveDragY else settleDragY.value
                val liftP = if (isBarDragging || isSettlingBarDrag) {
                    computeEffectiveLiftP(dragX, dragY, rootHeightPx, liftDeadzonePx)
                } else {
                    0f
                }
                val dragPreview = if (liftP > 0.03f) ((liftP - 0.03f) / 0.62f).coerceIn(0f, 0.82f) else 0f
                expandingTab?.pose?.progress ?: maxOf(overviewProgress.value.coerceIn(0f, 1f), dragPreview, pinchPose?.progress ?: 0f)
            }
            val showOverviewLayer by remember(rootHeightPx) {
                derivedStateOf {
                    effectiveOverviewPProvider() > 0.002f
                }
            }
            val foreground by remember {
                derivedStateOf {
                    overviewForeground(state.isOverviewOpen, overviewProgress.value,
                        isBarDragging || isSettlingBarDrag || pinchPose != null || expandingTab != null || closingOverrideRect != null)
                }
            }
            val isHeroMorphActive by remember { derivedStateOf { foreground == OverviewForeground.MovingCard } }
            LaunchedEffect(startList, isHeroMorphActive) {
                if (isHeroMorphActive && startList?.isScrollInProgress == true) {
                    startList.stopScroll()
                    saveStartPosition()
                }
            }
            val isLivePageLayerVisible by remember {
                derivedStateOf { foreground == OverviewForeground.Page }
            }
            val drawPageUnderHero by remember {
                derivedStateOf {
                    !state.isOverviewOpen && !isBarDragging && !isSettlingBarDrag && pinchPose == null && overviewProgress.value <= 0.012f
                }
            }
            val isWebContentVisible by remember {
                derivedStateOf {
                    overviewProgress.value < 0.99f || !state.isOverviewOpen ||
                        (pinchPageId != null && foreground == OverviewForeground.MovingCard)
                }
            }
            val livePinchPage by remember(activeTab.id) {
                derivedStateOf { pinchPageId == activeTab.id && foreground == OverviewForeground.MovingCard }
            }
            var webFrameReady by remember(activeTab.id, isWebContentVisible) { mutableStateOf(false) }
            var returnPreview by remember(activeTab.id, state.isOverviewOpen) {
                mutableStateOf(
                    if (!state.isOverviewOpen && !activeTab.isStartPage && overviewProgress.value > 0f) {
                        OverviewReturnPreview(state.thumbnails[activeTab.id], pool.snapshotMeta(activeTab.id))
                    } else null,
                )
            }
            val coverWanted = !activeTab.isStartPage && isWebContentVisible && !webFrameReady &&
                (returnPreview != null || state.thumbnails[activeTab.id] != null)
            val coverAlpha = key(activeTab.id, isWebContentVisible) {
                animateFloatAsState(if (coverWanted) 1f else 0f,
                    animationSpec = if (coverWanted) snap() else tween(80), label = "WebPreviewHandoff")
            }
            val coverVisible by remember(coverWanted, coverAlpha) {
                derivedStateOf { coverWanted || coverAlpha.value > 0f }
            }
            LaunchedEffect(isLivePageLayerVisible, webFrameReady, coverVisible) {
                if (isLivePageLayerVisible && webFrameReady && !coverVisible) returnPreview = null
            }
            val isTransitionInFlight by remember {
                derivedStateOf {
                    isHeroMorphActive ||
                        (overviewProgress.value > 0.002f && overviewProgress.value < 0.998f)
                }
            }
            LaunchedEffect(isTransitionInFlight) {
                pool.isTransitionActive = isTransitionInFlight
            }
            val hasBlockingModal by remember {
                derivedStateOf {
                    state.showSettingsSheet ||
                        state.showLibrarySheet ||
                        state.showShareSheet ||
                        state.showPrivacyReportSheet ||
                        state.showManageGroupsSheet ||
                        state.showCustomizeMenuSheet ||
                        state.showZoomSheet ||
                        state.pageZoomControlTabId != null ||
                        state.isAddressEditing
                }
            }
            val pageBackdropActive by remember {
                derivedStateOf {
                    !hasBlockingModal && !(state.isOverviewOpen && overviewProgress.value >= 0.994f && !isHeroMorphActive)
                }
            }
            val pageBackdropEnabled by remember {
                derivedStateOf {
                    !hasBlockingModal && (!isTransitionInFlight || horizontalPaging)
                }
            }
            var bottomControls by remember(layoutProfile) { mutableStateOf<LayoutCoordinates?>(null) }
            val cropMarginPx = with(density) { 3.dp.roundToPx() }
            val pixelCopyCropTopPx = if (layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE ||
                (layoutProfile != BrowserLayoutProfile.PHONE_LANDSCAPE && state.tabBarMode == TabBarMode.TOP && !state.isToolbarHidden)
            ) {
                topSafeInsetPx.roundToInt()
            } else {
                statusBarTopPx.roundToInt()
            }
            val pixelCopyBottomClearanceDp = when {
                layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE -> navBarBottomDp
                state.isToolbarHidden -> navBarBottomDp + 8f
                layoutProfile == BrowserLayoutProfile.PHONE_LANDSCAPE -> navBarBottomDp + if (state.isToolbarMinimized) 44f else 62f
                else -> when (state.tabBarMode) {
                    TabBarMode.BOTTOM -> navBarBottomDp + if (state.isToolbarMinimized) 50f else 116f
                    TabBarMode.COMPACT -> navBarBottomDp + if (state.isToolbarMinimized) 48f else 74f
                    TabBarMode.TOP -> navBarBottomDp + 8f
                }
            }
            val pixelCopyCropBottomPx = (rootHeightPx - with(density) { pixelCopyBottomClearanceDp.dp.toPx() })
                .roundToInt()
                .coerceAtLeast(pixelCopyCropTopPx + 64)

            SideEffect {
                val win = hostActivity?.window
                pool.pixelCopySpecProvider = if (win != null) {
                    {
                        val controlsTop = bottomControls?.takeIf { it.isAttached && it.size.height > 0 }
                            ?.positionInWindow()?.y?.roundToInt()?.minus(cropMarginPx)
                        val cropBottom = controlsTop?.takeIf { it >= pixelCopyCropTopPx + 64 }
                            ?.coerceAtMost(pixelCopyCropBottomPx) ?: pixelCopyCropBottomPx
                        PixelCopyCaptureSpec(
                            window = win,
                            activeTabId = activeTab.id,
                            cropTopPx = pixelCopyCropTopPx,
                            cropBottomPx = cropBottom,
                            canPixelCopy = isLivePageLayerVisible && webFrameReady && !coverVisible &&
                                !activeTab.isStartPage &&
                                !hasBlockingModal &&
                                state.activeReaderArticle == null &&
                                state.activeContextHit == null &&
                                !isPullRefreshing &&
                                dragPullRefreshPx <= 1f &&
                                !isTopDragging,
                        )
                    }
                } else {
                    null
                }
            }
            DisposableEffect(Unit) {
                onDispose {
                    pool.pixelCopySpecProvider = null
                }
            }

            var startPageScrollFraction by remember(activeTab.id) { mutableFloatStateOf(0f) }

            val full = Rect(0f, 0f, rootWidthPx, rootHeightPx)
            val dragGeometry by remember(rootWidthPx, rootHeightPx, swipeGapPx, liftDeadzonePx, overviewCardAspectRatio) {
                derivedStateOf {
                    if (activeGesture) computeDragLiftGeometry(
                        if (isBarDragging) liveDragX else settleDragX.value,
                        if (isBarDragging) liveDragY else settleDragY.value,
                        rootWidthPx, rootHeightPx, swipeGapPx, liftDeadzonePx, overviewCardAspectRatio,
                    ) else null
                }
            }

            val target = {
                morphTargetRectOverride ?: viewport.landingFor(activeTab.id) ?: cardBoundsMap[activeTab.id]
                    ?: gridLayout.positionFor(state, activeTab.id)?.bounds ?: full
            }
            val pose by remember(activeTab.id, gridLayout) {
                derivedStateOf {
                    val p = overviewProgress.value.coerceIn(0f, 1f)
                    val drag = dragGeometry
                    val release = releaseStartRect
                    val closing = closingOverrideRect
                    val pinch = expandingTab?.pose ?: pinchPose
                    when {
                        pinch != null -> pinch
                        drag != null -> OverviewPagePose(drag.rect, drag.cornerDp, drag.progress)
                        release != null -> {
                            val t = ((p - releaseStartP) / (1f - releaseStartP).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                            OverviewPagePose(
                                bounds = androidx.compose.ui.geometry.lerp(release, target(), t),
                                cornerDp = lerp(releaseStartCornerDp, 18f, t),
                                progress = lerp(releaseLiftFraction, 1f, t),
                            )
                        }
                        closing != null -> {
                            val t = (p / closingOverrideP.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                            OverviewPagePose(
                                bounds = overviewPageBounds(full, closing, t),
                                cornerDp = overviewPageCorner(t, closingOverrideCornerDp),
                                progress = p,
                            )
                        }
                        else -> OverviewPagePose(overviewPageBounds(full, target(), p), overviewPageCorner(p, 18f), p)
                    }
                }
            }

            // Unified Scene Host for Overview + Live Page + Hero Transition Overlay:
            // Keeping pageBackdrop at the outer scene level lets SafariBottomDock blur live expanding/collapsing content seamlessly.
            BrowserScene(pageBackdrop, pageBackdropActive, pageBackdropEnabled) {
                // 1. Tab Overview Layer (kept warm after startup; collapses to 0x0 when hidden)
                if (overviewWarmed || showOverviewLayer) {
                    OverviewLayerHost(
                        state = state,
                        pool = pool,
                        backdrop = pageBackdrop,
                        effectiveOverviewPProvider = effectiveOverviewPProvider,
                        hiddenCard = { if (isHeroMorphActive) expandingTab?.tab?.id ?: activeTab.id else null },
                        cardBoundsMap = cardBoundsMap,
                        gridLayout = gridLayout,
                        viewport = viewport,
                        layoutProfile = layoutProfile,
                        startPageTopPadding = topBarExtra,
                        onCardSpread = { frame ->
                            if (state.isOverviewOpen && frame.tab.groupId == state.activeGroupId) {
                                spreadReturn?.cancel()
                                expandingTab = frame
                            }
                        },
                        onCardSpreadEnd = { open ->
                            val card = expandingTab
                            if (card != null) {
                                spreadReturn = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    if (open && state.isOverviewOpen && state.tabs.any { it.id == card.tab.id && it.groupId == state.activeGroupId }) {
                                        releaseStartRect = null
                                        morphTargetRectOverride = card.slot
                                        closingOverrideRect = card.pose.bounds
                                        closingOverrideCornerDp = card.pose.cornerDp
                                        closingOverrideP = card.pose.progress
                                        overviewProgress.snapTo(card.pose.progress)
                                        state.selectTab(card.tab.id)
                                        state.isOverviewOpen = false
                                    } else {
                                        animate(0f, 1f, animationSpec = heroOpenSpring.spec) { fraction, _ ->
                                            val t = fraction.coerceIn(0f, 1f)
                                            expandingTab = card.copy(pose = OverviewPagePose(
                                                androidx.compose.ui.geometry.lerp(card.pose.bounds, card.slot, t),
                                                lerp(card.pose.cornerDp, 18f, t), lerp(card.pose.progress, 1f, t),
                                            ))
                                        }
                                    }
                                    expandingTab = null
                                }
                            }
                        },
                        onCardPicked = { pickedId, bounds ->
                            spreadReturn?.cancel()
                            expandingTab = null
                            val resolvedBounds = bounds ?: gridLayout.positionFor(state, pickedId)?.bounds
                            releaseStartRect = null
                            morphTargetRectOverride = resolvedBounds
                            if (pickedId != activeTab.id && overviewProgress.value < 0.96f) {
                                closingOverrideRect = resolvedBounds
                                closingOverrideCornerDp = 18f
                                closingOverrideP = overviewProgress.value.coerceAtLeast(0.15f)
                            } else {
                                closingOverrideRect = null
                            }
                        },
                    )
                }

                // 2. Active Browser Page Layer + Pure-GPU Zero-Hitch Hero Transition Overlay
                run {
                    val wantDarkWebCss = when (activeTab.adaptiveDarkMode) {
                        SiteDarkMode.ON -> true
                        SiteDarkMode.OFF -> false
                        SiteDarkMode.AUTO -> appDark
                    }
                    val previewEdge = if (coverVisible) (returnPreview?.meta ?: pool.snapshotMeta(activeTab.id))?.topEdgeColorArgb else null
                    val targetWebBg = when {
                        state.extendWebsiteTint && activeTab.themeColorArgb != null -> Color(activeTab.themeColorArgb)
                        state.extendWebsiteTint && previewEdge != null -> Color(previewEdge)
                        wantDarkWebCss -> Color(0xFF141519)
                        else -> Color.White
                    }
                    val webBgColor by key(activeTab.id) {
                        animateColorAsState(targetWebBg, spring(dampingRatio = 0.90f, stiffness = 420f), label = "WebThemeBg")
                    }
                    val pageModifier = Modifier
                        .fillMaxSize()
                        .pinchToOverview(
                            tabId = activeTab.id,
                            url = activeTab.url,
                            canStart = {
                                isLivePageLayerVisible && !state.isOverviewOpen && !hasBlockingModal &&
                                    !state.showNewGroupAlert && !state.isTabletSidebarOpen && !state.findInPageVisible &&
                                    state.activeContextHit == null && state.activeReaderArticle == null &&
                                    !isPullRefreshing && (activeTab.isStartPage || (webFrameReady && pool.atMinimumZoom(activeTab.id)))
                            },
                            checkPage = { reply ->
                                if (activeTab.isStartPage) reply(true) else pool.checkOverviewPinch(activeTab.id) { allowed ->
                                    if (allowed == true) pool.ensureSnapshotForTransition(activeTab.id) { reply(true) }
                                    else reply(allowed)
                                }
                            },
                            cardWidth = { gridLayout.positionFor(state, activeTab.id)?.bounds?.width ?: gridLayout.cardWidth(0, false) },
                            onMove = { pose ->
                                if (pinchPose == null) {
                                    saveStartPosition()
                                    morphTargetRectOverride = null
                                    viewport.prepare(state, activeTab.id, gridLayout)
                                    pinchPageId = activeTab.id
                                }
                                pinchPose = pose
                            },
                            onEnd = { commit ->
                                val frame = pinchPose
                                if (frame != null) scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    if (state.activeTab.id == pinchPageId && !state.isOverviewOpen) {
                                        overviewProgress.snapTo(frame.progress)
                                        if (commit) {
                                            releaseStartRect = frame.bounds
                                            releaseStartCornerDp = frame.cornerDp
                                            releaseStartP = frame.progress
                                            releaseLiftFraction = frame.progress
                                            state.isOverviewOpen = true
                                        } else if (frame.progress > 0f) {
                                            closingOverrideRect = frame.bounds
                                            closingOverrideCornerDp = frame.cornerDp
                                            closingOverrideP = frame.progress
                                        }
                                    }
                                    pinchPose = null
                                    if (!state.isOverviewOpen) {
                                        try {
                                            overviewProgress.animateTo(0f, heroCloseSpring.spec)
                                        } finally {
                                            if (isActive) {
                                                closingOverrideRect = null
                                                pinchPageId = null
                                                viewport.finish()
                                            }
                                        }
                                    }
                                }
                            },
                        )
                        .zIndex(if (horizontalPaging || livePinchPage) 2f else if (isLivePageLayerVisible || drawPageUnderHero) 0f else -2f)
                        .graphicsLayer {
                            if (livePinchPage) {
                                applyOverviewPose(pose)
                                return@graphicsLayer
                            }
                            val editP = addressEditProgress.value.coerceIn(0f, 1f)
                            alpha = if (horizontalPaging || isLivePageLayerVisible || drawPageUnderHero) 1f else 0f
                            val s = lerp(1f, 0.965f, editP)
                            scaleX = s
                            scaleY = s
                            if (horizontalPaging) {
                                translationX = if (isBarDragging) liveDragX else settleDragX.value
                                val corner = addressSwipeCornerDp(abs(translationX) / swipeStepPx)
                                shape = RoundedCornerShape(corner.dp)
                                clip = true
                                shadowElevation = minOf(8f, corner).dp.toPx()
                            }
                        }

                    Box(modifier = pageModifier) {
                    if (activeTab.isStartPage) {
                        StartPage(
                            state = state,
                            onOpenUrl = { url -> state.navigateActiveTab(url) },
                            onOpenUrlInNewTab = { url ->
                                state.createTab(groupId = state.activeGroup.id, url = url, select = true, insertAfterActive = true)
                            },
                            onOpenReadingList = {
                                state.libraryInitialTab = LibraryTab.READING_LIST
                                state.showLibrarySheet = true
                            },
                            onOpenPrivacyReport = {
                                state.showPrivacyReportSheet = true
                            },
                            onOpenSettings = {
                                state.showSettingsSheet = true
                            },
                            topExtraPadding = topBarExtra,
                            layoutProfile = layoutProfile,
                            onScrollFractionChange = { startPageScrollFraction = it },
                            listState = requireNotNull(startList),
                        )
                    } else {
                        val pullThresholdPx = with(density) { 72.dp.toPx() }
                        val webBottomSafeDp = dockBottomClearanceDp.roundToInt().coerceAtLeast(0)
                        val showPullSpinner by remember(activeTab.id) {
                            derivedStateOf {
                                isPullRefreshing || (if (isTopDragging) dragPullRefreshPx else pullRefreshAnim.value) > 4f
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(webBgColor),
                        ) {
                            TerraWebViewHost(
                                tab = activeTab,
                                pool = pool,
                                appDark = appDark,
                                topSafeInsetPx = topSafeInsetPx,
                                bottomSafeInsetDp = webBottomSafeDp,
                                isVisible = isWebContentVisible,
                                historyGesturesEnabled = isLivePageLayerVisible && !hasBlockingModal &&
                                    !state.showNewGroupAlert && !state.isTabletSidebarOpen && !state.findInPageVisible &&
                                    state.activeContextHit == null && state.activeReaderArticle == null,
                                pageBackground = webBgColor.toArgb(),
                                onBackWithoutHistory = { state.navigateToStartPage() },
                                contentOffsetPx = {
                                    val safeY = if (isTopDragging) dragTopSafeOffsetPx else topSafeOffsetAnim.value
                                    val pullY = if (isTopDragging) dragPullRefreshPx else pullRefreshAnim.value
                                    safeY + pullY + refreshHoldAnim.value
                                },
                                pageScrollObserver = toolbarMotion.takeIf {
                                    !state.isOverviewOpen && !state.isAddressEditing && !state.isToolbarHidden && !hasBlockingModal
                                },
                                onTopInteraction = { safePx, pullPx, dragging ->
                                    if (dragging) {
                                        topInteractionJob?.cancel()
                                        topInteractionJob = null
                                        dragTopSafeOffsetPx = safePx
                                        dragPullRefreshPx = pullPx
                                        isTopDragging = true
                                    } else {
                                        val wasDragging = isTopDragging
                                        val fromSafe = if (wasDragging) dragTopSafeOffsetPx else topSafeOffsetAnim.value
                                        val fromPull = if (wasDragging) dragPullRefreshPx else pullRefreshAnim.value
                                        dragTopSafeOffsetPx = safePx
                                        dragPullRefreshPx = pullPx
                                        isTopDragging = false
                                        if (!wasDragging &&
                                            abs(topSafeOffsetAnim.value - safePx) <= 0.5f &&
                                            abs(pullRefreshAnim.value - pullPx) <= 0.5f &&
                                            topInteractionJob?.isActive != true
                                        ) {
                                            return@TerraWebViewHost
                                        }
                                        topInteractionJob?.cancel()
                                        topInteractionJob = scope.launch {
                                            coroutineScope {
                                                launch {
                                                    if (abs(topSafeOffsetAnim.value - fromSafe) > 0.5f) {
                                                        topSafeOffsetAnim.snapTo(fromSafe)
                                                    }
                                                    if (abs(topSafeOffsetAnim.value - safePx) > 0.5f) {
                                                        topSafeOffsetAnim.animateTo(safePx, LiquidKitSpring.swiftUI(0.26f, 0.90f).spec)
                                                    }
                                                }
                                                launch {
                                                    if (abs(pullRefreshAnim.value - fromPull) > 0.5f) {
                                                        pullRefreshAnim.snapTo(fromPull)
                                                    }
                                                    if (abs(pullRefreshAnim.value - pullPx) > 0.5f) {
                                                        pullRefreshAnim.animateTo(pullPx, LiquidKitSpring.swiftUI(0.30f, 0.84f).spec)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                                onPullRefreshTrigger = {
                                    triggerHaptic(LiquidKitHaptic.ThresholdDetent)
                                    isPullRefreshing = true
                                    pool.reload(activeTab.id)
                                },
                                visualPullPxProvider = {
                                    if (isTopDragging) dragPullRefreshPx else pullRefreshAnim.value
                                },
                                onVisualFrameReady = if (webFrameReady) null else { readyId ->
                                    if (readyId == state.activeTab.id) webFrameReady = true
                                },
                                modifier = Modifier.fillMaxSize(),
                            )

                            if (coverVisible) {
                                val frame = returnPreview
                                val veilMeta = if (frame != null) frame.meta else pool.snapshotMeta(activeTab.id)
                                val veilTopOffset = veilMeta?.capturedTopInsetPx
                                    ?: if (isTopDragging) dragTopSafeOffsetPx else topSafeOffsetAnim.value
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = if (coverWanted) 1f else coverAlpha.value },
                                ) {
                                    AdjacentTabCardPreview(
                                        state = state,
                                        peekTab = activeTab,
                                        appDark = appDark,
                                        colors = colors,
                                        topExtraPadding = topBarExtra,
                                        layoutProfile = layoutProfile,
                                        topSafeOffsetPx = veilTopOffset,
                                        snapMeta = veilMeta,
                                        thumbnail = if (frame != null) frame.bitmap else state.thumbnails[activeTab.id],
                                    )
                                }
                            }

                            // Pull-to-Refresh Spinner revealed smoothly below the status bar
                            if (showPullSpinner) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = statusBarTopDp + topBarExtra + 10.dp)
                                        .graphicsLayer {
                                            val pullPx = if (isTopDragging) dragPullRefreshPx else pullRefreshAnim.value
                                            alpha = if (isPullRefreshing) 1f else (pullPx / pullThresholdPx).coerceIn(0f, 1f)
                                        },
                                ) {
                                    SafariPullRefreshSpinner(
                                        progressProvider = {
                                            if (isPullRefreshing) 1f
                                            else {
                                                val pullPx = if (isTopDragging) dragPullRefreshPx else pullRefreshAnim.value
                                                (pullPx / pullThresholdPx).coerceIn(0f, 1f)
                                            }
                                        },
                                        spinning = isPullRefreshing,
                                        color = colors.secondary,
                                    )
                                }
                            }
                        }

                    }
                }

                if (isHeroMorphActive) {
                    if (activeGesture) {
                        StartPageBackdrop(
                            dark = appDark, blurred = true,
                            modifier = Modifier.fillMaxSize().zIndex(1.4f).graphicsLayer {
                                val lift = dragGeometry?.progress ?: 0f
                                alpha = if (horizontalPaging) 1f else 1f - ((lift - 0.03f) / 0.62f).coerceIn(0f, 0.82f)
                            },
                        )
                        for (delta in listOf(-1, 1)) {
                            val neighbor = state.peekAdjacentTab(delta)
                            if (neighbor == null && !(delta == 1 && canSwipeToNewTab)) continue
                            val meta = neighbor?.let { pool.snapshotMeta(it.id) }
                            val safe = when {
                                neighbor == null || neighbor.isStartPage -> 0f
                                meta?.fromPixelCopy == true && meta.capturedTopInsetPx != null -> meta.capturedTopInsetPx
                                else -> pool.currentTopSafeOffsetPx(neighbor.id, topSafeInsetPx)
                            }
                            Box(Modifier.zIndex(1.5f).overviewPageLayer(
                                aspect = overviewCardAspectRatio,
                                pose = {
                                    val drag = dragGeometry
                                    val rect = drag?.rect ?: full
                                    OverviewPagePose(
                                        bounds = rect.translate(delta * (rect.width + swipeGapPx), 0f),
                                        cornerDp = drag?.cornerDp ?: 0f,
                                        progress = drag?.progress ?: 0f,
                                    )
                                },
                                alpha = { 1f - (((dragGeometry?.progress ?: 0f) - 0.14f) / 0.28f).coerceIn(0f, 1f) },
                                elevation = { if (horizontalPaging) minOf(it.cornerDp, 8f) else 0f },
                            ).background(if (appDark) Color(0xFF14171F) else Color(0xFFEEF1F7))) {
                                AdjacentTabCardPreview(
                                    state, neighbor, appDark, colors, topBarExtra, layoutProfile,
                                    topSafeOffsetPx = safe, snapMeta = meta, rootWidthPx = rootWidthPx,
                                    rootHeightPx = rootHeightPx, statusBarTopPx = statusBarTopPx,
                                    insetFraction = { 1f - (dragGeometry?.progress ?: 0f) },
                                )
                            }
                        }
                    }

                    if (!horizontalPaging) {
                        val movingTab = expandingTab?.tab ?: activeTab
                        val frame = returnPreview.takeIf { movingTab.id == activeTab.id }
                        val meta = if (frame != null) frame.meta else pool.snapshotMeta(movingTab.id)
                        val thumb = if (frame != null) frame.bitmap else state.thumbnails[movingTab.id]
                        if (!livePinchPage) Box(Modifier.zIndex(2f).overviewPageLayer(overviewCardAspectRatio, pose = { pose })
                            .background(meta?.topEdgeColorArgb?.let(::Color) ?: movingTab.themeColorArgb?.let(::Color) ?: webBgColor)) {
                            val safe = meta?.capturedTopInsetPx ?: if (isTopDragging) dragTopSafeOffsetPx else topSafeOffsetAnim.value
                            AdjacentTabCardPreview(
                                state, movingTab, appDark, colors, topBarExtra, layoutProfile,
                                topSafeOffsetPx = safe, snapMeta = meta, thumbnail = thumb,
                                rootWidthPx = rootWidthPx, rootHeightPx = rootHeightPx, statusBarTopPx = statusBarTopPx,
                                insetFraction = { 1f - pose.progress },
                            )
                        }
                        if (!movingTab.isPinned && expandingTab == null) {
                            OverviewCloseButtonFace(
                                appDark || state.activeGroup.isPrivate,
                                Modifier.align(AbsoluteAlignment.TopLeft).zIndex(2.1f).size(23.dp).graphicsLayer {
                                    val frame = pose
                                    val scale = (frame.bounds.width / target().width.coerceAtLeast(1f)).coerceIn(0.1f, 3f)
                                    transformOrigin = TransformOrigin(0f, 0f)
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = frame.bounds.right - (size.width + 4.dp.toPx()) * scale
                                    translationY = frame.bounds.top + 4.dp.toPx() * scale
                                    if (livePinchPage && !state.isOverviewOpen) {
                                        alpha = 0f
                                        return@graphicsLayer
                                    }
                                    val start = if (activeGesture) 0.65f else 0.15f
                                    alpha = ((frame.progress - start) / (0.96f - start)).coerceIn(0f, 1f)
                                },
                            )
                        }
                    }
                }
            }
            } // end Unified Scene Host Box

            // Top progressive blur veil lives OUTSIDE Unified Scene Host so it safely samples pageBackdrop.
            TopProgressiveVeilHost(
                activeTabIsStartPage = activeTab.isStartPage,
                startPageScrollFraction = { startPageScrollFraction },
                topSafeInsetPx = topSafeInsetPx,
                effectiveTopSafeOffsetPx = { if (isTopDragging) dragTopSafeOffsetPx else topSafeOffsetAnim.value },
                overviewProgress = effectiveOverviewPProvider,
                curDragX = { if (isBarDragging) liveDragX else settleDragX.value },
                addressEditProgress = addressEditProgress,
                layoutProfile = layoutProfile,
                statusBarTopDp = statusBarTopDp,
                topBarExtra = topBarExtra,
                tabBarMode = state.tabBarMode,
                isToolbarHidden = state.isToolbarHidden,
                isDark = appDark || (state.activeGroup.isPrivate && activeTab.isStartPage),
                pageBackdrop = pageBackdrop,
                modifier = Modifier.align(Alignment.TopCenter).zIndex(3f),
            )

            val swipeStepTargetPx = swipeStepPx
            val edgeBouncePx = with(density) { 68.dp.toPx() }
            val maxSwipeVel = swipeStepPx * 4.5f
            val swipeCommitSpring = remember { LiquidKitSpring.swiftUI(0.26f, 1.0f) }
            val swipeCancelSpring = remember { LiquidKitSpring.swiftUI(0.30f, 0.86f) }
            val handleBarDragStart: (Float) -> Unit = { addressWidthPx ->
                saveStartPosition()
                viewport.prepare(state, activeTab.id, gridLayout)
                barGestureJob?.cancel()
                barGestureJob = null
                if (!activeTab.isStartPage) {
                    pool.ensureSnapshotForTransition(activeTab.id)
                }
                if (isSettlingBarDrag) {
                    liveDragX = settleDragX.value
                    liveDragY = settleDragY.value
                    isSettlingBarDrag = false
                } else {
                    liveDragX = 0f
                    liveDragY = 0f
                }
                barGestureTabId = activeTab.id
                horizontalBarSwipe = addressWidthPx > 0f
                horizontalDragGain = if (horizontalBarSwipe) swipeStepPx / (addressWidthPx + swipeGapPx) else 1f
                dragOriginX = liveDragX
                rawDragX = 0f
                isBarDragging = true
            }
            val handleBarDragDelta: (Float, Float) -> Unit = drag@{ dx, dy ->
                if (!isBarDragging || barGestureTabId != state.activeTab.id) return@drag
                if (horizontalBarSwipe && dy != 0f) {
                    dragOriginX = liveDragX
                    rawDragX = 0f
                    horizontalBarSwipe = false
                    horizontalDragGain = 1f
                }
                val hasNext = state.peekAdjacentTab(+1) != null || canSwipeToNewTab
                val hasPrev = state.peekAdjacentTab(-1) != null
                val minValid = if (hasNext) -swipeStepTargetPx else 0f
                val maxValid = if (hasPrev) swipeStepTargetPx else 0f
                rawDragX += dx
                val travel = if (horizontalBarSwipe) {
                    val deadZone = with(density) { 12.dp.toPx() }
                    addressBarPageTravel(rawDragX, deadZone, horizontalDragGain)
                } else rawDragX
                val proposedX = dragOriginX + travel
                liveDragX = when {
                    proposedX < minValid -> minValid + rubberBand(proposedX - minValid, edgeBouncePx)
                    proposedX > maxValid -> maxValid + rubberBand(proposedX - maxValid, edgeBouncePx)
                    else -> proposedX
                }
                liveDragY = (liveDragY + dy).coerceAtMost(0f)
            }
            val handleBarDragEnd: (Velocity?, Boolean) -> Unit = end@{ velocity, allowOverview ->
                if (!isBarDragging || barGestureTabId != state.activeTab.id) return@end
                val vx = (velocity?.x ?: 0f) * horizontalDragGain
                val vy = if (allowOverview) velocity?.y ?: 0f else 0f
                val endX = liveDragX
                val endY = liveDragY
                val liftP = if (allowOverview) computeEffectiveLiftP(endX, endY, rootHeightPx, liftDeadzonePx) else 0f
                val dragOverviewPreview = if (liftP > 0.03f) ((liftP - 0.03f) / 0.62f).coerceIn(0f, 0.82f) else 0f
                val clampedVx = vx.coerceIn(-maxSwipeVel, maxSwipeVel)

                val projectedLift = liftP - vy * 0.14f / (rootHeightPx * 0.48f).coerceAtLeast(1f)
                val openOverview = velocity != null && allowOverview && liftP > 0f && projectedLift >= 0.18f
                val delta = if (velocity != null && liftP < 0.16f) {
                    // A stopped finger travels the same fraction of the screen on the compact and wide bars.
                    val commitDistance = if (horizontalBarSwipe) rootWidthPx * 0.25f * horizontalDragGain else swipeStepPx * 0.39f
                    addressBarTabDelta(endX, vx, swipeStepPx, commitDistance)
                } else 0
                val switchTab = delta != 0 && (state.peekAdjacentTab(delta) != null || (delta == 1 && canSwipeToNewTab))

                barGestureJob?.cancel()
                barGestureJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    if (openOverview) {
                        val releaseGeo = computeDragLiftGeometry(
                            endX, endY, rootWidthPx, rootHeightPx, swipeGapPx, liftDeadzonePx, overviewCardAspectRatio,
                        )
                        closingOverrideRect = null
                        morphTargetRectOverride = null
                        viewport.prepare(state, activeTab.id, gridLayout)
                        releaseStartRect = releaseGeo.rect
                        releaseStartCornerDp = releaseGeo.cornerDp
                        releaseStartP = dragOverviewPreview
                        releaseLiftFraction = releaseGeo.progress
                        pendingReleaseVelocity = (-vy / (rootHeightPx * 0.45f)).coerceIn(0f, 5.5f)
                        overviewProgress.snapTo(dragOverviewPreview)
                        isBarDragging = false
                        isSettlingBarDrag = false
                        barGestureTabId = null
                        liveDragX = 0f
                        rawDragX = 0f
                        liveDragY = 0f
                        settleDragX.snapTo(0f)
                        settleDragY.snapTo(0f)
                        if (!activeTab.isStartPage && !pool.hasSnapshotOfCurrentPage(activeTab.id)) {
                            pool.captureSnapshotSync(activeTab.id)
                        }
                        state.isOverviewOpen = true
                    } else {
                        // Rebase onto the selected tab before settling so the next swipe can start immediately.
                        val landingX = if (switchTab) {
                            barGestureTabId = state.switchAdjacentTab(delta).id
                            endX + delta * swipeStepTargetPx
                        } else endX
                        settleDragX.snapTo(landingX)
                        settleDragY.snapTo(endY)
                        isBarDragging = false
                        isSettlingBarDrag = true
                        val spring = if (switchTab) swipeCommitSpring else swipeCancelSpring
                        try {
                            coroutineScope {
                                launch { settleDragX.animateTo(0f, spring.spec, initialVelocity = clampedVx) }
                                launch { settleDragY.animateTo(0f, spring.spec, initialVelocity = vy) }
                            }
                            liveDragX = 0f
                            rawDragX = 0f
                            liveDragY = 0f
                            settleDragX.snapTo(0f)
                            settleDragY.snapTo(0f)
                        } finally {
                            if (isActive) {
                                isSettlingBarDrag = false
                                barGestureTabId = null
                            }
                        }
                    }
                }
            }

            // 3. Adaptive Browser Chrome (Tablet Unified Top Chrome OR Phone Landscape/Portrait Bar)
            ChromeLayerHost(
                state = state,
                pool = pool,
                collapseState = collapseState,
                pageBackdrop = pageBackdrop,
                layoutProfile = layoutProfile,
                swipeStepPx = swipeStepPx,
                effectiveOverviewPProvider = effectiveOverviewPProvider,
                addressEditProgress = addressEditProgress,
                isBarDragging = { isBarDragging },
                isSettlingBarDrag = { isSettlingBarDrag },
                liveDragX = { liveDragX },
                settleDragX = settleDragX,
                onBottomControlsPositioned = { bottomControls = it },
                onBarDragStart = handleBarDragStart,
                onBarDragDelta = handleBarDragDelta,
                onBarDragEnd = handleBarDragEnd,
                onBarTouchDown = {
                    if (!activeTab.isStartPage) {
                        pool.capturePixelCopy(activeTab.id, force = true)
                    }
                },
                onOpenOverview = {
                    val launchOverview = {
                        saveStartPosition()
                        releaseStartRect = null
                        morphTargetRectOverride = null
                        viewport.prepare(state, activeTab.id, gridLayout)
                        state.isOverviewOpen = true
                    }
                    if (!activeTab.isStartPage) {
                        pool.ensureSnapshotForTransition(activeTab.id, onReady = launchOverview)
                    } else {
                        launchOverview()
                    }
                },
                onOpenNewTab = {
                    state.createTab(groupId = state.activeGroup.id, url = "", select = true, insertAfterActive = true)
                },
            )

            // 4. Address / Search Editing Overlay (100% opaque / Tablet in-place popover)
            Box(Modifier.fillMaxSize().zIndex(10f)) {
                AddressOverlayHost(
                    state = state,
                    layoutProfile = layoutProfile,
                    addressEditProgress = addressEditProgress,
                )
            }

            // 4b. Safari Reader Mode Overlay
            val readerArticle = state.activeReaderArticle
            if (readerArticle != null && state.activeReaderTabId == activeTab.id && !state.isOverviewOpen) {
                Box(Modifier.fillMaxSize().zIndex(12f)) {
                    SafariReaderOverlay(
                        tab = activeTab,
                        article = readerArticle,
                        readerStyle = state.readerStyle,
                        appDark = appDark,
                        onUpdateStyle = { state.readerStyle = it },
                        onOpenUrl = { url -> state.navigateActiveTab(url) },
                        onClose = { state.closeReader() },
                    )
                }
            }

            // 5. All Safari Modals, Sheets & Web Context Menu
            Box(Modifier.fillMaxSize().zIndex(20f)) {
                SafariModalsHost(
                    state = state,
                    pool = pool,
                    backdrop = pageBackdrop,
                    onNavigateUrl = { url -> state.navigateActiveTab(url) },
                    onOpenInNewTab = { url ->
                        state.createTab(groupId = state.activeGroup.id, url = url, select = true, insertAfterActive = true)
                    },
                    onOpenInBackgroundTab = { url ->
                        state.createTab(groupId = state.activeGroup.id, url = url, select = false, insertAfterActive = true)
                    },
                )
            }

            // 6. Floating Liquid Glass Status Toast Banner
            Box(Modifier.fillMaxSize().zIndex(40f)) {
                LiquidKitToast(
                    visible = state.statusBannerMessage != null,
                    message = state.statusBannerMessage.orEmpty(),
                    symbol = LiquidKitSymbol.CheckCircleFilled,
                    tint = if (state.activeGroup.isPrivate && !appDark) Color(0xFF1F222A).copy(alpha = 0.84f) else Color.Unspecified,
                    autoDismissMillis = 1800L,
                    alignment = LiquidKitToastAlignment.Top,
                    respectSafeArea = true,
                    backdrop = pageBackdrop,
                    onDismiss = { state.statusBannerMessage = null },
                )
            }
                } // end weight(1f) viewport BoxWithConstraints
            } // end TabletSidebar Row
        }
    }
}

@Composable
private fun BrowserScene(
    backdrop: io.liquidkit.LiquidKitLayerBackdrop,
    capture: Boolean,
    refresh: Boolean,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize()
            .liquidKitBackdrop(
                backdrop = backdrop,
                enabled = capture,
                scale = 0.5f,
                frozen = !refresh,
                minRefreshIntervalMillis = 16L,
            ),
        content = content,
    )
}

private data class OverviewReturnPreview(val bitmap: ImageBitmap?, val meta: TabSnapshotMeta?)

@Composable
private fun AdjacentTabCardPreview(
    state: TerraBrowserState,
    peekTab: BrowserTab?,
    appDark: Boolean,
    colors: io.liquidkit.LiquidKitColors,
    topExtraPadding: androidx.compose.ui.unit.Dp,
    layoutProfile: BrowserLayoutProfile = BrowserLayoutProfile.PHONE_PORTRAIT,
    topSafeOffsetPx: Float = 0f,
    snapMeta: TabSnapshotMeta? = null,
    rootWidthPx: Float = 0f,
    rootHeightPx: Float = 0f,
    statusBarTopPx: Float = 0f,
    thumbnail: ImageBitmap? = peekTab?.let { state.thumbnails[it.id] },
    insetFraction: () -> Float = { 1f },
) {
    val renderStartPage = peekTab?.isStartPage == true || (peekTab == null && rootWidthPx > 1f && rootHeightPx > 1f)
    if (renderStartPage && rootWidthPx > 1f && rootHeightPx > 1f) {
        val topInset = statusBarTopPx + with(LocalDensity.current) { topExtraPadding.toPx() }
        StartPageCardPreview(
            state = state,
            profile = layoutProfile,
            isPrivate = state.activeGroup.isPrivate,
            viewport = Size(rootWidthPx, rootHeightPx),
            tabId = peekTab?.id,
            chromeTopPadding = topExtraPadding,
            contentOffset = { topInset * insetFraction() },
        )
    } else if (peekTab == null || peekTab.isStartPage) {
        val isPrivate = state.activeGroup.isPrivate
        val title = if (peekTab == null) "新建标签页" else "起始页"
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            StartPageBackdrop(isPrivate || appDark, blurred = false, modifier = Modifier.fillMaxSize())
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isPrivate || appDark) Color.White.copy(alpha = 0.08f)
                            else Color(0xFF0A84FF).copy(alpha = 0.12f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SafariCompassIcon(
                        color = if (isPrivate || appDark) Color.White.copy(alpha = 0.90f) else Color(0xFF0A84FF),
                        modifier = Modifier.size(30.dp),
                    )
                }
                BasicText(
                    text = title,
                    style = TextStyle(color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                )
            }
        }
    } else {
        val thumb = thumbnail
        if (thumb != null) {
            val peekDark = when (peekTab.adaptiveDarkMode) {
                SiteDarkMode.ON -> true
                SiteDarkMode.OFF -> false
                SiteDarkMode.AUTO -> appDark
            }
            val peekBgColor = when {
                state.extendWebsiteTint && peekTab.themeColorArgb != null -> Color(peekTab.themeColorArgb)
                peekDark -> Color(0xFF141519)
                else -> Color.White
            }
            val topFillColor = snapMeta?.topEdgeColorArgb?.let(::Color) ?: peekBgColor
            val botFillColor = snapMeta?.bottomEdgeColorArgb?.let(::Color) ?: peekBgColor
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val midY = size.height * 0.5f
                        drawRect(topFillColor, size = Size(size.width, midY))
                        drawRect(botFillColor, topLeft = Offset(0f, midY), size = Size(size.width, size.height - midY))
                    },
            ) {
                Image(
                    bitmap = thumb,
                    contentDescription = peekTab.title,
                    alignment = Alignment.TopCenter,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = topSafeOffsetPx * insetFraction() },
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (appDark) Color(0xFF14171F) else Color(0xFFEEF1F7)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(peekTab.accentColorArgb)),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = peekTab.title.take(1).uppercase(),
                            style = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                    BasicText(
                        text = peekTab.title.ifBlank { peekTab.host },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    )
                    BasicText(
                        text = peekTab.host,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = colors.secondary, fontSize = 13.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewLayerHost(
    state: TerraBrowserState,
    pool: TerraWebViewPool,
    backdrop: io.liquidkit.LiquidKitLayerBackdrop,
    effectiveOverviewPProvider: () -> Float,
    hiddenCard: () -> String?,
    cardBoundsMap: MutableMap<String, Rect>,
    gridLayout: OverviewGridLayout,
    viewport: OverviewGridViewport,
    layoutProfile: BrowserLayoutProfile,
    startPageTopPadding: Dp,
    onCardPicked: (tabId: String, bounds: Rect?) -> Unit,
    onCardSpread: (ExpandingTab) -> Unit,
    onCardSpreadEnd: (Boolean) -> Unit,
) {
    TabOverviewScreen(
        state = state,
        pool = pool,
        backdrop = backdrop,
        overviewProgressProvider = effectiveOverviewPProvider,
        cardBoundsMap = cardBoundsMap,
        gridLayout = gridLayout,
        viewport = viewport,
        startPageTopPadding = startPageTopPadding,
        onSelectTab = { picked ->
            onCardPicked(picked.id, cardBoundsMap[picked.id])
            state.selectTab(picked.id)
            state.isOverviewOpen = false
        },
        onCardSpread = onCardSpread,
        onCardSpreadEnd = onCardSpreadEnd,
        onCreateNewTab = { grpId ->
            state.createTab(groupId = grpId, url = "", select = true)
            state.isOverviewOpen = false
        },
        onCloseOverview = {
            state.isOverviewOpen = false
        },
        isBlurred = false,
        hiddenCardTabIdProvider = hiddenCard,
        layoutProfile = layoutProfile,
    )
}

@Composable
private fun BoxScope.TopProgressiveVeilHost(
    activeTabIsStartPage: Boolean,
    startPageScrollFraction: () -> Float,
    topSafeInsetPx: Float,
    effectiveTopSafeOffsetPx: () -> Float,
    overviewProgress: () -> Float,
    curDragX: () -> Float,
    addressEditProgress: Animatable<Float, AnimationVector1D>,
    layoutProfile: BrowserLayoutProfile,
    statusBarTopDp: androidx.compose.ui.unit.Dp,
    topBarExtra: androidx.compose.ui.unit.Dp,
    tabBarMode: TabBarMode,
    isToolbarHidden: Boolean,
    isDark: Boolean,
    pageBackdrop: io.liquidkit.LiquidKitLayerBackdrop,
    modifier: Modifier = Modifier,
) {
    if (layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE) return
    val baseColor = if (isDark) Color(0xFF0A0C10) else Color.White
    val tintBrush = remember(isDark) {
        Brush.verticalGradient(
            0.00f to baseColor.copy(alpha = if (isDark) 0.82f else 0.86f),
            0.45f to baseColor.copy(alpha = if (isDark) 0.56f else 0.60f),
            0.78f to baseColor.copy(alpha = if (isDark) 0.22f else 0.24f),
            1.00f to Color.Transparent,
        )
    }
    val topFadeMask = remember {
        Brush.verticalGradient(
            0.00f to Color.Black,
            0.52f to Color.Black.copy(alpha = 0.96f),
            0.78f to Color.Black.copy(alpha = 0.45f),
            1.00f to Color.Transparent,
        )
    }
    val alphaProvider = {
        val intrusionFraction = BrowserTopVeilCalculator.intrusionFraction(
            isStartPage = activeTabIsStartPage,
            startPageScrollFraction = startPageScrollFraction(),
            topSafeOffsetPx = effectiveTopSafeOffsetPx(),
            topSafeInsetPx = topSafeInsetPx,
        )
        val pOverview = overviewProgress().coerceIn(0f, 1f)
        val overviewFade = (1f - pOverview / 0.08f).coerceIn(0f, 1f)
        val dragFade = (1f - (abs(curDragX()) / 24f).coerceIn(0f, 1f))
        val dockVisibleAlpha = (1f - addressEditProgress.value * 1.6f).coerceIn(0f, 1f)
        (intrusionFraction * dockVisibleAlpha * overviewFade * dragFade).coerceIn(0f, 1f)
    }
    val latestAlpha by rememberUpdatedState(alphaProvider)
    val showVeil by remember { derivedStateOf { latestAlpha() > 0.01f } }
    val featherHeight = if (tabBarMode == TabBarMode.TOP && !isToolbarHidden && layoutProfile != BrowserLayoutProfile.PHONE_LANDSCAPE) {
        statusBarTopDp + topBarExtra + 26.dp
    } else {
        statusBarTopDp + 34.dp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(featherHeight)
            .layout { measurable, constraints ->
                if (!showVeil) {
                    layout(0, 0) {}
                } else {
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }
            }
            .graphicsLayer {
                this.alpha = alphaProvider()
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                drawRect(brush = topFadeMask, blendMode = BlendMode.DstIn)
            }
            .drawBackdrop(
                backdrop = pageBackdrop,
                shape = { RectangleShape },
                effects = { blur(14.dp.toPx(), TileMode.Clamp) },
                highlight = null,
                shadow = null,
                onDrawSurface = { drawRect(brush = tintBrush) },
            ),
    )
}

@Composable
private fun BoxScope.ChromeLayerHost(
    state: TerraBrowserState,
    pool: TerraWebViewPool,
    collapseState: State<Float>,
    pageBackdrop: io.liquidkit.LiquidKitLayerBackdrop,
    layoutProfile: BrowserLayoutProfile,
    swipeStepPx: Float,
    effectiveOverviewPProvider: () -> Float,
    addressEditProgress: Animatable<Float, AnimationVector1D>,
    isBarDragging: () -> Boolean,
    isSettlingBarDrag: () -> Boolean,
    liveDragX: () -> Float,
    settleDragX: Animatable<Float, AnimationVector1D>,
    onBottomControlsPositioned: (LayoutCoordinates) -> Unit,
    onBarDragStart: (Float) -> Unit,
    onBarDragDelta: (Float, Float) -> Unit,
    onBarDragEnd: (Velocity?, Boolean) -> Unit,
    onBarTouchDown: () -> Unit = {},
    onOpenOverview: () -> Unit,
    onOpenNewTab: () -> Unit,
) {
    if (state.pageZoomControlTabId != null) {
        val tab = state.activeTab
        if (state.pageZoomControlTabId == tab.id && !state.isOverviewOpen && !tab.isStartPage) {
            PageZoomControl(percent = tab.pageZoom,
                onStep = { state.stepPageZoom(tab.id, it) },
                onDismiss = { state.pageZoomControlTabId = null })
            return
        }
        LaunchedEffect(Unit) { state.pageZoomControlTabId = null }
    }
    val overviewProgress by rememberUpdatedState(effectiveOverviewPProvider)
    val showTopBar by remember { derivedStateOf { overviewProgress() < 0.35f } }
    val activeGestureProvider: () -> Boolean = { isBarDragging() || isSettlingBarDrag() }
    val swipeFractionProvider: () -> Float = {
        val curDragX = if (isBarDragging()) liveDragX() else settleDragX.value
        (curDragX / swipeStepPx).coerceIn(-1.25f, 1.25f)
    }
    val editProgressProvider: () -> Float = { addressEditProgress.value.coerceIn(0f, 1f) }
    val topAlphaProvider: () -> Float = {
        val editP = editProgressProvider()
        val editAlpha = if (state.isAddressEditing) {
            (1f - editP * 1.6f).coerceIn(0f, 1f)
        } else {
            (1f - editP).coerceIn(0f, 1f)
        }
        val overviewFade = (1f - (effectiveOverviewPProvider() / 0.38f)).coerceIn(0f, 1f)
        editAlpha * overviewFade
    }
    val dockAlphaProvider: () -> Float = {
        val effectiveP = effectiveOverviewPProvider()
        val dockOverviewFade = (1f - (effectiveP / 0.38f)).coerceIn(0f, 1f)
        val editAlpha = if (state.isAddressEditing) {
            (1f - editProgressProvider() * 1.6f).coerceIn(0f, 1f)
        } else {
            (1f - editProgressProvider()).coerceIn(0f, 1f)
        }
        editAlpha * dockOverviewFade
    }

    if (layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE) {
        if (showTopBar) {
            TabletTopChrome(
                state = state,
                pool = pool,
                collapseState = collapseState,
                backdrop = pageBackdrop,
                alphaFactorProvider = topAlphaProvider,
                tabSwipeFractionProvider = swipeFractionProvider,
                onBarDragStart = onBarDragStart,
                onBarDragDelta = { dx, _ -> onBarDragDelta(dx, 0f) },
                onBarDragEnd = { onBarDragEnd(it, false) },
                onOpenOverview = onOpenOverview,
                onOpenNewTab = onOpenNewTab,
                modifier = Modifier.align(Alignment.TopCenter).zIndex(5f),
            )
        }

        AnimatedVisibility(
            visible = state.findInPageVisible && !state.isOverviewOpen,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(5f)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = 520.dp),
        ) {
            FindInPageGlassBar(state = state, pool = pool, backdrop = pageBackdrop)
        }
    } else {
        if (layoutProfile != BrowserLayoutProfile.PHONE_LANDSCAPE &&
            state.tabBarMode == TabBarMode.TOP &&
            showTopBar &&
            !state.isToolbarHidden
        ) {
            SafariTopAddressBar(
                state = state,
                pool = pool,
                collapseState = collapseState,
                backdrop = pageBackdrop,
                alphaFactorProvider = topAlphaProvider,
                tabSwipeFractionProvider = swipeFractionProvider,
                onBarDragStart = onBarDragStart,
                onBarDragDelta = { dx, _ -> onBarDragDelta(dx, 0f) },
                onBarDragEnd = { onBarDragEnd(it, false) },
                onBarTouchDown = onBarTouchDown,
                onOpenNewTab = onOpenNewTab,
                modifier = Modifier.align(Alignment.TopCenter).zIndex(5f),
            )
        }

        SafariBottomDock(
            state = state,
            pool = pool,
            collapseState = collapseState,
            backdrop = pageBackdrop,
            alphaFactorProvider = dockAlphaProvider,
            editProgressProvider = editProgressProvider,
            tabSwipeFractionProvider = swipeFractionProvider,
            isDraggingToOverviewProvider = activeGestureProvider,
            layoutProfile = layoutProfile,
            onBarDragStart = onBarDragStart,
            onBarDragDelta = onBarDragDelta,
            onBarDragEnd = { onBarDragEnd(it, true) },
            onOpenOverview = onOpenOverview,
            onOpenNewTab = onOpenNewTab,
            modifier = Modifier.align(Alignment.BottomCenter).zIndex(5f),
            onBarTouchDown = onBarTouchDown,
            onControlsPositioned = onBottomControlsPositioned,
        )
    }
}

@Composable
private fun AddressOverlayHost(
    state: TerraBrowserState,
    layoutProfile: BrowserLayoutProfile,
    addressEditProgress: Animatable<Float, AnimationVector1D>,
) {
    val editP = addressEditProgress.value
    if (state.isAddressEditing || editP > 0.01f) {
        AddressEditingOverlay(
            state = state,
            progress = editP,
            layoutProfile = layoutProfile,
            onSubmitInput = { input -> state.navigateActiveTab(input) },
            onSelectOpenTab = { tabId ->
                state.selectTab(tabId)
                state.isAddressEditing = false
            },
            onDismiss = { state.isAddressEditing = false },
        )
    }
}

@Composable
private fun SafariPullRefreshSpinner(
    progressProvider: () -> Float,
    spinning: Boolean,
    color: Color,
) {
    val transition = rememberInfiniteTransition(label = "SafariPullRefresh")
    val spinAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(820, easing = LinearEasing)),
        label = "SpinAngle",
    )
    val spokeCount = 12

    Canvas(modifier = Modifier.size(22.dp)) {
        val progress = progressProvider().coerceIn(0f, 1f)
        val activeSpokes = if (spinning) spokeCount else (progress * spokeCount).roundToInt().coerceIn(0, spokeCount)
        val baseRotation = if (spinning) spinAngle else 0f
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val rInner = size.minDimension * 0.23f
        val rOuter = size.minDimension * 0.46f
        val strokeW = size.minDimension * 0.11f

        for (i in 0 until activeSpokes) {
            val angleDeg = -90f + i * (360f / spokeCount) + baseRotation
            val rad = angleDeg * (PI / 180.0)
            val spokeAlpha = if (spinning) {
                val trailIdx = (spokeCount - 1 - i)
                (0.22f + 0.78f * (1f - trailIdx / spokeCount.toFloat()))
            } else {
                (0.35f + 0.65f * progress)
            }
            drawLine(
                color = color.copy(alpha = spokeAlpha),
                start = Offset(cx + (cos(rad) * rInner).toFloat(), cy + (sin(rad) * rInner).toFloat()),
                end = Offset(cx + (cos(rad) * rOuter).toFloat(), cy + (sin(rad) * rOuter).toFloat()),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun TerraLiquidKitRoot(
    modifier: Modifier = Modifier,
    opacity: Float = 0.5f,
    dark: Boolean,
    edgeToEdgeSystemBars: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    CompositionLocalProvider(
        LocalLiquidKitSymbolRenderer provides { symbol, color, iconModifier ->
            TerraSymbolIcon(symbol = symbol, tint = color, modifier = iconModifier)
        },
    ) {
        LiquidKitRoot(
            modifier = modifier,
            opacity = opacity,
            dark = dark,
            edgeToEdgeSystemBars = edgeToEdgeSystemBars,
        ) {
            LiquidKitOverscrollScope(enabled = true) {
                Box(Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}
