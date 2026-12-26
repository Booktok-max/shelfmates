package com.shelfmates

import com.shelfmates.data.model.CatalogueHandoff
import org.junit.Assert.*
import org.junit.Test

class CatalogueHandoffTest {
    @Test fun parsesAndNormalizesLegacyCustomUri() {
        val book = CatalogueHandoff.parse("shelfmates://save?title=The+Book&author=A+Writer&isbn=978-1234567890&cover=https%3A%2F%2Fexample.org%2Fcover&description=Hello")!!
        assertEquals("The Book", book.title)
        assertEquals("9781234567890", book.isbn)
        assertEquals("Hello", book.description)
        assertEquals("https://example.org/cover", book.cover)
    }

    @Test fun parsesTheExactMilkyReadersHttpsContract() {
        val book = CatalogueHandoff.parse(
            "https://shelfmate-89898.web.app/?saveBookTitle=The+Book" +
                "&saveBookAuthor=A+Writer&saveBookIsbn=978-1-2345-6789-0" +
                "&saveBookCover=https%3A%2F%2Fexample.org%2Fcover.jpg" +
                "&saveBookDescription=A+description"
        )!!
        assertEquals("The Book", book.title)
        assertEquals("A Writer", book.author)
        assertEquals("9781234567890", book.isbn)
        assertEquals("https://example.org/cover.jpg", book.cover)
        assertEquals("A description", book.description)
    }

    @Test fun acceptsTheCustomHostDuringDnsMigration() {
        val book = CatalogueHandoff.parse(
            "https://shelfmates.atomic-shelf.com/?saveBookTitle=The+Book&saveBookAuthor=A+Writer"
        )!!
        assertEquals("The Book", book.title)
        assertEquals("A Writer", book.author)
    }

    @Test fun rejectsIncompleteOrUntrustedLinks() {
        assertNull(CatalogueHandoff.parse("shelfmates://save?title=Book"))
        assertNull(CatalogueHandoff.parse("https://save?saveBookTitle=Book&saveBookAuthor=A"))
        assertNull(CatalogueHandoff.parse("https://evil.example/?saveBookTitle=Book&saveBookAuthor=A"))
        assertNull(CatalogueHandoff.parse("https://shelfmate-89898.web.app:444/?saveBookTitle=Book&saveBookAuthor=A"))
        assertNull(CatalogueHandoff.parse("https://user@shelfmate-89898.web.app/?saveBookTitle=Book&saveBookAuthor=A"))
        assertNull(CatalogueHandoff.parse("https://shelfmate-89898.web.app/other?saveBookTitle=Book&saveBookAuthor=A"))
        assertNull(CatalogueHandoff.parse("shelfmates://save?title=%ZZ&author=A"))
    }

    @Test fun unsafeCoverIsDiscarded() {
        val book = CatalogueHandoff.parse("shelfmates://save?title=Book&author=A&cover=http%3A%2F%2Fexample.org")!!
        assertEquals("", book.cover)
    }

    @Test fun identityIsStableAndScopedToUser() {
        val a = CatalogueHandoff("Book", "Author", "9781234567890")
        val b = CatalogueHandoff("Other edition title", "Author", "9781234567890")
        assertEquals(a.shelfId("one"), b.shelfId("one"))
        assertNotEquals(a.shelfId("one"), a.shelfId("two"))
    }
}
