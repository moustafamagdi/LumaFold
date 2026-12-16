package nl.vanvrouwerff.iptv.data.repo

import nl.vanvrouwerff.iptv.data.Channel
import nl.vanvrouwerff.iptv.data.ContentType
import nl.vanvrouwerff.iptv.data.db.CategoryEntity

data class PlaylistSnapshot(
    val channels: List<Channel>,
    /** EPG programmes, when the source provides them (Xtream's xmltv.php). Best-effort. */
    val programmes: List<nl.vanvrouwerff.iptv.data.db.ProgrammeEntity> = emptyList(),
    val etag: String? = null,
    val lastModified: String? = null,
    val notModified: Boolean = false,
    val categoryOrder: Map<ContentType, List<String>> = emptyMap(),
) {
    /** Keep provider order separately from stream order. Drop empty or filtered groups. */
    fun categoryEntities(): List<CategoryEntity> {
        val present = mutableMapOf<ContentType, LinkedHashMap<String, Int>>()
        channels.forEachIndexed { index, channel ->
            val title = channel.groupTitle ?: return@forEachIndexed
            present.getOrPut(channel.type) { linkedMapOf() }.putIfAbsent(title, index)
        }
        return buildList {
            present.forEach { (type, remaining) ->
                val declared = categoryOrder[type].orEmpty()
                declared.forEachIndexed { rank, name ->
                    if (remaining.remove(name) != null) add(CategoryEntity(name, name, rank, type.name))
                }
                // M3U and incomplete provider lists retain first appearance for missing ranks.
                remaining.forEach { (name, first) ->
                    add(CategoryEntity(name, name, declared.size + first, type.name))
                }
            }
        }
    }
}

/** What a running import has done so far, for the first-run loading screen. */
data class ImportProgress(val stage: Stage, val count: Int) {
    enum class Stage { Downloading, Live, Movies, Series, Saving }
}

interface PlaylistRepository {
    suspend fun fetch(
        etag: String?,
        lastModified: String?,
        onProgress: (ImportProgress) -> Unit = {},
    ): PlaylistSnapshot

    /** Only the EPG, for channels whose key is in [epgKeys]; null when the source has none. */
    suspend fun fetchProgrammes(epgKeys: Set<String>): List<nl.vanvrouwerff.iptv.data.db.ProgrammeEntity>? = null
}
