package com.typeway.launcher.search

import kotlinx.serialization.Serializable
import java.net.URLEncoder

@Serializable
enum class WebSearchEngine {
    DUCKDUCKGO,
    GOOGLE,
    STARTPAGE,
    BRAVE,
    OFF,
}

/** Pure URL builders for web search fallback pills (no network code here). */
object WebSearch {

    fun searchUrl(engine: WebSearchEngine, query: String): String? {
        val encoded = encode(query)
        if (encoded.isEmpty()) return null
        return when (engine) {
            WebSearchEngine.DUCKDUCKGO -> "https://duckduckgo.com/?q=$encoded"
            WebSearchEngine.GOOGLE -> "https://www.google.com/search?q=$encoded"
            WebSearchEngine.STARTPAGE -> "https://www.startpage.com/sp/search?query=$encoded"
            WebSearchEngine.BRAVE -> "https://search.brave.com/search?q=$encoded"
            WebSearchEngine.OFF -> null
        }
    }

    fun mapsUrl(query: String): String? {
        val encoded = encode(query)
        if (encoded.isEmpty()) return null
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun playStoreUrl(query: String): String? {
        val encoded = encode(query)
        if (encoded.isEmpty()) return null
        return "https://play.google.com/store/search?q=$encoded&c=apps"
    }

    private fun encode(query: String): String =
        URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
}
