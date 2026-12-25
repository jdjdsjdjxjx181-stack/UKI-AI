package com.nova.browser.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small local store for NOVA's non-secret settings and user data. */
class NovaStore(context: Context) {
    private val prefs = context.getSharedPreferences("nova_local_store", Context.MODE_PRIVATE)

    fun loadPreferences(): NovaPreferences {
        val json = prefs.getString(KEY_SETTINGS, null)?.let(::runCatchingJson) ?: return NovaPreferences()
        return NovaPreferences(
            theme = json.optString("theme", "dark"),
            accentHex = json.optString("accentHex", "#A78BFA"),
            panelAlpha = json.optDouble("panelAlpha", 0.88).toFloat().coerceIn(0.35f, 1f),
            cornerRadius = json.optDouble("cornerRadius", 22.0).toFloat().coerceIn(8f, 36f),
            uiScale = json.optDouble("uiScale", 1.0).toFloat().coerceIn(0.85f, 1.15f),
            wallpaperUri = json.optString("wallpaperUri").takeIf { it.isNotBlank() && it != "null" },
            searchEngine = json.optString("searchEngine", "DuckDuckGo"),
            provider = json.optString("provider", "DeepSeek"),
            model = json.optString("model", "deepseek-flash"),
            assistantId = json.optString("assistantId", "yuki")
        )
    }

    fun savePreferences(value: NovaPreferences) {
        val json = JSONObject()
            .put("theme", value.theme)
            .put("accentHex", value.accentHex)
            .put("panelAlpha", value.panelAlpha.toDouble())
            .put("cornerRadius", value.cornerRadius.toDouble())
            .put("uiScale", value.uiScale.toDouble())
            .put("wallpaperUri", value.wallpaperUri)
            .put("searchEngine", value.searchEngine)
            .put("provider", value.provider)
            .put("model", value.model)
            .put("assistantId", value.assistantId)
        prefs.edit().putString(KEY_SETTINGS, json.toString()).apply()
    }

    fun resetPreferences() {
        prefs.edit().remove(KEY_SETTINGS).apply()
    }

    fun loadHistory(): List<HistoryEntry> = readArray(KEY_HISTORY) { item ->
        HistoryEntry(
            url = item.optString("url"),
            title = item.optString("title", item.optString("url")),
            visitedAt = item.optLong("visitedAt", System.currentTimeMillis())
        )
    }.filter { it.url.isNotBlank() }

    fun addHistory(entry: HistoryEntry) {
        val history = loadHistory().toMutableList()
        history.removeAll { it.url == entry.url }
        history.add(0, entry)
        writeArray(KEY_HISTORY, history.take(500).map {
            JSONObject().put("url", it.url).put("title", it.title).put("visitedAt", it.visitedAt)
        })
    }

    fun clearHistory() = prefs.edit().remove(KEY_HISTORY).apply()

    fun loadBookmarks(): List<Bookmark> = readArray(KEY_BOOKMARKS) { item ->
        Bookmark(
            url = item.optString("url"),
            title = item.optString("title", item.optString("url")),
            createdAt = item.optLong("createdAt", System.currentTimeMillis())
        )
    }.filter { it.url.isNotBlank() }

    fun addBookmark(bookmark: Bookmark) {
        val items = loadBookmarks().toMutableList()
        items.removeAll { it.url == bookmark.url }
        items.add(0, bookmark)
        writeArray(KEY_BOOKMARKS, items.map {
            JSONObject().put("url", it.url).put("title", it.title).put("createdAt", it.createdAt)
        })
    }

    fun removeBookmark(url: String) {
        writeArray(KEY_BOOKMARKS, loadBookmarks().filterNot { it.url == url }.map {
            JSONObject().put("url", it.url).put("title", it.title).put("createdAt", it.createdAt)
        })
    }

    fun loadChat(): List<ChatMessage> = readArray(KEY_CHAT) { item ->
        ChatMessage(
            role = item.optString("role", "assistant"),
            text = item.optString("text"),
            createdAt = item.optLong("createdAt", System.currentTimeMillis())
        )
    }.filter { it.text.isNotBlank() }

    fun saveChat(messages: List<ChatMessage>) {
        writeArray(KEY_CHAT, messages.takeLast(250).map {
            JSONObject().put("role", it.role).put("text", it.text).put("createdAt", it.createdAt)
        })
    }

    fun clearChat() = prefs.edit().remove(KEY_CHAT).apply()

    fun loadAssistants(): List<AssistantProfile> = readArray(KEY_ASSISTANTS) { item ->
        AssistantProfile(
            id = item.optString("id"),
            name = item.optString("name"),
            personality = item.optString("personality"),
            style = item.optString("style"),
            avatarColor = item.optString("avatarColor", "#8B5CF6"),
            avatarUri = item.optString("avatarUri").takeIf { it.isNotBlank() && it != "null" },
            isBuiltIn = false
        )
    }.filter { it.id.isNotBlank() && it.name.isNotBlank() }

    fun saveAssistants(assistants: List<AssistantProfile>) {
        writeArray(KEY_ASSISTANTS, assistants.filterNot { it.isBuiltIn }.map {
            JSONObject()
                .put("id", it.id)
                .put("name", it.name)
                .put("personality", it.personality)
                .put("style", it.style)
                .put("avatarColor", it.avatarColor)
                .put("avatarUri", it.avatarUri)
        })
    }

    private fun <T> readArray(key: String, mapper: (JSONObject) -> T): List<T> {
        val source = prefs.getString(key, null) ?: return emptyList()
        val array = runCatching { JSONArray(source) }.getOrNull() ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                runCatching { mapper(item) }.getOrNull()?.let { mapped -> add(mapped) }
            }
        }
    }

    private fun writeArray(key: String, items: List<JSONObject>) {
        val array = JSONArray()
        items.forEach { item -> array.put(item) }
        prefs.edit().putString(key, array.toString()).apply()
    }

    private fun runCatchingJson(source: String): JSONObject? = runCatching { JSONObject(source) }.getOrNull()

    private companion object {
        const val KEY_SETTINGS = "settings"
        const val KEY_HISTORY = "history"
        const val KEY_BOOKMARKS = "bookmarks"
        const val KEY_CHAT = "chat"
        const val KEY_ASSISTANTS = "assistants"
    }
}
