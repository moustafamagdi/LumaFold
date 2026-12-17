package nl.vanvrouwerff.iptv.player

// MediaMetadataRetriever alternates small sample-table reads with video data.
// Keep a bounded LRU so alternating requests don't exhaust the range budget.
internal class RangePages {
    internal class Page {
        val bytes = ByteArray(512 * 1024)
        var start = -1L
        var count = 0
        fun contains(position: Long) = start >= 0 && position >= start && position - start < count
    }
    private val pages = mutableListOf<Page>()

    // Called under Ranges.readAt's lock. Fill a miss before marking its start valid.
    fun forPosition(position: Long): Page {
        val page = pages.firstOrNull { it.contains(position) }
            ?: if (pages.size < 3) Page() else pages.first()
        pages.remove(page)
        pages.add(page)
        return page
    }
}
