package com.nova.browser.ui
import androidx.compose.foundation.layout.fillMaxSize

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.ExperimentalMaterial3Api
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.nova.browser.R
import com.nova.browser.ai.AiClient
import com.nova.browser.browser.BrowserUtils
import com.nova.browser.data.AssistantProfile
import com.nova.browser.data.Bookmark
import com.nova.browser.data.BrowserTab
import com.nova.browser.data.ChatMessage
import com.nova.browser.data.DefaultYuki
import com.nova.browser.data.HistoryEntry
import com.nova.browser.data.NovaPreferences
import com.nova.browser.data.NovaStore
import com.nova.browser.security.SecretsStore
import java.util.UUID

private enum class NovaPage(val title: String) {
    Browser("Браузер"), Yuki("Юки"), Library("Библиотека"), Assistants("Помощники"), Settings("Настройки")
}

@Composable
fun NovaApp() {
    val context = LocalContext.current
    val store = remember { NovaStore(context) }
    val secrets = remember { SecretsStore(context) }
    val scope = rememberCoroutineScope()

    var preferences by remember { mutableStateOf(store.loadPreferences()) }
    var page by remember { mutableStateOf(NovaPage.Browser) }
    var tabs by remember { mutableStateOf(listOf(BrowserTab())) }
    var activeTabId by remember { mutableStateOf(tabs.first().id) }
    val webViews = remember { mutableStateMapOf<String, WebView>() }
    var history by remember { mutableStateOf(store.loadHistory()) }
    var bookmarks by remember { mutableStateOf(store.loadBookmarks()) }
    var chat by remember { mutableStateOf(store.loadChat()) }
    var assistants by remember { mutableStateOf(store.loadAssistants()) }
    var sending by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val allAssistants = listOf(DefaultYuki) + assistants
    val activeAssistant = allAssistants.firstOrNull { it.id == preferences.assistantId } ?: DefaultYuki

    fun updatePreferences(next: NovaPreferences) {
        preferences = next
        store.savePreferences(next)
    }

    fun updateTab(id: String, transform: (BrowserTab) -> BrowserTab) {
        tabs = tabs.map { if (it.id == id) transform(it) else it }
    }

    fun openNewTab(url: String = BrowserUtils.homeUrl(preferences.searchEngine)) {
        val tab = BrowserTab(url = url, title = "Новая вкладка")
        tabs = tabs + tab
        activeTabId = tab.id
        page = NovaPage.Browser
    }

    fun navigate(url: String) {
        val resolved = BrowserUtils.resolveAddress(url, preferences.searchEngine)
        updateTab(activeTabId) { it.copy(url = resolved, title = "Загрузка…") }
        page = NovaPage.Browser
    }

    fun closeTab(tabId: String) {
        webViews.remove(tabId)?.let { view ->
            runCatching {
                view.stopLoading()
                view.loadUrl("about:blank")
                view.clearHistory()
                view.removeAllViews()
                view.destroy()
            }
        }
        val remaining = tabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val replacement = BrowserTab(url = BrowserUtils.homeUrl(preferences.searchEngine))
            tabs = listOf(replacement)
            activeTabId = replacement.id
        } else {
            tabs = remaining
            if (activeTabId == tabId) activeTabId = remaining.last().id
        }
    }

    fun addCurrentBookmark() {
        val url = activeTab.url
        if (url.startsWith("http://") || url.startsWith("https://")) {
            store.addBookmark(Bookmark(url = url, title = activeTab.title.ifBlank { url }))
            bookmarks = store.loadBookmarks()
        }
    }

    fun sendChatMessage(raw: String) {
        val message = raw.trim()
        if (message.isEmpty() || sending) return
        val userMessage = ChatMessage(role = "user", text = message)
        val previous = chat
        chat = chat + userMessage
        store.saveChat(chat)
        chatError = null
        sending = true
        scope.launch {
            try {
                val apiKey = secrets.read(preferences.provider)
                if (apiKey.isNullOrBlank()) {
                    throw IllegalStateException("Добавь API-ключ ${preferences.provider} в настройках NOVA.")
                }
                val systemPrompt = "Ты — ${activeAssistant.name}. Характер: ${activeAssistant.personality}\nСтиль общения: ${activeAssistant.style}\nВсегда учитывай этот характер, но отвечай безопасно, точно и по делу. Не выдумывай факты. Пользователь общается на русском языке."
                val reply = AiClient.reply(
                    provider = preferences.provider,
                    model = preferences.model,
                    apiKey = apiKey,
                    systemPrompt = systemPrompt,
                    previousMessages = previous.takeLast(16).map { it.role to it.text },
                    userMessage = message
                )
                chat = chat + ChatMessage(role = "assistant", text = reply)
                store.saveChat(chat)
            } catch (error: Exception) {
                chatError = error.message ?: "Не удалось получить ответ от ИИ. Проверь подключение и настройки."
            } finally {
                sending = false
            }
        }
    }

    BackHandler(enabled = true) {
        when (page) {
            NovaPage.Browser -> {
                val view = webViews[activeTabId]
                if (view?.canGoBack() == true) view.goBack() else page = NovaPage.Yuki
            }
            else -> page = NovaPage.Browser
        }
    }

    val accent = colorFromHex(preferences.accentHex)
    val colors = if (preferences.theme == "light") {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = Color(0xFF7752B9),
            background = Color(0xFFF6F1FF),
            surface = Color(0xFFFFFBFF),
            onSurface = Color(0xFF211A2B)
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF1D1233),
            secondary = Color(0xFFC7B4FF),
            background = Color(0xFF0B0712),
            surface = Color(0xFF171020),
            onSurface = Color(0xFFF1EAFB)
        )
    }

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NovaNavigationBar(current = page, onSelect = { page = it })
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF090611), Color(0xFF160D27), Color(0xFF090611))
                        )
                    )
                    .padding(innerPadding)
            ) {
                WallpaperLayer(preferences.wallpaperUri)
                Box(Modifier.fillMaxSize().padding(horizontal = 12.dp).scale(preferences.uiScale)) {
                    when (page) {
                        NovaPage.Browser -> BrowserPage(
                            tab = activeTab,
                            tabs = tabs,
                            searchEngine = preferences.searchEngine,
                            panelAlpha = preferences.panelAlpha,
                            cornerRadius = preferences.cornerRadius,
                            onAddressSubmit = ::navigate,
                            onNewTab = { openNewTab() },
                            onSelectTab = { activeTabId = it },
                            onCloseTab = ::closeTab,
                            onBookmark = ::addCurrentBookmark,
                            onQuickLink = ::navigate,
                            onUrlChanged = { url -> updateTab(activeTab.id) { it.copy(url = url) } },
                            onPageFinished = { url, title ->
                                updateTab(activeTab.id) { it.copy(url = url, title = title.ifBlank { url }) }
                                store.addHistory(HistoryEntry(url = url, title = title.ifBlank { url }))
                                history = store.loadHistory()
                            },
                            webViews = webViews,
                            onBack = {
                                val view = webViews[activeTabId]
                                if (view?.canGoBack() == true) view.goBack() else navigate(BrowserUtils.homeUrl(preferences.searchEngine))
                            },
                            onHome = { navigate(BrowserUtils.homeUrl(preferences.searchEngine)) },
                            onReload = { webViews[activeTabId]?.reload() }
                        )
                        NovaPage.Yuki -> YukiPage(
                            assistant = activeAssistant,
                            messages = chat,
                            provider = preferences.provider,
                            sending = sending,
                            error = chatError,
                            onSend = ::sendChatMessage,
                            onClear = {
                                chat = emptyList()
                                store.clearChat()
                                chatError = null
                            },
                            onOpenSettings = { page = NovaPage.Settings }
                        )
                        NovaPage.Library -> LibraryPage(
                            history = history,
                            bookmarks = bookmarks,
                            panelAlpha = preferences.panelAlpha,
                            onOpen = ::navigate,
                            onRemoveBookmark = { url ->
                                store.removeBookmark(url)
                                bookmarks = store.loadBookmarks()
                            },
                            onClearHistory = {
                                store.clearHistory()
                                history = emptyList()
                            }
                        )
                        NovaPage.Assistants -> AssistantsPage(
                            assistants = allAssistants,
                            selectedId = activeAssistant.id,
                            panelAlpha = preferences.panelAlpha,
                            onSelect = { id ->
                                updatePreferences(preferences.copy(assistantId = id))
                                page = NovaPage.Yuki
                            },
                            onSave = { updated ->
                                val next = if (updated.isBuiltIn) assistants else {
                                    (assistants.filterNot { it.id == updated.id } + updated)
                                }
                                assistants = next
                                store.saveAssistants(next)
                            },
                            onDelete = { id ->
                                assistants = assistants.filterNot { it.id == id }
                                store.saveAssistants(assistants)
                                if (preferences.assistantId == id) updatePreferences(preferences.copy(assistantId = "yuki"))
                            }
                        )
                        NovaPage.Settings -> {
                            val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                                if (uri != null) {
                                    runCatching {
                                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    updatePreferences(preferences.copy(wallpaperUri = uri.toString()))
                                }
                            }
                            SettingsPage(
                                preferences = preferences,
                                secrets = secrets,
                                onPreferencesChange = ::updatePreferences,
                                onPickWallpaper = { wallpaperPicker.launch(arrayOf("image/*")) },
                                onReset = {
                                    store.resetPreferences()
                                    preferences = NovaPreferences()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaNavigationBar(current: NovaPage, onSelect: (NovaPage) -> Unit) {
    NavigationBar(containerColor = Color(0xFF100B19).copy(alpha = 0.96f), tonalElevation = 0.dp) {
        val items = listOf(
            Triple(NovaPage.Browser, "Браузер", Icons.Filled.Language),
            Triple(NovaPage.Yuki, "Юки", Icons.Filled.SmartToy),
            Triple(NovaPage.Library, "Библиотека", Icons.Filled.Bookmark),
            Triple(NovaPage.Assistants, "Помощники", Icons.Filled.Favorite),
            Triple(NovaPage.Settings, "Настройки", Icons.Filled.Settings)
        )
        items.forEach { (target, label, icon) ->
            NavigationBarItem(
                selected = current == target,
                onClick = { onSelect(target) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, fontSize = 10.sp, maxLines = 1) }
            )
        }
    }
}

@Composable
private fun BrowserPage(
    tab: BrowserTab,
    tabs: List<BrowserTab>,
    searchEngine: String,
    panelAlpha: Float,
    cornerRadius: Float,
    onAddressSubmit: (String) -> Unit,
    onNewTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onBookmark: () -> Unit,
    onQuickLink: (String) -> Unit,
    onUrlChanged: (String) -> Unit,
    onPageFinished: (String, String) -> Unit,
    webViews: MutableMap<String, WebView>,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit
) {
    var address by remember(tab.id) { mutableStateOf(tab.url) }
    var tabMenu by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(tab.url) { address = tab.url }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrandMark(size = 34.dp)
            Column(Modifier.weight(1f)) {
                Text("NOVA", fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("Твой браузер. Твои правила.", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
            }
            Box {
                IconButton(onClick = { tabMenu = true }) {
                    Icon(Icons.Filled.Tab, contentDescription = "Вкладки: ${tabs.size}")
                }
                DropdownMenu(expanded = tabMenu, onDismissRequest = { tabMenu = false }) {
                    tabs.forEach { item ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(item.title.ifBlank { "Новая вкладка" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.url, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            onClick = { onSelectTab(item.id); tabMenu = false },
                            trailingIcon = {
                                IconButton(onClick = { onCloseTab(item.id); tabMenu = false }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Закрыть вкладку", modifier = Modifier.size(18.dp))
                                }
                            }
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    DropdownMenuItem(text = { Text("+ Новая вкладка") }, onClick = { onNewTab(); tabMenu = false })
                }
            }
            IconButton(onClick = onNewTab) { Icon(Icons.Filled.Add, contentDescription = "Новая вкладка") }
        }

        Surface(
            color = Color(0xFF211631).copy(alpha = panelAlpha),
            shape = RoundedCornerShape(cornerRadius.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF9C75FF).copy(alpha = 0.35f))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Поиск или адрес сайта", fontSize = 13.sp) },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        keyboard?.hide()
                        onAddressSubmit(address)
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                IconButton(onClick = {
                    keyboard?.hide()
                    onAddressSubmit(address)
                }) { Icon(Icons.Filled.ArrowBack, contentDescription = "Перейти", tint = MaterialTheme.colorScheme.primary) }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolButton("Назад", Icons.Filled.ArrowBack, onBack)
            ToolButton("Домой", Icons.Filled.Home, onHome)
            ToolButton("Обновить", Icons.Filled.Refresh, onReload)
            ToolButton("Закладка", Icons.Filled.Bookmark, onBookmark)
            Spacer(Modifier.weight(1f))
            Text("${tabs.size} вклад.", color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Google" to "https://www.google.com",
                "DuckDuckGo" to "https://duckduckgo.com",
                "Bing" to "https://www.bing.com",
                "YouTube" to "https://www.youtube.com",
                "Wikipedia" to "https://www.wikipedia.org"
            ).forEach { (label, url) ->
                FilterChip(
                    selected = false,
                    onClick = { onQuickLink(url) },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }

        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            color = Color(0xFF100C18).copy(alpha = 0.94f),
            shape = RoundedCornerShape((cornerRadius + 2).dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF7255A9).copy(alpha = 0.22f))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    webViews[tab.id] ?: createWebView(
                        context = viewContext,
                        onUrlChanged = onUrlChanged,
                        onVisitedPage = onPageFinished
                    ).also { created ->
                        webViews[tab.id] = created
                        if (tab.url.isNotBlank()) created.loadUrl(tab.url)
                    }
                },
                update = { webView ->
                    if (tab.url.isNotBlank() && webView.url != tab.url && tab.url != "about:blank") {
                        webView.loadUrl(tab.url)
                    }
                }
            )
        }
    }
}

private fun createWebView(
    context: Context,
    onUrlChanged: (String) -> Unit,
    onVisitedPage: (String, String) -> Unit
): WebView = WebView(context).apply {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.loadsImagesAutomatically = true
    settings.useWideViewPort = true
    settings.loadWithOverviewMode = true
    settings.setSupportZoom(true)
    settings.builtInZoomControls = true
    settings.displayZoomControls = false
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) settings.safeBrowsingEnabled = true
    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false
        override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
            onUrlChanged(url)
        }
        override fun onPageFinished(view: WebView, url: String) {
            onVisitedPage(url, view.title.orEmpty())
        }
    }
    webChromeClient = WebChromeClient()
}

@Composable
private fun ToolButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF241A34),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.07f))
    ) {
        Column(
            modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
            Text(label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun YukiPage(
    assistant: AssistantProfile,
    messages: List<ChatMessage>,
    provider: String,
    sending: Boolean,
    error: String?,
    onSend: (String) -> Unit,
    onClear: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.yuki_avatar),
                contentDescription = "Юки",
                modifier = Modifier.size(58.dp).clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(assistant.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("${provider} · встроенная помощница", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
            }
            IconButton(onClick = onClear) { Icon(Icons.Filled.Delete, contentDescription = "Очистить чат") }
        }
        Surface(
            color = Color(0xFF201531).copy(alpha = 0.88f),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF9C75FF).copy(alpha = 0.25f))
        ) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${assistant.name} на связи", fontWeight = FontWeight.SemiBold)
                    Text("Характер и стиль ответа задаются профилем помощника.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                }
                TextButton(onClick = onOpenSettings) { Text("API") }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            reverseLayout = false,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(color = Color(0xFF171020).copy(alpha = 0.8f), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text("Хмпф. Ну и что будем искать?", fontWeight = FontWeight.SemiBold)
                            Text("Спроси меня о сайте, попроси объяснить тему или помочь разобраться с текстом.", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
            itemsIndexed(messages) { index, message ->
                val fromUser = message.role == "user"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start) {
                    Surface(
                        color = if (fromUser) Color(0xFF553D7C) else Color(0xFF211831),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                            Text(if (fromUser) "Ты" else assistant.name, fontSize = 10.sp, color = Color(0xFFD8C9FF), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(message.text, fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                }
            }
            if (sending) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("${assistant.name} печатает…", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            if (error != null) {
                item {
                    Surface(color = Color(0xFF44202F), shape = RoundedCornerShape(12.dp)) {
                        Text(error, modifier = Modifier.padding(12.dp), color = Color(0xFFFFD8E0), fontSize = 12.sp)
                    }
                }
            }
        }

        Surface(color = Color(0xFF211631).copy(alpha = 0.95f), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Напиши Юки…", fontSize = 13.sp) },
                    singleLine = false,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        val outgoing = input
                        input = ""
                        keyboard?.hide()
                        onSend(outgoing)
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                IconButton(
                    onClick = {
                        val outgoing = input
                        input = ""
                        keyboard?.hide()
                        onSend(outgoing)
                    },
                    enabled = input.isNotBlank() && !sending
                ) { Icon(Icons.Filled.Send, contentDescription = "Отправить", tint = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}

@Composable
private fun LibraryPage(
    history: List<HistoryEntry>,
    bookmarks: List<Bookmark>,
    panelAlpha: Float,
    onOpen: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var selected by remember { mutableStateOf("Закладки") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Библиотека", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = selected == "Закладки", onClick = { selected = "Закладки" }, label = { Text("Закладки (${bookmarks.size})") })
            FilterChip(selected = selected == "История", onClick = { selected = "История" }, label = { Text("История (${history.size})") })
        }
        if (selected == "История") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClearHistory, enabled = history.isNotEmpty()) { Text("Очистить историю") }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (selected == "Закладки") {
                if (bookmarks.isEmpty()) item { EmptyState("Здесь пока нет закладок", "Нажми на значок закладки в браузере, чтобы сохранить сайт.") }
                items(bookmarks, key = { it.url }) { item ->
                    LibraryItem(title = item.title, subtitle = item.url, panelAlpha = panelAlpha, onClick = { onOpen(item.url) }, trailing = {
                        IconButton(onClick = { onRemoveBookmark(item.url) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить закладку") }
                    })
                }
            } else {
                if (history.isEmpty()) item { EmptyState("История пуста", "Открытые страницы появятся здесь.") }
                items(history, key = { "${it.url}_${it.visitedAt}" }) { item ->
                    LibraryItem(title = item.title, subtitle = item.url, panelAlpha = panelAlpha, onClick = { onOpen(item.url) }, trailing = null)
                }
            }
        }
    }
}

@Composable
private fun LibraryItem(
    title: String,
    subtitle: String,
    panelAlpha: Float,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)?
) {
    Surface(color = Color(0xFF20172C).copy(alpha = panelAlpha), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 13.dp, top = 10.dp, bottom = 10.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title.ifBlank { subtitle }, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (trailing != null) trailing()
        }
    }
}

@Composable
private fun AssistantsPage(
    assistants: List<AssistantProfile>,
    selectedId: String,
    panelAlpha: Float,
    onSelect: (String) -> Unit,
    onSave: (AssistantProfile) -> Unit,
    onDelete: (String) -> Unit
) {
    var editing by remember { mutableStateOf<AssistantProfile?>(null) }
    var creating by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Помощники", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Выбирай Юки или создай своего персонажа.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
            }
            Button(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = null); Text("Создать") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(assistants, key = { it.id }) { profile ->
                Surface(
                    color = Color(0xFF20172C).copy(alpha = panelAlpha),
                    shape = RoundedCornerShape(18.dp),
                    border = if (profile.id == selectedId) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (profile.isBuiltIn) {
                            Image(painterResource(R.drawable.yuki_avatar), contentDescription = profile.name, modifier = Modifier.size(52.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                        } else if (profile.avatarUri != null) {
                            UriAvatar(profile.avatarUri, 52.dp, fallbackColor = profile.avatarColor)
                        } else {
                            Box(Modifier.size(52.dp).clip(CircleShape).background(colorFromHex(profile.avatarColor)), contentAlignment = Alignment.Center) {
                                Text(profile.name.take(1).uppercase(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, fontWeight = FontWeight.Bold)
                            Text(profile.personality, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (profile.id == selectedId) Text("Выбран", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            TextButton(onClick = { onSelect(profile.id) }) { Text("Выбрать") }
                            if (!profile.isBuiltIn) Row {
                                IconButton(onClick = { editing = profile }) { Icon(Icons.Filled.Tune, contentDescription = "Изменить") }
                                IconButton(onClick = { onDelete(profile.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Удалить") }
                            }
                        }
                    }
                }
            }
        }
    }
    if (creating || editing != null) {
        AssistantEditorDialog(
            initial = editing,
            onDismiss = { creating = false; editing = null },
            onSave = { profile -> onSave(profile); creating = false; editing = null }
        )
    }
}

@Composable
private fun AssistantEditorDialog(
    initial: AssistantProfile?,
    onDismiss: () -> Unit,
    onSave: (AssistantProfile) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var personality by remember(initial?.id) { mutableStateOf(initial?.personality.orEmpty()) }
    var style by remember(initial?.id) { mutableStateOf(initial?.style.orEmpty()) }
    var color by remember(initial?.id) { mutableStateOf(initial?.avatarColor ?: "#8B5CF6") }
    var avatarUri by remember(initial?.id) { mutableStateOf(initial?.avatarUri) }
    val context = LocalContext.current
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            avatarUri = uri.toString()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новый помощник" else "Изменить помощника") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Имя") }, singleLine = true)
                OutlinedTextField(personality, { personality = it }, label = { Text("Характер") }, minLines = 2)
                OutlinedTextField(style, { style = it }, label = { Text("Стиль общения") }, minLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val selectedAvatar = avatarUri
                    if (selectedAvatar != null) UriAvatar(selectedAvatar, 48.dp, fallbackColor = color)
                    else Box(Modifier.size(48.dp).clip(CircleShape).background(colorFromHex(color)), contentAlignment = Alignment.Center) {
                        Text(name.take(1).ifBlank { "?" }.uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Аватар помощника", fontWeight = FontWeight.Medium, fontSize = 12.sp)
                        TextButton(onClick = { avatarPicker.launch(arrayOf("image/*")) }) { Text("Выбрать изображение") }
                    }
                }
                OutlinedTextField(color, { color = it }, label = { Text("Цвет аватара HEX") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && personality.isNotBlank()) {
                        onSave(
                            AssistantProfile(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                personality = personality.trim(),
                                style = style.trim().ifBlank { "Пиши понятно, доброжелательно и по делу." },
                                avatarColor = if (color.matches(Regex("^#[0-9A-Fa-f]{6}$"))) color else "#8B5CF6",
                                avatarUri = avatarUri
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && personality.isNotBlank()
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun SettingsPage(
    preferences: NovaPreferences,
    secrets: SecretsStore,
    onPreferencesChange: (NovaPreferences) -> Unit,
    onPickWallpaper: () -> Unit,
    onReset: () -> Unit
) {
    val providers = listOf("DeepSeek", "Groq", "Google Gemini")
    val engines = listOf("Google", "DuckDuckGo", "Bing")
    val keyDrafts = remember { mutableStateMapOf<String, String>() }
    val savedKeyState = remember { mutableStateMapOf<String, Boolean>() }
    var engineMenu by remember { mutableStateOf(false) }
    val suggestedModels = when (preferences.provider) {
        "DeepSeek" -> "deepseek-flash"
        "Groq" -> "openai/gpt-oss-120b"
        else -> "gemini-3.8-flash"
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 14.dp)) {
        item {
            Text("Настройки NOVA", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Внешний вид, поиск и подключение ИИ.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
        }
        item {
            SettingsCard(title = "Поисковая система", icon = Icons.Filled.Language) {
                Box {
                    OutlinedButton(onClick = { engineMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${preferences.searchEngine}  ▾")
                    }
                    DropdownMenu(expanded = engineMenu, onDismissRequest = { engineMenu = false }) {
                        engines.forEach { engine ->
                            DropdownMenuItem(text = { Text(engine) }, onClick = {
                                onPreferencesChange(preferences.copy(searchEngine = engine))
                                engineMenu = false
                            })
                        }
                    }
                }
                Text("Поиск запускается выбранной системой. Прямые адреса сайтов открываются напрямую.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
            }
        }
        item {
            SettingsCard(title = "ИИ-провайдер и модель", icon = Icons.Filled.SmartToy) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    providers.forEach { provider ->
                        FilterChip(
                            selected = preferences.provider == provider,
                            onClick = {
                                onPreferencesChange(preferences.copy(provider = provider, model = when (provider) {
                                    "DeepSeek" -> "deepseek-flash"
                                    "Groq" -> "openai/gpt-oss-120b"
                                    else -> "gemini-3.8-flash"
                                }))
                            },
                            label = { Text(provider, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = preferences.model,
                    onValueChange = { onPreferencesChange(preferences.copy(model = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Модель") },
                    placeholder = { Text(suggestedModels) },
                    singleLine = true
                )
                Text("Название модели можно изменить вручную, если провайдер обновит список.", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
            }
        }
        item {
            SettingsCard(title = "API-ключи", icon = Icons.Filled.Tune) {
                Text("Каждый ключ шифруется локально через Android Keystore. Он не отправляется в NOVA-сервер — только выбранному ИИ-провайдеру.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                providers.forEach { provider ->
                    val draft = keyDrafts[provider] ?: ""
                    val saved = savedKeyState[provider] ?: secrets.has(provider)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(provider, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(if (saved) "Сохранён" else "Не добавлен", fontSize = 10.sp, color = if (saved) Color(0xFF8FE1B1) else MaterialTheme.colorScheme.secondary)
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { keyDrafts[provider] = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("API-ключ $provider") },
                            placeholder = { Text(if (saved) "Ключ сохранён — введи новый для замены" else "Вставь API-ключ") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                if (draft.isNotBlank()) {
                                    secrets.save(provider, draft)
                                    keyDrafts[provider] = ""
                                    savedKeyState[provider] = true
                                }
                            }, enabled = draft.isNotBlank()) { Text("Сохранить ключ") }
                            TextButton(onClick = {
                                secrets.delete(provider)
                                keyDrafts[provider] = ""
                                savedKeyState[provider] = false
                            }, enabled = saved) { Text("Удалить") }
                        }
                    }
                    if (provider != providers.last()) HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
            }
        }
        item {
            SettingsCard(title = "Оформление", icon = Icons.Filled.Palette) {
                Text("Тема")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("dark" to "Тёмная", "light" to "Светлая").forEach { (value, label) ->
                        FilterChip(selected = preferences.theme == value, onClick = { onPreferencesChange(preferences.copy(theme = value)) }, label = { Text(label) })
                    }
                }
                Text("Акцентный цвет")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("#A78BFA", "#8B5CF6", "#D946EF", "#60A5FA", "#34D399").forEach { hex ->
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(colorFromHex(hex))
                                .border(if (preferences.accentHex.equals(hex, true)) 3.dp else 1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                .clickable { onPreferencesChange(preferences.copy(accentHex = hex)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (preferences.accentHex.equals(hex, true)) Icon(Icons.Filled.Check, contentDescription = "Выбран цвет", tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                    }
                }
                SliderLine("Прозрачность панелей", preferences.panelAlpha, 0.35f..1f, onChange = { onPreferencesChange(preferences.copy(panelAlpha = it)) }, display = "${(preferences.panelAlpha * 100).toInt()}%")
                SliderLine("Скругление", preferences.cornerRadius, 8f..36f, onChange = { onPreferencesChange(preferences.copy(cornerRadius = it)) }, display = "${preferences.cornerRadius.toInt()} dp")
                SliderLine("Масштаб интерфейса", preferences.uiScale, 0.85f..1.15f, onChange = { onPreferencesChange(preferences.copy(uiScale = it)) }, display = "${(preferences.uiScale * 100).toInt()}%")
            }
        }
        item {
            SettingsCard(title = "Обои", icon = Icons.Filled.Favorite) {
                Text("Можно выбрать изображение из галереи. Оно останется фоном после перезапуска.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onPickWallpaper) { Text("Выбрать из галереи") }
                    TextButton(onClick = { onPreferencesChange(preferences.copy(wallpaperUri = null)) }, enabled = preferences.wallpaperUri != null) { Text("Убрать") }
                }
                if (preferences.wallpaperUri != null) Text("Обои установлены", color = Color(0xFF8FE1B1), fontSize = 11.sp)
            }
        }
        item {
            SettingsCard(title = "Сброс", icon = Icons.Filled.Refresh) {
                Text("Вернуть оформление и параметры поиска к исходным. Сохранённые API-ключи не удаляются.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                OutlinedButton(onClick = onReset) { Text("Сбросить настройки") }
            }
        }
        item {
            Text("NOVA 1.0.0 · Android 8–16 · Kotlin + Compose + WebView", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SettingsCard(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = Color(0xFF20172C).copy(alpha = 0.92f),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun SliderLine(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, display: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(display, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Surface(color = Color(0xFF20172C).copy(alpha = 0.85f), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun BrandMark(size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(
            Brush.linearGradient(listOf(Color(0xFF9D75FF), Color(0xFF4F2E88)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Text("N", color = Color.White, fontWeight = FontWeight.Black, fontSize = (size.value * 0.56f).sp)
    }
}

@Composable
private fun WallpaperLayer(uri: String?) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uri) {
        value = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().alpha(0.20f),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun UriAvatar(uri: String, size: Dp, fallbackColor: String) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(bitmap = currentBitmap, contentDescription = "Аватар помощника", modifier = Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(CircleShape).background(colorFromHex(fallbackColor)), contentAlignment = Alignment.Center) {
            Text("?", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

private fun colorFromHex(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrElse { Color(0xFFA78BFA) }
