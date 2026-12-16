package nl.vanvrouwerff.iptv.data

import org.junit.Assert.*
import org.junit.Test
import nl.vanvrouwerff.iptv.data.db.toDomain
import nl.vanvrouwerff.iptv.data.db.toEntity

class LibrarySortTest {
    private fun row(name: String, release: Int, added: Long) =
        Channel(name, name, null, "Test", null, null, ContentType.MOVIE, addedMillis = added, releaseKey = release)
    private val a = row("A", 20260601, 10)
    private val b = row("B", 20260101, 20)
    private val c = row("C", 0, 0)
    private val rows = listOf(c, b, a)

    @Test fun releaseOrder() {
        assertEquals(listOf(a,b,c), LibrarySort.RELEASE_DESC.order(rows))
        assertEquals(listOf(b,a,c), LibrarySort.RELEASE_ASC.order(rows))
    }
    @Test fun addedOrder() {
        assertEquals(listOf(b,a,c), LibrarySort.ADDED_DESC.order(rows))
        assertEquals(listOf(a,b,c), LibrarySort.ADDED_ASC.order(rows))
    }
    @Test fun titlesAndReset() {
        assertEquals(listOf(a,b,c), LibrarySort.NAME_ASC.order(rows))
        assertEquals(rows, LibrarySort.NAME_DESC.order(rows))
        assertSame(rows, LibrarySort.DEFAULT.order(rows))
    }
    @Test fun parseDates() {
        assertEquals(20240229, releaseKey("2024-02-29", "Film"))
        assertEquals(19970000, releaseKey("2025-02-29", "Titanic ( 1997 )"))
        assertEquals(0, releaseKey(null, "1917"))
        assertEquals(0, releaseKey(null, "Film 1080p"))
        assertEquals(20250000, releaseKey("2025", "Film"))
    }
    @Test fun epoch() {
        assertEquals(1700000000000L, addedMillis("1700000000"))
        assertEquals(1700000000000L, addedMillis("1700000000000"))
        assertEquals(0L, addedMillis("invalid"))
    }
    @Test fun mapping() {
        assertEquals(a, a.toEntity(1).toDomain())
        assertEquals(19720000, row("Movie (1972)",0,0).toEntity(1).releaseKey)
    }
    @Test fun largeStableSort() {
        val large = List(40000) { row(it.toString(), 0, (it % 100).toLong()) }
        val sorted = LibrarySort.ADDED_DESC.order(large)
        assertEquals(40000, sorted.size)
        assertEquals("99", sorted[0].name)
        assertEquals("199", sorted[1].name)
        assertEquals(0L, sorted.last().addedMillis)
    }
}
