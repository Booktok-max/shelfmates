package com.shelfmates

import com.shelfmates.data.model.CatalogueHandoff
import org.junit.Assert.*
import org.junit.Test

class CatalogueHandoffTest {
    @Test fun parsesAndNormalizes() {
        val book = CatalogueHandoff.parse("shelfmates://save?title=The+Book&author=A+Writer&isbn=978-1234567890&cover=https%3A%2F%2Fexample.org%2Fcover&description=Hello")!!
        assertEquals("The Book", book.title)
        assertEquals("9781234567890", book.isbn)
        assertEquals("Hello", book.description)
        assertEquals("https://example.org/cover", book.cover)
    }
    @Test fun rejectsIncompleteOrWrongLinks() {
        assertNull(CatalogueHandoff.parse("shelfmates://save?title=Book"))
        assertNull(CatalogueHandoff.parse("https://save?title=Book&author=A"))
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
