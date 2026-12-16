package nl.vanvrouwerff.iptv.data

import java.time.LocalDate


private val titleYear = Regex("""(?:^|[\s(\[])(18[89]\d|19\d\d|20\d\d)(?=$|[\s)\]])""")
private val dateFormat = Regex("""(\d{4})(?:[-/](\d{1,2})[-/](\d{1,2}))?(?:[T ].*)?""")

// Comparable calendar keys, never convert an approximate year into a playback timestamp.
fun releaseKey(raw: String?, title: String): Int {
    val parts = dateFormat.matchEntire(raw.orEmpty().trim())?.groupValues
    if (parts != null) {
        val year = parts[1].toInt()
        if (year in 1880..2099) {
            if (parts[2].isEmpty()) return year * 10000
            val month = parts[2].toInt()
            val day = parts[3].toInt()
            if (runCatching { LocalDate.of(year, month, day) }.isSuccess)
                return year * 10000 + month * 100 + day
        }
    }
    val year = titleYear.findAll(title).lastOrNull()?.groupValues?.get(1)
    return if (year == null || title.trim() == year) 0 else year.toInt() * 10000
}

fun addedMillis(raw: String?): Long {
    val n = raw?.trim()?.toLongOrNull() ?: return 0
    return when (n) {
        in 100000000L..9999999999L -> n * 1000
        in 100000000000L..9999999999999L -> n
        else -> 0
    }
}

enum class LibrarySort(val label: String, val option: String) {
    DEFAULT("Default", "Original order"),
    RELEASE_DESC("Release ↓", "Release date · Newest first"),
    RELEASE_ASC("Release ↑", "Release date · Oldest first"),
    ADDED_DESC("Added ↓", "Date added · Newest first"),
    ADDED_ASC("Added ↑", "Date added · Oldest first"),
    NAME_ASC("A–Z", "Title · A to Z"),
    NAME_DESC("Z–A", "Title · Z to A");

    fun order(rows: List<Channel>): List<Channel> {
        if (this == DEFAULT || rows.size < 2) return rows
        if (this == NAME_ASC || this == NAME_DESC) {
            val cmp = compareBy<Channel, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
            return rows.sortedWith(if (this == NAME_ASC) cmp else cmp.reversed())
        }
        val release = this == RELEASE_DESC || this == RELEASE_ASC
        val desc = this == RELEASE_DESC || this == ADDED_DESC
        // Stable ties retain the source order. Unknown dates always follow known dates.
        return rows.sortedBy {
            val date = if (release) it.releaseKey.toLong() else it.addedMillis
            if (date <= 0) Long.MAX_VALUE else if (desc) -date else date
        }
    }
}
