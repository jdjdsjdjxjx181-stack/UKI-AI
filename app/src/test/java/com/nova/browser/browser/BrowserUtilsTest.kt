package com.nova.browser.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserUtilsTest {
    @Test
    fun keepsExplicitHttpsAddress() {
        assertEquals("https://example.com/path", BrowserUtils.resolveAddress("https://example.com/path", "Google"))
    }

    @Test
    fun addsHttpsToDomain() {
        assertEquals("https://example.com", BrowserUtils.resolveAddress("example.com", "Bing"))
    }

    @Test
    fun usesSelectedSearchEngine() {
        assertEquals("https://www.google.com/search?q=hello+world", BrowserUtils.resolveAddress("hello world", "Google"))
        assertEquals("https://www.bing.com/search?q=nova", BrowserUtils.resolveAddress("nova", "Bing"))
        assertEquals("https://duckduckgo.com/?q=nova", BrowserUtils.resolveAddress("nova", "DuckDuckGo"))
    }

    @Test
    fun emptySearchOpensEngineHome() {
        assertEquals("https://duckduckgo.com", BrowserUtils.resolveAddress("   ", "DuckDuckGo"))
    }
}
