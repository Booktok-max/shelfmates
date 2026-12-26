package com.shelfmates

import com.shelfmates.data.remote.CatalogueApi
import com.shelfmates.data.remote.CatalogueEdition
import com.shelfmates.data.remote.SharedCatalogueBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogueApiTest {
    @Test fun isbnMatchWinsEvenWhenTitleDiffers() {
        val editionMatch = SharedCatalogueBook(
            id = "catalogue-1",
            title = "Alternate Title",
            authors = listOf("A Writer"),
            editions = listOf(CatalogueEdition(isbn13 = "9781234567890"))
        )
        val unrelated = SharedCatalogueBook(
            id = "catalogue-2",
            title = "The Book",
            authors = listOf("A Writer"),
            editions = listOf(CatalogueEdition(isbn13 = "9780000000000"))
        )
        assertEquals(listOf(editionMatch), CatalogueApi.matchIsbn(listOf(unrelated, editionMatch), "978-1-2345-6789-0"))
    }

    @Test fun titleAndAuthorMatchingIsExactAfterUnicodeNormalization() {
        val exact = SharedCatalogueBook(
            id = "catalogue-1",
            title = "The  Book: A Story",
            authors = listOf("A. Writer")
        )
        val wrongAuthor = SharedCatalogueBook(
            id = "catalogue-2",
            title = "The Book A Story",
            authors = listOf("Another Writer")
        )
        val wrongTitle = SharedCatalogueBook(
            id = "catalogue-3",
            title = "The Other Book",
            authors = listOf("A. Writer")
        )
        assertEquals(
            listOf(exact),
            CatalogueApi.matchTitleAuthor(listOf(exact, wrongAuthor, wrongTitle), "The Book: A Story", "A. Writer")
        )
    }

    @Test fun isbnNormalizationIgnoresSeparatorsAndCase() {
        assertEquals("9781234567890", CatalogueApi.normalizeIsbn("978-1-2345-6789-0"))
        assertTrue(CatalogueApi.matchIsbn(emptyList(), "").isEmpty())
    }

    @Test fun milkyIdentityMatchesWebClientContract() {
        assertEquals("isbn-9781234567890", CatalogueApi.milkyIdentity("Different title", "Writer", "978-1-2345-6789-0"))
        assertEquals("title-the-book-a-writer", CatalogueApi.milkyIdentity("The Book", "A Writer", ""))
    }

    @Test fun firestoreCatalogueFieldsKeepOnlyHttpsDestinations() {
        val book = SharedCatalogueBook(
            id = "catalogue-1",
            title = "The Book",
            authors = listOf("A Writer"),
            readingOptions = listOf(
                com.shelfmates.data.remote.CatalogueReadingOption(
                    provider = "Google_Books",
                    kind = "preview",
                    url = "https://books.example/preview"
                ),
                com.shelfmates.data.remote.CatalogueReadingOption(
                    provider = "Unsafe",
                    kind = "purchase",
                    url = "http://unsafe.example/book"
                )
            )
        )
        val fields = CatalogueApi.firestoreFields(book)
        assertEquals("atomic-shelf", fields["catalogueProvider"])
        val links = fields["catalogueLinks"] as List<Map<String, String>>
        assertEquals(1, links.size)
        assertEquals("https://books.example/preview", links.single()["url"])
    }
}
