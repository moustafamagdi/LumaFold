package nl.vanvrouwerff.iptv.data.repo

import nl.vanvrouwerff.iptv.data.Channel
import nl.vanvrouwerff.iptv.data.ContentType
import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderOrderTest {
    private fun item(id: String, group: String?, type: ContentType = ContentType.MOVIE) =
        Channel(id, id, null, group, null, null, type)

    @Test fun categoryListsWinOverStreamOrderPerType() {
        val channels = ContentType.values().flatMap { type ->
            listOf(item("$type-1", "Arabic", type), item("$type-2", "International", type))
        }
        val snapshot = PlaylistSnapshot(channels, categoryOrder = mapOf(
            ContentType.TV to listOf("International", "Arabic"),
            ContentType.MOVIE to listOf("International", "Arabic"),
            ContentType.SERIES to listOf("Arabic", "International")
        ))
        val rows = snapshot.categoryEntities()
        for (type in ContentType.values()) {
            assertEquals(snapshot.categoryOrder[type], rows.filter { it.type == type.name }.sortedBy { it.sortIndex }.map { it.name })
        }
        assertEquals("Arabic", snapshot.channels.first().groupTitle)
    }

    @Test fun skipsEmptyGroupsAndAppendsUnlistedOnesOnce() {
        val snapshot = PlaylistSnapshot(listOf(item("a","Z"), item("b","A"), item("c","B"), item("d","Z")),
            categoryOrder = mapOf(ContentType.MOVIE to listOf("Filtered", "B", "B")))
        assertEquals(listOf("B","Z","A"), snapshot.categoryEntities().sortedBy { it.sortIndex }.map { it.name })
    }

    @Test fun playlistWithoutCategoryEndpointKeepsFirstAppearance() {
        val snapshot = PlaylistSnapshot(listOf(item("a","Z"), item("b",null), item("c","A"), item("d","Z")))
        assertEquals(listOf("Z","A"), snapshot.categoryEntities().map { it.name })
    }
}
