package com.example.ui.apps

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.MotionEvent
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.BrowserBookmark
import com.example.model.BrowserTab
import com.example.model.WebAppShortcut
import com.example.system.BrowserPageActions
import com.example.system.VirtualMouseController
import com.example.ui.components.LocalOsMouseController
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianSurface

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun DeskBrowserWindow(
    tabs: List<BrowserTab>,
    activeTabId: String,
    webApps: List<WebAppShortcut>,
    bookmarks: List<BrowserBookmark>,
    onSelectTab: (String) -> Unit,
    onAddTab: () -> Unit,
    onCloseTab: (String) -> Unit,
    onUpdateTab: (tabId: String, url: String?, title: String?, isDesktopMode: Boolean?) -> Unit,
    onAddBookmark: (String, String) -> Unit,
    windowId: String = "browser",
    mouseController: VirtualMouseController? = LocalOsMouseController.current,
    strictMouseOnlyMode: Boolean = false
) {
    val context = LocalContext.current
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var addressInput by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var progress by remember { mutableIntStateOf(100) }
    var downloadNotice by remember { mutableStateOf<String?>(null) }
    val webViews = remember { mutableStateMapOf<String, WebView>() }
    val latestStrictMode by rememberUpdatedState(strictMouseOnlyMode)
    val latestActiveTab by rememberUpdatedState(activeTab)
    val latestAddress by rememberUpdatedState(addressInput)
    val latestOnAddTab by rememberUpdatedState(onAddTab)
    val latestOnUpdateTab by rememberUpdatedState(onUpdateTab)
    val latestOnAddBookmark by rememberUpdatedState(onAddBookmark)

    DisposableEffect(windowId, mouseController) {
        if (mouseController != null) {
            mouseController.registerBrowserActions(
                windowId = windowId,
                actions = BrowserPageActions(
                    currentUrl = { webViews[latestActiveTab.id]?.url ?: latestAddress },
                    currentTitle = { latestActiveTab.title },
                    isDesktopMode = { latestActiveTab.isDesktopMode },
                    canGoBack = { webViews[latestActiveTab.id]?.canGoBack() == true },
                    canGoForward = { webViews[latestActiveTab.id]?.canGoForward() == true },
                    goBack = { webViews[latestActiveTab.id]?.goBack() },
                    goForward = { webViews[latestActiveTab.id]?.goForward() },
                    reload = { webViews[latestActiveTab.id]?.reload() },
                    newTab = { latestOnAddTab() },
                    toggleDesktopMode = {
                        val tab = latestActiveTab
                        val nextDesktop = !tab.isDesktopMode
                        latestOnUpdateTab(tab.id, null, null, nextDesktop)
                        webViews[tab.id]?.let { wv ->
                            wv.settings.userAgentString = if (nextDesktop) DESKTOP_USER_AGENT else null
                            wv.settings.useWideViewPort = nextDesktop
                            wv.settings.loadWithOverviewMode = nextDesktop
                            wv.reload()
                        }
                    },
                    bookmarkPage = {
                        latestOnAddBookmark(
                            latestActiveTab.title,
                            webViews[latestActiveTab.id]?.url ?: latestAddress
                        )
                    }
                )
            )
        }
        onDispose {
            mouseController?.unregisterBrowserContentRegion(windowId)
            mouseController?.unregisterBrowserActions(windowId)
            mouseController?.clearBrowserTabRegions()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianSurface)) {
        // Microsoft Edge Dark Tab Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A1A1A))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            tabs.forEach { tab ->
                val isSelected = tab.id == activeTab.id
                DisposableEffect(tab.id, mouseController) {
                    onDispose {
                        mouseController?.unregisterBrowserTabRegion(tab.id)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (isSelected) Color(0xFF2B2B2B) else Color.Transparent)
                        .border(
                            1.dp,
                            if (isSelected) GlassBorder else Color.Transparent,
                            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                        )
                        .onGloballyPositioned { coords ->
                            mouseController?.registerBrowserTabRegion(tab.id, coords.boundsInRoot()) {
                                webViews.remove(tab.id)?.destroy()
                                onCloseTab(tab.id)
                            }
                        }
                        .clickable { onSelectTab(tab.id) }
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) IceWhite else CoolGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(86.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Tab",
                        tint = CoolGray,
                        modifier = Modifier
                            .size(13.dp)
                            .clickable {
                                webViews.remove(tab.id)?.destroy()
                                onCloseTab(tab.id)
                            }
                    )
                }
            }

            IconButton(
                onClick = onAddTab,
                modifier = Modifier.size(30.dp).testTag("browser_new_tab_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Tab", tint = IceWhite, modifier = Modifier.size(16.dp))
            }
        }

        // Edge Navigation & Omnibox Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2B2B2B))
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            IconButton(
                onClick = { webViews[activeTab.id]?.goBack() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = IceWhite, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = { webViews[activeTab.id]?.goForward() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = IceWhite, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = { webViews[activeTab.id]?.reload() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = IceWhite, modifier = Modifier.size(16.dp))
            }

            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1C1C1C))
                    .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp)
            ) {
                BasicTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = IceWhite),
                    cursorBrush = SolidColor(CyanAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            val target = normalizeBrowserUrl(addressInput)
                            addressInput = target
                            onUpdateTab(activeTab.id, target, null, null)
                            webViews[activeTab.id]?.loadUrl(target)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("browser_url_input")
                )
            }

            IconButton(
                onClick = {
                    val nextDesktop = !activeTab.isDesktopMode
                    onUpdateTab(activeTab.id, null, null, nextDesktop)
                    webViews[activeTab.id]?.let { wv ->
                        wv.settings.userAgentString = if (nextDesktop) DESKTOP_USER_AGENT else null
                        wv.settings.useWideViewPort = nextDesktop
                        wv.settings.loadWithOverviewMode = nextDesktop
                        wv.reload()
                    }
                },
                modifier = Modifier.size(32.dp).testTag("browser_desktop_ua_toggle")
            ) {
                Icon(
                    Icons.Rounded.Computer,
                    contentDescription = "PC Desktop Mode",
                    tint = if (activeTab.isDesktopMode) CyanAccent else CoolGray,
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(
                onClick = { onAddBookmark(activeTab.title, addressInput) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Bookmark", tint = CoolGray, modifier = Modifier.size(16.dp))
            }
        }

        // Edge Favorites Bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF232323))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            webApps.forEach { app ->
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = IceWhite,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF2F2F2F))
                        .clickable {
                            addressInput = app.url
                            onUpdateTab(activeTab.id, app.url, app.name, null)
                            webViews[activeTab.id]?.loadUrl(app.url)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            bookmarks.filterNot { bm -> webApps.any { it.url == bm.url } }.forEach { bm ->
                Text(
                    text = bm.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGray,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF2A2A2A))
                        .clickable {
                            addressInput = bm.url
                            onUpdateTab(activeTab.id, bm.url, bm.title, null)
                            webViews[activeTab.id]?.loadUrl(bm.url)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        downloadNotice?.let { msg ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldSuccess.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(msg, style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                Text(
                    "Dismiss",
                    style = MaterialTheme.typography.labelSmall,
                    color = IceWhite,
                    modifier = Modifier.clickable { downloadNotice = null }
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = CyanAccent,
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        }

        // Active Tab WebView (preserved per tab ID without leaving app!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onGloballyPositioned { coords ->
                    mouseController?.registerBrowserContentRegion(windowId, coords.boundsInRoot())
                }
        ) {
            key(activeTab.id) {
                AndroidView(
                    factory = { ctx ->
                        webViews[activeTab.id] ?: WebView(ctx).apply {
                            isFocusable = true
                            isFocusableInTouchMode = true
                            setOnTouchListener { _, event ->
                                val blocked = latestStrictMode &&
                                    mouseController != null &&
                                    !mouseController.isDispatchingSyntheticEvent
                                if (blocked && event.actionMasked == MotionEvent.ACTION_DOWN) {
                                    mouseController?.notifyBlockedFingerTouch()
                                }
                                blocked
                            }
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.useWideViewPort = activeTab.isDesktopMode
                            settings.loadWithOverviewMode = activeTab.isDesktopMode
                            if (activeTab.isDesktopMode) {
                                settings.userAgentString = DESKTOP_USER_AGENT
                            }
                            addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
                                val newH = bottom - top
                                val oldH = oldBottom - oldTop
                                if (oldH > newH && newH > 0) {
                                    post {
                                        evaluateJavascript(
                                            "if (document.activeElement && document.activeElement.scrollIntoView) { document.activeElement.scrollIntoView({block:'center', behavior:'smooth'}); }",
                                            null
                                        )
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: android.webkit.WebResourceRequest?
                                ): Boolean {
                                    // Keep all http/https navigation strictly inside DeskBrowser WebView
                                    val urlStr = request?.url?.toString().orEmpty()
                                    return !(urlStr.startsWith("http://") || urlStr.startsWith("https://"))
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    if (!url.isNullOrBlank()) {
                                        addressInput = url
                                        onUpdateTab(activeTab.id, url, null, null)
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) addressInput = url
                                    val title = view?.title?.takeIf { it.isNotBlank() } ?: "Page"
                                    onUpdateTab(activeTab.id, url, title, null)
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }
                            }
                            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                                runCatching {
                                    val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                                    val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                    val req = DownloadManager.Request(Uri.parse(url)).apply {
                                        setMimeType(mimeType)
                                        val cookie = CookieManager.getInstance().getCookie(url)
                                        if (!cookie.isNullOrBlank()) addRequestHeader("cookie", cookie)
                                        addRequestHeader("User-Agent", userAgent)
                                        setTitle(fileName)
                                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                                    }
                                    dm.enqueue(req)
                                    downloadNotice = "Downloading '$fileName' to Downloads"
                                }.onFailure {
                                    downloadNotice = "Download blocked in locked mode"
                                }
                            }
                            loadUrl(normalizeBrowserUrl(activeTab.url))
                            webViews[activeTab.id] = this
                        }
                    },
                    update = { webView ->
                        webView.setOnTouchListener { _, event ->
                            val blocked = latestStrictMode &&
                                mouseController != null &&
                                !mouseController.isDispatchingSyntheticEvent
                            if (blocked && event.actionMasked == MotionEvent.ACTION_DOWN) {
                                mouseController?.notifyBlockedFingerTouch()
                            }
                            blocked
                        }
                        val target = normalizeBrowserUrl(activeTab.url)
                        if (webView.url == null && target.isNotBlank()) {
                            webView.loadUrl(target)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

private fun normalizeBrowserUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
        else -> "https://www.google.com/search?q=${trimmed.replace(" ", "+")}"
    }
}
