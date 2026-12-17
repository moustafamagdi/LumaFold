package nl.vanvrouwerff.iptv.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset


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
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return 0
    val n = value.removeSuffix(".0").toLongOrNull()
    if (n == null) {
        if (value.length !in 10..40 || value[4] != '-') return 0
        val iso = value.replace(' ', 'T')
        return runCatching {
            when {
                iso.length == 10 -> LocalDate.parse(iso).atStartOfDay().toInstant(ZoneOffset.UTC)
                iso.endsWith("Z") || iso.drop(10).any { it == '+' || it == '-' } ->
                    OffsetDateTime.parse(iso).toInstant()
                else -> LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC)
            }.toEpochMilli().coerceAtLeast(0)
        }.getOrDefault(0L)
    }
    return when (n) {
        in 100000000L..9999999999L -> n * 1000
        in 100000000000L..9999999999999L -> n
        else -> 0
    }
}

data class OrderedLibrary(val items: List<Channel>, val note: String? = null)

private fun Channel.providerNumber(): Long? {
    if (!id.startsWith("xt-vod:") && !id.startsWith("xt-live:") && !id.startsWith("xt-series:")) return null
    return id.substringAfter(':').toLongOrNull()?.takeIf { it > 0 }
}

enum class LibrarySort(val label: String, val option: String) {
    DEFAULT("Default", "Original order"),
    RELEASE_DESC("Release ↓", "Release date · Newest first"),
    RELEASE_ASC("Release ↑", "Release date · Oldest first"),
    ADDED_DESC("Added ↓", "Date added · Newest first"),
    ADDED_ASC("Added ↑", "Date added · Oldest first"),
    NAME_ASC("A–Z", "Title · A to Z"),
    NAME_DESC("Z–A", "Title · Z to A");

    fun order(rows: List<Channel>) = arrange(rows).items

    fun arrange(rows: List<Channel>): OrderedLibrary {
        if (this == DEFAULT || rows.size < 2) return OrderedLibrary(rows)
        if (this == NAME_ASC || this == NAME_DESC) {
            val cmp = compareBy<Channel, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
            return OrderedLibrary(rows.sortedWith(if (this == NAME_ASC) cmp else cmp.reversed()))
        }
        if (this == RELEASE_DESC || this == RELEASE_ASC) {
            return OrderedLibrary(rows.sortedBy {
                val date = it.releaseKey
                if (date <= 0) Int.MAX_VALUE else if (this == RELEASE_DESC) -date else date
            })
        }
        // Parse IDs once. Never write an estimated date back to Room or Recently added.
        val descending = this == ADDED_DESC
        val ids = LongArray(rows.size) { rows[it].providerNumber() ?: 0 }
        val useIds = ids.all { it > 0 }
        val sameDate = rows.all { it.addedMillis == rows.first().addedMillis }
        val indices = rows.indices.sortedWith { i, j ->
            val a = rows[i].addedMillis
            val b = rows[j].addedMillis
            when {
                a <= 0 && b > 0 -> 1
                b <= 0 && a > 0 -> -1
                a != b -> if (descending) b.compareTo(a) else a.compareTo(b)
                useIds -> if (descending) ids[j].compareTo(ids[i]) else ids[i].compareTo(ids[j])
                sameDate || a <= 0 -> if (descending) j.compareTo(i) else i.compareTo(j)
                else -> 0
            }
        }
        val sorted = indices.map { rows[it] }
        val estimated = sameDate || sorted.last().addedMillis <= 0 ||
            (useIds && (1 until sorted.size).any { sorted[it].addedMillis == sorted[it - 1].addedMillis })
        val note = when {
            !estimated -> null
            useIds -> "Missing or tied dates use provider IDs (approx.)"
            else -> "Missing or tied dates use list position (approx.)"
        }
        return OrderedLibrary(sorted, note)
    }
}
