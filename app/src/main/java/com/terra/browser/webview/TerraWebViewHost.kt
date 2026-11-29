package com.terra.browser.webview

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.terra.browser.model.BrowserTab
import kotlinx.coroutines.CancellationException

private const val MAX_ATTACHED_WEBVIEWS = 6

@Composable
fun TerraWebViewHost(
    tab: BrowserTab,
    pool: TerraWebViewPool,
    appDark: Boolean,
    topSafeInsetPx: Float,
    bottomSafeInsetDp: Int,
    pageScrollObserver: PageScrollObserver?,
    onTopInteraction: (topSafeOffsetPx: Float, pullRefreshPx: Float, isDragging: Boolean) -> Unit,
    onPullRefreshTrigger: () -> Unit,
    historyGesturesEnabled: Boolean,
    contentOffsetPx: () -> Float,
    pageBackground: Int,
    onBackWithoutHistory: () -> Unit,
    modifier: Modifier = Modifier,
    visualPullPxProvider: (() -> Float)? = null,
    onVisualFrameReady: ((tabId: String) -> Unit)? = null,
    isVisible: Boolean = true,
) {
    val latestOnVisualReady by rememberUpdatedState(onVisualFrameReady)
    val latestOnTopInteraction by rememberUpdatedState(onTopInteraction)
    val latestOnPullRefreshTrigger by rememberUpdatedState(onPullRefreshTrigger)
    val latestVisualPullPxProvider by rememberUpdatedState(visualPullPxProvider)
    var activeView by remember { mutableStateOf<TerraWebView?>(null) }
    val attachedOrder = remember { ArrayList<String>(MAX_ATTACHED_WEBVIEWS + 2) }
    val attachedViews = remember { HashMap<String, TerraWebView>() }
    var historyLayout by remember { mutableStateOf<HistorySwipeLayout?>(null) }
    val latestContentOffset by rememberUpdatedState(contentOffsetPx)
    LaunchedEffect(historyLayout) {
        val layout = historyLayout ?: return@LaunchedEffect
        snapshotFlow { latestContentOffset() }.collect(layout::setContentOffset)
    }

    PredictiveBackHandler(enabled = android.os.Build.VERSION.SDK_INT >= 34 && historyGesturesEnabled &&
        (tab.canGoBack || tab.canGoForward)) { events ->
        val layout = historyLayout
        var started = false
        var sawEdge = false
        try {
            events.collect { event ->
                if (!sawEdge && (event.swipeEdge == BackEventCompat.EDGE_LEFT || event.swipeEdge == BackEventCompat.EDGE_RIGHT)) {
                    sawEdge = true
                    started = layout?.beginSystem(event.swipeEdge == BackEventCompat.EDGE_LEFT) == true
                }
                if (started) layout?.moveSystem(event.touchX, event.progress)
            }
            if (started) {
                layout?.endSystem(completed = true)
            } else if (!sawEdge && layout?.inTransition != true && !pool.goBack(tab.id)) {
                onBackWithoutHistory()
            }
        } catch (cancel: CancellationException) {
            if (started) layout?.endSystem(completed = false)
            throw cancel
        }
    }

    LaunchedEffect(tab.id, tab.url, tab.requestDesktopSite, tab.pageZoom, tab.adaptiveDarkMode, appDark) {
        pool.syncTab(tab, appDark)
    }

    LaunchedEffect(tab.id, bottomSafeInsetDp) {
        pool.updateBottomSafeInset(tab.id, bottomSafeInsetDp)
    }

    DisposableEffect(Unit) {
        onDispose {
            pool.saveAllActiveStatesAndSnapshots()
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            HistorySwipeLayout(ctx, pool).apply {
                clipChildren = false
                clipToPadding = false
                setContentOffset(latestContentOffset())
                historyLayout = this
            }
        },
        update = { container ->
            val target = pool.obtain(tab, appDark)
            target.pageScrollGesture.observer = if (isVisible) pageScrollObserver else null
            activeView = target

            target.onTopInteraction = { safePx, pullPx, dragging ->
                latestOnTopInteraction(safePx, pullPx, dragging)
            }
            target.onPullRefreshTrigger = { latestOnPullRefreshTrigger() }
            target.externalVisualPullPxProvider = { latestVisualPullPxProvider?.invoke() ?: 0f }
            target.topSafeInsetPx = topSafeInsetPx
            container.bind(tab.id, target, isVisible && historyGesturesEnabled, tab.canGoBack, tab.canGoForward, pageBackground)

            if (target.parent !== container) {
                (target.parent as? ViewGroup)?.removeView(target)
                container.addView(
                    target,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
            attachedViews[tab.id] = target
            attachedOrder.remove(tab.id)
            attachedOrder.add(tab.id)

            // Hide and pause inactive cached WebViews WITHOUT detaching them from the persistent container,
            // preserving Chromium's compositor layer & exact layout across rapid tab switches.
            val cachedIds = pool.activeCachedIds()
            val toDetachIds = mutableListOf<String>()
            attachedViews.forEach { (id, wv) ->
                if (id !in cachedIds) {
                    toDetachIds.add(id)
                } else if (id != tab.id) {
                    wv.pageScrollGesture.observer = null
                    if (wv.visibility == View.VISIBLE) {
                        pool.captureSnapshotBeforeHide(id)
                        pool.saveTabStateDeferred(id)
                    }
                    if (wv.visibility != View.INVISIBLE) {
                        wv.visibility = View.INVISIBLE
                        wv.onPause()
                    }
                }
            }
            toDetachIds.forEach { staleId ->
                attachedOrder.remove(staleId)
                attachedViews.remove(staleId)?.let { wv ->
                    if (wv.parent === container) container.removeView(wv)
                }
            }
            while (attachedOrder.size > MAX_ATTACHED_WEBVIEWS) {
                val oldestId = attachedOrder.firstOrNull { it != tab.id } ?: break
                attachedOrder.remove(oldestId)
                attachedViews.remove(oldestId)?.let { wv ->
                    if (wv.parent === container) container.removeView(wv)
                }
            }

            if (isVisible) {
                target.onResume()
                if (target.visibility != View.VISIBLE) {
                    target.visibility = View.VISIBLE
                }
                if (container.childCount > 1 && container.getChildAt(container.childCount - 1) !== target) {
                    target.bringToFront()
                }
            } else {
                if (target.visibility == View.VISIBLE) {
                    pool.captureSnapshotBeforeHide(tab.id)
                    target.visibility = View.INVISIBLE
                    target.onPause()
                }
            }

        },
    )

    val view = activeView
    if (isVisible && view != null && onVisualFrameReady != null) {
        val generation = pool.visualStateGeneration(tab.id, view)
        if (generation != null) {
            DisposableEffect(view, tab.id, generation) {
                val cancel = view.afterVisualFrame {
                    if (view.isShown && pool.visualStateGeneration(tab.id, view) == generation) {
                        latestOnVisualReady?.invoke(tab.id)
                    }
                }
                onDispose { cancel() }
            }
        }
    }
}
