package com.shelfmates.data.model

import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest
import org.json.JSONObject

data class CatalogueHandoff(
    val title: String,
    val author: String,
    val isbn: String = "",
    val cover: String = "",
    val description: String = ""
) {
    val identity: String get() = "milky_" + digest(
        if (isbn.isNotEmpty()) isbn else title.lowercase() + "|" + author.lowercase()
    )
    fun shelfId(uid: String) = "saved_${uid}_$identity"
    fun toJson(): String = JSONObject()
        .put("title", title)
        .put("author", author)
        .put("isbn", isbn)
        .put("cover", cover)
        .put("description", description)
        .toString()

    companion object {
        private val SHELFMATES_HOSTS = setOf(
            "shelfmate-89898.web.app",
            "shelfmates.atomic-shelf.com"
        )

        private fun digest(s: String) = MessageDigest.getInstance("SHA-256")
            .digest(s.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        private fun make(t: String, a: String, i: String, c: String, d: String): CatalogueHandoff? {
            val title = t.trim().take(500)
            val author = a.trim().take(500)
            if (title.isEmpty() || author.isEmpty()) return null
            val isbn = i.uppercase().replace(Regex("[^0-9X]"), "")
                .takeIf { it.matches(Regex("([0-9]{13}|[0-9]{9}[0-9X])")) } ?: ""
            val cover = runCatching {
                URI(c).takeIf {
                    it.scheme == "https" && it.host != null && it.userInfo == null
                }?.toString()
            }.getOrNull() ?: ""
            return CatalogueHandoff(title, author, isbn, cover, d.trim().take(12000))
        }

        /**
         * Accepts both the legacy custom URI and the canonical HTTPS query
         * contract emitted by Milky Readers. HTTPS is restricted to the
         * Shelfmates host; other websites cannot inject a save request.
         */
        fun parse(raw: String): CatalogueHandoff? = runCatching {
            val uri = URI(raw)
            val isLegacy = uri.scheme == "shelfmates" && uri.host == "save"
            val isMilkyHttps = uri.scheme == "https" &&
                uri.host?.lowercase(java.util.Locale.ROOT) in SHELFMATES_HOSTS &&
                (uri.port == -1 || uri.port == 443) &&
                (uri.path.isNullOrEmpty() || uri.path == "/") &&
                uri.userInfo == null
            if (!isLegacy && !isMilkyHttps) return null

            val params = (uri.rawQuery ?: "").split("&").mapNotNull {
                val pair = it.split("=", limit = 2)
                if (pair.size != 2) null
                else URLDecoder.decode(pair[0], "UTF-8") to URLDecoder.decode(pair[1], "UTF-8")
            }.toMap()

            if (isMilkyHttps) {
                make(
                    params["saveBookTitle"].orEmpty(),
                    params["saveBookAuthor"].orEmpty(),
                    params["saveBookIsbn"].orEmpty(),
                    params["saveBookCover"].orEmpty(),
                    params["saveBookDescription"].orEmpty()
                )
            } else {
                make(
                    params["title"].orEmpty(),
                    params["author"].orEmpty(),
                    params["isbn"].orEmpty(),
                    params["cover"].orEmpty(),
                    params["description"].orEmpty()
                )
            }
        }.getOrNull()

        fun fromJson(raw: String): CatalogueHandoff? = runCatching {
            val o = JSONObject(raw)
            make(
                o.optString("title"),
                o.optString("author"),
                o.optString("isbn"),
                o.optString("cover"),
                o.optString("description")
            )
        }.getOrNull()
    }
}
