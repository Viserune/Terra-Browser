package com.terra.browser.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.DragScope
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.terra.browser.model.BrowserLayoutProfile
import com.terra.browser.model.BrowserTab
import com.terra.browser.model.FavoriteItem
import com.terra.browser.model.TabGroup
import com.terra.browser.model.TabSortMode
import com.terra.browser.state.TerraBrowserState
import com.terra.browser.webview.TerraWebViewPool
import io.liquidkit.LiquidKitAnchoredMenuHost
import io.liquidkit.LiquidKitContextMenuHost
import io.liquidkit.LiquidKitHaptic
import io.liquidkit.LiquidKitIconButton
import io.liquidkit.LiquidKitMenuActivation
import io.liquidkit.LiquidKitMenuItem
import io.liquidkit.LiquidKitMenuPanel
import io.liquidkit.LiquidKitMenuPresentation
import io.liquidkit.LiquidKitSpring
import io.liquidkit.LiquidKitSymbol
import io.liquidkit.LiquidKitText
import io.liquidkit.LiquidKitTheme
import io.liquidkit.liquidKitAppearance
import io.liquidkit.liquidKitBackdrop
import io.liquidkit.liquidKitColors
import io.liquidkit.liquidKitMenuMetrics
import io.liquidkit.liquidKitMenuSource
import io.liquidkit.liquidKitMenuTrigger
import io.liquidkit.liquidKitTypography
import io.liquidkit.rememberLiquidKitBackdrop
import io.liquidkit.rememberLiquidKitHaptics
import io.liquidkit.rememberLiquidKitMenuState
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val OverviewAccentBlue = Color(0xFF0083F8)
private val OverviewLightTop = Color(0xFFE8DACF)
private val OverviewLightBottom = Color(0xFFCCCCD0)

private data class OverviewControlColors(
    val button: Color,
    val toolbarButton: Color,
    val track: Color,
    val selection: Color,
    val trackOutline: Color,
)

private val LightOverviewControls = OverviewControlColors(
    button = Color(0xFFE1E1E5),
    toolbarButton = Color(0xFFF4EAE2),
    track = Color(0xFFD2D2D8),
    selection = Color(0xFFF9F9FC),
    trackOutline = Color(0x44757880),
)
private val DarkOverviewControls = OverviewControlColors(
    button = Color(0xFF343539),
    toolbarButton = Color(0xFF343539),
    track = Color(0xFF242529),
    selection = Color(0xFF505156),
    trackOutline = Color(0x44AAAAAF),
)

private val GroupLabelStyle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
private const val SwipeLiftScale = 1.085f
private val OverviewCardShape = RoundedCornerShape(18.dp)
private val OverviewFaviconShape = RoundedCornerShape(4.dp)
private val OverviewPillShape = RoundedCornerShape(26.dp)
private val OverviewMenuShape = RoundedCornerShape(30.dp)
private val MiniStartTileShape = RoundedCornerShape(6.dp)
private val MiniStartBarShape = RoundedCornerShape(8.dp)
private val MiniWebLineShape = RoundedCornerShape(4.dp)
private val MiniWebHeroShape = RoundedCornerShape(10.dp)

private fun Float.coerceInSafe(minVal: Float, maxVal: Float): Float =
    coerceIn(minVal, maxOf(minVal, maxVal))

private fun Int.coerceInSafe(minVal: Int, maxVal: Int): Int =
    coerceIn(minVal, maxOf(minVal, maxVal))

private fun androidx.compose.ui.unit.Dp.coerceInSafe(
    minVal: androidx.compose.ui.unit.Dp,
    maxVal: androidx.compose.ui.unit.Dp,
): androidx.compose.ui.unit.Dp = coerceIn(minVal, maxOf(minVal, maxVal))

internal fun overviewGridCols(layoutProfile: BrowserLayoutProfile, widthDp: Float, heightDp: Float): Int = when (layoutProfile) {
    BrowserLayoutProfile.PHONE_PORTRAIT -> 2
    BrowserLayoutProfile.PHONE_LANDSCAPE -> 3
    BrowserLayoutProfile.TABLET_LANDSCAPE -> when {
        widthDp < heightDp -> 3
        widthDp >= 960f -> 4
        else -> 3
    }
}

internal fun overviewCardAspectRatio(layoutProfile: BrowserLayoutProfile, widthDp: Float, heightDp: Float): Float = when (layoutProfile) {
    BrowserLayoutProfile.PHONE_PORTRAIT -> 0.71f
    BrowserLayoutProfile.TABLET_LANDSCAPE -> if (widthDp < heightDp) 0.72f else 1.12f
    BrowserLayoutProfile.PHONE_LANDSCAPE -> 1.16f
}

private enum class CardGesture { Pending, Lift, Swipe, Menu, Reorder, TapCandidate }

private data class DismissingTabCard(
    val tab: BrowserTab,
    val thumbnail: ImageBitmap?,
    val favicon: ImageBitmap?,
    val active: Boolean,
    val position: Offset,
    val widthPx: Int,
    val startX: Float,
    val velocity: Float,
    val scale: Float,
)

private data class OverviewCardLift(val bounds: Rect, val scale: Float, val aspect: Float)

