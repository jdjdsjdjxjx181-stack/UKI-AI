package com.nova.browser.browser

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object BrowserUtils {
    fun resolveAddress(input: String, engine: String): String {
        val value = input.trim()
        if (value.isEmpty()) return homeUrl(engine)
        if (value.startsWith("https://", true) || value.startsWith("http://", true)) return value

        val looksLikeDomain = !value.contains(' ') && (
            value.startsWith("www.", true) ||
                value.matches(Regex("(?i)^[a-z0-9-]+(\\.[a-z0-9-]+)+(?:/.*)?$"))
            )
        if (looksLikeDomain) return "https://$value"

        val query = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
        return when (engine.lowercase()) {
            "google" -> "https://www.google.com/search?q=$query"
            "bing" -> "https://www.bing.com/search?q=$query"
            else -> "https://duckduckgo.com/?q=$query"
        }
    }

    fun homeUrl(engine: String): String = when (engine.lowercase()) {
        "google" -> "https://www.google.com"
        "bing" -> "https://www.bing.com"
        else -> "https://duckduckgo.com"
    }
}
