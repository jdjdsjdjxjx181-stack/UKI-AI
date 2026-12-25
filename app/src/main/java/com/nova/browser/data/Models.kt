package com.nova.browser.data

import java.util.UUID

data class NovaPreferences(
    val theme: String = "dark",
    val accentHex: String = "#A78BFA",
    val panelAlpha: Float = 0.88f,
    val cornerRadius: Float = 22f,
    val uiScale: Float = 1f,
    val wallpaperUri: String? = null,
    val searchEngine: String = "DuckDuckGo",
    val provider: String = "DeepSeek",
    val model: String = "deepseek-flash",
    val assistantId: String = "yuki"
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Новая вкладка",
    val url: String = "https://duckduckgo.com"
)

data class HistoryEntry(
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class Bookmark(
    val url: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val role: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AssistantProfile(
    val id: String,
    val name: String,
    val personality: String,
    val style: String,
    val avatarColor: String = "#A78BFA",
    val avatarUri: String? = null,
    val isBuiltIn: Boolean = false
)

val DefaultYuki = AssistantProfile(
    id = "yuki",
    name = "Юки",
    personality = "Язвительная, остроумная и немного высокомерная, но без злобы. Любит короткие точные ответы, иногда подшучивает, не унижает собеседника и всегда старается быть полезной.",
    style = "Разговорный русский язык, лёгкий сарказм, ясные объяснения и дружелюбный тон.",
    avatarColor = "#B69CFF",
    isBuiltIn = true
)