@Composable
internal fun TabOverviewScreen(
    state: TerraBrowserState,
    pool: TerraWebViewPool,
    backdrop: Backdrop,
    overviewProgressProvider: () -> Float,
    cardBoundsMap: MutableMap<String, Rect>,
    gridLayout: OverviewGridLayout,
    viewport: OverviewGridViewport,
    startPageTopPadding: Dp,
    onSelectTab: (BrowserTab) -> Unit,
    onCardSpread: (ExpandingTab) -> Unit,
    onCardSpreadEnd: (Boolean) -> Unit,
    onCreateNewTab: (groupId: String) -> Unit,
    onCloseOverview: () -> Unit,
    isBlurred: Boolean = false,
    hiddenCardTabIdProvider: () -> String? = { null },
    layoutProfile: BrowserLayoutProfile = BrowserLayoutProfile.PHONE_PORTRAIT,
    modifier: Modifier = Modifier,
) {
    val isDark = liquidKitAppearance().dark
    val colors = liquidKitColors(isDark)
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val density = LocalDensity.current
    val triggerHaptic = rememberLiquidKitHaptics()
    val accentBlue = OverviewAccentBlue

    val latestOverviewProgress by rememberUpdatedState(overviewProgressProvider)
    val latestHiddenCardTabId by rememberUpdatedState(hiddenCardTabIdProvider)
    val pagerSnapSpring = remember { LiquidKitSpring.swiftUI(0.33f, 0.94f).spec }

    val initialPage = remember(state.tabGroups.size) {
        state.tabGroups.indexOfFirst { it.id == state.activeGroupId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { state.tabGroups.size.coerceAtLeast(1) },
    )

    var menuGroupScrollJob by remember { mutableStateOf<Job?>(null) }
    var isScrubbingGroupPill by remember { mutableStateOf(false) }

    LaunchedEffect(state.activeGroupId, state.tabGroups.size) {
        val target = state.tabGroups.indexOfFirst { it.id == state.activeGroupId }
        if (target >= 0 && target != pagerState.targetPage && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(target, animationSpec = pagerSnapSpring)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow {
            if (!isScrubbingGroupPill && !pagerState.isScrollInProgress &&
                abs(pagerState.currentPageOffsetFraction) < 0.001f
            ) pagerState.settledPage else null
        }.drop(1).filterNotNull().collect { page ->
            val group = state.tabGroups.getOrNull(page)
            if (group != null && group.id != state.activeGroupId) state.selectGroup(group.id)
        }
    }

    var contextCardTab by remember { mutableStateOf<BrowserTab?>(null) }
    var contextCardLift by remember { mutableStateOf<OverviewCardLift?>(null) }
    var overviewOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardMenuSession by remember { mutableIntStateOf(0) }
    var liftArmedTabId by remember { mutableStateOf<String?>(null) }
    var draggedTabId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedTabIds = remember { mutableStateMapOf<String, Boolean>() }
    val closingTabIds = remember { mutableStateMapOf<String, Boolean>() }

    val latestContextCardTab by rememberUpdatedState(contextCardTab)

    LaunchedEffect(pagerState.currentPage) {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedTabIds.clear()
        }
    }

    val cardContextMenuItems = remember(contextCardTab?.id, contextCardTab?.isPinned, contextCardTab?.groupId, state.tabGroups.size) {
        val target = contextCardTab
        if (target == null) {
            emptyList()
        } else {
            listOf(
                LiquidKitMenuItem("copy_link", "拷贝链接", symbol = LiquidKitSymbol.Link),
                LiquidKitMenuItem(
                    key = "pin_tab",
                    title = if (target.isPinned) "取消固定标签页" else "固定标签页",
                    symbol = LiquidKitSymbol.Star,
                ),
                LiquidKitMenuItem("duplicate_tab", "复制标签页", symbol = LiquidKitSymbol.SquareOnSquare),
                LiquidKitMenuItem("select_tabs", "选择标签页", symbol = LiquidKitSymbol.CheckCircle),
                LiquidKitMenuItem(
                    key = "move_tab",
                    title = "移动标签页",
                    symbol = LiquidKitSymbol.Folder,
                    children = state.tabGroups.map { grp ->
                        LiquidKitMenuItem(
                            key = "move_grp:${grp.id}",
                            title = grp.name,
                            symbol = if (grp.isPrivate) LiquidKitSymbol.Filter else LiquidKitSymbol.Folder,
                            checked = grp.id == target.groupId,
                        )
                    } + LiquidKitMenuItem(
                        key = "move_new_group",
                        title = "新建标签页组",
                        symbol = LiquidKitSymbol.NewFolder,
                        startsSection = true,
                    ),
                ),
                LiquidKitMenuItem(
                    key = "close_tab",
                    title = "关闭标签页",
                    symbol = LiquidKitSymbol.Close,
                    destructive = true,
                ),
                LiquidKitMenuItem(
                    key = "close_others",
                    title = "关闭其他标签页",
                    symbol = LiquidKitSymbol.Close,
                    startsSection = true,
                    destructive = true,
                ),
            )
        }
    }
    val cardContextMenuState = rememberLiquidKitMenuState { picked ->
        val target = contextCardTab ?: return@rememberLiquidKitMenuState
        when {
            picked.key == "copy_link" -> {
                clipboard.setText(AnnotatedString(target.url.ifBlank { "https://terra.browser/start" }))
                contextCardTab = null
                state.showBanner("已拷贝链接")
            }
            picked.key == "pin_tab" -> {
                state.togglePinTab(target.id)
                contextCardTab = null
            }
            picked.key == "duplicate_tab" -> {
                state.createTab(
                    groupId = target.groupId,
                    url = target.url,
                    select = false,
                    insertAfterActive = true,
                )
                contextCardTab = null
                state.showBanner("已复制标签页")
            }
            picked.key == "select_tabs" -> {
                isSelectionMode = true
                selectedTabIds.clear()
                selectedTabIds[target.id] = true
                contextCardTab = null
            }
            picked.key.startsWith("move_grp:") -> {
                val targetGrpId = picked.key.removePrefix("move_grp:")
                val targetGrp = state.tabGroups.firstOrNull { it.id == targetGrpId }
                if (targetGrp != null && targetGrp.id != target.groupId) {
                    state.moveTabToGroup(target.id, targetGrp.id)
                    state.showBanner("已移至「${targetGrp.name}」")
                }
                contextCardTab = null
            }
            picked.key == "move_new_group" -> {
                contextCardTab = null
                state.newGroupDraft = ""
                state.showNewGroupAlert = true
            }
            picked.key == "close_tab" -> {
                closingTabIds[target.id] = true
                state.closeTab(target.id)
                contextCardTab = null
            }
            picked.key == "close_others" -> {
                state.tabsInGroup(target.groupId)
                    .filter { it.id != target.id }
                    .forEach {
                        closingTabIds[it.id] = true
                    }
                state.closeOtherTabsInGroup(target.id)
                contextCardTab = null
            }
        }
    }
    LaunchedEffect(cardContextMenuState.expanded) {
        if (!cardContextMenuState.expanded) {
            contextCardTab = null
        }
    }

    // Group switcher menu (top-left ≡ button)
    val groupsMenuItems = remember(state.tabGroups.size, state.tabs.size, state.activeGroupId, state.sortMode) {
        state.tabGroups.map { grp ->
            LiquidKitMenuItem(
                key = "grp:${grp.id}",
                title = grp.name,
                subtitle = "${state.tabsInGroup(grp.id).size} 个标签页",
                symbol = if (grp.isPrivate) LiquidKitSymbol.Filter else LiquidKitSymbol.Folder,
                checked = grp.id == state.activeGroupId,
            )
        } + listOf(
            LiquidKitMenuItem(
                key = "new_group",
                title = "新建标签页组",
                symbol = LiquidKitSymbol.NewFolder,
                startsSection = true,
            ),
            LiquidKitMenuItem(
                key = "manage_groups",
                title = "管理标签页组",
                symbol = LiquidKitSymbol.List,
            ),
            LiquidKitMenuItem(
                key = "arrange",
                title = "整理标签页",
                symbol = LiquidKitSymbol.Grid,
                startsSection = true,
                children = listOf(
                    LiquidKitMenuItem("sort_title", "按标题排列", symbol = LiquidKitSymbol.Ascending, checked = state.sortMode == TabSortMode.TITLE),
                    LiquidKitMenuItem("sort_site", "按网站排列", symbol = LiquidKitSymbol.Globe, checked = state.sortMode == TabSortMode.WEBSITE),
                ),
            ),
        )
    }
    val groupsMenuState = rememberLiquidKitMenuState { picked ->
        when {
            picked.key.startsWith("grp:") -> {
                val id = picked.key.removePrefix("grp:")
                state.selectGroup(id)
                val idx = state.tabGroups.indexOfFirst { it.id == id }
                if (idx >= 0) {
                    menuGroupScrollJob?.cancel()
                    menuGroupScrollJob = scope.launch {
                        pagerState.animateScrollToPage(idx, animationSpec = pagerSnapSpring)
                    }
                }
            }
            picked.key == "new_group" -> {
                state.newGroupDraft = ""
                state.showNewGroupAlert = true
            }
            picked.key == "manage_groups" -> state.showManageGroupsSheet = true
            picked.key == "sort_title" -> state.sortTabsInGroup(state.activeGroup.id, TabSortMode.TITLE)
            picked.key == "sort_site" -> state.organizeTabsByWebsite(state.activeGroup.id)
        }
    }

    // Overview options menu (top-right ••• button)
    val moreMenuItems = remember(state.activeGroupId, state.tabs.size, state.sortMode) {
        val currentCount = state.tabsInGroup(state.activeGroup.id).size
        listOf(
            LiquidKitMenuItem("manage_groups", "管理标签页组", symbol = LiquidKitSymbol.Folder),
            LiquidKitMenuItem("select_tabs", "选择标签页", symbol = LiquidKitSymbol.CheckCircle),
            LiquidKitMenuItem(
                key = "sort_submenu",
                title = "标签页排列方式",
                symbol = LiquidKitSymbol.List,
                startsSection = true,
                children = listOf(
                    LiquidKitMenuItem("sort_title", "按标题排列标签页", checked = state.sortMode == TabSortMode.TITLE),
                    LiquidKitMenuItem("sort_site", "按网站排列标签页", checked = state.sortMode == TabSortMode.WEBSITE),
                ),
            ),
            LiquidKitMenuItem("copy_all", "拷贝全部 $currentCount 个链接", symbol = LiquidKitSymbol.Link, startsSection = true),
            LiquidKitMenuItem("bookmark_all", "为 $currentCount 个标签页添加书签", symbol = LiquidKitSymbol.Bookmark),
            LiquidKitMenuItem("open_settings", "浏览器设置", symbol = LiquidKitSymbol.SliderHorizontal, startsSection = true),
            LiquidKitMenuItem("close_all", "关闭本组所有标签页", symbol = LiquidKitSymbol.Trash, startsSection = true, destructive = true),
        )
    }
    val moreMenuState = rememberLiquidKitMenuState { picked ->
        when (picked.key) {
            "manage_groups" -> state.showManageGroupsSheet = true
            "select_tabs" -> {
                isSelectionMode = true
                selectedTabIds.clear()
            }
            "new_group" -> {
                state.newGroupDraft = ""
                state.showNewGroupAlert = true
            }
            "sort_title" -> state.sortTabsInGroup(state.activeGroup.id, TabSortMode.TITLE)
            "sort_site" -> state.organizeTabsByWebsite(state.activeGroup.id)
            "open_settings" -> state.showSettingsSheet = true
            "bookmark_all" -> {
                val added = state.bookmarkAllTabsInGroup(state.activeGroup.id)
                state.showBanner(if (added > 0) "已将 $added 个标签页添加到书签" else "本组标签页已在书签中")
            }
            "copy_all" -> {
                val links = state.tabsInGroup(state.activeGroup.id)
                    .mapNotNull { it.url.takeIf { u -> u.isNotBlank() } }
                    .joinToString("\n")
                if (links.isNotEmpty()) {
                    clipboard.setText(AnnotatedString(links))
                    state.showBanner("已拷贝全部链接")
                } else {
                    state.showBanner("当前组暂无网页链接")
                }
            }
            "close_all" -> {
                state.tabsInGroup(state.activeGroup.id).forEach {
                    closingTabIds[it.id] = true
                }
                state.closeAllTabsInGroup(state.activeGroup.id)
            }
        }
    }

    val closedTabItems by remember(state) {
        derivedStateOf {
            recentlyClosedMenuItems(state).ifEmpty {
                listOf(LiquidKitMenuItem("empty", "没有最近关闭的标签页", enabled = false))
            }
        }
    }
    val closedTabsMenu = rememberLiquidKitMenuState { item ->
        if (item.key.startsWith("reopen:")) state.reopenClosedTab(item.key.removePrefix("reopen:"))
    }
    val isOverviewClosing by remember { derivedStateOf { latestOverviewProgress() < 0.05f } }
    val animateCardReflow by remember(state) {
        derivedStateOf { state.isOverviewOpen && latestOverviewProgress() >= 0.99f }
    }
    BackHandler(enabled = closedTabsMenu.expanded) { closedTabsMenu.dismiss() }
    BackHandler(enabled = groupsMenuState.expanded) { groupsMenuState.dismiss() }
    BackHandler(enabled = moreMenuState.expanded) { moreMenuState.dismiss() }
    BackHandler(enabled = cardContextMenuState.expanded) {
        cardContextMenuState.dismiss()
        contextCardTab = null
    }
    LaunchedEffect(isOverviewClosing) {
        if (isOverviewClosing) {
            closedTabsMenu.dismiss()
            cardContextMenuState.dismiss()
            groupsMenuState.dismiss()
            moreMenuState.dismiss()
            contextCardTab = null
            liftArmedTabId = null
            draggedTabId = null
            dragOffset = Offset.Zero
            isScrubbingGroupPill = false
            isSelectionMode = false
            selectedTabIds.clear()
        }
    }

    val overviewBackdrop = rememberLiquidKitBackdrop()
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTopDp = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val topSafeDp = maxOf(statusBarTopDp, cutoutTopDp)
    val currentGroup by remember(state.tabGroups) {
        derivedStateOf { state.tabGroups.getOrNull(pagerState.currentPage) ?: state.activeGroup }
    }
    val addTab = { if (!isScrubbingGroupPill && !pagerState.isScrollInProgress) onCreateNewTab(currentGroup.id) }
    val addTabTrigger = Modifier.liquidKitMenuTrigger(
        state = closedTabsMenu,
        activation = LiquidKitMenuActivation.LongPress,
        onShortTap = addTab,
    ).semantics {
        role = Role.Button
        contentDescription = "新建标签页"
        onClick { addTab(); true }
        onLongClick("最近关闭的标签页") { closedTabsMenu.show(); true }
    }
    val overviewDark = isDark
    val rawOverviewColors = liquidKitColors(overviewDark)
    val animatedOverviewInk by animateColorAsState(
        targetValue = rawOverviewColors.ink,
        animationSpec = tween(180),
        label = "OverviewInk",
    )
    val animatedOverviewSecondary by animateColorAsState(
        targetValue = rawOverviewColors.secondary,
        animationSpec = tween(180),
        label = "OverviewSecondary",
    )
    val overviewColors = remember(rawOverviewColors, animatedOverviewInk, animatedOverviewSecondary) {
        rawOverviewColors.copy(ink = animatedOverviewInk, secondary = animatedOverviewSecondary)
    }
    val artwork = LocalStartBackground.current.artwork
    val overviewDarkFractionProvider = remember(isDark) { { if (isDark) 1f else 0f } }
    val headingInk = if (artwork != null && artwork.wantsLightText(isDark)) Color.White else colors.ink
    val overviewControls = remember(artwork, isDark) {
        val base = if (isDark) DarkOverviewControls else LightOverviewControls
        if (artwork == null) return@remember base
        val top = artwork.top.compositeOver(base.toolbarButton)
        val bottom = artwork.bottom.compositeOver(base.button)
        base.copy(
            toolbarButton = lerpColor(base.toolbarButton, top, if (isDark) 0.14f else 0.23f),
            button = lerpColor(base.button, bottom, if (isDark) 0.14f else 0.28f),
            track = lerpColor(base.track, bottom, if (isDark) 0.18f else 0.36f),
            selection = lerpColor(base.selection, bottom, if (isDark) 0.12f else 0.08f),
        )
    }
    val placeOverview by remember { derivedStateOf { latestOverviewProgress() > 0.002f } }
    val overviewBackdropVisible by remember { derivedStateOf { latestOverviewProgress() > 0.05f } }
    val overviewBackdropEnabled by remember {
        derivedStateOf {
            latestOverviewProgress() >= 0.96f &&
                !state.showSettingsSheet &&
                !state.showLibrarySheet &&
                !state.showShareSheet &&
                !state.showPrivacyReportSheet &&
                !state.showManageGroupsSheet &&
                !state.showCustomizeMenuSheet &&
                !state.showZoomSheet
        }
    }

    LiquidKitAnchoredMenuHost(
        state = closedTabsMenu,
        items = closedTabItems,
        backdrop = backdrop,
        presentation = LiquidKitMenuPresentation.Popup,
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { overviewOrigin = it.localToRoot(Offset.Zero) }
            .layout { measurable, constraints ->
                // Measure the lazy viewport while the page is idle. Its first visible frame
                // can then place existing cards at the requested scroll position.
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (placeOverview) placeable.placeRelative(0, 0)
                }
            },
    ) {
        val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        StartPageBackdrop(
            dark = isDark,
            blurred = true,
            modifier = Modifier.fillMaxSize().liquidKitBackdrop(
                backdrop = overviewBackdrop,
                enabled = overviewBackdropVisible,
                scale = 0.5f,
                frozen = !overviewBackdropEnabled,
                minRefreshIntervalMillis = 16L,
            ),
        )
        Box(
            modifier = Modifier.fillMaxSize()
                .spreadToOpenTab(state.activeGroupId, cardAt = { point ->
                    if (!state.isOverviewOpen || latestOverviewProgress() < 0.994f || isSelectionMode ||
                        draggedTabId != null || contextCardTab != null || pagerState.isScrollInProgress ||
                        groupsMenuState.expanded || closedTabsMenu.expanded) null
                    else {
                        val rootPoint = point + overviewOrigin
                        val tab = state.tabsInGroup(state.activeGroupId, includeSearchFilter = true).firstOrNull {
                            closingTabIds[it.id] != true && cardBoundsMap[it.id]?.contains(rootPoint) == true
                        }
                        tab?.let { card -> cardBoundsMap[card.id]?.let { card to it.translate(-overviewOrigin) } }
                    }
                }, onMove = onCardSpread, onEnd = onCardSpreadEnd)
                .overviewGridMotion { latestOverviewProgress() },
        ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val isTablet = layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE
            val gridCols = gridLayout.columns
            val cardAspectRatio = gridLayout.aspect
            val gridTopPad = with(density) { gridLayout.topPadding.toDp() }
            val gridBottomPad = if (isTablet && (state.isOverviewSearchActive || isSelectionMode)) 128.dp
                else with(density) { gridLayout.bottomPadding.toDp() }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { state.tabGroups.getOrNull(it)?.id ?: it },
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    pagerSnapDistance = PagerSnapDistance.atMost(1),
                    snapAnimationSpec = pagerSnapSpring,
                    snapPositionalThreshold = 0.28f,
                ),
                modifier = Modifier.fillMaxSize(),
            ) { pageIndex ->
                val group = state.tabGroups.getOrNull(pageIndex) ?: return@HorizontalPager
                val allGroupTabs = state.tabsInGroup(group.id, includeSearchFilter = true)
                val (pinnedTabs, regularTabs) = remember(allGroupTabs) {
                    allGroupTabs.partition { it.isPinned }
                }
                val single = gridLayout.singleCard(regularTabs.size, pinnedTabs.size)
                val latestRegularTabs by rememberUpdatedState(regularTabs)
                val latestOnSelectTab by rememberUpdatedState(onSelectTab)
                val latestIsSelectionMode by rememberUpdatedState(isSelectionMode)

                val dismissingCards = remember(group.id) { mutableStateListOf<DismissingTabCard>() }
                val pageCoords = remember(group.id) { arrayOfNulls<LayoutCoordinates>(1) }

                fun recordBounds(id: String, coords: LayoutCoordinates, settled: Boolean): Rect {
                    val corner = Offset(coords.size.width.toFloat(), coords.size.height.toFloat())
                    val rootRect = Rect(coords.localToRoot(Offset.Zero), coords.localToRoot(corner))
                    val page = pageCoords[0]
                    if (settled && page != null && page.isAttached && pagerState.currentPage == pageIndex && !pagerState.isScrollInProgress) {
                        // Remove the animated scale of the overview. The flying page lands in this unscaled slot.
                        viewport.measured(id, Rect(page.localPositionOf(coords, Offset.Zero), page.localPositionOf(coords, corner)))
                        if (latestOverviewProgress() >= 0.98f) cardBoundsMap[id] = rootRect
                    }
                    return rootRect
                }

                Box(Modifier.fillMaxSize().onGloballyPositioned { pageCoords[0] = it }, contentAlignment = AbsoluteAlignment.TopLeft) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridCols),
                        state = viewport.grid(state, group.id, gridLayout),
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = gridTopPad, bottom = gridBottomPad),
                        horizontalArrangement = Arrangement.spacedBy(gridLayout.gapX.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (!group.isDefault) {
                            item(key = "header_${group.id}", span = { GridItemSpan(maxLineSpan) }) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 2.dp),
                                ) {
                                    if (group.isPrivate) {
                                        SafariPrivateMaskIcon(color = headingInk, modifier = Modifier.size(22.dp))
                                    }
                                    BasicText(
                                        text = group.name,
                                        style = TextStyle(
                                            color = headingInk,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }

                        itemsIndexed(
                            items = pinnedTabs,
                            key = { _, tab -> tab.id },
                            span = { index, _ ->
                                GridItemSpan(if (index == pinnedTabs.lastIndex) maxLineSpan - index % maxLineSpan else 1)
                            },
                        ) { index, pinned ->
                            val selected = isSelectionMode && selectedTabIds[pinned.id] == true
                            DisposableEffect(pinned.id) { onDispose { cardBoundsMap.remove(pinned.id) } }
                            OverviewPinnedTab(
                                tab = pinned, favicon = state.favicons[pinned.id], dark = isDark,
                                selected = selected, selectionMode = isSelectionMode,
                                onUnpin = { state.togglePinTab(pinned.id) }, onClose = { state.closeTab(pinned.id) },
                                modifier = Modifier.animateItem().wrapContentWidth(Alignment.Start)
                                    .width(with(density) { gridLayout.cardWidth(index % gridCols, false).toDp() })
                                    .onGloballyPositioned { recordBounds(pinned.id, it, true) }
                                    .graphicsLayer { alpha = if (latestHiddenCardTabId() == pinned.id) 0f else 1f },
                                onSelect = {
                                    if (isSelectionMode) {
                                        if (selected) selectedTabIds.remove(pinned.id) else selectedTabIds[pinned.id] = true
                                    } else latestOnSelectTab(pinned)
                                },
                            )
                        }

                        itemsIndexed(
                            items = regularTabs,
                            span = if (single) ({ _, _ -> GridItemSpan(maxLineSpan) }) else null,
                            key = { _, tab -> tab.id },
                        ) { index, tab ->
                            DisposableEffect(tab.id) {
                                onDispose {
                                    closingTabIds.remove(tab.id)
                                    cardBoundsMap.remove(tab.id)
                                }
                            }

                            val singleFraction by animateFloatAsState(
                                if (single) 1f else 0f,
                                if (animateCardReflow) spring(0.87f, 300f) else snap(),
                                label = "SingleTabWidth",
                            )
                            val isDraggingThis = draggedTabId == tab.id
                            val isLiftArmed = liftArmedTabId == tab.id
                            val isActive = tab.id == state.activeTabIdByGroup[group.id]
                            val isSelectedInMode = isSelectionMode && selectedTabIds[tab.id] == true
                            val latestTab by rememberUpdatedState(tab)
                            val itemScope = rememberCoroutineScope()
                            val swipe = remember(tab.id, itemScope) { TabCardSwipe(itemScope) }
                            val preTransformCoordsRef = remember(tab.id) { arrayOfNulls<LayoutCoordinates>(1) }
                            val touchCoordsRef = remember(tab.id) { arrayOfNulls<LayoutCoordinates>(1) }
                            val previewBoundsRef = remember(tab.id) { arrayOfNulls<Rect>(1) }
                            val targetScale = when {
                                swipe.dragging -> SwipeLiftScale
                                isDraggingThis -> 1.07f
                                isLiftArmed -> 1.06f
                                else -> 1f
                            }
                            val cardScale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = when {
                                    swipe.returning -> spring(dampingRatio = 0.98f, stiffness = 180f)
                                    isLiftArmed && !isDraggingThis -> spring(dampingRatio = 0.92f, stiffness = 170f)
                                    else -> spring(dampingRatio = 0.78f, stiffness = 460f)
                                },
                                label = "TabCardScale",
                            )
                            Box(
                                modifier = Modifier
                                    .animateItem(
                                        fadeOutSpec = if (swipe.dragging || swipe.returning) null else spring(stiffness = 400f),
                                        placementSpec = spring(dampingRatio = 0.87f, stiffness = 300f),
                                    )
                                    .layout { measurable, constraints ->
                                        val fraction = singleFraction
                                        val width = lerp(gridLayout.cardWidth(index % gridCols, false), gridLayout.cardWidth(0, true), fraction).roundToInt()
                                        val card = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                                        layout(constraints.maxWidth, card.height) {
                                            card.placeRelative((gridLayout.singleInset * fraction).roundToInt(), 0)
                                        }
                                    }
                                    .zIndex(if (isDraggingThis || isLiftArmed || swipe.dragging || swipe.returning) 12f else 0f)
                                    .onGloballyPositioned { preTransformCoordsRef[0] = it },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            val dragDelta = if (isDraggingThis) dragOffset else Offset.Zero
                                            translationX = swipe.offset + dragDelta.x
                                            translationY = dragDelta.y
                                            scaleX = cardScale
                                            scaleY = cardScale
                                            alpha = if (latestContextCardTab?.id == tab.id) 0f else 1f
                                        }
                                        .onGloballyPositioned { touchCoordsRef[0] = it }
                                        .pointerInput(tab.id, group.id, cardAspectRatio) {
                                            val preHoldSlop = maxOf(viewConfiguration.touchSlop * 1.1f, with(density) { 10.dp.toPx() })
                                            val swipeCloseSlop = minOf(viewConfiguration.touchSlop * 0.65f, with(density) { 6.dp.toPx() })
                                            val liftReorderDragPx = with(density) { 10.dp.toPx() }
                                            val menuEscapeDragPx = with(density) { 28.dp.toPx() }
                                            val closeHitPx = with(density) { 46.dp.toPx() }
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                if (closingTabIds[tab.id] == true) return@awaitEachGesture
                                                val selectionActive = latestIsSelectionMode
                                                val inCloseBtn = !selectionActive && down.position.x > size.width - closeHitPx && down.position.y < closeHitPx
                                                val resumingSpringBack = !selectionActive && !inCloseBtn && swipe.returning

                                                fun toRootPos(local: Offset): Offset {
                                                    val c = touchCoordsRef[0]
                                                    return if (c != null && c.isAttached) c.localToRoot(local) else local
                                                }

                                                var prevRootPos = toRootPos(down.position)
                                                val vt = VelocityTracker()
                                                vt.addPointerInputChange(down)
                                                var lastMotionAt = down.uptimeMillis
                                                var totalDx = 0f
                                                var totalDy = 0f
                                                var liftTravel = 0f
                                                var menuTravel = 0f
                                                var lastSwapAtMs = 0L
                                                var mode = CardGesture.Pending

                                                if (resumingSpringBack) {
                                                    swipe.grab()
                                                    mode = CardGesture.Swipe
                                                    down.consume()
                                                }

                                                val holdJob = if (!inCloseBtn && !selectionActive && !resumingSpringBack) {
                                                    scope.launch {
                                                        delay(65L)
                                                        if (mode == CardGesture.Pending) {
                                                            liftArmedTabId = tab.id
                                                        }
                                                        delay(155L)
                                                        if (mode == CardGesture.Pending) {
                                                            mode = CardGesture.Lift
                                                            liftTravel = 0f
                                                            triggerHaptic(LiquidKitHaptic.SelectionTick)
                                                        }
                                                        delay(180L)
                                                        if (mode == CardGesture.Lift) {
                                                            mode = CardGesture.Menu
                                                            liftArmedTabId = null
                                                            menuTravel = 0f
                                                            triggerHaptic(LiquidKitHaptic.LongPressLift)
                                                            contextCardLift = preTransformCoordsRef[0]?.takeIf { it.isAttached }?.let {
                                                                val bottomRight = Offset(it.size.width.toFloat(), it.size.height.toFloat())
                                                                OverviewCardLift(
                                                                    Rect(it.localToRoot(Offset.Zero), it.localToRoot(bottomRight)),
                                                                    cardScale, cardAspectRatio,
                                                                )
                                                            }
                                                            contextCardTab = tab
                                                            cardMenuSession += 1
                                                            cardContextMenuState.show()
                                                        }
                                                    }
                                                } else {
                                                    null
                                                }

                                                var handledRelease = false
                                                try {
                                                    while (true) {
                                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                        if (ev.changes.any { it.id != down.id && it.pressed } ||
                                                            (ch.isConsumed && (!ch.pressed || mode == CardGesture.Pending || mode == CardGesture.TapCandidate))) break
                                                        val curRootPos = toRootPos(ch.position)
                                                        val delta = curRootPos - prevRootPos
                                                        prevRootPos = curRootPos
                                                        vt.addPointerInputChange(ch)
                                                        if (abs(delta.x) >= 0.5f) lastMotionAt = ch.uptimeMillis
                                                        totalDx += delta.x
                                                        totalDy += delta.y
                                                        val pending = mode == CardGesture.Pending || mode == CardGesture.TapCandidate
                                                        if (pending && !selectionActive && totalDx < -14.dp.toPx() && abs(totalDx) > abs(totalDy) * 0.90f) {
                                                            holdJob?.cancel()
                                                            liftArmedTabId = null
                                                            mode = CardGesture.Swipe
                                                            swipe.grab()
                                                        }
                                                        if (mode == CardGesture.Swipe) swipe.move(totalDx)
                                                        if (!ch.pressed) {
                                                            holdJob?.cancel()
                                                            liftArmedTabId = null
                                                            when (mode) {
                                                                CardGesture.Pending, CardGesture.TapCandidate -> if (!inCloseBtn && latestOverviewProgress() >= 0.15f) {
                                                                    if (selectionActive) {
                                                                        if (selectedTabIds[tab.id] == true) {
                                                                            selectedTabIds.remove(tab.id)
                                                                        } else {
                                                                            selectedTabIds[tab.id] = true
                                                                        }
                                                                        triggerHaptic(LiquidKitHaptic.SelectionTick)
                                                                    } else {
                                                                        previewBoundsRef[0]?.let {
                                                                            cardBoundsMap[tab.id] = it
                                                                        }
                                                                        latestOnSelectTab(tab)
                                                                    }
                                                                }
                                                                CardGesture.Lift, CardGesture.Menu, CardGesture.Reorder -> ch.consume()
                                                                CardGesture.Swipe -> {
                                                                    ch.consume()
                                                                    val velocity = tabCardReleaseVelocity(
                                                                        vt.calculateVelocity().x, totalDx,
                                                                        ch.uptimeMillis - down.uptimeMillis, ch.uptimeMillis - lastMotionAt,
                                                                    ).coerceIn(-4000.dp.toPx(), 4000.dp.toPx())
                                                                    if (tabCardShouldDismiss(swipe.offset, size.width.toFloat(), velocity, density.density)) {
                                                                        val slot = preTransformCoordsRef[0]
                                                                        val page = pageCoords[0]
                                                                        if (slot != null && slot.isAttached && page != null && page.isAttached) {
                                                                            dismissingCards.add(
                                                                                DismissingTabCard(
                                                                                    latestTab, state.thumbnails[tab.id], state.favicons[tab.id],
                                                                                    state.activeTabIdByGroup[group.id] == tab.id,
                                                                                    page.localPositionOf(slot, Offset.Zero), slot.size.width,
                                                                                    swipe.offset, velocity, cardScale,
                                                                                ),
                                                                            )
                                                                        }
                                                                        closingTabIds[tab.id] = true
                                                                        triggerHaptic(LiquidKitHaptic.ImpactMedium)
                                                                        state.closeTab(tab.id)
                                                                    } else {
                                                                        swipe.returnToRest(velocity)
                                                                    }
                                                                }
                                                            }
                                                            handledRelease = true
                                                            break
                                                        }
                                                        when (mode) {
                                                            CardGesture.Pending, CardGesture.TapCandidate -> {
                                                                if (!selectionActive && totalDx < -swipeCloseSlop && abs(totalDx) > abs(totalDy) * 0.90f) {
                                                                    holdJob?.cancel()
                                                                    if (liftArmedTabId == tab.id) liftArmedTabId = null
                                                                    ch.consume()
                                                                    mode = CardGesture.TapCandidate
                                                                } else if (totalDx > preHoldSlop || (abs(totalDy) > preHoldSlop && abs(totalDy) > abs(totalDx) * 1.15f)) {
                                                                    holdJob?.cancel()
                                                                    if (liftArmedTabId == tab.id) liftArmedTabId = null
                                                                    break
                                                                }
                                                            }
                                                            CardGesture.Swipe -> ch.consume()
                                                            CardGesture.Lift -> {
                                                                ch.consume()
                                                                if (delta != Offset.Zero) {
                                                                    liftTravel += delta.getDistance()
                                                                    if (liftTravel >= liftReorderDragPx) {
                                                                        holdJob?.cancel()
                                                                        liftArmedTabId = null
                                                                        draggedTabId = tab.id
                                                                        dragOffset += delta
                                                                        mode = CardGesture.Reorder
                                                                    }
                                                                }
                                                            }
                                                            CardGesture.Menu -> {
                                                                ch.consume()
                                                                if (delta != Offset.Zero) {
                                                                    menuTravel += delta.getDistance()
                                                                    if (menuTravel >= menuEscapeDragPx) {
                                                                        cardContextMenuState.dismiss()
                                                                        contextCardTab = null
                                                                        draggedTabId = tab.id
                                                                        dragOffset += delta
                                                                        mode = CardGesture.Reorder
                                                                    }
                                                                }
                                                            }
                                                            CardGesture.Reorder -> {
                                                                ch.consume()
                                                                if (delta != Offset.Zero) {
                                                                    dragOffset += delta
                                                                    val nowMs = SystemClock.uptimeMillis()
                                                                    if (nowMs - lastSwapAtMs >= 160L) {
                                                                        val currentBounds = cardBoundsMap[tab.id]
                                                                        if (currentBounds != null) {
                                                                            val draggedCenter = currentBounds.center + dragOffset
                                                                            val targetEntry = cardBoundsMap.entries.firstOrNull { (otherId, rect) ->
                                                                                otherId != tab.id &&
                                                                                    closingTabIds[otherId] != true &&
                                                                                    latestRegularTabs.any { it.id == otherId } &&
                                                                                    rect.deflate(rect.width * 0.15f).contains(draggedCenter)
                                                                            }
                                                                            if (targetEntry != null) {
                                                                                val targetBounds = targetEntry.value
                                                                                lastSwapAtMs = nowMs
                                                                                state.reorderTabsInGroup(group.id, tab.id, targetEntry.key)
                                                                                dragOffset -= (targetBounds.center - currentBounds.center)
                                                                                cardBoundsMap[tab.id] = targetBounds
                                                                                cardBoundsMap[targetEntry.key] = currentBounds
                                                                                triggerHaptic(LiquidKitHaptic.SelectionTick)
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    holdJob?.cancel()
                                                    if (mode == CardGesture.Swipe && !handledRelease) swipe.returnToRest(0f)
                                                    liftArmedTabId = null
                                                    if (draggedTabId == tab.id) {
                                                        draggedTabId = null
                                                        dragOffset = Offset.Zero
                                                    }
                                                }
                                            }
                                        },
                                ) {
                                    OverviewTabCard(
                                        tab = tab,
                                        thumbnail = state.thumbnails[tab.id],
                                        favicon = state.favicons[tab.id],
                                        favorites = state.favorites,
                                        isActive = isActive,
                                        isDragged = isDraggingThis,
                                        isPrivateGroup = group.isPrivate,
                                        isDark = isDark,
                                        aspectRatio = cardAspectRatio,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = isSelectedInMode,
                                        liftFraction = { ((cardScale - 1f) / (SwipeLiftScale - 1f)).coerceIn(0f, 1f) },
                                        hidePreviewProvider = { tab.id == latestHiddenCardTabId() },
                                        startPagePreview = if (tab.isStartPage) {
                                            {
                                                StartPageCardPreview(
                                                    state = state,
                                                    profile = layoutProfile,
                                                    isPrivate = group.isPrivate,
                                                    tabId = tab.id,
                                                    chromeTopPadding = startPageTopPadding,
                                                    viewport = Size(gridLayout.width, gridLayout.height),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onPreviewPositioned = { coords ->
                                            previewBoundsRef[0] = recordBounds(
                                                tab.id, coords, !isDraggingThis && !swipe.dragging && !swipe.returning && closingTabIds[tab.id] != true,
                                            )
                                        },
                                        onClose = {
                                            if (closingTabIds[tab.id] != true) {
                                                closingTabIds[tab.id] = true
                                                state.closeTab(tab.id)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    dismissingCards.forEach { card ->
                        key(card.tab.id) {
                            DismissingOverviewCard(card, state, gridLayout, group.isPrivate, isDark, startPageTopPadding) {
                                dismissingCards.remove(card)
                            }
                        }
                    }
                }
            }
        }

        // Top Progressive Blur Veil keeping status bar & floating buttons legible with zero horizontal cutoff seam
        OverviewProgressiveBlurEdge(
            backdrop = overviewBackdrop,
            height = topSafeDp + 76.dp,
            darkFractionProvider = overviewDarkFractionProvider,
            isTop = true,
            blurEnabled = overviewBackdropEnabled,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Top Floating Standard Liquid Glass Buttons / iPadOS Tablet Overview Toolbar
        val isTabletOverview = layoutProfile == BrowserLayoutProfile.TABLET_LANDSCAPE
        LiquidKitTheme(opacity = liquidKitAppearance().opacity, dark = overviewDark) {
            if (isTabletOverview) {
                TabletOverviewTopBar(
                    groups = state.tabGroups,
                    state = state,
                    pagerState = pagerState,
                    groupsMenuState = groupsMenuState,
                    groupsMenuItems = groupsMenuItems,
                    moreMenuState = moreMenuState,
                    moreMenuItems = moreMenuItems,
                    backdrop = overviewBackdrop,
                    controls = overviewControls,
                    ink = overviewColors.ink,
                    secondary = overviewColors.secondary,
                    accentBlue = accentBlue,
                    isSearchActive = state.isOverviewSearchActive,
                    onToggleSearch = { state.isOverviewSearchActive = !state.isOverviewSearchActive },
                    addTabTrigger = addTabTrigger,
                    onDone = {
                        state.selectGroup(currentGroup.id)
                        onCloseOverview()
                    },
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val chromeP = ((latestOverviewProgress() - 0.32f) / 0.68f).coerceIn(0f, 1f)
                            alpha = chromeP
                            translationY = lerp(-12.dp.toPx(), 0f, chromeP)
                        }
                        .windowInsetsPadding(
                            WindowInsets.statusBars.union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                        )
                        .padding(horizontal = 16.dp, vertical = if (layoutProfile == BrowserLayoutProfile.PHONE_LANDSCAPE) 6.dp else 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        LiquidKitIconButton(
                            onClick = { state.isOverviewSearchActive = !state.isOverviewSearchActive },
                            backdrop = overviewBackdrop,
                            surfaceColor = overviewControls.toolbarButton,
                            size = 44.dp,
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                TerraSymbolIcon(
                                    symbol = LiquidKitSymbol.Search,
                                    tint = if (state.isOverviewSearchActive) accentBlue else overviewColors.ink,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        LiquidKitAnchoredMenuHost(
                            state = groupsMenuState,
                            items = groupsMenuItems,
                            backdrop = overviewBackdrop,
                            presentation = LiquidKitMenuPresentation.ButtonTransform,
                        ) {
                            LiquidKitIconButton(
                                onClick = { if (groupsMenuItems.isNotEmpty()) groupsMenuState.show() },
                                backdrop = overviewBackdrop,
                                surfaceColor = overviewControls.toolbarButton,
                                size = 44.dp,
                                modifier = Modifier
                                    .liquidKitMenuSource(groupsMenuState, cornerRadius = 22.dp)
                                    .then(
                                        if (groupsMenuItems.isNotEmpty() || groupsMenuState.expanded) {
                                            Modifier.liquidKitMenuTrigger(
                                                state = groupsMenuState,
                                                activation = LiquidKitMenuActivation.Press,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    TerraSymbolIcon(
                                        symbol = LiquidKitSymbol.List,
                                        tint = overviewColors.ink,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    LiquidKitAnchoredMenuHost(
                        state = moreMenuState,
                        items = moreMenuItems,
                        backdrop = overviewBackdrop,
                        presentation = LiquidKitMenuPresentation.ButtonTransform,
                    ) {
                        LiquidKitIconButton(
                            onClick = { if (moreMenuItems.isNotEmpty()) moreMenuState.show() },
                            backdrop = overviewBackdrop,
                            surfaceColor = overviewControls.toolbarButton,
                            size = 44.dp,
                            modifier = Modifier
                                .liquidKitMenuSource(moreMenuState, cornerRadius = 22.dp)
                                .then(
                                    if (moreMenuItems.isNotEmpty() || moreMenuState.expanded) {
                                        Modifier.liquidKitMenuTrigger(
                                            state = moreMenuState,
                                            activation = LiquidKitMenuActivation.Press,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                TerraSymbolIcon(
                                    symbol = LiquidKitSymbol.More,
                                    tint = overviewColors.ink,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Progressive Blur Veil so scrolled card × buttons & titles fade cleanly behind bottom bar
        if (!isTabletOverview || state.isOverviewSearchActive || isSelectionMode) {
            OverviewProgressiveBlurEdge(
                backdrop = overviewBackdrop,
                height = navBottomDp + if (layoutProfile == BrowserLayoutProfile.PHONE_LANDSCAPE) 78.dp else 108.dp,
                darkFractionProvider = overviewDarkFractionProvider,
                isTop = false,
                blurEnabled = overviewBackdropEnabled,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Bottom Chrome: Search Bar, Selection Action Bar, or Phone Dynamic Expanding Group Switcher
        val barMaxWidth = if (layoutProfile == BrowserLayoutProfile.PHONE_PORTRAIT) 520.dp else 440.dp
        val barVertPad = if (layoutProfile == BrowserLayoutProfile.PHONE_LANDSCAPE) 6.dp else 12.dp
        if (!isTabletOverview || state.isOverviewSearchActive || isSelectionMode) {
            LiquidKitTheme(opacity = liquidKitAppearance().opacity, dark = overviewDark) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        val chromeP = ((latestOverviewProgress() - 0.32f) / 0.68f).coerceIn(0f, 1f)
                        alpha = chromeP
                        translationY = lerp(16.dp.toPx(), 0f, chromeP)
                    }
                    .widthIn(max = barMaxWidth)
                    .then(if (state.isOverviewSearchActive) Modifier.imePadding() else Modifier)
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                    )
                    .padding(horizontal = 16.dp, vertical = if (state.isOverviewSearchActive || isSelectionMode) barVertPad else barVertPad - 4.dp),
            ) {
                if (state.isOverviewSearchActive) {
                    OverviewSearchBar(
                        query = state.overviewSearchQuery,
                        onQueryChange = { state.overviewSearchQuery = it },
                        onDismiss = {
                            state.isOverviewSearchActive = false
                            state.overviewSearchQuery = ""
                        },
                        backdrop = overviewBackdrop,
                        controls = overviewControls,
                        ink = overviewColors.ink,
                        secondary = overviewColors.secondary,
                    )
                } else if (isSelectionMode) {
                    val selectedIds = state.tabs.filter { it.groupId == currentGroup.id && selectedTabIds[it.id] == true }.map { it.id }
                    OverviewSelectionBar(
                        selectedCount = selectedIds.size,
                        backdrop = overviewBackdrop,
                        ink = overviewColors.ink,
                        secondary = overviewColors.secondary,
                        accentBlue = accentBlue,
                        controls = overviewControls,
                        onCopyLinks = {
                            val links = state.tabsInGroup(currentGroup.id)
                                .filter { selectedTabIds[it.id] == true && it.url.isNotBlank() }
                                .joinToString("\n") { it.url }
                            if (links.isNotEmpty()) {
                                clipboard.setText(AnnotatedString(links))
                                state.showBanner("已拷贝所选链接")
                            } else {
                                state.showBanner("所选标签页暂无网页链接")
                            }
                            isSelectionMode = false
                            selectedTabIds.clear()
                        },
                        onCloseSelected = {
                            selectedIds.forEach { id ->
                                closingTabIds[id] = true
                                state.closeTab(id)
                            }
                            isSelectionMode = false
                            selectedTabIds.clear()
                        },
                        onDone = {
                            isSelectionMode = false
                            selectedTabIds.clear()
                        },
                    )
                } else {
                    val isExpandedBar = isScrubbingGroupPill
                    DynamicBottomGroupBar(
                        groups = state.tabGroups,
                        state = state,
                        pool = pool,
                        pagerState = pagerState,
                        isExpandedBar = isExpandedBar,
                        backdrop = overviewBackdrop,
                        controls = overviewControls,
                        ink = overviewColors.ink,
                        secondary = overviewColors.secondary,
                        accentBlue = accentBlue,
                        isDarkTheme = overviewDark,
                        onScrubbingChange = { isScrubbingGroupPill = it },
                        onEnterSelectionMode = {
                            isSelectionMode = true
                            selectedTabIds.clear()
                        },
                        addTabTrigger = addTabTrigger,
                        onDone = {
                            state.selectGroup(currentGroup.id)
                            onCloseOverview()
                        },
                    )
                }
            }
            }
        }
        } // end full-layer depth-of-field blur Box

        // Real LiquidKit Card Context Menu (3-stage choreography: swell -> shift + blur/dim -> staggered menu)
        val menuTint = if (overviewDark) Color(0xC72B2B2E) else Color(0xBDF8F7FA)
        LiquidKitContextMenuHost(
            state = cardContextMenuState,
            backdrop = overviewBackdrop,
            submenuInk = overviewColors.ink,
            submenuTint = menuTint,
            modifier = Modifier.fillMaxSize(),
            rootOverlay = { behind ->
                val target = contextCardTab
                if (cardContextMenuState.expanded && target != null && cardContextMenuItems.isNotEmpty()) {
                    val source = contextCardLift
                    val cardScale = remember(target.id, cardMenuSession) { Animatable(source?.scale ?: 1f) }
                    val placement = remember(target.id, cardMenuSession) { Animatable(0f) }
                    val backdropFocus = { ((placement.value - 0.16f) / 0.84f).coerceIn(0f, 1f) }
                    LaunchedEffect(target.id, cardMenuSession) {
                        coroutineScope {
                            launch {
                                cardScale.animateTo(1.03f, spring(dampingRatio = 0.78f, stiffness = 420f))
                            }
                            launch {
                                placement.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 420f))
                            }
                        }
                    }
                    val menuMetrics = liquidKitMenuMetrics()
                    val cutoutLeft = WindowInsets.displayCutout.getLeft(density, LocalLayoutDirection.current).toFloat()

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                    ) {
                        val scrimShape = remember { { RectangleShape } }
                        val scrimAlpha = if (overviewDark) 0.52f else 0.30f
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBackdrop(
                                    backdrop = behind,
                                    shape = scrimShape,
                                    effects = {
                                        val r = (1.5.dp * backdropFocus()).toPx()
                                        if (r > 0.5f) blur(r, TileMode.Clamp)
                                    },
                                    highlight = null,
                                    shadow = null,
                                    onDrawSurface = {
                                        val p = backdropFocus()
                                        if (p > 0.001f) {
                                            drawRect(Color.Black.copy(alpha = scrimAlpha * p))
                                        }
                                    },
                                )
                                .pointerInput(target.id, cardMenuSession) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        cardContextMenuState.dismiss()
                                        contextCardTab = null
                                        while (true) {
                                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                            ch.consume()
                                            if (!ch.pressed) break
                                        }
                                    }
                                },
                        )

                        val isLandscape = layoutProfile != BrowserLayoutProfile.PHONE_PORTRAIT
                        val ctxAspect = source?.aspect ?: overviewCardAspectRatio(layoutProfile, maxWidth.value, maxHeight.value)
                        val bounds = (source?.bounds ?: cardBoundsMap[target.id])?.translate(-overviewOrigin - Offset(cutoutLeft, 0f))
                        val previewW = if (bounds != null && bounds.width > 10f) {
                            with(density) { bounds.width.toDp() }
                        } else {
                            ((maxWidth - 46.dp) * 0.5f).coerceInSafe(120.dp, 200.dp)
                        }
                        val cardH = previewW / ctxAspect + 26.dp
                        val safeTop = topSafeDp + 10.dp
                        val safeBottom = (maxHeight - navBottomDp - 10.dp).coerceAtLeast(safeTop + 120.dp)
                        val availW = (maxWidth - 24.dp).coerceAtLeast(120.dp)
                        val menuW = minOf(menuMetrics.width, availW)
                        val gapDp = 12.dp

                        val cardLeftOrig = if (bounds != null) with(density) { bounds.left.toDp() } else 16.dp
                        val cardTopOrig = if (bounds != null) with(density) { bounds.top.toDp() } else safeTop + 20.dp

                        val menuH: androidx.compose.ui.unit.Dp
                        val cardDestLeft: androidx.compose.ui.unit.Dp
                        val cardDestTop: androidx.compose.ui.unit.Dp
                        val menuLeft: androidx.compose.ui.unit.Dp
                        val menuDestTop: androidx.compose.ui.unit.Dp
                        val openAboveCard: Boolean
                        val isRightMenuColumn: Boolean

                        if (isLandscape && maxWidth >= previewW + menuW + gapDp + 24.dp) {
                            // Side-by-side placement in landscape so card & menu never overflow vertical viewport
                            menuH = menuMetrics.height(cardContextMenuItems).coerceAtMost(safeBottom - safeTop)
                            val isCardInRightHalf = (cardLeftOrig + previewW * 0.5f) > maxWidth * 0.5f
                            isRightMenuColumn = isCardInRightHalf
                            openAboveCard = false
                            if (isCardInRightHalf) {
                                cardDestLeft = cardLeftOrig.coerceInSafe(menuW + gapDp + 12.dp, maxWidth - previewW - 12.dp)
                                menuLeft = (cardDestLeft - gapDp - menuW).coerceInSafe(12.dp, maxWidth - menuW - 12.dp)
                            } else {
                                cardDestLeft = cardLeftOrig.coerceInSafe(12.dp, maxWidth - previewW - menuW - gapDp - 12.dp)
                                menuLeft = (cardDestLeft + previewW + gapDp).coerceInSafe(12.dp, maxWidth - menuW - 12.dp)
                            }
                            cardDestTop = cardTopOrig.coerceInSafe(safeTop, safeBottom - cardH)
                            menuDestTop = cardDestTop.coerceInSafe(safeTop, safeBottom - menuH)
                        } else {
                            val portraitMenuBottom = (safeBottom - 64.dp).coerceAtLeast(safeTop + 140.dp)
                            val availPortraitH = (portraitMenuBottom - safeTop).coerceAtLeast(140.dp)
                            val maxMenuH = (availPortraitH - cardH - gapDp).coerceAtLeast(minOf(160.dp, availPortraitH))
                            menuH = menuMetrics.height(cardContextMenuItems).coerceAtMost(maxMenuH)
                            openAboveCard = (cardTopOrig + cardH * 0.5f) > maxHeight * 0.54f
                            cardDestLeft = cardLeftOrig.coerceInSafe(12.dp, maxWidth - previewW - 12.dp)
                            if (openAboveCard) {
                                val minCardBottom = minOf(safeTop + menuH + gapDp + cardH, portraitMenuBottom)
                                val clampedCardBottom = (cardTopOrig + cardH).coerceInSafe(minCardBottom, portraitMenuBottom)
                                val rawDestTop = (clampedCardBottom - cardH).coerceAtLeast(safeTop)
                                // Ensure a subtle tactile shift if card already fits without displacement
                                cardDestTop = if (abs((rawDestTop - cardTopOrig).value) < 4f) {
                                    (rawDestTop + 6.dp).coerceAtMost((portraitMenuBottom - cardH).coerceAtLeast(safeTop))
                                } else {
                                    rawDestTop
                                }
                                menuDestTop = (cardDestTop - gapDp - menuH).coerceInSafe(safeTop, portraitMenuBottom - menuH)
                            } else {
                                val maxTotalTop = (portraitMenuBottom - (cardH + gapDp + menuH)).coerceAtLeast(safeTop)
                                val rawDestTop = cardTopOrig.coerceInSafe(safeTop, maxTotalTop)
                                cardDestTop = if (abs((rawDestTop - cardTopOrig).value) < 4f) {
                                    (rawDestTop - 6.dp).coerceAtLeast(safeTop)
                                } else {
                                    rawDestTop
                                }
                                menuDestTop = (cardDestTop + cardH + gapDp).coerceInSafe(safeTop, portraitMenuBottom - menuH)
                            }
                            isRightMenuColumn = (cardLeftOrig + previewW * 0.5f) > maxWidth * 0.5f
                            menuLeft = if (isRightMenuColumn) {
                                (cardLeftOrig + previewW - menuW).coerceInSafe(12.dp, maxWidth - menuW - 12.dp)
                            } else {
                                cardLeftOrig.coerceInSafe(12.dp, maxWidth - menuW - 12.dp)
                            }
                        }

                        val cardLeftOrigPx = with(density) { cardLeftOrig.toPx() }
                        val cardTopOrigPx = with(density) { cardTopOrig.toPx() }
                        val cardDestLeftPx = with(density) { cardDestLeft.toPx() }
                        val cardDestTopPx = with(density) { cardDestTop.toPx() }

                        // Lifted live card preview anchored in its column (120Hz deferred offset & scale)
                        Box(
                            modifier = Modifier
                                .align(AbsoluteAlignment.TopLeft)
                                .offset {
                                    val p = placement.value.coerceIn(0f, 1f)
                                    IntOffset(
                                        lerp(cardLeftOrigPx, cardDestLeftPx, p).roundToInt(),
                                        lerp(cardTopOrigPx, cardDestTopPx, p).roundToInt(),
                                    )
                                }
                                .width(previewW)
                                .graphicsLayer {
                                    val s = cardScale.value
                                    scaleX = s
                                    scaleY = s
                                },
                        ) {
                            OverviewTabCard(
                                tab = target,
                                thumbnail = state.thumbnails[target.id],
                                favicon = state.favicons[target.id],
                                favorites = state.favorites,
                                isActive = target.id == state.activeTabIdByGroup[target.groupId],
                                isDragged = false,
                                isPrivateGroup = currentGroup.isPrivate,
                                isDark = isDark,
                                aspectRatio = ctxAspect,
                                startPagePreview = if (target.isStartPage) {
                                    {
                                        StartPageCardPreview(
                                            state = state,
                                            profile = layoutProfile,
                                            isPrivate = currentGroup.isPrivate,
                                            tabId = target.id,
                                            chromeTopPadding = startPageTopPadding,
                                            viewport = Size(gridLayout.width, gridLayout.height),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClose = {},
                            )
                        }

                        val menuOriginX = if (isRightMenuColumn) 0.85f else 0.15f
                        val menuOriginY = if (openAboveCard) 1f else 0f

                        // Diffuse the grid before laying down the material and its sharp menu labels.
                        Box(
                            modifier = Modifier
                                .align(AbsoluteAlignment.TopLeft)
                                .absoluteOffset(x = menuLeft, y = menuDestTop)
                                .size(width = menuW, height = menuH)
                                .graphicsLayer {
                                    val p = ((placement.value - 0.42f) / 0.58f).coerceIn(0f, 1f)
                                    alpha = p
                                    val s = lerp(0.84f, 1f, p)
                                    scaleX = s
                                    scaleY = s
                                    transformOrigin = TransformOrigin(menuOriginX, menuOriginY)
                                }
                                .shadow(10.dp, OverviewMenuShape)
                                .clip(OverviewMenuShape)
                                .drawBackdrop(
                                    backdrop = behind,
                                    shape = { OverviewMenuShape },
                                    effects = { blur(24.dp.toPx(), TileMode.Clamp) },
                                    highlight = null,
                                    shadow = null,
                                    onDrawSurface = {
                                        drawRect(if (android.os.Build.VERSION.SDK_INT >= 31) menuTint else menuTint.copy(alpha = 0.98f))
                                    },
                                )
                                .border(0.65.dp, Color.White.copy(alpha = if (overviewDark) 0.16f else 0.54f), OverviewMenuShape),
                        ) {
                            LiquidKitMenuPanel(
                                state = cardContextMenuState,
                                items = cardContextMenuItems,
                                ink = overviewColors.ink,
                                maxHeight = menuH,
                                modifier = Modifier.requiredSize(menuW, menuH),
                            )
                        }
                    }
                }
            },
        ) {}
    }
}

@Composable
private fun TabletOverviewTopBar(
    groups: List<TabGroup>,
    state: TerraBrowserState,
    pagerState: androidx.compose.foundation.pager.PagerState,
    groupsMenuState: io.liquidkit.LiquidKitMenuState,
    groupsMenuItems: List<LiquidKitMenuItem>,
    moreMenuState: io.liquidkit.LiquidKitMenuState,
    moreMenuItems: List<LiquidKitMenuItem>,
    backdrop: Backdrop,
    controls: OverviewControlColors,
    ink: Color,
    secondary: Color,
    accentBlue: Color,
    isSearchActive: Boolean,
    onToggleSearch: () -> Unit,
    addTabTrigger: Modifier,
    onDone: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.statusBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidKitAnchoredMenuHost(
                state = groupsMenuState,
                items = groupsMenuItems,
                backdrop = backdrop,
                presentation = LiquidKitMenuPresentation.ButtonTransform,
            ) {
                LiquidKitIconButton(
                    onClick = { if (groupsMenuItems.isNotEmpty()) groupsMenuState.show() },
                    backdrop = backdrop,
                    surfaceColor = controls.toolbarButton,
                    size = 44.dp,
                    modifier = Modifier
                        .liquidKitMenuSource(groupsMenuState, cornerRadius = 22.dp)
                        .then(
                            if (groupsMenuItems.isNotEmpty() || groupsMenuState.expanded) {
                                Modifier.liquidKitMenuTrigger(
                                    state = groupsMenuState,
                                    activation = LiquidKitMenuActivation.Press,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        SafariSidebarIcon(color = ink, modifier = Modifier.size(18.dp))
                    }
                }
            }

            LiquidKitAnchoredMenuHost(
                state = moreMenuState,
                items = moreMenuItems,
                backdrop = backdrop,
                presentation = LiquidKitMenuPresentation.ButtonTransform,
            ) {
                LiquidKitIconButton(
                    onClick = { if (moreMenuItems.isNotEmpty()) moreMenuState.show() },
                    backdrop = backdrop,
                    surfaceColor = controls.toolbarButton,
                    size = 44.dp,
                    modifier = Modifier
                        .liquidKitMenuSource(moreMenuState, cornerRadius = 22.dp)
                        .then(
                            if (moreMenuItems.isNotEmpty() || moreMenuState.expanded) {
                                Modifier.liquidKitMenuTrigger(
                                    state = moreMenuState,
                                    activation = LiquidKitMenuActivation.Press,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        TerraSymbolIcon(symbol = LiquidKitSymbol.More, tint = ink, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // Center iPadOS Group Switcher Capsule
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 420.dp)
                .height(44.dp)
                .background(controls.track, CircleShape)
                .border(0.6.dp, controls.trackOutline, CircleShape),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                groups.forEachIndexed { idx, grp ->
                    val selected = pagerState.currentPage == idx
                    val title = if (grp.isPrivate) "无痕浏览" else if (grp.isDefault) "${state.tabsInGroup(grp.id).size} 个标签页" else grp.name
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(if (selected) controls.selection else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                scope.launch {
                                    pagerState.animateScrollToPage(idx)
                                    state.selectGroup(grp.id)
                                }
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = if (selected) ink else secondary,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }

        // Right cluster: [+ | Search] combined pill + Blue Done Check
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.height(44.dp).background(controls.toolbarButton, CircleShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).then(addTabTrigger), contentAlignment = Alignment.Center) {
                        TerraSymbolIcon(symbol = LiquidKitSymbol.Add, tint = ink, modifier = Modifier.size(19.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onToggleSearch,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        TerraSymbolIcon(
                            symbol = LiquidKitSymbol.Search,
                            tint = if (isSearchActive) accentBlue else ink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            LiquidKitIconButton(
                onClick = onDone,
                backdrop = backdrop,
                size = 44.dp,
                surfaceColor = accentBlue,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    TerraSymbolIcon(symbol = LiquidKitSymbol.Check, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun OverviewProgressiveBlurEdge(
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop,
    height: androidx.compose.ui.unit.Dp,
    darkFractionProvider: () -> Float,
    isTop: Boolean,
    @Suppress("UNUSED_PARAMETER") blurEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val artwork = LocalStartBackground.current.artwork
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val darkT = darkFractionProvider().coerceIn(0f, 1f)
                val baseColor = if (artwork != null) {
                    lerpColor(if (isTop) artwork.top else artwork.bottom, Color.Black, 0.48f * darkT)
                } else if (isTop) {
                    lerpColor(OverviewLightTop, Color(0xFF1B191D), darkT)
                } else {
                    lerpColor(OverviewLightBottom, Color(0xFF101318), darkT)
                }
                val brush = if (isTop) {
                    Brush.verticalGradient(
                        0f to baseColor.copy(alpha = lerp(0.88f, 0.90f, darkT)),
                        0.24f to baseColor.copy(alpha = lerp(0.74f, 0.78f, darkT)),
                        0.52f to baseColor.copy(alpha = lerp(0.44f, 0.48f, darkT)),
                        0.76f to baseColor.copy(alpha = lerp(0.16f, 0.18f, darkT)),
                        0.90f to baseColor.copy(alpha = lerp(0.03f, 0.04f, darkT)),
                        1f to Color.Transparent,
                    )
                } else {
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.18f to baseColor.copy(alpha = lerp(0.14f, 0.16f, darkT)),
                        0.38f to baseColor.copy(alpha = lerp(0.40f, 0.46f, darkT)),
                        0.62f to baseColor.copy(alpha = lerp(0.70f, 0.76f, darkT)),
                        0.84f to baseColor.copy(alpha = lerp(0.88f, 0.91f, darkT)),
                        1f to baseColor.copy(alpha = lerp(0.96f, 0.97f, darkT)),
                    )
                }
                drawRect(brush = brush, alpha = if (artwork == null) 1f else 0.30f)
            },
    )
}

@Composable
private fun OverviewSelectionBar(
    selectedCount: Int,
    backdrop: Backdrop,
    ink: Color,
    secondary: Color,
    accentBlue: Color,
    controls: OverviewControlColors,
    onCopyLinks: () -> Unit,
    onCloseSelected: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .background(controls.button, CircleShape)
                .border(0.6.dp, controls.trackOutline, CircleShape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LiquidKitText(
                    text = if (selectedCount > 0) "已选 $selectedCount 项" else "选择标签页",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = liquidKitTypography().footnote,
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    monospacedDigits = true,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "拷贝链接",
                        style = TextStyle(
                            color = if (selectedCount > 0) accentBlue else secondary.copy(alpha = 0.55f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = if (selectedCount > 0) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onCopyLinks,
                            )
                        } else {
                            Modifier
                        },
                    )
                    BasicText(
                        text = "关闭",
                        style = TextStyle(
                            color = if (selectedCount > 0) Color(0xFFFF453A) else secondary.copy(alpha = 0.55f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = if (selectedCount > 0) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onCloseSelected,
                            )
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }

        LiquidKitIconButton(
            onClick = onDone,
            backdrop = backdrop,
            size = 48.dp,
            surfaceColor = accentBlue,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TerraSymbolIcon(symbol = LiquidKitSymbol.Check, tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun OverviewPinnedTab(
    tab: BrowserTab,
    favicon: ImageBitmap?,
    dark: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    onUnpin: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
    onSelect: () -> Unit,
) {
    var showActions by remember(tab.id, selectionMode) { mutableStateOf(false) }
    val fill = if (dark) Color(0xFF343438) else Color.White
    val ink = if (dark) Color.White else Color(0xFF19191B)
    val muted = if (dark) Color(0xFFC3C3CA) else Color(0xFF777780)
    Row(
        modifier = modifier.height(30.dp).shadow(3.dp, CircleShape).clip(CircleShape)
            .background(fill).then(if (selected) Modifier.border(2.dp, OverviewAccentBlue, CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onSelect).padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (favicon != null) Image(favicon, null, Modifier.size(13.dp))
        else TerraSymbolIcon(LiquidKitSymbol.Globe, muted, Modifier.size(14.dp))
        BasicText(
            tab.title.ifBlank { "起始页" }, modifier = Modifier.weight(1f).padding(start = 5.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        )
        if (!selectionMode) {
            Box(
                Modifier.size(30.dp).clickable(role = Role.Button) { showActions = true }
                    .semantics { contentDescription = "固定标签页选项" },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(22.dp).background(if (dark) Color(0xFF505056) else Color(0xFFF2F2F7), CircleShape), contentAlignment = Alignment.Center) {
                    Image(Icons.Rounded.PushPin, null, Modifier.size(14.dp), colorFilter = ColorFilter.tint(muted))
                }
                if (showActions) {
                    PinnedTabActions(dark, onDismiss = { showActions = false },
                        onUnpin = { showActions = false; onUnpin() }, onClose = { showActions = false; onClose() })
                }
            }
        }
    }
}

@Composable
private fun PinnedTabActions(dark: Boolean, onDismiss: () -> Unit, onUnpin: () -> Unit, onClose: () -> Unit) {
    val density = LocalDensity.current
    val position = remember(density) {
        val gap = with(density) { 6.dp.roundToPx() }
        val inset = with(density) { 10.dp.roundToPx() }
        val lead = with(density) { 40.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.center.x - lead - inset
                    else anchorBounds.center.x + lead + inset - popupContentSize.width
                val below = anchorBounds.bottom + gap - inset
                val above = anchorBounds.top - gap + inset - popupContentSize.height
                val y = if (below + popupContentSize.height <= windowSize.height) below else above
                return IntOffset(x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
                    y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
            }
        }
    }
    // A separate popup window gives both rows their full touch area even inside a clipped lazy-grid cell.
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        val shape = RoundedCornerShape(24.dp)
        val ink = if (dark) Color.White else Color(0xFF19191B)
        val destructive = if (dark) Color(0xFFFF6961) else Color(0xFFD92D25)
        Column(Modifier.padding(10.dp).width(248.dp).shadow(8.dp, shape).clip(shape)
            .background(if (dark) Color(0xF5363539) else Color(0xF6F7F3F0))
            .border(0.75.dp, Color.White.copy(alpha = if (dark) 0.14f else 0.60f), shape).padding(vertical = 6.dp)) {
            PinnedTabAction("取消固定", ink, onUnpin) {
                Image(Icons.Rounded.PushPin, null, Modifier.size(19.dp).drawWithContent {
                    drawContent()
                    drawLine(ink, Offset(size.width * 0.1f, size.height * 0.1f),
                        Offset(size.width * 0.9f, size.height * 0.9f), 1.4.dp.toPx())
                }, colorFilter = ColorFilter.tint(ink))
            }
            PinnedTabAction("关闭", destructive, onClose) {
                TerraSymbolIcon(LiquidKitSymbol.Close, destructive, Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PinnedTabAction(title: String, ink: Color, action: () -> Unit, icon: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(44.dp).clickable(role = Role.Button, onClick = action).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        icon()
        BasicText(title, style = TextStyle(color = ink, fontSize = 16.sp))
    }
}

@Composable
private fun DismissingOverviewCard(
    card: DismissingTabCard,
    state: TerraBrowserState,
    gridLayout: OverviewGridLayout,
    isPrivate: Boolean,
    isDark: Boolean,
    startPageTopPadding: Dp,
    onFinished: () -> Unit,
) {
    val density = LocalDensity.current
    val offset = remember(card) { Animatable(card.startX) }
    LaunchedEffect(card) {
        val leftEdge = -card.position.x - card.widthPx * (1f + card.scale) / 2f
        offset.updateBounds(lowerBound = leftEdge - with(density) { 8.dp.toPx() })
        offset.animateTo(
            leftEdge - card.widthPx * 0.55f,
            spring(dampingRatio = 0.96f, stiffness = 180f),
            initialVelocity = card.velocity.coerceAtMost(0f),
        )
        onFinished()
    }
    Box(
        Modifier.absoluteOffset { IntOffset(card.position.x.roundToInt(), card.position.y.roundToInt()) }
            .width(with(density) { card.widthPx.toDp() })
            .graphicsLayer {
                translationX = offset.value
                scaleX = card.scale
                scaleY = card.scale
            }
            .clearAndSetSemantics {},
    ) {
        OverviewTabCard(
            tab = card.tab, thumbnail = card.thumbnail, favicon = card.favicon, favorites = state.favorites,
            isActive = card.active, isDragged = false, isPrivateGroup = isPrivate, isDark = isDark,
            aspectRatio = gridLayout.aspect,
            liftFraction = { ((card.scale - 1f) / (SwipeLiftScale - 1f)).coerceIn(0f, 1f) },
            startPagePreview = if (card.tab.isStartPage) {
                {
                    StartPageCardPreview(
                        state, gridLayout.profile, isPrivate, Size(gridLayout.width, gridLayout.height),
                        card.tab.id, startPageTopPadding,
                    )
                }
            } else null,
            onClose = null,
        )
    }
}

@Composable
private fun OverviewTabCard(
    tab: BrowserTab,
    thumbnail: androidx.compose.ui.graphics.ImageBitmap?,
    favicon: androidx.compose.ui.graphics.ImageBitmap? = null,
    favorites: List<FavoriteItem> = emptyList(),
    isActive: Boolean,
    isDragged: Boolean,
    isPrivateGroup: Boolean,
    isDark: Boolean,
    aspectRatio: Float = 0.68f,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    hidePreviewProvider: () -> Boolean = { false },
    liftFraction: () -> Float = { 0f },
    startPagePreview: (@Composable () -> Unit)? = null,
    onPreviewPositioned: ((LayoutCoordinates) -> Unit)? = null,
    onClose: (() -> Unit)?,
) {
    val accentBlue = OverviewAccentBlue
    val cardSurface = if (isDark) Color(0xFF1F222A) else Color(0xFFFDFEFF)
    val artwork = LocalStartBackground.current.artwork
    val labelColor = if (isDark || artwork?.wantsLightText(isDark) == true) Color.White else Color(0xFF111318)

    Column(
        modifier = Modifier.fillMaxWidth().semantics { selected = if (isSelectionMode) isSelected else isActive },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        onPreviewPositioned?.invoke(coords)
                    }
                }
                .graphicsLayer {
                    alpha = if (hidePreviewProvider()) 0f else 1f
                    shape = OverviewCardShape
                    shadowElevation = 4.dp.toPx() + 8.dp.toPx() * liftFraction()
                }
                .clip(OverviewCardShape)
                .background(cardSurface)
                .border(
                    width = 0.75.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF1A2233).copy(alpha = 0.12f),
                    shape = OverviewCardShape,
                ),
        ) {
            if (thumbnail != null && !tab.isStartPage) {
                Image(
                    bitmap = thumbnail,
                    contentDescription = tab.title,
                    alignment = Alignment.TopCenter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (tab.isStartPage) {
                if (startPagePreview != null) {
                    startPagePreview()
                } else {
                    MiniStartPagePreview(isPrivate = isPrivateGroup, isDark = isDark, favorites = favorites)
                }
            } else {
                MiniWebPreviewFallback(tab = tab, isDark = isDark)
            }

            if (isSelected || isDragged) {
                Box(Modifier.matchParentSize().border(2.5.dp, accentBlue, OverviewCardShape))
            }

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accentBlue else Color.Black.copy(alpha = 0.35f))
                        .border(1.5.dp, Color.White.copy(alpha = if (isSelected) 0.95f else 0.75f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        TerraSymbolIcon(
                            symbol = LiquidKitSymbol.Check,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            } else {
                // Keep the visual close button tucked into the corner with a larger touch target.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(44.dp)
                        .then(
                            if (onClose != null) Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onClose,
                            ) else Modifier,
                        ),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    OverviewCloseButtonFace(isDark, Modifier.padding(top = 4.dp, end = 4.dp).size(23.dp))
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .heightIn(min = 16.dp),
        ) {
            if (favicon != null && !tab.isStartPage) {
                Image(favicon, null, Modifier.size(15.dp).clip(OverviewFaviconShape), contentScale = ContentScale.Fit)
            } else {
                val iconInk = labelColor.copy(alpha = 0.56f)
                if (tab.isStartPage) SafariCompassIcon(color = iconInk, modifier = Modifier.size(13.dp))
                else TerraSymbolIcon(LiquidKitSymbol.Globe, iconInk, Modifier.size(13.dp))
            }
            BasicText(
                text = tab.title.ifBlank { "起始页" },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = labelColor, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
        }
    }
}

@Composable
private fun MiniStartPagePreview(
    isPrivate: Boolean,
    isDark: Boolean,
    favorites: List<FavoriteItem> = emptyList(),
) {
    val surfaceBar = if (isDark || isPrivate) Color.White.copy(alpha = 0.08f) else Color.White
    val mutedInk = if (isPrivate || isDark) Color.White.copy(alpha = 0.45f) else Color(0xFF8E8E93)
    Box(Modifier.fillMaxSize()) {
        StartPageBackdrop(isPrivate || isDark, blurred = false, modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = if (favorites.isEmpty()) Arrangement.Center else Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (favorites.isEmpty()) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(surfaceBar),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isPrivate) {
                        SafariPrivateMaskIcon(color = mutedInk, modifier = Modifier.size(18.dp))
                    } else {
                        SafariCompassIcon(color = OverviewAccentBlue, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(22.dp)
                        .clip(MiniStartBarShape)
                        .background(surfaceBar),
                )
            } else {
                Spacer(Modifier.height(6.dp))
                favorites.take(8).chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        row.forEach { fav ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(MiniStartTileShape)
                                    .background(Color(fav.colorArgb)),
                            )
                        }
                        repeat(4 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(MiniStartBarShape)
                        .background(surfaceBar),
                )
            }
        }
    }
}

@Composable
private fun MiniWebPreviewFallback(tab: BrowserTab, isDark: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF191B22) else Color.White)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(MiniStartTileShape)
                .background(Color(tab.accentColorArgb).copy(alpha = 0.85f)),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicText(
                text = tab.host.ifBlank { tab.title },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(10.dp)
                .clip(MiniWebLineShape)
                .background(Color.Gray.copy(alpha = 0.25f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(MiniWebHeroShape)
                .background(Color(tab.accentColorArgb).copy(alpha = 0.14f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(8.dp)
                .clip(MiniWebLineShape)
                .background(Color.Gray.copy(alpha = 0.18f)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(8.dp)
                .clip(MiniWebLineShape)
                .background(Color.Gray.copy(alpha = 0.18f)),
        )
    }
}

internal fun recentlyClosedMenuItems(state: TerraBrowserState, afterActions: Boolean = false): List<LiquidKitMenuItem> {
    if (state.activeGroup.isPrivate || state.recentlyClosedTabs.isEmpty()) return emptyList()
    return state.recentlyClosedTabs.mapIndexed { index, (tab, _) ->
        LiquidKitMenuItem(
            key = "reopen:${tab.id}",
            title = tab.title.ifBlank { tab.host.ifBlank { tab.url } },
            subtitle = tab.host,
            symbol = LiquidKitSymbol.HistoryClock,
            startsSection = afterActions && index == 0,
        )
    }
}

/**
 * Dynamic Expanding Bottom Group Switcher Pill:
 * - Resting edge (private / default group): 2-item layout `[ 无痕浏览 | N个标签页 ]`
 * - Resting middle group: 3-item center layout `[ prev | (active) | next ]`
 * - Tapping active capsule opens group actions (`管理标签页组 / 选择标签页 / 标签页排列方式 / 拷贝链接 / 添加书签`)
 * - Dragging pill or swiping HorizontalPager: side [+] and [✓] smoothly shrink & fade out,
 *   while the center Liquid Glass pill expands to full width and slides the group track smoothly.
 */
@Composable
private fun DynamicBottomGroupBar(
    groups: List<TabGroup>,
    state: TerraBrowserState,
    @Suppress("UNUSED_PARAMETER") pool: TerraWebViewPool,
    pagerState: androidx.compose.foundation.pager.PagerState,
    isExpandedBar: Boolean,
    backdrop: Backdrop,
    controls: OverviewControlColors,
    ink: Color,
    @Suppress("UNUSED_PARAMETER") secondary: Color,
    accentBlue: Color,
    isDarkTheme: Boolean = liquidKitAppearance().dark,
    onScrubbingChange: (Boolean) -> Unit,
    onEnterSelectionMode: () -> Unit,
    addTabTrigger: Modifier,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (groups.isEmpty()) return

    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val triggerHaptic = rememberLiquidKitHaptics()
    val density = LocalDensity.current

    val pillInteractions = remember { MutableInteractionSource() }
    val isTabInteracting by pillInteractions.collectIsDraggedAsState()
    val isPagerDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var pageDragSettling by remember { mutableStateOf(false) }
    LaunchedEffect(isPagerDragged, pagerState.isScrollInProgress) {
        if (isPagerDragged) pageDragSettling = true
        else if (!pagerState.isScrollInProgress) pageDragSettling = false
    }
    val isSwitching = isExpandedBar || isTabInteracting || isPagerDragged ||
        (pageDragSettling && pagerState.isScrollInProgress)

    val count = groups.size.coerceAtLeast(1)
    val selectedPositionProvider = remember(pagerState, count) {
        {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (count - 1).toFloat())
        }
    }

    val activeGroup by remember(groups) {
        derivedStateOf { groups.getOrNull(pagerState.currentPage) ?: state.activeGroup }
    }
    val pagerSnapSpring = remember { LiquidKitSpring.swiftUI(0.33f, 0.94f).spec }
    val groupTabs = state.tabsInGroup(activeGroup.id)
    val webUrlCount = groupTabs.count { !it.isStartPage && it.url.isNotBlank() }

    val groupPillMenuItems = remember(activeGroup.id, groupTabs.size, webUrlCount, state.sortMode) {
        listOf(
            LiquidKitMenuItem("manage_groups", "管理标签页组", symbol = LiquidKitSymbol.Folder),
            LiquidKitMenuItem("select_tabs", "选择标签页", symbol = LiquidKitSymbol.CheckCircle),
            LiquidKitMenuItem(
                key = "sort_submenu",
                title = "标签页排列方式",
                symbol = LiquidKitSymbol.List,
                startsSection = true,
                children = listOf(
                    LiquidKitMenuItem("sort_title", "按标题排列标签页", checked = state.sortMode == TabSortMode.TITLE),
                    LiquidKitMenuItem("sort_site", "按网站排列标签页", checked = state.sortMode == TabSortMode.WEBSITE),
                ),
            ),
            LiquidKitMenuItem(
                key = "copy_links",
                title = "拷贝 $webUrlCount 个链接",
                symbol = LiquidKitSymbol.Link,
                startsSection = true,
                enabled = webUrlCount > 0,
            ),
            LiquidKitMenuItem(
                key = "bookmark_all",
                title = "为 $webUrlCount 个标签页添加书签",
                symbol = LiquidKitSymbol.Bookmark,
                enabled = webUrlCount > 0,
            ),
        )
    }

    val groupPillMenuState = rememberLiquidKitMenuState { picked ->
        when (picked.key) {
            "manage_groups" -> state.showManageGroupsSheet = true
            "select_tabs" -> onEnterSelectionMode()
            "sort_title" -> state.sortTabsInGroup(activeGroup.id, TabSortMode.TITLE)
            "sort_site" -> state.organizeTabsByWebsite(activeGroup.id)
            "copy_links" -> {
                val links = groupTabs.mapNotNull { it.url.takeIf { u -> u.isNotBlank() } }.joinToString("\n")
                if (links.isNotEmpty()) {
                    clipboard.setText(AnnotatedString(links))
                    state.showBanner("已拷贝 $webUrlCount 个链接")
                }
            }
            "bookmark_all" -> {
                val added = state.bookmarkAllTabsInGroup(activeGroup.id)
                state.showBanner(if (added > 0) "已将 $added 个标签页添加到书签" else "本组标签页已在书签中")
            }
        }
    }

    BackHandler(enabled = groupPillMenuState.expanded) { groupPillMenuState.dismiss() }

    var pillScrollJob by remember { mutableStateOf<Job?>(null) }
    val groupTitles = groups.map { state.groupTitle(it) }
    val textMeasurer = rememberTextMeasurer()
    val naturalWidths = remember(groupTitles, density, textMeasurer) {
        FloatArray(groupTitles.size) { index ->
            val textWidth = textMeasurer.measure(groupTitles[index], GroupLabelStyle, maxLines = 1).size.width
            textWidth + with(density) { 36.dp.toPx() }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp),
        contentAlignment = Alignment.Center,
    ) {
        val fullWidth = maxWidth
        val sideBtnWidth = 50.dp
        val gap = 10.dp
        val fullWidthPx = with(density) { fullWidth.toPx() }.coerceAtLeast(1f)
        val sideBtnWidthPx = with(density) { sideBtnWidth.toPx() }
        val gapPx = with(density) { gap.toPx() }
        val maxRestingW = (fullWidthPx - 2f * (sideBtnWidthPx + gapPx)).coerceAtLeast(1f)
        val restingPillWidthPx = (naturalWidths.take(2).sum() + with(density) { 8.dp.toPx() })
            .coerceIn(1f, maxRestingW)
        val expandedPillWidthPx = (restingPillWidthPx + 2f * (sideBtnWidthPx + gapPx)).coerceAtMost(fullWidthPx)
        val restingSideInset = (fullWidthPx - expandedPillWidthPx) * 0.5f
        val canExpandOnScrub = count > 2 && (expandedPillWidthPx - restingPillWidthPx) > with(density) { 6.dp.toPx() }

        val morphSpring = remember { LiquidKitSpring.swiftUI(0.32f, 0.84f) }
        val expandFractionState = animateFloatAsState(
            targetValue = if (canExpandOnScrub && isSwitching) 1f else 0f,
            animationSpec = morphSpring.spec,
            label = "GroupPillExpand",
        )

        val pillHeightPx = with(density) { 60.dp.roundToPx() }
        // Opaque muted tint because TabInkShader multiplies glyph alpha * ink.a inside the lens.
        val unselectedTabInk by animateColorAsState(
            targetValue = if (isDarkTheme) Color(0xFF9A9FA8) else Color(0xFF6E737D),
            animationSpec = tween(180),
            label = "UnselectedGroupTabInk",
        )

        // The end buttons travel past the growing track and return on release.
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(sideBtnWidth)
                .graphicsLayer {
                    val e = expandFractionState.value
                    alpha = (1f - e * e).coerceIn(0f, 1f)
                    translationX = lerp(restingSideInset, -sideBtnWidthPx - gapPx, e)
                }
                .background(controls.button, CircleShape)
                .border(0.6.dp, controls.trackOutline, CircleShape)
                .then(addTabTrigger),
            contentAlignment = Alignment.Center,
        ) {
            TerraSymbolIcon(symbol = LiquidKitSymbol.Add, tint = ink, modifier = Modifier.size(30.dp))
        }

        LiquidKitIconButton(
            onClick = { if (expandFractionState.value < 0.45f) onDone() },
            backdrop = backdrop,
            size = sideBtnWidth,
            surfaceColor = accentBlue,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .graphicsLayer {
                    val e = expandFractionState.value
                    alpha = (1f - e * e).coerceIn(0f, 1f)
                    translationX = lerp(-restingSideInset, sideBtnWidthPx + gapPx, e)
                },
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TerraSymbolIcon(
                    symbol = LiquidKitSymbol.Check,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp).graphicsLayer { scaleY = 1.25f },
                )
            }
        }

        val restingInnerWidthPx = (restingPillWidthPx - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)

        LiquidKitAnchoredMenuHost(
            state = groupPillMenuState,
            items = groupPillMenuItems,
            backdrop = backdrop,
            presentation = LiquidKitMenuPresentation.ButtonTransform,
            modifier = Modifier.layout { measurable, constraints ->
                val w = lerp(restingPillWidthPx, expandedPillWidthPx, expandFractionState.value)
                    .roundToInt()
                    .coerceAtLeast(1)
                val placeable = measurable.measure(
                    constraints.copy(minWidth = w, maxWidth = w, minHeight = pillHeightPx, maxHeight = pillHeightPx),
                )
                layout(w, pillHeightPx) {
                    placeable.placeRelative(0, 0)
                }
            },
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ClampedGroupPillBar(
                    groupTitles = groupTitles,
                    naturalWidthsPx = naturalWidths,
                    restingInnerWidthPx = restingInnerWidthPx,
                    pagerState = pagerState,
                    selectedPositionProvider = selectedPositionProvider,
                    backdrop = backdrop,
                    controls = controls,
                    ink = ink,
                    unselectedTabInk = unselectedTabInk,
                    isDarkTheme = isDarkTheme,
                    isSwitching = isSwitching,
                    expansion = { expandFractionState.value },
                    pillInteractions = pillInteractions,
                    isTabInteracting = isTabInteracting,
                    onScrubbingChange = { active ->
                        if (active) pillScrollJob?.cancel()
                        onScrubbingChange(active)
                    },
                    onAnimateToPage = { dest ->
                        val target = dest.coerceInSafe(0, count - 1)
                        pillScrollJob?.cancel()
                        pillScrollJob = scope.launch {
                            pagerState.animateScrollToPage(
                                page = target,
                                animationSpec = pagerSnapSpring,
                            )
                        }
                    },
                    onOpenMenu = {
                        if (groupPillMenuItems.isNotEmpty()) {
                            triggerHaptic(LiquidKitHaptic.SelectionTick)
                            groupPillMenuState.show()
                        }
                    },
                    onHoverTick = { triggerHaptic(LiquidKitHaptic.SelectionTick) },
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidKitMenuSource(groupPillMenuState, cornerRadius = sideBtnWidth / 2),
                )

                // Off-hit-area anchor trigger so MenuTrigger registers bounds for show()
                // without intercepting touches aimed at ClampedGroupPillBar.
                if (groupPillMenuItems.isNotEmpty() || groupPillMenuState.expanded) {
                    Spacer(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 2.dp)
                            .fillMaxWidth()
                            .height(1.dp)
                            .liquidKitMenuTrigger(
                                state = groupPillMenuState,
                                activation = LiquidKitMenuActivation.LongPress,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    backdrop: Backdrop,
    controls: OverviewControlColors,
    ink: Color,
    secondary: Color,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .background(controls.button, CircleShape)
                .border(0.6.dp, controls.trackOutline, CircleShape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TerraSymbolIcon(symbol = LiquidKitSymbol.Search, tint = secondary, modifier = Modifier.size(17.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = ink, fontSize = 14.sp),
                    cursorBrush = SolidColor(Color(0xFF0A84FF)),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            BasicText(
                                text = "搜索标签页",
                                style = TextStyle(color = secondary, fontSize = 14.sp),
                            )
                        }
                        inner()
                    },
                )
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(secondary.copy(alpha = 0.25f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onQueryChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        TerraSymbolIcon(symbol = LiquidKitSymbol.Close, tint = ink, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }

        LiquidKitIconButton(
            onClick = onDismiss,
            backdrop = backdrop,
            size = 46.dp,
            surfaceColor = controls.button,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TerraSymbolIcon(symbol = LiquidKitSymbol.Close, tint = ink, modifier = Modifier.size(17.dp))
            }
        }
    }
}

internal data class GroupPillLayout(
    val slotLefts: FloatArray,
    val slotWidths: FloatArray,
    val totalContentWidth: Float,
    val maxScroll: Float,
) {
    private fun center(index: Int) = slotLefts[index] + slotWidths[index] / 2f

    // The finger moves in pixels while the pager moves between label centers.
    fun positionAfterDrag(position: Float, fingerDelta: Float): Float {
        val last = slotWidths.lastIndex
        if (last <= 0) return 0f
        val start = position.coerceIn(0f, last.toFloat())
        val left = start.toInt()
        val distance = if (last == 1) fingerDelta else -fingerDelta
        val x = lerp(center(left), center((left + 1).coerceAtMost(last)), start - left) + distance
        if (x <= center(0)) return 0f
        for (i in 1..last) {
            val rightCenter = center(i)
            if (x <= rightCenter) {
                val leftCenter = center(i - 1)
                return i - 1 + (x - leftCenter) / (rightCenter - leftCenter)
            }
        }
        return last.toFloat()
    }
}

/** Own the pager's scroll mutation for the entire scrub, including reversals. */
private class GroupPillDragState(
    private val pager: PagerState,
    private val layout: () -> GroupPillLayout,
) : DraggableState {
    private fun pagerDelta(fingerDelta: Float): Float {
        val position = pager.currentPage + pager.currentPageOffsetFraction
        val target = layout().positionAfterDrag(position, fingerDelta)
        return (target - position) * (pager.layoutInfo.pageSize + pager.layoutInfo.pageSpacing)
    }

    override suspend fun drag(dragPriority: MutatePriority, block: suspend DragScope.() -> Unit) {
        pager.scroll(dragPriority) {
            val scroll = this
            block(object : DragScope {
                override fun dragBy(pixels: Float) { scroll.scrollBy(pagerDelta(pixels)) }
            })
        }
    }

    override fun dispatchRawDelta(delta: Float) { pager.dispatchRawDelta(pagerDelta(delta)) }
}

private fun indexInSlots(slotLefts: FloatArray, slotWidths: FloatArray, worldX: Float): Int {
    if (slotWidths.isEmpty()) return 0
    for (i in slotWidths.indices) {
        if (worldX < slotLefts[i] + slotWidths[i]) return i
    }
    return slotWidths.lastIndex
}

internal data class GroupPillSample(
    val scrollX: Float,
    val lensLeft: Float,
    val lensWidth: Float,
    val leftFadeFraction: Float,
    val rightFadeFraction: Float,
    val slotLefts: FloatArray,
    val slotWidths: FloatArray,
    val totalContentWidth: Float,
) {
    fun indexAt(worldX: Float): Int = indexInSlots(slotLefts, slotWidths, worldX)
}

internal fun computeGroupPillLayout(
    naturalWidthsPx: FloatArray,
    restingInnerWidthPx: Float,
    currentInnerWidthPx: Float,
    minCustomSlotWidthPx: Float,
): GroupPillLayout {
    val count = naturalWidthsPx.size
    if (count == 0) {
        return GroupPillLayout(FloatArray(0), FloatArray(0), 0f, 0f)
    }
    val restingW = restingInnerWidthPx.coerceAtLeast(1f)
    val currentW = currentInnerWidthPx.coerceAtLeast(1f)
    val widths = FloatArray(count)
    val lefts = FloatArray(count)

    when (count) {
        1 -> {
            widths[0] = currentW
            lefts[0] = 0f
            return GroupPillLayout(lefts, widths, currentW, 0f)
        }
        else -> {
            val w0 = naturalWidthsPx[0].coerceAtLeast(1f)
            val w1 = naturalWidthsPx[1].coerceAtLeast(1f)
            val r0 = (w0 / (w0 + w1)).coerceIn(0.42f, 0.56f)
            widths[0] = restingW * r0
            widths[1] = restingW - widths[0]
            for (i in 2 until count) {
                val maxWidth = (restingW * 0.54f).coerceAtLeast(1f)
                widths[i] = naturalWidthsPx[i].coerceIn(minOf(minCustomSlotWidthPx, maxWidth), maxWidth)
            }
            var cursor = 0f
            for (i in 0 until count) {
                lefts[i] = cursor
                cursor += widths[i]
            }
            val totalW = cursor
            val maxScroll = (totalW - currentW).coerceAtLeast(0f)
            return GroupPillLayout(lefts, widths, totalW, maxScroll)
        }
    }
}

internal fun sampleGroupPillPosition(
    layout: GroupPillLayout,
    position: Float,
    currentInnerWidthPx: Float,
    fadeRampPx: Float,
    twoColumnFraction: Float = if (position <= 1f) 1f else 0f,
): GroupPillSample {
    val count = layout.slotWidths.size
    if (count == 0) {
        return GroupPillSample(0f, 0f, 0f, 0f, 0f, FloatArray(0), FloatArray(0), 0f)
    }
    val viewW = currentInnerWidthPx.coerceAtLeast(1f)
    val clamped = position.coerceIn(0f, (count - 1).toFloat())
    val lo = floor(clamped).toInt().coerceIn(0, count - 1)
    val hi = ceil(clamped).toInt().coerceIn(0, count - 1)
    val t = clamped - lo

    val centerLo = layout.slotLefts[lo] + layout.slotWidths[lo] * 0.5f
    val centerHi = layout.slotLefts[hi] + layout.slotWidths[hi] * 0.5f
    val activeCenter = lerp(centerLo, centerHi, t)
    val activeWidth = lerp(layout.slotWidths[lo], layout.slotWidths[hi], t)
        .coerceIn(1f, viewW)

    val posTwoColMask = if (count >= 2) (1f - (clamped - 1f).coerceIn(0f, 1f)) else 0f
    val effectiveTwoCol = twoColumnFraction.coerceIn(0f, 1f) * posTwoColMask
    val centeredScrollX = activeCenter - viewW * 0.5f
    val scrollX = lerp(centeredScrollX, 0f, effectiveTwoCol)
    val lensCenter = activeCenter - scrollX
    val lensLeft = (lensCenter - activeWidth * 0.5f).coerceIn(0f, (viewW - activeWidth).coerceAtLeast(0f))

    val ramp = fadeRampPx.coerceAtLeast(1f)
    val leftOverflow = scrollX.coerceAtLeast(0f)
    val rightOverflow = ((layout.totalContentWidth - scrollX) - viewW).coerceAtLeast(0f) * (1f - effectiveTwoCol)
    val leftFade = (leftOverflow / ramp).coerceIn(0f, 1f)
    val rightFade = (rightOverflow / ramp).coerceIn(0f, 1f)

    return GroupPillSample(
        scrollX = scrollX,
        lensLeft = lensLeft,
        lensWidth = activeWidth,
        leftFadeFraction = leftFade,
        rightFadeFraction = rightFade,
        slotLefts = layout.slotLefts,
        slotWidths = layout.slotWidths,
        totalContentWidth = layout.totalContentWidth,
    )
}

@Composable
private fun ClampedGroupPillBar(
    groupTitles: List<String>,
    naturalWidthsPx: FloatArray,
    restingInnerWidthPx: Float,
    pagerState: PagerState,
    selectedPositionProvider: () -> Float,
    backdrop: Backdrop,
    controls: OverviewControlColors,
    ink: Color,
    unselectedTabInk: Color,
    isDarkTheme: Boolean,
    isSwitching: Boolean,
    expansion: () -> Float,
    pillInteractions: MutableInteractionSource,
    isTabInteracting: Boolean,
    onScrubbingChange: (Boolean) -> Unit,
    onAnimateToPage: (Int) -> Unit,
    onOpenMenu: () -> Unit,
    onHoverTick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = groupTitles.size.coerceAtLeast(1)
    val density = LocalDensity.current
    val minCustomSlotWidthPx = with(density) { 64.dp.toPx() }
    val fadeRampPx = with(density) { 26.dp.toPx() }
    val maxEdgeFadePx = with(density) { 22.dp.toPx() }
    val hInset = 4.dp
    val vInset = 1.dp
    val hInsetPx = with(density) { hInset.toPx() }
    val vInsetPx = with(density) { vInset.toPx() }

    val latestExpansion by rememberUpdatedState(expansion)
    val restAtLeadingPair by remember(pagerState) {
        derivedStateOf {
            latestExpansion() < 0.06f && pagerState.targetPage < 2 &&
                pagerState.currentPage + pagerState.currentPageOffsetFraction <= 1.001f
        }
    }
    val twoColSpring = remember { LiquidKitSpring.swiftUI(0.34f, 0.86f).spec }
    val twoColFractionState = animateFloatAsState(
        targetValue = if (count == 2 || (count > 2 && !isSwitching && restAtLeadingPair)) 1f else 0f,
        animationSpec = twoColSpring,
        label = "GroupPillTwoColMode",
    )

    val isPagerDragging by remember(pagerState) {
        derivedStateOf {
            pagerState.isScrollInProgress && abs(pagerState.currentPageOffsetFraction) > 0.008f
        }
    }
    val liftSpring = remember { LiquidKitSpring.swiftUI(0.28f, 0.82f).spec }
    val liftFraction by animateFloatAsState(
        targetValue = when {
            isTabInteracting -> 1f
            isPagerDragging -> 0.45f
            else -> 0f
        },
        animationSpec = liftSpring,
        label = "GroupPillCapsuleLift",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Spacer(Modifier.fillMaxSize().background(controls.track, CircleShape)
                .border(0.6.dp, controls.trackOutline, CircleShape))
            val pillWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val currentInnerWidthPx = (pillWidthPx - hInsetPx * 2f).coerceAtLeast(1f)
            val layout = remember(naturalWidthsPx, restingInnerWidthPx, currentInnerWidthPx, minCustomSlotWidthPx) {
                computeGroupPillLayout(
                    naturalWidthsPx = naturalWidthsPx,
                    restingInnerWidthPx = restingInnerWidthPx,
                    currentInnerWidthPx = currentInnerWidthPx,
                    minCustomSlotWidthPx = minCustomSlotWidthPx,
                )
            }
            val latestLayout by rememberUpdatedState(layout)
            val sample by remember(layout, currentInnerWidthPx, selectedPositionProvider) {
                derivedStateOf {
                    sampleGroupPillPosition(
                        layout, selectedPositionProvider(), currentInnerWidthPx, fadeRampPx, twoColFractionState.value,
                    )
                }
            }
            val dragState = remember(pagerState) { GroupPillDragState(pagerState) { latestLayout } }
            val snapSpring = remember { LiquidKitSpring.swiftUI(0.33f, 0.94f).spec }
            var dragSession by remember { mutableIntStateOf(0) }
            val latestOpenMenu by rememberUpdatedState(onOpenMenu)
            val latestAnimateToPage by rememberUpdatedState(onAnimateToPage)
            val latestHoverTick by rememberUpdatedState(onHoverTick)
            val activateGroup: (Int) -> Unit = { index ->
                if (!pagerState.isScrollInProgress && index == pagerState.settledPage) {
                    latestOpenMenu()
                } else {
                    latestHoverTick()
                    latestAnimateToPage(index)
                }
            }
            val latestActivateGroup by rememberUpdatedState(activateGroup)
            val latestSample by rememberUpdatedState({ sample })
            LaunchedEffect(isTabInteracting, pagerState) {
                if (isTabInteracting) {
                    snapshotFlow { pagerState.currentPage }.drop(1).collect { latestHoverTick() }
                }
            }

            val lift = liftFraction.coerceIn(0f, 1f)
            val capsuleFillColor = lerpColor(controls.selection, Color.White, 0.08f * lift)

            val borderBrush = remember(isDarkTheme) {
                Brush.verticalGradient(
                    colors = if (isDarkTheme) {
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.16f),
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0x669799A2),
                            Color(0x77787A85),
                        )
                    },
                )
            }

            // Layer 1: Smooth sliding selection glass capsule
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Horizontal,
                        enabled = count > 1,
                        interactionSource = pillInteractions,
                        startDragImmediately = false,
                        onDragStarted = {
                            dragSession++
                            onScrubbingChange(true)
                        },
                        onDragStopped = { velocity ->
                            val session = dragSession
                            val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                            val projected = latestLayout.positionAfterDrag(position, velocity * 0.14f)
                            val target = (position + (projected - position).coerceIn(-0.45f, 0.45f))
                                .roundToInt().coerceIn(0, count - 1)
                            try {
                                pagerState.animateScrollToPage(target, animationSpec = snapSpring)
                            } finally {
                                if (session == dragSession) onScrubbingChange(false)
                            }
                        },
                    )
                    .pointerInput(pagerState, hInsetPx) {
                        detectTapGestures(
                            onLongPress = { latestOpenMenu() },
                            onTap = { tap ->
                                val hit = latestSample()
                                val worldX = tap.x - hInsetPx + hit.scrollX
                                if (worldX in 0f..hit.totalContentWidth) {
                                    latestActivateGroup(hit.indexAt(worldX))
                                }
                            },
                        )
                    },
            ) {
                val capsuleModifier = Modifier
                    .layout { measurable, constraints ->
                        val wPx = sample.lensWidth.roundToInt().coerceAtLeast(1)
                        val hPx = (constraints.maxHeight - (vInsetPx * 2f).roundToInt()).coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
                        val xPx = (hInsetPx + sample.lensLeft).roundToInt()
                        val yPx = vInsetPx.roundToInt()
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(xPx, yPx)
                        }
                    }
                    .graphicsLayer {
                        val lift = liftFraction
                        scaleX = lerp(1f, 1.045f, lift)
                        scaleY = lerp(1f, 1.08f, lift)
                    }
                    .clip(CircleShape)
                    .let { base ->
                        if (liftFraction > 0.03f) {
                            base.drawBackdrop(
                                backdrop = backdrop,
                                shape = { CircleShape },
                                effects = {
                                    vibrancy()
                                    blur(4.dp.toPx())
                                    lens(
                                        refractionHeight = 10.dp.toPx() * liftFraction,
                                        refractionAmount = 16.dp.toPx() * liftFraction,
                                        chromaticAberration = true,
                                    )
                                },
                            )
                        } else {
                            base
                        }
                    }
                    .background(capsuleFillColor, CircleShape)
                    .border(0.75.dp, borderBrush, CircleShape)

                Spacer(modifier = capsuleModifier)

                // Layer 2: Clamped group labels strip with dynamic edge fade on overflowing sides only
                val edgeFadeModifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hInset, vertical = vInset)
                    .clipToBounds()
                    .graphicsLayer {
                        compositingStrategy = if (
                            sample.leftFadeFraction > 0.01f || sample.rightFadeFraction > 0.01f
                        ) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        val lFade = sample.leftFadeFraction
                        val rFade = sample.rightFadeFraction
                        if ((lFade > 0.01f || rFade > 0.01f) && size.width > maxEdgeFadePx * 2f) {
                            val leftStop = ((maxEdgeFadePx * lFade) / size.width).coerceIn(0f, 0.25f)
                            val rightStop = ((maxEdgeFadePx * rFade) / size.width).coerceIn(0f, 0.25f)
                            val leftEdgeAlpha = 1f - lFade
                            val rightEdgeAlpha = 1f - rFade
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0f to Color.Black.copy(alpha = leftEdgeAlpha),
                                        maxOf(0.005f, leftStop) to Color.Black,
                                        minOf(0.995f, 1f - rightStop) to Color.Black,
                                        1f to Color.Black.copy(alpha = rightEdgeAlpha),
                                    ),
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    }

                Layout(
                    content = {
                        groupTitles.forEachIndexed { idx, title ->
                            Box(
                                modifier = Modifier
                                    .semantics {
                                        role = Role.Tab
                                        selected = pagerState.currentPage == idx
                                        onClick { latestActivateGroup(idx); true }
                                    }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = GroupLabelStyle,
                                    color = ColorProducer {
                                        val dist = abs(idx - selectedPositionProvider()).coerceIn(0f, 1f)
                                        lerpColor(ink, unselectedTabInk, dist)
                                    },
                                )
                            }
                        }
                    },
                    modifier = edgeFadeModifier,
                ) { measurables, constraints ->
                    val stripW = constraints.maxWidth.coerceAtLeast(1)
                    val stripH = constraints.maxHeight.coerceAtLeast(1)
                    val itemCount = minOf(measurables.size, sample.slotWidths.size)
                    val placeables = Array(itemCount) { i ->
                        val slotW = sample.slotWidths[i].roundToInt().coerceAtLeast(1)
                        measurables[i].measure(Constraints.fixed(slotW, stripH))
                    }
                    layout(stripW, stripH) {
                        val scrollShift = sample.scrollX.roundToInt()
                        for (i in 0 until itemCount) {
                            val x = sample.slotLefts[i].roundToInt() - scrollShift
                            placeables[i].place(x, 0)
                        }
                    }
                }
            }
        }
    }
}
