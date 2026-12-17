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
    @Test fun providerIdBreaksTiesNumerically() {
        for (prefix in listOf("xt-series:", "xt-live:", "xt-vod:")) {
            for (timestamp in listOf(0L, 1700000000000L)) {
                val older = a.copy(id = prefix + "9", addedMillis = timestamp)
                val newer = b.copy(id = prefix + "101", addedMillis = timestamp)
                val input = listOf(older, newer)
                assertEquals(input.reversed(), LibrarySort.ADDED_DESC.order(input))
                assertEquals(input, LibrarySort.ADDED_ASC.order(input))
                assertNotNull(LibrarySort.ADDED_ASC.arrange(input).note)
                assertSame(input, LibrarySort.DEFAULT.order(input))
            }
        }
    }
    @Test fun datesBeatIdsAndUnknownsStayLast() {
        val older = a.copy(id = "xt-vod:500")
        val newer = b.copy(id = "xt-vod:9")
        val unknown = c.copy(id = "xt-vod:800")
        val items = listOf(unknown, newer, older)
        assertEquals(listOf(newer, older, unknown), LibrarySort.ADDED_DESC.order(items))
        assertEquals(listOf(older, newer, unknown), LibrarySort.ADDED_ASC.order(items))
        assertNull(LibrarySort.ADDED_ASC.arrange(listOf(newer, older)).note)
    }
    @Test fun undatedPlaylistUsesPosition() {
        val items = rows.map { it.copy(addedMillis = 0) }
        assertEquals(items.reversed(), LibrarySort.ADDED_DESC.order(items))
        assertEquals(items, LibrarySort.ADDED_ASC.order(items))
        assertNotNull(LibrarySort.ADDED_DESC.arrange(items).note)
    }
    @Test fun dateFormats() {
        for (value in listOf("2023-11-14 22:13:20", "2023-11-14T22:13:20Z",
            "2023-11-15T00:13:20+02:00", "1700000000.0")) {
            assertEquals(1700000000000L, addedMillis(value))
        }
        assertEquals(0L, addedMillis("2025-02-29"))
        val entry = nl.vanvrouwerff.iptv.data.m3u.M3uParser.parse(
            "#EXTINF:-1 date-added=\"2023-11-14 22:13:20\",Sample\nhttps://example.org/movie/test.mp4"
        ).single()
        assertEquals(1700000000000L, entry.addedMillis)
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
