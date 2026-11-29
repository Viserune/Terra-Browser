package com.terra.browser.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Rect as AndroidRect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Parcel
import android.os.SystemClock
import android.util.LruCache
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.terra.browser.downloads.TerraDownloads
import com.terra.browser.model.BrowserTab
import com.terra.browser.model.BrowserUrlUtils
import com.terra.browser.model.SiteDarkMode
import com.terra.browser.reader.ReaderArticle
import com.terra.browser.state.TerraBrowserState
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

data class TabSnapshotMeta(
    val capturedTopInsetPx: Float?,
    val topEdgeColorArgb: Int,
    val bottomEdgeColorArgb: Int,
    val fromPixelCopy: Boolean,
)

data class PixelCopyCaptureSpec(
    val window: Window,
    val activeTabId: String,
    val cropTopPx: Int,
    val cropBottomPx: Int,
    val canPixelCopy: Boolean,
)

class TerraWebViewPool(
    private val context: Context,
    private val state: TerraBrowserState,
) {
    private data class PoolEntry(
        val webView: TerraWebView,
        var loadedUrl: String = "",
        var lastCommittedBaseUrl: String = "",
        var lastDesktopMode: Boolean = false,
        var lastZoom: Int = 100,
        var zoomOrigin: String? = null,
        var zoomScript: ScriptHandler? = null,
        var lastDarkCss: Boolean = false,
        var lastBottomSafeInsetDp: Int = 0,
        var lastUsedAt: Long = System.currentTimeMillis(),
        var currentLoadFinished: Boolean = true,
        var documentGeneration: Long = 0L,
        var documentVisible: Boolean = false,
        var lastHistoryIndex: Int = -1,
        var requestedHistoryIndex: Int? = null,
    ) {
        var visualStateGeneration by mutableStateOf<Long?>(null)
    }

    private val entries = LinkedHashMap<String, PoolEntry>()
    private val savedStateCache = HashMap<String, ByteArray>()
    private val lastSnapshotAtMs = HashMap<String, Long>()
    private val thumbnailUrls = HashMap<String, String>()
    private val snapshotMetaMap = HashMap<String, TabSnapshotMeta>()
    private val historyFrames = object : LruCache<HistoryPage, HistoryFrame>(16 * 1024 * 1024) {
        override fun sizeOf(key: HistoryPage, value: HistoryFrame): Int = value.bitmap.allocationByteCount
    }
    private val pendingSnapshotRunnables = HashMap<String, Runnable>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val thumbsDir = File(context.cacheDir, "tab_thumbs").apply { mkdirs() }
    private val faviconsDir = File(context.cacheDir, "tab_favicons").apply { mkdirs() }
    private val statesDir = File(context.cacheDir, "tab_states").apply { mkdirs() }
    private val maxPoolSize = 8

    val downloads: TerraDownloads = TerraDownloads(context)
    private var readerScriptCache: String? = null
    private val viewportZoomScript by lazy(LazyThreadSafetyMode.NONE) {
        context.assets.open("viewport-zoom.js").bufferedReader().use { it.readText() }
    }
    private val supportsDocumentStart by lazy(LazyThreadSafetyMode.NONE) {
        WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
    }

    @Volatile
    var isTransitionActive: Boolean = false

    @Volatile
    var pixelCopySpecProvider: (() -> PixelCopyCaptureSpec?)? = null

    fun snapshotMeta(tabId: String): TabSnapshotMeta? = snapshotMetaMap[tabId]

    init {
        state.onTabReleased = ::releaseTab
        preloadCachedThumbnails()
    }

    private fun runIo(block: () -> Unit) {
        if (!ioExecutor.isShutdown) {
            runCatching { ioExecutor.execute(block) }
        }
    }

    private fun preloadCachedThumbnails() {
        val cachedUrls = state.tabs.associate { it.id to it.url }
        runIo {
            val loadedThumbs = mutableListOf<Triple<String, ImageBitmap, TabSnapshotMeta>>()
            val loadedIcons = mutableListOf<Pair<String, ImageBitmap>>()
            cachedUrls.keys.forEach { id ->
                val f = File(thumbsDir, "$id.jpg")
                if (f.exists()) {
                    runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()?.let { bmp ->
                        // Older cached JPEGs contain the page crop but no window inset.
                        // Recover both edge colors before publishing the image to the grid.
                        val meta = TabSnapshotMeta(null, sampleEdgeRowColor(bmp, true), sampleEdgeRowColor(bmp, false), false)
                        loadedThumbs.add(Triple(id, bmp.asImageBitmap(), meta))
                    }
                }
                val iconFile = File(faviconsDir, "$id.png")
                if (iconFile.exists()) {
                    runCatching { BitmapFactory.decodeFile(iconFile.absolutePath) }.getOrNull()?.let { bmp ->
                        loadedIcons.add(id to bmp.asImageBitmap())
                    }
                }
            }
            if (loadedThumbs.isNotEmpty() || loadedIcons.isNotEmpty()) {
                mainHandler.post {
                    val currentUrls = state.tabs.associate { it.id to it.url }
                    loadedThumbs.forEach { (id, img, meta) ->
                        if (currentUrls[id] == cachedUrls[id] && !state.thumbnails.containsKey(id)) {
                            snapshotMetaMap[id] = meta
                            state.thumbnails[id] = img
                        }
                    }
                    loadedIcons.forEach { (id, img) ->
                        if (currentUrls[id] == cachedUrls[id] && !state.favicons.containsKey(id)) {
                            state.favicons[id] = img
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun obtain(
        tab: BrowserTab,
        appDark: Boolean,
    ): TerraWebView {
        val existing = entries[tab.id]
        if (existing != null) {
            existing.lastUsedAt = System.currentTimeMillis()
            applyTabSettings(existing, tab, appDark)
            return existing.webView
        }

        evictIfNeeded(preserveTabId = tab.id)

        val wv = TerraWebView(context.applicationContext).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.allowFileAccess = false
            settings.userAgentString = mobileUserAgent(settings.userAgentString)
            CookieManager.getInstance().setAcceptCookie(true)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
        }
        if (supportsDocumentStart) {
            WebViewCompat.addDocumentStartJavaScript(wv, viewportZoomScript, setOf("*"))
        }

        val entry = PoolEntry(
            webView = wv,
            lastDesktopMode = tab.requestDesktopSite,
        )
        entries[tab.id] = entry

        wv.onViewportScrolled = { dy ->
            if (kotlin.math.abs(dy) > 4) {
                scheduleSnapshot(tab.id, delayMs = 450L)
            }
        }
        wv.onLongPressHit = { hit ->
            state.activeContextHit = hit
        }

        wv.setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                state.findMatchCount = numberOfMatches
                state.findMatchIndex = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
            }
        }
        wv.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            val currentTab = state.tabs.firstOrNull { it.id == tab.id }
            val isPrivate = state.tabGroups.firstOrNull { it.id == currentTab?.groupId }?.isPrivate == true
            val filename = downloads.enqueue(
                url = url,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeType = mimetype,
                isPrivate = isPrivate,
            )
            if (filename != null) {
                state.showBanner("已开始下载：$filename")
            } else {
                state.showBanner("无法下载此链接")
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (entry.currentLoadFinished && newProgress < 100) return
                if (newProgress >= 100) {
                    entry.currentLoadFinished = true
                    state.updateTab(tab.id) { current ->
                        current.copy(
                            progress = 1f,
                            isLoading = false,
                        )
                    }
                    return
                }
                val p = (newProgress / 100f).coerceIn(0.12f, 0.96f)
                state.updateTab(tab.id) { current ->
                    val monotonic = if (current.isLoading) maxOf(current.progress, p) else p
                    current.copy(
                        progress = monotonic,
                        isLoading = newProgress in 1..99,
                    )
                }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                val clean = title?.trim().orEmpty()
                if (clean.isNotEmpty()) {
                    state.updateTab(tab.id) { current ->
                        current.copy(title = clean)
                    }
                }
            }

            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                if (entries[tab.id] !== entry) return
                val src = icon ?: return
                val copy = runCatching {
                    src.copy(Bitmap.Config.ARGB_8888, false)
                }.getOrNull() ?: return
                val img = copy.asImageBitmap()
                state.favicons[tab.id] = img
                runIo {
                    runCatching {
                        val tmp = File(faviconsDir, "${tab.id}.tmp")
                        FileOutputStream(tmp).use { out ->
                            copy.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                        tmp.renameTo(File(faviconsDir, "${tab.id}.png"))
                    }
                }
            }
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                val host = request?.url?.host ?: return null
                val latestTab = state.tabs.firstOrNull { it.id == tab.id }
                if (latestTab?.contentBlockerEnabled == true && BrowserUrlUtils.isTrackerHost(host)) {
                    mainHandler.post { state.incrementBlockedTracker(tab.id, host) }
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        204,
                        "Blocked",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val target = request?.url?.toString() ?: return false
                if (request.isForMainFrame) {
                    preserveHistoryFrame(tab.id, entry)
                    val group = state.tabs.firstOrNull { it.id == tab.id }?.groupId ?: tab.groupId
                    preparePageZoom(entry, target, state.pageZoomFor(target, group))
                }
                return !(target.startsWith("http://") || target.startsWith("https://"))
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                val safeUrl = url?.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: return
                entry.loadedUrl = safeUrl
                val history = entry.webView.copyBackForwardList()
                val index = history.currentIndex
                if (index >= 0) {
                    val newBranch = entry.lastHistoryIndex >= 0 && index > entry.lastHistoryIndex &&
                        index != entry.requestedHistoryIndex && !isReload
                    for (key in historyFrames.snapshot().keys) {
                        if (key.tabId == tab.id && (key.index >= history.size ||
                                (newBranch && key.index >= index) || (key.index == index && key.url != safeUrl))) {
                            historyFrames.remove(key)
                        }
                    }
                    entry.lastHistoryIndex = index
                    entry.requestedHistoryIndex = null
                }
                if (entry.documentVisible) (view?.parent as? HistorySwipeLayout)?.onDocumentVisible(view)
                state.updateTab(tab.id) { current ->
                    current.copy(
                        url = safeUrl,
                        host = BrowserUrlUtils.displayHost(safeUrl),
                        title = view?.title?.takeIf { it.isNotBlank() } ?: current.title,
                        accentColorArgb = BrowserUrlUtils.accentColorForUrl(safeUrl),
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                    )
                }
                injectBottomSafeAreaCss(view, entry.lastBottomSafeInsetDp)
                saveTabState(tab.id)
                mainHandler.postDelayed({ captureSnapshot(tab.id) }, 300L)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val safeUrl = url ?: return
                (view?.parent as? HistorySwipeLayout)?.onDocumentStarted(view)
                entry.documentGeneration++
                entry.documentVisible = false
                entry.visualStateGeneration = null
                entry.currentLoadFinished = false
                val nextBase = safeUrl.substringBefore('#')
                val isNewPage = nextBase != entry.lastCommittedBaseUrl
                entry.loadedUrl = safeUrl
                entry.lastCommittedBaseUrl = nextBase
                val twv = view as? TerraWebView
                if (isNewPage) {
                    twv?.resetTopSafeOffset()
                } else {
                    twv?.resetTopSafeOffsetIfAtTop()
                }
                state.updateTab(tab.id) { current ->
                    current.copy(
                        url = safeUrl,
                        host = BrowserUrlUtils.displayHost(safeUrl),
                        accentColorArgb = BrowserUrlUtils.accentColorForUrl(safeUrl),
                        isLoading = true,
                        progress = 0.12f,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                    )
                }
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                if (entries[tab.id] !== entry) return
                entry.documentVisible = url != null && url.substringBefore('#') == view?.url?.substringBefore('#')
                if (entry.documentVisible) {
                    applyDocumentZoom(entry, tab.id, url.orEmpty())
                    entry.visualStateGeneration = entry.documentGeneration
                    (view?.parent as? HistorySwipeLayout)?.onDocumentVisible(view)
                }
                val twv = view as? TerraWebView
                twv?.resetTopSafeOffsetIfAtTop()
                if (!url.isNullOrBlank()) {
                    twv?.restoreReadingPosition(url, finished = false)
                }
                val latestTab = state.tabs.firstOrNull { it.id == tab.id }
                val shouldInjectDark = latestTab?.let { resolveDarkCss(it, appDark) } ?: false
                injectDarkModeCss(view, shouldInjectDark)
                entry.lastDarkCss = shouldInjectDark
                injectBottomSafeAreaCss(view, entry.lastBottomSafeInsetDp)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val safeUrl = url ?: return
                // Restored and error documents can finish without a separate commit callback.
                // The host still waits for Chromium's visual-state callback and a screen draw.
                if (safeUrl.substringBefore('#') == view?.url?.substringBefore('#')) {
                    if (!entry.documentVisible) applyDocumentZoom(entry, tab.id, safeUrl)
                    entry.visualStateGeneration = entry.documentGeneration
                }
                entry.currentLoadFinished = true
                entry.loadedUrl = safeUrl
                entry.lastCommittedBaseUrl = safeUrl.substringBefore('#')
                val twv = view as? TerraWebView
                twv?.resetTopSafeOffsetIfAtTop()
                twv?.restoreReadingPosition(safeUrl, finished = true)
                val latestTab = state.tabs.firstOrNull { it.id == tab.id }
                val finalTitle = view?.title?.takeIf { it.isNotBlank() }
                    ?: BrowserUrlUtils.displayHost(safeUrl).ifBlank { safeUrl }
                state.updateTab(tab.id) { current ->
                    current.copy(
                        url = safeUrl,
                        host = BrowserUrlUtils.displayHost(safeUrl),
                        title = finalTitle,
                        isLoading = false,
                        progress = 1f,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                    )
                }
                state.recordHistory(tab.id, finalTitle, safeUrl)
                val shouldInjectDark = latestTab?.let { resolveDarkCss(it, appDark) } ?: false
                injectDarkModeCss(view, shouldInjectDark)
                entry.lastDarkCss = shouldInjectDark
                injectBottomSafeAreaCss(view, entry.lastBottomSafeInsetDp)
                if (state.extendWebsiteTint) {
                    val generation = entry.documentGeneration
                    view?.evaluateJavascript(
                        """
                        (function(){
                          var m=document.querySelector('meta[name="theme-color"]');
                          if(m&&m.content){return m.content;}
                          var b=getComputedStyle(document.body||document.documentElement).backgroundColor;
                          if(b&&b!=='rgba(0, 0, 0, 0)'&&b!=='transparent'){return b;}
                          return getComputedStyle(document.documentElement).backgroundColor||'';
                        })();
                        """.trimIndent(),
                    ) { result ->
                        if (entries[tab.id] !== entry || entry.documentGeneration != generation || view.url != safeUrl) {
                            return@evaluateJavascript
                        }
                        val parsed = BrowserUrlUtils.parseCssColorArgb(result)
                        val resolved = if (parsed != null && shouldInjectDark) {
                            val r = ((parsed shr 16) and 0xFF).toInt()
                            val g = ((parsed shr 8) and 0xFF).toInt()
                            val b = (parsed and 0xFF).toInt()
                            if (r > 205 && g > 205 && b > 205) 0xFF141519L else parsed
                        } else {
                            parsed
                        }
                        state.updateTab(tab.id) { it.copy(themeColorArgb = resolved) }
                    }
                }
                saveTabState(tab.id)
                mainHandler.postDelayed({ captureSnapshot(tab.id) }, 250L)
                mainHandler.postDelayed({ captureSnapshot(tab.id) }, 1200L)
            }
        }

        applyTabSettings(entry, tab, appDark, skipLoadUrl = true)

        val restored = restoreTabState(tab.id, wv)
        val restoredUrl = wv.url.orEmpty()
        val matchesTarget = tab.url.isBlank() ||
            restoredUrl.equals(tab.url, ignoreCase = true) ||
            BrowserUrlUtils.displayHost(restoredUrl) == BrowserUrlUtils.displayHost(tab.url)

        if (restored && restoredUrl.isNotBlank() && matchesTarget) {
            entry.loadedUrl = restoredUrl
            entry.lastCommittedBaseUrl = restoredUrl.substringBefore('#')
            state.updateTab(tab.id) { current ->
                current.copy(
                    url = restoredUrl,
                    host = BrowserUrlUtils.displayHost(restoredUrl),
                    canGoBack = wv.canGoBack(),
                    canGoForward = wv.canGoForward(),
                )
            }
        } else if (tab.url.isNotBlank()) {
            entry.loadedUrl = tab.url
            wv.loadUrl(tab.url)
        }
        return wv
    }

    fun syncTab(tab: BrowserTab, appDark: Boolean) {
        val entry = entries[tab.id] ?: return
        applyTabSettings(entry, tab, appDark)
    }

    fun updateBottomSafeInset(tabId: String, insetDp: Int) {
        val safeDp = insetDp.coerceIn(0, 280)
        val entry = entries[tabId] ?: return
        if (entry.lastBottomSafeInsetDp == safeDp) return
        entry.lastBottomSafeInsetDp = safeDp
        injectBottomSafeAreaCss(entry.webView, safeDp)
    }

    private fun applyTabSettings(
        entry: PoolEntry,
        tab: BrowserTab,
        appDark: Boolean,
        skipLoadUrl: Boolean = false,
    ) {
        val wv = entry.webView
        if (preparePageZoom(entry, tab.url, tab.pageZoom) && entry.documentVisible) {
            applyDocumentZoom(entry, tab.id, tab.url, keepPosition = true)
        }
        if (entry.lastDesktopMode != tab.requestDesktopSite) {
            entry.lastDesktopMode = tab.requestDesktopSite
            wv.settings.userAgentString = if (tab.requestDesktopSite) {
                DESKTOP_USER_AGENT
            } else {
                mobileUserAgent(null)
            }
            if (!skipLoadUrl && tab.url.isNotBlank()) {
                wv.reload()
            }
        }
        val wantDarkCss = resolveDarkCss(tab, appDark)
        if (entry.lastDarkCss != wantDarkCss) {
            entry.lastDarkCss = wantDarkCss
            injectDarkModeCss(wv, wantDarkCss)
        }
        if (!skipLoadUrl && tab.url.isNotBlank() && entry.loadedUrl != tab.url && wv.url != tab.url) {
            preserveHistoryFrame(tab.id, entry)
            entry.loadedUrl = tab.url
            if (tab.url.substringBefore('#') != entry.lastCommittedBaseUrl) {
                entry.visualStateGeneration = null
                wv.resetTopSafeOffset()
            }
            wv.loadUrl(tab.url)
        }
    }

    private fun zoomOrigin(url: String): String? {
        val host = BrowserUrlUtils.websiteHost(url) ?: return null
        if ('*' in host) return null
        val address = runCatching { URL(url) }.getOrNull() ?: return null
        if (address.port !in -1..65535) return null
        val originHost = if (address.host.endsWith('.')) "$host." else host
        val port = if (address.port >= 0 && address.port != address.defaultPort) ":${address.port}" else ""
        return "${address.protocol}://$originHost$port"
    }

    private fun zoomCommand(percent: Int, keepPosition: Boolean = false) =
        "var setZoom = document[Symbol.for('com.terra.browser.viewportZoom')]; " +
            "if (typeof setZoom === 'function') setZoom($percent, $keepPosition);"

    private fun preparePageZoom(entry: PoolEntry, url: String, percent: Int): Boolean {
        if (percent == 100 && entry.lastZoom == 100) return false
        val scope = if (percent == 100) null else zoomOrigin(url)
        if (entry.lastZoom == percent && entry.zoomOrigin == scope) return false
        entry.zoomScript?.remove()
        entry.zoomOrigin = scope
        entry.lastZoom = percent
        entry.zoomScript = if (supportsDocumentStart && scope != null) {
            try {
                WebViewCompat.addDocumentStartJavaScript(entry.webView,
                    "(() => { if (window !== window.top) return; ${zoomCommand(percent)} })();", setOf(scope))
            } catch (_: IllegalArgumentException) {
                // Providers can reject nonstandard hostnames. The commit callback checks the live origin.
                null
            }
        } else null
        return true
    }

    private fun applyDocumentZoom(entry: PoolEntry, tabId: String, url: String, keepPosition: Boolean = false) {
        val tab = state.tabs.firstOrNull { it.id == tabId } ?: return
        val origin = zoomOrigin(url) ?: return
        val percent = state.pageZoomFor(url, tab.groupId)
        preparePageZoom(entry, url, percent)
        // The URL can change between the UI callback and JavaScript execution, including redirects.
        val install = if (supportsDocumentStart) "" else viewportZoomScript
        entry.webView.evaluateJavascript(
            "(() => { if (location.origin !== ${JSONObject.quote(origin)}) return; $install\n${zoomCommand(percent, keepPosition)} })();", null)
    }

    private fun resolveDarkCss(tab: BrowserTab, appDark: Boolean): Boolean = when (tab.adaptiveDarkMode) {
        SiteDarkMode.ON -> true
        SiteDarkMode.OFF -> false
        SiteDarkMode.AUTO -> appDark
    }

    private fun injectDarkModeCss(webView: WebView?, enable: Boolean) {
        webView ?: return
        val js = if (enable) {
            """
            (function(){
              var id='terra-adaptive-dark';
              if(!document.getElementById(id)){
                var s=document.createElement('style');
                s.id=id;
                s.textContent='html{filter:invert(0.91) hue-rotate(180deg) !important;background:#111 !important;}img,video,picture,canvas,svg,[style*="background-image"]{filter:invert(1) hue-rotate(180deg) !important;}';
                (document.head||document.documentElement).appendChild(s);
              }
            })();
            """.trimIndent()
        } else {
            """
            (function(){
              var s=document.getElementById('terra-adaptive-dark');
              if(s&&s.parentNode){s.parentNode.removeChild(s);}
            })();
            """.trimIndent()
        }
        webView.evaluateJavascript(js, null)
    }

    private fun injectBottomSafeAreaCss(webView: WebView?, insetDp: Int) {
        webView ?: return
        val safeCssPx = insetDp.coerceIn(0, 280)
        val js = """
            (function(){
              try{
                var px=$safeCssPx;
                var root=document.documentElement;
                if(!root)return;
                root.style.setProperty('--terra-safe-area-inset-bottom',px+'px');
                if(document.body && !root.dataset.terraOrigPbCaptured){
                  var bp=getComputedStyle(document.body).paddingBottom||'0px';
                  root.style.setProperty('--terra-orig-body-pb',bp);
                  root.dataset.terraOrigPbCaptured='1';
                }
                var sid='terra-safe-area-style';
                var st=document.getElementById(sid);
                if(!st){
                  st=document.createElement('style');
                  st.id=sid;
                  (document.head||root).appendChild(st);
                }
                st.textContent=px>0
                  ? 'html{scroll-padding-bottom:'+px+'px !important;}body{padding-bottom:calc(var(--terra-orig-body-pb,0px) + '+px+'px) !important;}'
                  : '';
                window.__terraSafeBottomPx=px;
                if(!window.__terraApplySafeBottom){
                  var skipTags={HTML:1,BODY:1,SCRIPT:1,STYLE:1,LINK:1,META:1,NOSCRIPT:1,BR:1,SPAN:1,B:1,I:1,STRONG:1,EM:1,SMALL:1,SVG:1,PATH:1,G:1,CIRCLE:1,RECT:1,LINE:1,OPTION:1};
                  var resetEl=function(el){
                    if(!el || !el.dataset || el.dataset.terraSafeLifted!=='1')return;
                    if(el.dataset.terraSafeMode==='pb'){
                      el.style.paddingBottom=el.dataset.terraOrigPb||'';
                    }else if(el.dataset.terraSafeMode==='mb'){
                      el.style.marginBottom=el.dataset.terraOrigMb||'';
                    }else if(el.dataset.terraSafeMode==='bot'){
                      el.style.bottom=el.dataset.terraOrigBot||'';
                    }
                    delete el.dataset.terraSafeLifted;
                    delete el.dataset.terraSafeMode;
                    delete el.dataset.terraAppliedPx;
                  };
                  var hasLiftedAncestor=function(el){
                    var p=el.parentElement;
                    while(p && p!==document.body && p!==document.documentElement){
                      if(p.dataset && p.dataset.terraSafeLifted==='1')return true;
                      p=p.parentElement;
                    }
                    return false;
                  };
                  var liftNode=function(el, cs, r, safePx, vh, vw){
                    if(hasLiftedAncestor(el))return;
                    var flushSheet=(r.width>=vw*0.88 && r.bottom>=vh-8 && (parseFloat(cs.borderBottomLeftRadius)||0)<=6);
                    if(!el.dataset.terraSafeOrigSaved){
                      el.dataset.terraOrigPb=el.style.paddingBottom||'';
                      el.dataset.terraOrigMb=el.style.marginBottom||'';
                      el.dataset.terraOrigBot=el.style.bottom||'';
                      el.dataset.terraCompPb=cs.paddingBottom||'0px';
                      el.dataset.terraCompMb=cs.marginBottom||'0px';
                      el.dataset.terraCompBot=cs.bottom||'auto';
                      el.dataset.terraSafeOrigSaved='1';
                    }
                    el.dataset.terraSafeLifted='1';
                    el.dataset.terraAppliedPx=String(safePx);
                    if(flushSheet){
                      el.dataset.terraSafeMode='pb';
                      var basePb=parseFloat(el.dataset.terraCompPb)||0;
                      el.style.setProperty('padding-bottom',(basePb+safePx)+'px','important');
                    }else if(el.dataset.terraCompBot && el.dataset.terraCompBot!=='auto' && el.dataset.terraSafeMode!=='mb'){
                      el.dataset.terraSafeMode='bot';
                      var baseBot=parseFloat(el.dataset.terraCompBot)||0;
                      el.style.setProperty('bottom',(baseBot+safePx)+'px','important');
                    }else{
                      el.dataset.terraSafeMode='mb';
                      var baseMb=parseFloat(el.dataset.terraCompMb)||0;
                      el.style.setProperty('margin-bottom',(baseMb+safePx)+'px','important');
                    }
                  };
                  window.__terraApplySafeBottom=function(safePx){
                    var vh=window.innerHeight||0, vw=window.innerWidth||0;
                    if(vh<=0 || vw<=0)return;
                    var lifted=document.querySelectorAll('[data-terra-safe-lifted="1"]');
                    for(var k=0;k<lifted.length;k++){
                      if(safePx<=0 || Number(lifted[k].dataset.terraAppliedPx)!==safePx){resetEl(lifted[k]);}
                    }
                    if(safePx<=0 || !document.body)return;
                    var all=document.querySelectorAll('body > *, body > * > *');
                    var limit=Math.min(all.length,80);
                    for(var i=0;i<limit;i++){
                      var el=all[i];
                      if(skipTags[el.tagName])continue;
                      if(el.dataset && el.dataset.terraSafeLifted==='1')continue;
                      var cs=getComputedStyle(el);
                      if(cs.display==='none'||cs.visibility==='hidden'||parseFloat(cs.opacity)===0)continue;
                      if(cs.position!=='fixed' && cs.position!=='sticky')continue;
                      var r=el.getBoundingClientRect();
                      if(r.width<24 || r.height<20)continue;
                      if(r.height<vh*0.68 && r.bottom>=vh-28 && r.top>vh*0.18){
                        liftNode(el,cs,r,safePx,vh,vw);
                      }else if(r.height>=vh*0.68){
                        var kids=el.querySelectorAll(':scope > *');
                        var kidLimit=Math.min(kids.length,24);
                        for(var j=0;j<kidLimit;j++){
                          var kid=kids[j];
                          if(skipTags[kid.tagName])continue;
                          if(kid.dataset && kid.dataset.terraSafeLifted==='1')continue;
                          var kr=kid.getBoundingClientRect();
                          if(kr.height>=24 && kr.height<vh*0.65 && kr.bottom>=vh-28 && kr.top>vh*0.20){
                            var kcs=getComputedStyle(kid);
                            if(kcs.display!=='none'&&kcs.visibility!=='hidden'){
                              liftNode(kid,kcs,kr,safePx,vh,vw);
                            }
                          }
                        }
                      }
                    }
                  };
                  var resizeTimer=0;
                  var scheduleResize=function(){
                    if(resizeTimer)clearTimeout(resizeTimer);
                    resizeTimer=setTimeout(function(){
                      resizeTimer=0;
                      if(window.__terraApplySafeBottom){
                        window.__terraApplySafeBottom(window.__terraSafeBottomPx||0);
                      }
                    },250);
                  };
                  window.addEventListener('resize',scheduleResize,{passive:true});
                }
                if(window.__terraApplySafeBottom){
                  window.__terraApplySafeBottom(px);
                }
              }catch(e){}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    fun activeCachedIds(): Set<String> = entries.keys.toSet()

    fun currentTopSafeOffsetPx(tabId: String, fallbackPx: Float): Float {
        val wv = entries[tabId]?.webView ?: return fallbackPx
        if (!wv.hasInitializedTopOffset()) return if (wv.scrollY > 0) 0f else fallbackPx
        return if (wv.scrollY > 0) 0f else wv.currentTopSafeOffsetPx
    }

    internal fun visualStateGeneration(tabId: String, view: TerraWebView): Long? =
        entries[tabId]?.takeIf { it.webView === view }?.visualStateGeneration

    @Suppress("DEPRECATION") // WebView's provider knows the effective minimum for this document and viewport.
    internal fun atMinimumZoom(tabId: String): Boolean {
        val entry = entries[tabId] ?: return false
        return entry.visualStateGeneration != null && entry.webView.isShown && !entry.webView.canZoomOut()
    }

    internal fun checkOverviewPinch(tabId: String, reply: (Boolean?) -> Unit) {
        val entry = entries[tabId]
        if (entry == null || !atMinimumZoom(tabId)) {
            reply(false)
            return
        }
        val generation = entry.documentGeneration
        entry.webView.evaluateJavascript(
            "(() => { var check = document[Symbol.for('com.terra.browser.allowsOverviewPinch')]; " +
                "return typeof check === 'function' && check(); })()",
        ) { result ->
            if (entries[tabId] !== entry || generation != entry.documentGeneration) reply(false)
            else reply(when (result) { "true" -> true; "null" -> null; else -> false })
        }
    }

    fun captureSnapshotBeforeHide(tabId: String) {
        val entry = entries[tabId] ?: return
        val wv = entry.webView
        wv.rememberReadingPosition(wv.url ?: entry.loadedUrl)
        val currentUrl = wv.url.orEmpty().ifBlank { entry.loadedUrl }
        if (snapshotMetaMap[tabId]?.fromPixelCopy == true && thumbnailUrls[tabId] == currentUrl) {
            return
        }
        if (!wv.isAttachedToWindow || wv.visibility != View.VISIBLE || wv.width <= 0 || wv.height <= 0) {
            return
        }
        if (!capturePixelCopy(tabId, force = true)) {
            captureSnapshotSync(tabId, force = true)
        }
    }

    fun scheduleSnapshot(tabId: String, delayMs: Long = 650L) {
        pendingSnapshotRunnables.remove(tabId)?.let { mainHandler.removeCallbacks(it) }
        val task = Runnable {
            pendingSnapshotRunnables.remove(tabId)
            captureSnapshot(tabId)
        }
        pendingSnapshotRunnables[tabId] = task
        mainHandler.postDelayed(task, delayMs)
    }

    fun hasSnapshotOfCurrentPage(tabId: String): Boolean {
        val entry = entries[tabId] ?: return state.thumbnails.containsKey(tabId)
        val currentUrl = entry.webView.url.orEmpty().ifBlank { entry.loadedUrl }
        return state.thumbnails.containsKey(tabId) && thumbnailUrls[tabId] == currentUrl
    }

    fun hasFreshSnapshot(tabId: String, maxAgeMs: Long = 1500L): Boolean {
        if (!hasSnapshotOfCurrentPage(tabId)) return false
        if (entries[tabId] == null) return true
        val lastAt = lastSnapshotAtMs[tabId] ?: 0L
        return (System.currentTimeMillis() - lastAt) <= maxAgeMs
    }

    private fun hasFreshPixelCopy(tabId: String, maxAgeMs: Long): Boolean {
        return snapshotMetaMap[tabId]?.fromPixelCopy == true && hasFreshSnapshot(tabId, maxAgeMs)
    }

    fun ensureSnapshotForTransition(tabId: String, onReady: (() -> Unit)? = null) {
        if (hasFreshPixelCopy(tabId, maxAgeMs = 180L)) {
            onReady?.invoke()
            return
        }
        if (onReady == null) {
            if (!capturePixelCopy(tabId, force = true)) {
                captureSnapshotSync(tabId, force = true)
            }
            return
        }
        val fired = AtomicBoolean(false)
        val finish = {
            if (fired.compareAndSet(false, true)) {
                onReady()
            }
        }
        val timeoutTask = Runnable { finish() }
        mainHandler.postDelayed(timeoutTask, 45L)
        val started = capturePixelCopy(tabId, force = true) {
            mainHandler.removeCallbacks(timeoutTask)
            finish()
        }
        if (!started) {
            mainHandler.removeCallbacks(timeoutTask)
            captureSnapshotSync(tabId, force = true)
            finish()
        }
    }

    private fun sampleEdgeRowColor(bitmap: Bitmap, topRow: Boolean): Int {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return AndroidColor.WHITE
        val y = if (topRow) 2.coerceAtMost(h - 1) else (h - 3).coerceAtLeast(0)
        var sumR = 0
        var sumG = 0
        var sumB = 0
        val samples = 12
        for (i in 0 until samples) {
            val x = ((w - 1) * (i + 0.5f) / samples.toFloat()).toInt().coerceIn(0, w - 1)
            val px = bitmap.getPixel(x, y)
            sumR += AndroidColor.red(px)
            sumG += AndroidColor.green(px)
            sumB += AndroidColor.blue(px)
        }
        return AndroidColor.rgb(sumR / samples, sumG / samples, sumB / samples)
    }

    private fun commitCapturedBitmap(
        tabId: String,
        currentUrl: String,
        bitmap: Bitmap,
        meta: TabSnapshotMeta,
    ): ImageBitmap {
        val img = bitmap.asImageBitmap()
        if (state.tabs.any { it.id == tabId }) {
            state.thumbnails[tabId] = img
            thumbnailUrls[tabId] = currentUrl
            lastSnapshotAtMs[tabId] = System.currentTimeMillis()
            snapshotMetaMap[tabId] = meta
            val entry = entries[tabId]
            if (entry != null && entry.documentVisible) {
                val view = entry.webView
                val list = view.copyBackForwardList()
                if (list.currentIndex >= 0 && list.currentItem?.url == currentUrl) {
                    val top = if (meta.fromPixelCopy && meta.capturedTopInsetPx != null) {
                        val location = IntArray(2)
                        view.getLocationInWindow(location)
                        (meta.capturedTopInsetPx - location[1]).coerceAtLeast(0f)
                    } else 0f
                    val key = HistoryPage(tabId, list.currentIndex, currentUrl)
                    storeHistoryFrame(key, view, bitmap, top, meta.topEdgeColorArgb, meta.bottomEdgeColorArgb)
                }
            }
        }
        runIo {
            runCatching {
                val tmp = File(thumbsDir, "$tabId.tmp")
                FileOutputStream(tmp).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                tmp.renameTo(File(thumbsDir, "$tabId.jpg"))
            }
        }
        return img
    }

    fun capturePixelCopy(tabId: String, force: Boolean = false, onComplete: (() -> Unit)? = null): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val spec = pixelCopySpecProvider?.invoke() ?: return false
        if (!spec.canPixelCopy || spec.activeTabId != tabId) return false
        val entry = entries[tabId] ?: return false
        val wv = entry.webView
        val historyLayout = wv.parent as? HistorySwipeLayout
        if (historyLayout?.inTransition == true) return false
        val historyGeneration = historyLayout?.transitionGeneration
        if (!wv.isAttachedToWindow || wv.visibility != View.VISIBLE || wv.width <= 0 || wv.height <= 0) {
            return false
        }

        val loc = IntArray(2)
        wv.getLocationInWindow(loc)
        val decor = spec.window.decorView
        val winW = decor.width.coerceAtLeast(1)
        val winH = decor.height.coerceAtLeast(1)
        val wvLeft = loc[0].coerceIn(0, winW - 1)
        val wvTop = loc[1].coerceIn(0, winH - 1)
        val wvRight = (loc[0] + wv.width).coerceIn(wvLeft + 1, winW)
        val wvBottom = (loc[1] + wv.height).coerceIn(wvTop + 1, winH)
        val cropTop = maxOf(wvTop, spec.cropTopPx).coerceIn(0, winH - 2)
        val cropBottom = minOf(wvBottom, spec.cropBottomPx).coerceIn(cropTop + 1, winH)
        val srcW = (wvRight - wvLeft).coerceAtLeast(1)
        val srcH = (cropBottom - cropTop).coerceAtLeast(1)
        if (srcW < 64 || srcH < 64) return false

        val scale = minOf(1f, 540f / srcW.toFloat(), 1280f / srcH.toFloat()).coerceIn(0.2f, 1f)
        val bmpW = (srcW * scale).roundToInt().coerceAtLeast(1)
        val bmpH = (srcH * scale).roundToInt().coerceAtLeast(1)
        val destBmp = runCatching { Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888) }.getOrNull()
            ?: return false
        val currentUrl = wv.url.orEmpty().ifBlank { entry.loadedUrl }
        val generation = entry.documentGeneration
        val documentWasVisible = entry.documentVisible
        val srcRect = AndroidRect(wvLeft, cropTop, wvRight, cropBottom)

        val requested = runCatching {
            PixelCopy.request(
                spec.window,
                srcRect,
                destBmp,
                { result ->
                    val sameDocument = entries[tabId] === entry && entry.documentGeneration == generation &&
                        wv.url.orEmpty().ifBlank { entry.loadedUrl } == currentUrl
                    val visibleSpec = pixelCopySpecProvider?.invoke()
                    val stillOnScreen = visibleSpec?.canPixelCopy == true && visibleSpec.activeTabId == tabId &&
                        (wv.parent as? HistorySwipeLayout)?.inTransition != true &&
                        historyGeneration == (wv.parent as? HistorySwipeLayout)?.transitionGeneration
                    if (sameDocument && stillOnScreen && result == PixelCopy.SUCCESS &&
                        (documentWasVisible || !isBitmapUniformBlank(destBmp))
                    ) {
                        commitCapturedBitmap(
                            tabId = tabId,
                            currentUrl = currentUrl,
                            bitmap = destBmp,
                            meta = TabSnapshotMeta(
                                capturedTopInsetPx = cropTop.toFloat(),
                                topEdgeColorArgb = sampleEdgeRowColor(destBmp, topRow = true),
                                bottomEdgeColorArgb = sampleEdgeRowColor(destBmp, topRow = false),
                                fromPixelCopy = true,
                            ),
                        )
                    } else {
                        destBmp.recycle()
                        if (sameDocument && stillOnScreen && force && !state.thumbnails.containsKey(tabId)) {
                            captureSnapshotSync(tabId, force = true)
                        }
                    }
                    onComplete?.invoke()
                },
                mainHandler,
            )
            true
        }.getOrElse {
            destBmp.recycle()
            false
        }
        return requested
    }

    private fun renderViewport(wv: TerraWebView): Bitmap? {
        val w = wv.width
        val h = wv.height
        if (w <= 0 || h <= 0 || wv.contentHeight <= 0) return null
        val scale = minOf(1f, 440f / w.toFloat(), 880f / h.toFloat()).coerceIn(0.2f, 1f)
        val bmpW = (w * scale).roundToInt().coerceAtLeast(1)
        val bmpH = (h * scale).roundToInt().coerceAtLeast(1)
        return runCatching {
            Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888).also { bmp ->
                val canvas = Canvas(bmp)
                canvas.scale(scale, scale)
                canvas.translate(-wv.scrollX.toFloat(), -wv.scrollY.toFloat())
                wv.draw(canvas)
            }
        }.getOrNull()
    }

    fun captureSnapshotSync(tabId: String, force: Boolean = true): ImageBitmap? {
        val entry = entries[tabId] ?: return state.thumbnails[tabId]
        val wv = entry.webView
        if ((wv.parent as? HistorySwipeLayout)?.inTransition == true) return state.thumbnails[tabId]
        if (wv.visibility != View.VISIBLE || !wv.isAttachedToWindow) {
            return state.thumbnails[tabId]
        }
        val currentUrl = wv.url.orEmpty().ifBlank { entry.loadedUrl }
        val bitmap = renderViewport(wv) ?: return state.thumbnails[tabId]

        if (isBitmapUniformBlank(bitmap)) {
            bitmap.recycle()
            if (!force && wv.progress in 1..99) {
                scheduleSnapshot(tabId, delayMs = 600L)
            }
            return state.thumbnails[tabId]
        }

        val topColor = sampleEdgeRowColor(bitmap, topRow = true)
        val botColor = sampleEdgeRowColor(bitmap, topRow = false)
        return commitCapturedBitmap(
            tabId = tabId,
            currentUrl = currentUrl,
            bitmap = bitmap,
            meta = TabSnapshotMeta(
                capturedTopInsetPx = entry.webView.currentTopSafeOffsetPx,
                topEdgeColorArgb = topColor,
                bottomEdgeColorArgb = botColor,
                fromPixelCopy = false,
            ),
        )
    }

    fun captureSnapshot(tabId: String, @Suppress("UNUSED_PARAMETER") targetWidth: Int = 540, force: Boolean = false): ImageBitmap? {
        if (isTransitionActive && !force) {
            scheduleSnapshot(tabId, delayMs = 900L)
            return state.thumbnails[tabId]
        }
        val now = System.currentTimeMillis()
        val entry = entries[tabId] ?: return state.thumbnails[tabId]
        val currentUrl = entry.webView.url.orEmpty().ifBlank { entry.loadedUrl }
        if (!force && state.thumbnails.containsKey(tabId) && thumbnailUrls[tabId] == currentUrl) {
            val lastAt = lastSnapshotAtMs[tabId] ?: 0L
            if (now - lastAt < 3500L) {
                return state.thumbnails[tabId]
            }
        }
        if (capturePixelCopy(tabId, force = force)) {
            return state.thumbnails[tabId]
        }
        if (!force && snapshotMetaMap[tabId]?.fromPixelCopy == true && thumbnailUrls[tabId] == currentUrl) {
            return state.thumbnails[tabId]
        }
        return captureSnapshotSync(tabId, force = force)
    }

    private fun isBitmapUniformBlank(bitmap: Bitmap): Boolean {
        val background = bitmap.getPixel(0, 0)
        val row = IntArray(bitmap.width)
        for (y in 0 until bitmap.height step 4) {
            bitmap.getPixels(row, 0, row.size, 0, y, row.size, 1)
            if (!BrowserUrlUtils.isUniformBlankSample(row, background)) return false
        }
        return true
    }

    fun saveTabStateDeferred(tabId: String) {
        mainHandler.post {
            if (entries.containsKey(tabId)) {
                saveTabState(tabId)
            }
        }
    }

    fun saveTabState(tabId: String) {
        val entry = entries[tabId] ?: return
        entry.webView.rememberReadingPosition(entry.webView.url ?: entry.loadedUrl)
        val bundle = Bundle()
        entry.webView.saveState(bundle) ?: return
        val bytes = runCatching {
            val parcel = Parcel.obtain()
            try {
                bundle.writeToParcel(parcel, 0)
                parcel.marshall()
            } finally {
                parcel.recycle()
            }
        }.getOrNull() ?: return
        savedStateCache[tabId] = bytes
        runIo {
            runCatching {
                val tmp = File(statesDir, "$tabId.tmp")
                FileOutputStream(tmp).use { it.write(bytes) }
                tmp.renameTo(File(statesDir, "$tabId.bin"))
            }
        }
    }

    private fun restoreTabState(tabId: String, wv: TerraWebView): Boolean {
        val bytes = savedStateCache[tabId] ?: runCatching {
            val f = File(statesDir, "$tabId.bin")
            if (f.exists()) f.readBytes().also { savedStateCache[tabId] = it } else null
        }.getOrNull() ?: return false
        return runCatching {
            val parcel = Parcel.obtain()
            try {
                parcel.unmarshall(bytes, 0, bytes.size)
                parcel.setDataPosition(0)
                val bundle = Bundle.CREATOR.createFromParcel(parcel)
                bundle.classLoader = WebView::class.java.classLoader
                wv.restoreState(bundle) != null
            } finally {
                parcel.recycle()
            }
        }.getOrDefault(false)
    }

    fun saveAllActiveStatesAndSnapshots() {
        entries.keys.toList().forEach { id ->
            captureSnapshot(id)
            saveTabState(id)
        }
    }

    fun getBackForwardItems(tabId: String, forward: Boolean): List<Triple<Int, String, String>> {
        val wv = entries[tabId]?.webView ?: return emptyList()
        return runCatching {
            val list = wv.copyBackForwardList()
            val total = list.size
            val cur = list.currentIndex
            if (total <= 0 || cur !in 0 until total) return@runCatching emptyList()
            val result = mutableListOf<Triple<Int, String, String>>()
            if (!forward) {
                for (i in (cur - 1) downTo 0) {
                    val item = list.getItemAtIndex(i) ?: continue
                    val url = item.url.orEmpty()
                    val label = item.title?.takeIf { it.isNotBlank() }
                        ?: BrowserUrlUtils.displayHost(url).ifBlank { url }
                    result.add(Triple(i - cur, label, url))
                }
            } else {
                for (i in (cur + 1) until total) {
                    val item = list.getItemAtIndex(i) ?: continue
                    val url = item.url.orEmpty()
                    val label = item.title?.takeIf { it.isNotBlank() }
                        ?: BrowserUrlUtils.displayHost(url).ifBlank { url }
                    result.add(Triple(i - cur, label, url))
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun storeHistoryFrame(
        key: HistoryPage, view: TerraWebView, bitmap: Bitmap, top: Float, topColor: Int, bottomColor: Int,
    ) {
        historyFrames.put(key, HistoryFrame(
            bitmap = bitmap,
            topOffsetOverWidth = (top + view.translationY) / view.width.coerceAtLeast(1),
            topColor = topColor,
            bottomColor = bottomColor,
            scrollX = view.scrollX,
            scrollY = view.scrollY,
            viewportWidth = view.width,
            viewportHeight = view.height,
        ))
    }

    private fun preserveHistoryFrame(tabId: String, entry: PoolEntry) {
        val view = entry.webView
        if (!entry.documentVisible || !view.isAttachedToWindow || view.visibility != View.VISIBLE ||
            (view.parent as? HistorySwipeLayout)?.inTransition == true) return
        val list = view.copyBackForwardList()
        val url = list.currentItem?.url ?: return
        if (url != view.url) return
        val key = HistoryPage(tabId, list.currentIndex, url)
        val frame = historyFrames.get(key)
        if (frame == null || frame.scrollX != view.scrollX || frame.scrollY != view.scrollY ||
            frame.viewportWidth != view.width || frame.viewportHeight != view.height ||
            SystemClock.uptimeMillis() - frame.capturedAtMs > 250L) {
            val bitmap = renderViewport(view) ?: return
            if (frame != null && isBitmapUniformBlank(bitmap)) {
                bitmap.recycle()
                return
            }
            storeHistoryFrame(key, view, bitmap, 0f, sampleEdgeRowColor(bitmap, true), sampleEdgeRowColor(bitmap, false))
        }
    }

    internal fun prepareHistorySwipe(tabId: String, step: Int): HistorySwipe? {
        val entry = entries[tabId] ?: return null
        val list = entry.webView.copyBackForwardList()
        val from = list.currentIndex
        val to = from + step
        if (from < 0 || to !in 0 until list.size) return null
        val source = HistoryPage(tabId, from, list.currentItem?.url ?: return null)
        val item = list.getItemAtIndex(to) ?: return null
        val target = HistoryPage(tabId, to, item.url ?: return null)
        preserveHistoryFrame(tabId, entry)
        fun frameFor(page: HistoryPage) = historyFrames.get(page)?.takeIf {
            it.viewportWidth == entry.webView.width && it.viewportHeight == entry.webView.height
        }
        return HistorySwipe(
            from = source,
            to = target,
            title = item.title?.takeIf { it.isNotBlank() } ?: BrowserUrlUtils.displayHost(target.url),
            sourceFrame = frameFor(source),
            targetFrame = frameFor(target),
        )
    }

    internal fun commitHistorySwipe(swipe: HistorySwipe): Boolean {
        val view = entries[swipe.from.tabId]?.webView ?: return false
        val list = view.copyBackForwardList()
        if (list.currentIndex != swipe.from.index || list.currentItem?.url != swipe.from.url ||
            swipe.to.index !in 0 until list.size || list.getItemAtIndex(swipe.to.index)?.url != swipe.to.url) return false
        return goBackOrForward(swipe.from.tabId, swipe.step)
    }

    fun goBackOrForward(tabId: String, steps: Int): Boolean {
        val entry = entries[tabId] ?: return false
        val view = entry.webView
        if (steps == 0 || !view.canGoBackOrForward(steps)) return false
        preserveHistoryFrame(tabId, entry)
        entry.requestedHistoryIndex = view.copyBackForwardList().currentIndex + steps
        view.goBackOrForward(steps)
        return true
    }

    fun goBack(tabId: String): Boolean = goBackOrForward(tabId, -1)

    fun goForward(tabId: String): Boolean = goBackOrForward(tabId, 1)

    fun reload(tabId: String) {
        runCatching { entries[tabId]?.webView?.reload() }
    }

    fun stopLoading(tabId: String) {
        entries[tabId]?.currentLoadFinished = true
        runCatching { entries[tabId]?.webView?.stopLoading() }
        state.updateTab(tabId) { it.copy(isLoading = false, progress = 0f) }
    }

    fun findInPage(tabId: String, query: String) {
        val wv = entries[tabId]?.webView ?: return
        runCatching {
            if (query.isBlank()) {
                wv.clearMatches()
                state.findMatchCount = 0
                state.findMatchIndex = 0
            } else {
                wv.findAllAsync(query)
            }
        }
    }

    fun findNext(tabId: String, forward: Boolean) {
        runCatching { entries[tabId]?.webView?.findNext(forward) }
    }

    fun clearFind(tabId: String) {
        runCatching { entries[tabId]?.webView?.clearMatches() }
        state.findMatchCount = 0
        state.findMatchIndex = 0
    }

    fun extractReaderArticle(tabId: String, onResult: (ReaderArticle?) -> Unit) {
        val entry = entries[tabId]
        val tab = state.tabs.firstOrNull { it.id == tabId }
        if (entry == null || tab == null || tab.isStartPage) {
            onResult(null)
            return
        }
        val targetUrl = tab.url
        val fallbackTitle = tab.title.ifBlank { tab.host.ifBlank { targetUrl } }
        val script = readerScriptCache ?: runCatching {
            context.assets.open("reader-article.js").bufferedReader().use { it.readText() }
        }.getOrNull()?.also { readerScriptCache = it }
        if (script == null) {
            onResult(null)
            return
        }
        entry.webView.evaluateJavascript(script) { rawJson ->
            runIo {
                val parsed = ReaderArticle.parse(rawJson, fallbackTitle)
                mainHandler.post {
                    val latestTab = state.tabs.firstOrNull { it.id == tabId }
                    if (latestTab?.url == targetUrl) {
                        onResult(parsed)
                    } else {
                        onResult(null)
                    }
                }
            }
        }
    }

    private fun releaseTab(tabId: String, keepNavigation: Boolean) {
        historyFrames.snapshot().keys.filter { it.tabId == tabId }.forEach { historyFrames.remove(it) }
        if (keepNavigation) saveTabState(tabId)
        pendingSnapshotRunnables.remove(tabId)?.let { mainHandler.removeCallbacks(it) }
        lastSnapshotAtMs.remove(tabId)
        thumbnailUrls.remove(tabId)
        snapshotMetaMap.remove(tabId)
        val removed = entries.remove(tabId)
        if (removed != null) {
            (removed.webView.parent as? ViewGroup)?.removeView(removed.webView)
            removed.webView.destroy()
        }
        if (!keepNavigation) savedStateCache.remove(tabId)
        state.favicons.remove(tabId)
        runIo {
            runCatching { File(thumbsDir, "$tabId.jpg").delete() }
            runCatching { File(faviconsDir, "$tabId.png").delete() }
            if (!keepNavigation) runCatching { File(statesDir, "$tabId.bin").delete() }
        }
    }

    private fun evictFromMemory(tabId: String) {
        captureSnapshot(tabId)
        saveTabState(tabId)
        pendingSnapshotRunnables.remove(tabId)?.let { mainHandler.removeCallbacks(it) }
        val removed = entries.remove(tabId) ?: return
        (removed.webView.parent as? ViewGroup)?.removeView(removed.webView)
        removed.webView.destroy()
    }

    fun destroyAll() {
        state.onTabReleased = null
        pendingSnapshotRunnables.values.forEach { mainHandler.removeCallbacks(it) }
        pendingSnapshotRunnables.clear()
        mainHandler.removeCallbacksAndMessages(null)
        saveAllActiveStatesAndSnapshots()
        entries.values.forEach { entry ->
            (entry.webView.parent as? ViewGroup)?.removeView(entry.webView)
            entry.webView.destroy()
        }
        entries.clear()
        historyFrames.evictAll()
        ioExecutor.shutdown()
    }

    private fun evictIfNeeded(preserveTabId: String) {
        while (entries.size >= maxPoolSize) {
            val candidate = entries.entries
                .filter { it.key != preserveTabId && it.value.webView.parent == null }
                .minByOrNull { it.value.lastUsedAt }
                ?: entries.entries.firstOrNull { it.key != preserveTabId }
                ?: break
            evictFromMemory(candidate.key)
        }
    }

    private fun mobileUserAgent(base: String?): String {
        return base?.takeIf { it.isNotBlank() }
            ?: "Mozilla/5.0 (Linux; Android 15; Terra Browser) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"
    }
}
