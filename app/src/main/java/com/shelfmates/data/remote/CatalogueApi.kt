package com.shelfmates.data.remote

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CatalogueEdition(
    val isbn10: String = "",
    val isbn13: String = "",
    val publisher: String = "",
    val publicationDate: String = "",
    val format: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = buildMap {
        if (isbn10.isNotBlank()) put("isbn10", isbn10)
        if (isbn13.isNotBlank()) put("isbn13", isbn13)
        if (publisher.isNotBlank()) put("publisher", publisher)
        if (publicationDate.isNotBlank()) put("publicationDate", publicationDate)
        if (format.isNotBlank()) put("format", format)
    }
}

data class CatalogueReadingOption(
    val provider: String = "",
    val kind: String = "",
    val format: String = "",
    val url: String = "",
    val attribution: String = "",
    val territory: String = ""
)

data class CatalogueSource(
    val provider: String = "",
    val sourceUrl: String = "",
    val attributionText: String = ""
)

data class SharedCatalogueBook(
    val id: String,
    val title: String,
    val authors: List<String> = emptyList(),
    val coverUrl: String = "",
    val description: String = "",
    val genres: List<String> = emptyList(),
    val language: String = "",
    val editions: List<CatalogueEdition> = emptyList(),
    val readingOptions: List<CatalogueReadingOption> = emptyList(),
    val sources: List<CatalogueSource> = emptyList()
)

sealed interface CatalogueResolution {
    data class Found(val book: SharedCatalogueBook) : CatalogueResolution
    data class Ambiguous(val matches: List<SharedCatalogueBook>) : CatalogueResolution
    data object NotFound : CatalogueResolution
}

class CatalogueLookupException(
    message: String,
    val retryable: Boolean
) : Exception(message)

/**
 * Mirrors the Shelfmates web lookup contract:
 * ISBN edition match first, then exact normalized title + author match.
 */
object CatalogueApi {
    private const val BASE_URL = "https://storypal.atomic-shelf.com/api/catalogue"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

    suspend fun resolve(title: String, author: String, isbn: String): CatalogueResolution =
        withContext(Dispatchers.IO) {
            val normalizedIsbn = normalizeIsbn(isbn)
            if (normalizedIsbn.isNotEmpty()) {
                val byIsbn = fetchItems("isbn:$normalizedIsbn")
                val isbnMatches = matchIsbn(byIsbn, normalizedIsbn)
                if (isbnMatches.size == 1) return@withContext CatalogueResolution.Found(isbnMatches.first())
                if (isbnMatches.size > 1) return@withContext CatalogueResolution.Ambiguous(isbnMatches)
            }

            val byTitle = fetchItems(title)
            val exactMatches = matchTitleAuthor(byTitle, title, author)
            when (exactMatches.size) {
                0 -> CatalogueResolution.NotFound
                1 -> CatalogueResolution.Found(exactMatches.first())
                else -> CatalogueResolution.Ambiguous(exactMatches)
            }
        }

