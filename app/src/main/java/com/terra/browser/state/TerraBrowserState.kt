package com.terra.browser.state

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import com.terra.browser.model.AutoCloseTabsMode
import com.terra.browser.model.BookmarkItem
import com.terra.browser.model.BrowserTab
import com.terra.browser.model.BrowserUrlUtils
import com.terra.browser.model.ContextHitInfo
import com.terra.browser.model.DarkModePreference
import com.terra.browser.model.FavoriteItem
import com.terra.browser.model.HistoryEntry
import com.terra.browser.model.LibraryTab
import com.terra.browser.model.OpenLinkMode
import com.terra.browser.model.PageMenuItemConfig
import com.terra.browser.model.ReadingListItem
import com.terra.browser.model.SearchEngine
import com.terra.browser.model.SiteDarkMode
import com.terra.browser.model.TabBarMode
import com.terra.browser.model.TabGroup
import com.terra.browser.model.TabSortMode
import com.terra.browser.reader.ReaderArticle
import com.terra.browser.reader.ReaderStyle
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

internal data class StartPagePosition(val index: Int, val offset: Int)

data class ClosedTab(val tab: BrowserTab, val indexInGroup: Int)

@Stable
class TerraBrowserState(
    private val prefs: SharedPreferences? = null,
) {
    val tabGroups = mutableStateListOf<TabGroup>()
    val tabs = mutableStateListOf<BrowserTab>()
    val recentlyClosedTabs = mutableStateListOf<ClosedTab>()
    internal var onTabReleased: ((tabId: String, keepNavigation: Boolean) -> Unit)? = null
    val favorites = mutableStateListOf<FavoriteItem>()
    val bookmarks = mutableStateListOf<BookmarkItem>()
    val readingList = mutableStateListOf<ReadingListItem>()
    val history = mutableStateListOf<HistoryEntry>()
    val recentSearches = mutableStateListOf<String>()
    val pageMenuItems = mutableStateListOf<PageMenuItemConfig>()
    val customSearchEngines = mutableStateListOf<SearchEngine>()

    val activeTabIdByGroup = mutableStateMapOf<String, String>()
    internal val startPagePositions = mutableStateMapOf<String, StartPagePosition>()
    val thumbnails = mutableStateMapOf<String, ImageBitmap>()
    val favicons = mutableStateMapOf<String, ImageBitmap>()
    val blockedDomainCounts = mutableStateMapOf<String, Int>()
    private val siteZooms = mutableMapOf<String, Int>()
    private val privateSiteZooms = mutableMapOf<String, Int>()
    var pageZoomControlTabId by mutableStateOf<String?>(null)

    var activeGroupId by mutableStateOf("main")
    var searchEngine by mutableStateOf(SearchEngine.BING)
    val allSearchEngines: List<SearchEngine>
        get() = SearchEngine.builtIn + customSearchEngines
    var isOverviewOpen by mutableStateOf(false)
    var isAddressEditing by mutableStateOf(false)
    var addressDraft by mutableStateOf("")
    var isToolbarMinimized by mutableStateOf(false)
    var isToolbarHidden by mutableStateOf(false)

    var findInPageVisible by mutableStateOf(false)
    var findQuery by mutableStateOf("")
    var findMatchIndex by mutableIntStateOf(0)
    var findMatchCount by mutableIntStateOf(0)

    var sortMode by mutableStateOf(TabSortMode.MANUAL)
    var overviewSearchQuery by mutableStateOf("")
    var isOverviewSearchActive by mutableStateOf(false)

    var glassOpacity by mutableFloatStateOf(0.72f)
    var darkModePreference by mutableStateOf(DarkModePreference.SYSTEM)
    var totalTrackersBlocked by mutableIntStateOf(0)

    var tabBarMode by mutableStateOf(TabBarMode.BOTTOM)
    var extendWebsiteTint by mutableStateOf(true)
    var showRecentSearches by mutableStateOf(true)
    var blockPopups by mutableStateOf(true)
    var preventCrossSiteTracking by mutableStateOf(true)
    var warnInsecureConnection by mutableStateOf(false)
    var openLinkMode by mutableStateOf(OpenLinkMode.NEW_TAB)
    var autoCloseTabsMode by mutableStateOf(AutoCloseTabsMode.MANUAL)

    var showLibrarySheet by mutableStateOf(false)
    var libraryInitialTab by mutableStateOf(LibraryTab.BOOKMARKS)
    var showShareSheet by mutableStateOf(false)
    var showCustomizeMenuSheet by mutableStateOf(false)
    var showNewGroupAlert by mutableStateOf(false)
    var showZoomSheet by mutableStateOf(false)
    var showPrivacyReportSheet by mutableStateOf(false)
    var showSettingsSheet by mutableStateOf(false)
    var showManageGroupsSheet by mutableStateOf(false)
    var activeContextHit by mutableStateOf<ContextHitInfo?>(null)
    var showAllFavorites by mutableStateOf(false)
    var statusBannerMessage by mutableStateOf<String?>(null)

    var isTabletSidebarOpen by mutableStateOf(false)
    var showTabletTabBar by mutableStateOf(true)

    var newGroupDraft by mutableStateOf("")
    var onBackDismissChromeMenu: (() -> Boolean)? = null

    var activeReaderTabId by mutableStateOf<String?>(null)
    var activeReaderArticle by mutableStateOf<ReaderArticle?>(null)
    var readerStyle by mutableStateOf(ReaderStyle())

    fun closeReader() {
        activeReaderTabId = null
        activeReaderArticle = null
    }

    private val persistExecutor = if (prefs != null) Executors.newSingleThreadExecutor() else null
    private val persistHandler = if (prefs != null) runCatching { Handler(Looper.getMainLooper()) }.getOrNull() else null
    private val pendingPersistRunnable = Runnable { serializeAndApplyAsync() }
    private val writeLock = Any()
    private var writeGeneration = 0L

    private fun buildStateJsonObject(): JSONObject {
        val snapshotGroups = tabGroups.toList()
        val snapshotTabs = tabs.toList()
        val snapshotActiveMap = activeTabIdByGroup.toMap()
        val snapshotBlocked = blockedDomainCounts.toMap()
        val snapshotFavorites = favorites.toList()
        val snapshotBookmarks = bookmarks.toList()
        val snapshotReading = readingList.toList()
        val snapshotHistory = history.take(50)
        val snapshotSearches = recentSearches.toList()
        val snapshotMenuItems = pageMenuItems.toList()
        val snapshotCustomEngines = customSearchEngines.toList()
        val root = JSONObject()
        root.put("activeGroupId", activeGroupId)
        root.put("searchEngineId", searchEngine.id)
        root.put("searchEngine", searchEngine.id)
        root.put("glassOpacity", glassOpacity.toDouble())
        root.put("darkModePreference", darkModePreference.name)
        root.put("totalTrackersBlocked", totalTrackersBlocked)
        root.put("tabBarMode", tabBarMode.name)
        root.put("extendWebsiteTint", extendWebsiteTint)
        root.put("showRecentSearches", showRecentSearches)
        root.put("blockPopups", blockPopups)
        root.put("preventCrossSiteTracking", preventCrossSiteTracking)
        root.put("warnInsecureConnection", warnInsecureConnection)
        root.put("openLinkMode", openLinkMode.name)
        root.put("autoCloseTabsMode", autoCloseTabsMode.name)
        root.put("showTabletTabBar", showTabletTabBar)
        root.put("sitePageZooms", JSONObject(siteZooms.toMap()))

        val activeMapJson = JSONObject()
        snapshotActiveMap.forEach { (k, v) -> activeMapJson.put(k, v) }
        root.put("activeTabIdByGroup", activeMapJson)

        val blockedJson = JSONObject()
        snapshotBlocked.forEach { (k, v) -> blockedJson.put(k, v) }
        root.put("blockedDomainCounts", blockedJson)

        root.put("tabGroups", JSONArray().apply {
            snapshotGroups.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("isPrivate", g.isPrivate)
                    put("isDefault", g.isDefault)
                    put("accentColorArgb", g.accentColorArgb)
                })
            }
        })

        root.put("tabs", JSONArray().apply { snapshotTabs.forEach { put(it.toJson()) } })
        root.put("recentlyClosedTabs", JSONArray().apply {
            recentlyClosedTabs.forEach { closed ->
                put(closed.tab.toJson().put("indexInGroup", closed.indexInGroup))
            }
        })

        root.put("favorites", JSONArray().apply {
            snapshotFavorites.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("title", f.title)
                    put("url", f.url)
                    put("shortGlyph", f.shortGlyph)
                    put("colorArgb", f.colorArgb)
                })
            }
        })

        root.put("bookmarks", JSONArray().apply {
            snapshotBookmarks.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("url", b.url)
                    put("folder", b.folder)
                })
            }
        })

        root.put("readingList", JSONArray().apply {
            snapshotReading.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("url", r.url)
                    put("excerpt", r.excerpt)
                    put("isRead", r.isRead)
                })
            }
        })

        root.put("history", JSONArray().apply {
            snapshotHistory.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("url", h.url)
                    put("visitedAt", h.visitedAt)
                })
            }
        })

        root.put("recentSearches", JSONArray().apply {
            snapshotSearches.forEach { put(it) }
        })

        root.put("pageMenuItems", JSONArray().apply {
            snapshotMenuItems.forEachIndexed { idx, cfg ->
                put(JSONObject().apply {
                    put("id", cfg.id)
                    put("enabled", cfg.enabled)
                    put("order", idx)
                })
            }
        })
        root.put("customSearchEngines", JSONArray().apply {
            snapshotCustomEngines.forEach { engine ->
                put(JSONObject().apply {
                    put("id", engine.id)
                    put("label", engine.label)
                    put("queryTemplate", engine.queryTemplate)
                })
            }
        })
        return root
    }

    private fun serializeAndApplyAsync() {
        val targetPrefs = prefs ?: return
        val exec = persistExecutor ?: return
        val root = runCatching { buildStateJsonObject() }.getOrNull() ?: return
        val generation = synchronized(writeLock) { ++writeGeneration }
        runCatching {
            exec.execute {
                runCatching {
                    val json = root.toString()
                    synchronized(writeLock) {
                        if (generation == writeGeneration) targetPrefs.edit().putString(PREF_KEY, json).apply()
                    }
                }
            }
        }
    }

    init {
        if (!restore()) {
            seedDefaults()
        }
        ensureGroupActiveTabs()
    }

    val activeGroup: TabGroup
        get() = tabGroups.firstOrNull { it.id == activeGroupId }
            ?: tabGroups.firstOrNull { it.isDefault }
            ?: tabGroups.firstOrNull()
            ?: TabGroup(id = "main", name = "标签页", isPrivate = false, isDefault = true).also {
                tabGroups.add(it)
            }

    val activeTab: BrowserTab
        get() {
            val gId = activeGroup.id
            val tabId = activeTabIdByGroup[gId]
            return tabs.firstOrNull { it.id == tabId && it.groupId == gId }
                ?: tabs.firstOrNull { it.groupId == gId }
                ?: createTab(groupId = gId, url = "", select = true)
        }

    fun tabsInGroup(groupId: String, includeSearchFilter: Boolean = false): List<BrowserTab> {
        val groupTabs = tabs.filter { it.groupId == groupId }
        val filtered = if (includeSearchFilter && overviewSearchQuery.isNotBlank()) {
            val q = overviewSearchQuery.trim().lowercase(Locale.ROOT)
            groupTabs.filter {
                it.title.lowercase(Locale.ROOT).contains(q) ||
                    it.host.lowercase(Locale.ROOT).contains(q) ||
                    it.url.lowercase(Locale.ROOT).contains(q)
            }
        } else {
            groupTabs
        }
        return filtered.sortedByDescending { it.isPinned }
    }

    fun pinnedTabsInGroup(groupId: String, includeSearchFilter: Boolean = false): List<BrowserTab> =
        tabsInGroup(groupId, includeSearchFilter).filter { it.isPinned }

    fun regularTabsInGroup(groupId: String, includeSearchFilter: Boolean = false): List<BrowserTab> =
        tabsInGroup(groupId, includeSearchFilter).filter { !it.isPinned }

    fun groupTitle(group: TabGroup): String {
        val count = tabs.count { it.groupId == group.id }
        return if (group.isDefault) "$count 个标签页" else group.name
    }

    fun selectGroup(groupId: String) {
        if (tabGroups.none { it.id == groupId }) return
        closeReader()
        activeGroupId = groupId
        ensureGroupActiveTabs()
        persist()
    }

    fun selectTab(tabId: String) {
        val tab = tabs.firstOrNull { it.id == tabId } ?: return
        if (activeReaderTabId != null && activeReaderTabId != tabId) {
            closeReader()
        }
        activeGroupId = tab.groupId
        activeTabIdByGroup[tab.groupId] = tab.id
        updateTab(tab.id) { it.copy(lastActiveAt = System.currentTimeMillis()) }
        isToolbarMinimized = false
        isToolbarHidden = false
        persist()
    }

    fun createTab(
        groupId: String = activeGroup.id,
        url: String = "",
        title: String? = null,
        select: Boolean = true,
        insertAfterActive: Boolean = false,
    ): BrowserTab {
        val normalized = if (url.isBlank()) "" else BrowserUrlUtils.normalizeInputToUrl(url, searchEngine)
        val host = BrowserUrlUtils.displayHost(normalized)
        val newTab = BrowserTab(
            id = "tab_${UUID.randomUUID().toString().take(8)}",
            groupId = groupId,
            url = normalized,
            title = title ?: if (normalized.isBlank()) "起始页" else host.ifBlank { normalized },
            host = host,
            accentColorArgb = BrowserUrlUtils.accentColorForUrl(normalized),
            pageZoom = pageZoomFor(normalized, groupId),
        )
        if (insertAfterActive) {
            val activeId = activeTabIdByGroup[groupId]
            val idx = tabs.indexOfFirst { it.id == activeId }
            if (idx >= 0) tabs.add(idx + 1, newTab) else tabs.add(newTab)
        } else {
            tabs.add(newTab)
        }
        if (select) {
            activeGroupId = groupId
            activeTabIdByGroup[groupId] = newTab.id
            isToolbarMinimized = false
            isToolbarHidden = false
        }
        persist()
        return newTab
    }

    private fun removeGroupTabs(groupId: String, removed: List<BrowserTab>, keepRecent: Boolean = true) {
        if (removed.isEmpty()) return
        val ids = removed.mapTo(HashSet()) { it.id }
        if (activeReaderTabId in ids) closeReader()
        val canRestore = keepRecent && tabGroups.any { it.id == groupId && !it.isPrivate }
        val groupTabs = tabs.filter { it.groupId == groupId }
        groupTabs.forEachIndexed { index, tab ->
            if (tab.id in ids) {
                val keepNavigation = canRestore && !tab.isStartPage
                if (keepNavigation) recentlyClosedTabs.add(0, ClosedTab(tab, index))
                onTabReleased?.invoke(tab.id, keepNavigation)
                startPagePositions.remove(tab.id)
                thumbnails.remove(tab.id)
                favicons.remove(tab.id)
            }
        }
        tabs.removeAll { it.id in ids }
        if (zoomsForGroup(groupId) === privateSiteZooms &&
            tabs.none { !it.isStartPage && zoomsForGroup(it.groupId) === privateSiteZooms }) privateSiteZooms.clear()
        while (recentlyClosedTabs.size > MAX_CLOSED_TABS) {
            onTabReleased?.invoke(recentlyClosedTabs.removeAt(recentlyClosedTabs.lastIndex).tab.id, false)
        }
    }

    fun closeTab(tabId: String) {
        val closing = tabs.firstOrNull { it.id == tabId } ?: return
        val groupId = closing.groupId
        val groupTabs = tabs.filter { it.groupId == groupId }
        val index = groupTabs.indexOf(closing)
        removeGroupTabs(groupId, listOf(closing))
        if (groupTabs.size == 1) {
            val fresh = createTab(groupId = groupId, select = groupId == activeGroupId)
            activeTabIdByGroup[groupId] = fresh.id
        } else if (activeTabIdByGroup[groupId] == tabId) {
            activeTabIdByGroup[groupId] = groupTabs[if (index > 0) index - 1 else 1].id
        }
        persist()
    }

    fun closeAllTabsInGroup(groupId: String = activeGroup.id) {
        removeGroupTabs(groupId, tabs.filter { it.groupId == groupId })
        val fresh = createTab(groupId = groupId, select = groupId == activeGroupId)
        activeTabIdByGroup[groupId] = fresh.id
        persist()
    }

    fun closeOtherTabsInGroup(keepTabId: String) {
        val keeper = tabs.firstOrNull { it.id == keepTabId } ?: return
        removeGroupTabs(keeper.groupId, tabs.filter { it.groupId == keeper.groupId && it.id != keepTabId })
        activeTabIdByGroup[keeper.groupId] = keepTabId
        persist()
    }

    fun reopenClosedTab(tabId: String): BrowserTab? {
        if (activeGroup.isPrivate) return null
        val closed = recentlyClosedTabs.firstOrNull { it.tab.id == tabId } ?: return null
        val groupId = closed.tab.groupId
        if (tabGroups.none { it.id == groupId && !it.isPrivate }) return null
        recentlyClosedTabs.remove(closed)
        val groupTabs = tabs.filter { it.groupId == groupId }
        val soleTab = groupTabs.singleOrNull()
        val insertAt = when {
            soleTab != null && soleTab.isStartPage && !soleTab.isPinned -> {
                val index = tabs.indexOf(soleTab)
                removeGroupTabs(groupId, listOf(soleTab), keepRecent = false)
                index
            }
            closed.indexInGroup in groupTabs.indices -> tabs.indexOf(groupTabs[closed.indexInGroup])
            groupTabs.isNotEmpty() -> tabs.indexOf(groupTabs.last()) + 1
            else -> tabs.size
        }
        val tab = closed.tab.copy(pageZoom = pageZoomFor(closed.tab.url, groupId),
            isLoading = false, progress = 0f, canGoBack = false, canGoForward = false)
        tabs.add(insertAt, tab)
        selectTab(tab.id)
        isOverviewSearchActive = false
        overviewSearchQuery = ""
        isOverviewOpen = false
        return tab
    }

    private fun forgetClosedTabs(groupId: String? = null) {
        val forgotten = recentlyClosedTabs.filter { groupId == null || it.tab.groupId == groupId }
        recentlyClosedTabs.removeAll(forgotten.toSet())
        forgotten.forEach { onTabReleased?.invoke(it.tab.id, false) }
    }

    fun renameTabGroup(groupId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val idx = tabGroups.indexOfFirst { it.id == groupId }
        if (idx >= 0 && !tabGroups[idx].isPrivate && !tabGroups[idx].isDefault) {
            tabGroups[idx] = tabGroups[idx].copy(name = clean)
            persist()
        }
    }

    fun organizeTabsByWebsite(groupId: String = activeGroup.id) {
        sortTabsInGroup(groupId, TabSortMode.WEBSITE)
        showBanner("已按网站整理标签页")
    }

    fun bookmarkAllTabsInGroup(groupId: String = activeGroup.id): Int {
        val existingUrls = bookmarks.map { it.url }.toMutableSet()
        val groupName = tabGroups.firstOrNull { it.id == groupId }?.name ?: "标签页"
        var added = 0
        tabs.filter { it.groupId == groupId && !it.isStartPage && it.url.isNotBlank() }.forEach { tab ->
            if (existingUrls.add(tab.url)) {
                bookmarks.add(
                    0,
                    BookmarkItem(
                        id = "bm_${UUID.randomUUID().toString().take(8)}",
                        title = tab.title.ifBlank { tab.host.ifBlank { tab.url } },
                        url = tab.url,
                        folder = groupName,
                    ),
                )
                added++
            }
        }
        if (added > 0) {
            persist()
            showBanner("已为 $added 个标签页添加书签")
        } else {
            showBanner("当前标签页均已在书签中")
        }
        return added
    }

    /**
     * Switches to adjacent tab in current group (`delta = +1` next, `-1` previous).
     * Swiping past the last tab (`delta > 0` at end) spawns a fresh Start Page tab like iOS Safari.
     */
    fun switchAdjacentTab(delta: Int): BrowserTab {
        val groupTabs = swipeTabs
        if (groupTabs.isEmpty()) return createTab(groupId = activeGroup.id, url = "", select = true)
        val currentIdx = groupTabs.indexOfFirst { it.id == activeTab.id }.coerceAtLeast(0)
        val targetIdx = currentIdx + delta
        return when {
            targetIdx > groupTabs.lastIndex -> {
                if (activeTab.isStartPage) {
                    activeTab
                } else {
                    createTab(groupId = activeGroup.id, url = "", select = true)
                }
            }
            targetIdx < 0 -> groupTabs.first()
            else -> {
                val target = groupTabs[targetIdx]
                selectTab(target.id)
                target
            }
        }
    }

    private val swipeTabs by derivedStateOf { tabsInGroup(activeGroup.id) }

    fun peekAdjacentTab(delta: Int): BrowserTab? {
        val groupTabs = swipeTabs
        val currentIdx = groupTabs.indexOfFirst { it.id == activeTab.id }
        return if (currentIdx >= 0) groupTabs.getOrNull(currentIdx + delta) else null
    }

    fun navigateActiveTab(rawInput: String) {
        val targetUrl = BrowserUrlUtils.normalizeInputToUrl(rawInput, searchEngine)
        if (targetUrl.isBlank()) return
        closeReader()
        val trimmed = rawInput.trim()
        if (!activeGroup.isPrivate && trimmed.isNotEmpty() && !trimmed.contains("://")) {
            recentSearches.removeAll { it.equals(trimmed, ignoreCase = true) }
            recentSearches.add(0, trimmed)
            while (recentSearches.size > 12) {
                recentSearches.removeAt(recentSearches.lastIndex)
            }
        }
        val tab = activeTab
        updateTab(tab.id) {
            it.copy(
                url = targetUrl,
                host = BrowserUrlUtils.displayHost(targetUrl),
                title = BrowserUrlUtils.displayHost(targetUrl).ifBlank { targetUrl },
                accentColorArgb = BrowserUrlUtils.accentColorForUrl(targetUrl),
                isLoading = true,
                progress = 0.12f,
                lastActiveAt = System.currentTimeMillis(),
            )
        }
        isAddressEditing = false
        isOverviewOpen = false
        isToolbarMinimized = false
        isToolbarHidden = false
        persist()
    }

    fun navigateToStartPage() {
        closeReader()
        val tab = activeTab
        thumbnails.remove(tab.id)
        updateTab(tab.id) {
            it.copy(
                url = "",
                title = "起始页",
                host = "",
                themeColorArgb = null,
                isLoading = false,
                progress = 0f,
                canGoBack = false,
                canGoForward = false,
            )
        }
        persist()
    }

    fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        val old = tabs[idx]
        val next = transform(old)
        if (old.url != next.url || old.groupId != next.groupId) {
            tabs[idx] = next.copy(pageZoom = pageZoomFor(next.url, next.groupId))
        } else if (next.pageZoom != old.pageZoom) {
            val percent = next.pageZoom.coerceIn(50, 300)
            tabs[idx] = next.copy(pageZoom = percent)
            val host = BrowserUrlUtils.websiteHost(next.url) ?: return
            val zooms = zoomsForGroup(next.groupId)
            if (percent == 100) zooms.remove(host) else zooms[host] = percent
            for (i in tabs.indices) {
                val tab = tabs[i]
                if (i != idx && tab.pageZoom != percent && zoomsForGroup(tab.groupId) === zooms &&
                    BrowserUrlUtils.websiteHost(tab.url) == host) {
                    tabs[i] = tab.copy(pageZoom = percent)
                }
            }
        } else {
            tabs[idx] = next
        }
    }

    private fun zoomsForGroup(groupId: String) =
        if (tabGroups.any { it.id == groupId && it.isPrivate }) privateSiteZooms else siteZooms

    internal fun pageZoomFor(url: String, groupId: String): Int =
        BrowserUrlUtils.websiteHost(url)?.let { zoomsForGroup(groupId)[it] } ?: 100

    fun changePageZoom(tabId: String, percent: Int) {
        updateTab(tabId) { it.copy(pageZoom = percent) }
        persist()
    }

    fun incrementBlockedTracker(tabId: String, host: String = "") {
        updateTab(tabId) { it.copy(blockedTrackers = it.blockedTrackers + 1) }
        totalTrackersBlocked += 1
        val cleanHost = host.trim().lowercase(Locale.ROOT)
        if (cleanHost.isNotEmpty()) {
            blockedDomainCounts[cleanHost] = (blockedDomainCounts[cleanHost] ?: 0) + 1
        }
    }

    fun togglePinTab(tabId: String) {
        val index = tabs.indexOfFirst { it.id == tabId }
        if (index < 0) return
        val tab = tabs[index]
        val updated = tab.copy(isPinned = !tab.isPinned)
        val lastPin = if (updated.isPinned) tabs.indexOfLast { it.groupId == tab.groupId && it.isPinned } else -1
        if (lastPin > index) {
            tabs.removeAt(index)
            tabs.add(lastPin, updated)
        } else {
            tabs[index] = updated
        }
        persist()
    }

    fun moveTabToGroup(tabId: String, targetGroupId: String) {
        if (tabGroups.none { it.id == targetGroupId }) return
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        val oldGroupId = tabs[idx].groupId
        if (oldGroupId == targetGroupId) return
        updateTab(tabId) { it.copy(groupId = targetGroupId, isPinned = false) }
        activeTabIdByGroup[targetGroupId] = tabId
        ensureGroupActiveTabs()
        persist()
    }

    fun reorderTabsInGroup(groupId: String, fromId: String, toId: String) {
        if (fromId == toId) return
        val fromIdx = tabs.indexOfFirst { it.id == fromId && it.groupId == groupId }
        val toIdx = tabs.indexOfFirst { it.id == toId && it.groupId == groupId }
        if (fromIdx < 0 || toIdx < 0) return
        val item = tabs.removeAt(fromIdx)
        tabs.add(toIdx, item)
        sortMode = TabSortMode.MANUAL
        persist()
    }

    fun sortTabsInGroup(groupId: String, mode: TabSortMode) {
        sortMode = mode
        if (mode == TabSortMode.MANUAL) return
        val groupTabs = tabs.filter { it.groupId == groupId }
        val sorted = when (mode) {
            TabSortMode.TITLE -> groupTabs.sortedWith(
                compareByDescending<BrowserTab> { it.isPinned }.thenBy { it.title.lowercase(Locale.ROOT) },
            )
            TabSortMode.WEBSITE -> groupTabs.sortedWith(
                compareByDescending<BrowserTab> { it.isPinned }
                    .thenBy { it.host.ifBlank { "zzz" } }
                    .thenBy { it.title.lowercase(Locale.ROOT) },
            )
            TabSortMode.MANUAL -> groupTabs
        }
        val indices = tabs.indices.filter { tabs[it].groupId == groupId }
        indices.forEachIndexed { pos, masterIdx ->
            tabs[masterIdx] = sorted[pos]
        }
        persist()
    }

    fun createTabGroup(name: String): TabGroup {
        val clean = name.trim().ifBlank { "标签页组 ${tabGroups.size}" }
        val palette = listOf(0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFBF5AF2, 0xFFFF375F)
        val group = TabGroup(
            id = "grp_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            isPrivate = false,
            isDefault = false,
            accentColorArgb = palette[tabGroups.size % palette.size],
        )
        tabGroups.add(group)
        createTab(groupId = group.id, url = "", select = true)
        persist()
        return group
    }

    fun deleteTabGroup(groupId: String) {
        val target = tabGroups.firstOrNull { it.id == groupId } ?: return
        if (target.isDefault || target.isPrivate) return
        forgetClosedTabs(groupId)
        removeGroupTabs(groupId, tabs.filter { it.groupId == groupId }, keepRecent = false)
        tabGroups.removeAll { it.id == groupId }
        activeTabIdByGroup.remove(groupId)
        if (activeGroupId == groupId) {
            activeGroupId = tabGroups.firstOrNull { it.isDefault }?.id
                ?: tabGroups.firstOrNull()?.id
                ?: "main"
        }
        ensureGroupActiveTabs()
        persist()
    }

    fun addFavorite(title: String, url: String) {
        if (url.isBlank()) return
        if (favorites.any { it.url == url }) return
        val host = BrowserUrlUtils.displayHost(url)
        val cleanTitle = title.ifBlank { host }
        val glyph = cleanTitle.trim().take(1).uppercase(Locale.ROOT).ifBlank { "W" }
        favorites.add(
            FavoriteItem(
                id = "fav_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                url = url,
                shortGlyph = glyph,
                colorArgb = BrowserUrlUtils.accentColorForUrl(url),
            ),
        )
        persist()
    }

    fun removeFavorite(id: String) {
        favorites.removeAll { it.id == id }
        persist()
    }

    fun addBookmark(title: String, url: String, folder: String = "个人收藏") {
        if (url.isBlank()) return
        if (bookmarks.any { it.url == url }) return
        bookmarks.add(
            0,
            BookmarkItem(
                id = "bm_${UUID.randomUUID().toString().take(8)}",
                title = title.ifBlank { BrowserUrlUtils.displayHost(url) },
                url = url,
                folder = folder,
            ),
        )
        persist()
    }

    fun removeBookmark(id: String) {
        bookmarks.removeAll { it.id == id }
        persist()
    }

    fun addReadingList(title: String, url: String, excerpt: String = "") {
        if (url.isBlank()) return
        if (readingList.any { it.url == url }) return
        readingList.add(
            0,
            ReadingListItem(
                id = "rl_${UUID.randomUUID().toString().take(8)}",
                title = title.ifBlank { BrowserUrlUtils.displayHost(url) },
                url = url,
                excerpt = excerpt.ifBlank { BrowserUrlUtils.displayHost(url) },
            ),
        )
        persist()
    }

    fun toggleReadingItemRead(id: String) {
        val idx = readingList.indexOfFirst { it.id == id }
        if (idx >= 0) {
            readingList[idx] = readingList[idx].copy(isRead = !readingList[idx].isRead)
            persist()
        }
    }

    fun removeReadingListItem(id: String) {
        readingList.removeAll { it.id == id }
        persist()
    }

    fun recordHistory(tabId: String, title: String, url: String) {
        if (url.isBlank()) return
        val ownerGroupId = tabs.firstOrNull { it.id == tabId }?.groupId ?: activeGroupId
        val isPrivate = tabGroups.firstOrNull { it.id == ownerGroupId }?.isPrivate == true
        if (isPrivate) return
        val last = history.firstOrNull()
        if (last != null && last.url == url && System.currentTimeMillis() - last.visitedAt < 4_000L) {
            history[0] = last.copy(title = title.ifBlank { last.title })
            return
        }
        history.add(
            0,
            HistoryEntry(
                id = "his_${UUID.randomUUID().toString().take(8)}",
                title = title.ifBlank { BrowserUrlUtils.displayHost(url) },
                url = url,
            ),
        )
        while (history.size > 80) {
            history.removeAt(history.lastIndex)
        }
        persist()
    }

    fun removeHistoryEntry(id: String) {
        history.removeAll { it.id == id }
        persist()
    }

    fun clearHistory() {
        forgetClosedTabs()
        history.clear()
        persist()
    }

    fun clearRecentSearches() {
        recentSearches.clear()
        persist()
    }

    fun clearAllBrowsingData() {
        forgetClosedTabs()
        history.clear()
        recentSearches.clear()
        blockedDomainCounts.clear()
        totalTrackersBlocked = 0
        persist()
        showBanner("已清除浏览记录和网站资料")
    }

    fun togglePageMenuItemEnabled(id: String) {
        val idx = pageMenuItems.indexOfFirst { it.id == id }
        if (idx >= 0) {
            pageMenuItems[idx] = pageMenuItems[idx].copy(enabled = !pageMenuItems[idx].enabled)
            persist()
        }
    }

    fun movePageMenuItem(id: String, delta: Int) {
        val idx = pageMenuItems.indexOfFirst { it.id == id }
        val target = idx + delta
        if (idx < 0 || target !in pageMenuItems.indices) return
        val item = pageMenuItems.removeAt(idx)
        pageMenuItems.add(target, item)
        pageMenuItems.forEachIndexed { orderIdx, cfg ->
            pageMenuItems[orderIdx] = cfg.copy(order = orderIdx)
        }
        persist()
    }

    fun selectSearchEngine(engine: SearchEngine) {
        searchEngine = engine
        persist()
    }

    fun addCustomSearchEngine(name: String, template: String, select: Boolean = true): SearchEngine? {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || !BrowserUrlUtils.isValidSearchEngineTemplate(template)) return null
        val normalizedTemplate = BrowserUrlUtils.normalizeSearchTemplate(template)
        val created = SearchEngine(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            label = cleanName,
            queryTemplate = normalizedTemplate,
            isCustom = true,
        )
        customSearchEngines.add(created)
        if (select) {
            searchEngine = created
        }
        persist()
        return created
    }

    fun removeCustomSearchEngine(id: String) {
        customSearchEngines.removeAll { it.id == id }
        if (searchEngine.id == id) {
            searchEngine = SearchEngine.BING
        }
        persist()
    }

    fun showBanner(message: String) {
        statusBannerMessage = message
    }

    private fun ensureGroupActiveTabs() {
        for (group in tabGroups) {
            val current = activeTabIdByGroup[group.id]
            val valid = tabs.firstOrNull { it.id == current && it.groupId == group.id }
            if (valid == null) {
                val firstInGroup = tabs.firstOrNull { it.groupId == group.id }
                if (firstInGroup != null) {
                    activeTabIdByGroup[group.id] = firstInGroup.id
                } else {
                    val created = BrowserTab(
                        id = "tab_${UUID.randomUUID().toString().take(8)}",
                        groupId = group.id,
                        url = "",
                        title = if (group.isPrivate) "无痕浏览" else "起始页",
                    )
                    tabs.add(created)
                    activeTabIdByGroup[group.id] = created.id
                }
            }
        }
    }

    private fun seedDefaults() {
        tabGroups.clear()
        tabGroups.addAll(
            listOf(
                TabGroup(id = "private", name = "无痕浏览", isPrivate = true, isDefault = false, accentColorArgb = 0xFF636366),
                TabGroup(id = "main", name = "标签页", isPrivate = false, isDefault = true, accentColorArgb = 0xFF0A84FF),
            ),
        )

        tabs.clear()
        tabs.addAll(
            listOf(
                BrowserTab(
                    id = "tab_private_1",
                    groupId = "private",
                    url = "",
                    title = "无痕起始页",
                    host = "",
                    accentColorArgb = 0xFF636366,
                ),
                BrowserTab(
                    id = "tab_main_start",
                    groupId = "main",
                    url = "",
                    title = "起始页",
                    host = "",
                    accentColorArgb = 0xFF0A84FF,
                ),
            ),
        )
        activeGroupId = "main"
        activeTabIdByGroup.clear()
        activeTabIdByGroup["main"] = "tab_main_start"
        activeTabIdByGroup["private"] = "tab_private_1"

        favorites.clear()
        bookmarks.clear()
        readingList.clear()
        history.clear()
        recentSearches.clear()
        blockedDomainCounts.clear()
        customSearchEngines.clear()
        totalTrackersBlocked = 0

        pageMenuItems.clear()
        pageMenuItems.addAll(
            listOf(
                PageMenuItemConfig("find", "在页面上查找", true, 0),
                PageMenuItemConfig("zoom", "页面缩放", true, 1),
                PageMenuItemConfig("blocker", "内容拦截器", true, 2),
                PageMenuItemConfig("hide_toolbar", "隐藏工具栏", true, 3),
                PageMenuItemConfig("desktop", "请求桌面网站", true, 4),
                PageMenuItemConfig("tab_ops", "标签页操作", true, 5),
                PageMenuItemConfig("privacy", "隐私与安全", true, 6),
            ),
        )
    }

    fun persist() {
        prefs ?: return
        val h = persistHandler
        if (h != null) {
            h.removeCallbacks(pendingPersistRunnable)
            h.postDelayed(pendingPersistRunnable, 150L)
        } else {
            serializeAndApplyAsync()
        }
    }

    fun persistNow() {
        val targetPrefs = prefs ?: return
        persistHandler?.removeCallbacks(pendingPersistRunnable)
        runCatching {
            val json = buildStateJsonObject().toString()
            synchronized(writeLock) {
                writeGeneration++
                targetPrefs.edit().putString(PREF_KEY, json).apply()
            }
        }
    }

    private fun restore(): Boolean {
        val raw = prefs?.getString(PREF_KEY, null)
        if (raw == null) {
            val legacyRaw = prefs?.getString(LEGACY_PREF_KEY, null) ?: return false
            return runCatching {
                seedDefaults()
                val legacyRoot = JSONObject(legacyRaw)
                searchEngine = SearchEngine.findById(legacyRoot.optString("searchEngine")) ?: searchEngine
                glassOpacity = legacyRoot.optDouble("glassOpacity", glassOpacity.toDouble()).toFloat().coerceIn(0.1f, 1f)
                darkModePreference = DarkModePreference.entries.firstOrNull { it.name == legacyRoot.optString("darkModePreference") } ?: darkModePreference
                tabBarMode = TabBarMode.entries.firstOrNull { it.name == legacyRoot.optString("tabBarMode") } ?: tabBarMode
                extendWebsiteTint = legacyRoot.optBoolean("extendWebsiteTint", extendWebsiteTint)
                showRecentSearches = legacyRoot.optBoolean("showRecentSearches", showRecentSearches)
                blockPopups = legacyRoot.optBoolean("blockPopups", blockPopups)
                preventCrossSiteTracking = legacyRoot.optBoolean("preventCrossSiteTracking", preventCrossSiteTracking)
                warnInsecureConnection = legacyRoot.optBoolean("warnInsecureConnection", warnInsecureConnection)
                openLinkMode = OpenLinkMode.entries.firstOrNull { it.name == legacyRoot.optString("openLinkMode") } ?: openLinkMode
                autoCloseTabsMode = AutoCloseTabsMode.entries.firstOrNull { it.name == legacyRoot.optString("autoCloseTabsMode") } ?: autoCloseTabsMode
                showTabletTabBar = legacyRoot.optBoolean("showTabletTabBar", true)
                persist()
                true
            }.getOrDefault(false)
        }
        return runCatching {
            seedDefaults()
            val root = JSONObject(raw)
            customSearchEngines.clear()
            root.optJSONArray("customSearchEngines")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val label = o.optString("label", "").trim()
                    val tpl = o.optString("queryTemplate", "").trim()
                    if (id.isNotEmpty() && label.isNotEmpty() && tpl.isNotEmpty()) {
                        customSearchEngines.add(
                            SearchEngine(
                                id = id,
                                label = label,
                                queryTemplate = tpl,
                                isCustom = true,
                            ),
                        )
                    }
                }
            }
            activeGroupId = root.optString("activeGroupId", activeGroupId)
            val savedEngineId = root.optString("searchEngineId", "").ifBlank { root.optString("searchEngine", "") }
            searchEngine = SearchEngine.findById(savedEngineId, customSearchEngines) ?: searchEngine
            glassOpacity = root.optDouble("glassOpacity", glassOpacity.toDouble()).toFloat().coerceIn(0.1f, 1f)
            darkModePreference = DarkModePreference.entries.firstOrNull { it.name == root.optString("darkModePreference") } ?: darkModePreference
            totalTrackersBlocked = root.optInt("totalTrackersBlocked", totalTrackersBlocked)
            tabBarMode = TabBarMode.entries.firstOrNull { it.name == root.optString("tabBarMode") } ?: tabBarMode
            extendWebsiteTint = root.optBoolean("extendWebsiteTint", extendWebsiteTint)
            showRecentSearches = root.optBoolean("showRecentSearches", showRecentSearches)
            blockPopups = root.optBoolean("blockPopups", blockPopups)
            preventCrossSiteTracking = root.optBoolean("preventCrossSiteTracking", preventCrossSiteTracking)
            warnInsecureConnection = root.optBoolean("warnInsecureConnection", warnInsecureConnection)
            openLinkMode = OpenLinkMode.entries.firstOrNull { it.name == root.optString("openLinkMode") } ?: openLinkMode
            autoCloseTabsMode = AutoCloseTabsMode.entries.firstOrNull { it.name == root.optString("autoCloseTabsMode") } ?: autoCloseTabsMode
            showTabletTabBar = root.optBoolean("showTabletTabBar", true)

            root.optJSONObject("blockedDomainCounts")?.let { mapObj ->
                blockedDomainCounts.clear()
                mapObj.keys().forEach { k ->
                    blockedDomainCounts[k] = mapObj.optInt(k, 1)
                }
            }

            root.optJSONArray("tabGroups")?.let { arr ->
                if (arr.length() > 0) {
                    tabGroups.clear()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        tabGroups.add(
                            TabGroup(
                                id = o.getString("id"),
                                name = o.getString("name"),
                                isPrivate = o.optBoolean("isPrivate", false),
                                isDefault = o.optBoolean("isDefault", false),
                                accentColorArgb = o.optLong("accentColorArgb", 0xFF0A84FF),
                            ),
                        )
                    }
                }
            }

            root.optJSONArray("tabs")?.let { arr ->
                if (arr.length() > 0) {
                    tabs.clear()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        tabs.add(o.toBrowserTab())
                    }
                }
            }

            root.optJSONArray("recentlyClosedTabs")?.let { arr ->
                for (i in 0 until minOf(arr.length(), MAX_CLOSED_TABS)) {
                    val entry = arr.optJSONObject(i) ?: continue
                    val tab = runCatching { entry.toBrowserTab() }.getOrNull() ?: continue
                    if (!tab.isStartPage && tabGroups.any { it.id == tab.groupId && !it.isPrivate } &&
                        tabs.none { it.id == tab.id } && recentlyClosedTabs.none { it.tab.id == tab.id }
                    ) recentlyClosedTabs.add(ClosedTab(tab, entry.optInt("indexInGroup", 0).coerceAtLeast(0)))
                }
            }

            root.optJSONObject("activeTabIdByGroup")?.let { mapObj ->
                activeTabIdByGroup.clear()
                mapObj.keys().forEach { k ->
                    activeTabIdByGroup[k] = mapObj.getString(k)
                }
            }

            val savedZooms = root.optJSONObject("sitePageZooms")
            if (savedZooms != null) {
                savedZooms.keys().forEach { host ->
                    val percent = savedZooms.optInt(host, 100)
                    if (percent in 50..300 && percent != 100) siteZooms[host] = percent
                }
            } else {
                // Older releases kept a percentage on each tab. Prefer the most recent explicit choice.
                (recentlyClosedTabs.map { it.tab } + tabs).sortedBy { it.lastActiveAt }.forEach { tab ->
                    val host = BrowserUrlUtils.websiteHost(tab.url)
                    if (host != null && tab.pageZoom in 50..300 && tab.pageZoom != 100) {
                        zoomsForGroup(tab.groupId)[host] = tab.pageZoom
                    }
                }
            }
            for (i in tabs.indices) {
                val tab = tabs[i]
                tabs[i] = tab.copy(pageZoom = pageZoomFor(tab.url, tab.groupId))
            }

            root.optJSONArray("favorites")?.let { arr ->
                favorites.clear()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    favorites.add(
                        FavoriteItem(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            url = o.getString("url"),
                            shortGlyph = o.optString("shortGlyph", "W"),
                            colorArgb = o.optLong("colorArgb", 0xFF0A84FF),
                        ),
                    )
                }
            }

            root.optJSONArray("bookmarks")?.let { arr ->
                bookmarks.clear()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    bookmarks.add(
                        BookmarkItem(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            url = o.getString("url"),
                            folder = o.optString("folder", "个人收藏"),
                        ),
                    )
                }
            }

            root.optJSONArray("readingList")?.let { arr ->
                readingList.clear()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    readingList.add(
                        ReadingListItem(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            url = o.getString("url"),
                            excerpt = o.optString("excerpt", ""),
                            isRead = o.optBoolean("isRead", false),
                        ),
                    )
                }
            }

            root.optJSONArray("history")?.let { arr ->
                history.clear()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    history.add(
                        HistoryEntry(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            url = o.getString("url"),
                            visitedAt = o.optLong("visitedAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }

            root.optJSONArray("recentSearches")?.let { arr ->
                recentSearches.clear()
                for (i in 0 until arr.length()) {
                    recentSearches.add(arr.getString(i))
                }
            }

            root.optJSONArray("pageMenuItems")?.let { arr ->
                if (arr.length() > 0) {
                    val defaultsById = pageMenuItems.associateBy { it.id }
                    val restored = mutableListOf<PageMenuItemConfig>()
                    val seen = HashSet<String>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                        val base = defaultsById[id] ?: continue
                        if (seen.add(id)) {
                            restored.add(
                                base.copy(
                                    enabled = o.optBoolean("enabled", base.enabled),
                                    order = o.optInt("order", restored.size),
                                ),
                            )
                        }
                    }
                    defaultsById.values.forEach { def ->
                        if (seen.add(def.id)) {
                            restored.add(def.copy(order = restored.size))
                        }
                    }
                    if (restored.isNotEmpty()) {
                        pageMenuItems.clear()
                        restored.sortedBy { it.order }.forEachIndexed { idx, cfg ->
                            pageMenuItems.add(cfg.copy(order = idx))
                        }
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val MAX_CLOSED_TABS = 24
        private const val LEGACY_PREF_KEY = "terra_browser_state_v1"
        private const val PREF_KEY = "terra_browser_state_v2"
    }
}

private fun BrowserTab.toJson() = JSONObject().apply {
    put("id", id)
    put("groupId", groupId)
    put("url", url)
    put("title", title)
    put("host", host)
    put("accentColorArgb", accentColorArgb)
    put("isPinned", isPinned)
    put("requestDesktopSite", requestDesktopSite)
    put("adaptiveDarkMode", adaptiveDarkMode.name)
    put("contentBlockerEnabled", contentBlockerEnabled)
    put("blockedTrackers", blockedTrackers)
    put("createdAt", createdAt)
    put("lastActiveAt", lastActiveAt)
}

private fun JSONObject.toBrowserTab() = BrowserTab(
    id = getString("id"),
    groupId = getString("groupId"),
    url = optString("url", ""),
    title = optString("title", "起始页"),
    host = optString("host", ""),
    accentColorArgb = optLong("accentColorArgb", 0xFF0A84FF),
    isPinned = optBoolean("isPinned", false),
    requestDesktopSite = optBoolean("requestDesktopSite", false),
    adaptiveDarkMode = SiteDarkMode.entries.firstOrNull { it.name == optString("adaptiveDarkMode") } ?: SiteDarkMode.AUTO,
    contentBlockerEnabled = optBoolean("contentBlockerEnabled", true),
    pageZoom = optInt("pageZoom", 100),
    blockedTrackers = optInt("blockedTrackers", 0),
    createdAt = optLong("createdAt", System.currentTimeMillis()),
    lastActiveAt = optLong("lastActiveAt", System.currentTimeMillis()),
)