    private fun fetchItems(query: String): List<SharedCatalogueBook> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = getJson("$BASE_URL/books?q=$encoded&limit=100&audience=adult")
        val items = json.optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            items.optJSONObject(index)?.let(::parseBook)
        }
    }

    private fun getJson(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val retryable = status == 429 || status >= 500
                val message = if (retryable) {
                    "The catalogue is temporarily unavailable. Your save is still pending."
                } else {
                    "The catalogue request was refused ($status)."
                }
                throw CatalogueLookupException(message, retryable)
            }
            return try {
                JSONObject(body)
            } catch (_: Exception) {
                throw CatalogueLookupException(
                    "The catalogue returned an unreadable response. Your save is still pending.",
                    true
                )
            }
        } catch (error: CatalogueLookupException) {
            throw error
        } catch (_: Exception) {
            throw CatalogueLookupException(
                "The catalogue could not be reached. Your save is still pending.",
                true
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun parseBook(json: JSONObject): SharedCatalogueBook? {
        val id = json.optString("id").trim()
        val title = json.optString("title").trim()
        if (id.isEmpty() || title.isEmpty()) return null
        return SharedCatalogueBook(
            id = id,
            title = title,
            authors = stringArray(json.optJSONArray("authors")),
            coverUrl = safeHttps(json.optString("coverUrl")),
            description = json.optString("description").trim(),
            genres = stringArray(json.optJSONArray("genres")),
            language = json.optString("language").trim(),
            editions = objectArray(json.optJSONArray("editions")) { item ->
                CatalogueEdition(
                    isbn10 = item.optString("isbn10"),
                    isbn13 = item.optString("isbn13"),
                    publisher = item.optString("publisher"),
                    publicationDate = item.optString("publicationDate"),
                    format = item.optString("format")
                )
            },
            readingOptions = objectArray(json.optJSONArray("readingOptions")) { item ->
                CatalogueReadingOption(
                    provider = item.optString("provider"),
                    kind = item.optString("kind"),
                    format = item.optString("format"),
                    url = safeHttps(item.optString("url")),
                    attribution = item.optString("attribution"),
                    territory = item.optString("territory")
                )
            },
            sources = objectArray(json.optJSONArray("sources")) { item ->
                CatalogueSource(
                    provider = item.optString("provider"),
                    sourceUrl = safeHttps(item.optString("sourceUrl")),
                    attributionText = item.optString("attributionText")
                )
            }
        )
    }

    private fun stringArray(array: JSONArray?): List<String> =
        if (array == null) emptyList() else (0 until array.length())
            .map { array.optString(it).trim() }.filter { it.isNotEmpty() }

    private fun <T> objectArray(array: JSONArray?, parse: (JSONObject) -> T): List<T> =
        if (array == null) emptyList() else (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let(parse)
        }

    internal fun matchIsbn(items: List<SharedCatalogueBook>, isbn: String): List<SharedCatalogueBook> {
        val target = normalizeIsbn(isbn)
        if (target.isEmpty()) return emptyList()
        return items.filter { book ->
            book.editions.any { edition ->
                listOf(edition.isbn10, edition.isbn13).any { normalizeIsbn(it) == target }
            }
        }
    }

    internal fun matchTitleAuthor(
        items: List<SharedCatalogueBook>,
        title: String,
        author: String
    ): List<SharedCatalogueBook> {
        val normalizedTitle = normalize(title)
        val normalizedAuthor = normalize(author)
        if (normalizedTitle.isEmpty() || normalizedAuthor.isEmpty()) return emptyList()
        return items.filter { book ->
            normalize(book.title) == normalizedTitle &&
                book.authors.any { normalize(it) == normalizedAuthor }
        }
    }

    internal fun normalizeIsbn(value: String): String =
        value.replace(Regex("[^0-9Xx]"), "").uppercase(Locale.ROOT)

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    private fun safeHttps(value: String): String = runCatching {
        URI(value.trim()).takeIf {
            it.scheme == "https" && !it.host.isNullOrBlank() && it.userInfo == null
        }?.toString().orEmpty()
    }.getOrDefault("")

    fun firestoreFields(book: SharedCatalogueBook): Map<String, Any?> {
        val links = linkedMapOf<String, Map<String, String>>()
        book.readingOptions.forEach { option ->
            val url = safeHttps(option.url)
            if (url.isBlank()) return@forEach
            val provider = option.provider.ifBlank { "Catalogue" }.replace('-', ' ').replace('_', ' ')
            val kind = option.kind.ifBlank { "information" }
            val label = option.attribution.ifBlank {
                when (kind) {
                    "purchase" -> "Buy this book"
                    "borrow" -> "Borrow this book"
                    "preview" -> "Read a preview"
                    "full_text_external", "full_text_stored" -> "Read online"
                    else -> provider
                }
            }
            links[url] = mapOf("label" to label, "kind" to kind, "provider" to provider, "url" to url)
        }
        book.sources.forEach { source ->
            val url = safeHttps(source.sourceUrl)
            if (url.isBlank() || links.containsKey(url)) return@forEach
            val provider = source.provider.ifBlank { "Catalogue" }.replace('-', ' ').replace('_', ' ')
            links[url] = mapOf("label" to "View on $provider", "kind" to "source", "provider" to provider, "url" to url)
        }
        return mapOf(
            "catalogueBookId" to book.id,
            "catalogueProvider" to "atomic-shelf",
            "savedAsRecommendation" to true,
            "language" to book.language,
            "catalogueLinks" to links.values.toList(),
            "catalogueEditions" to book.editions.map { it.toFirestoreMap() }
        )
    }

    fun milkyIdentity(title: String, author: String, isbn: String): String {
        val normalized = normalizeIsbn(isbn)
        if (normalized.isNotEmpty()) return "isbn-$normalized"
        fun slug(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), "-")
            .trim('-')
        return "title-${slug(title)}-${slug(author)}"
    }

    fun milkyFirestoreFields(isbn: String, identity: String): Map<String, Any?> {
        val normalized = normalizeIsbn(isbn)
        return buildMap {
            put("catalogueBookId", "milky:$identity")
            put("catalogueProvider", "milky")
            put("savedAsRecommendation", true)
            put("catalogueLinks", emptyList<Map<String, String>>())
            put("catalogueEditions", emptyList<Map<String, Any>>())
            if (normalized.isNotEmpty()) put("sourceIsbn", normalized)
        }
    }
}
