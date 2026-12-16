package nl.vanvrouwerff.iptv.data.db

import nl.vanvrouwerff.iptv.data.DisplayNames
import nl.vanvrouwerff.iptv.data.Channel
import nl.vanvrouwerff.iptv.data.ContentType

fun ChannelEntity.toDomain(): Channel = Channel(
    id = id,
    name = DisplayNames.clean(name),
    logoUrl = logoUrl,
    groupTitle = groupTitle,
    streamUrl = streamUrl,
    epgChannelId = epgChannelId,
    type = runCatching { ContentType.valueOf(type) }.getOrDefault(ContentType.TV),
    addedMillis = addedAt,
    releaseKey = releaseKey,
    archiveDays = archiveDays,
)

fun Channel.toEntity(
    sortIndex: Int,
    addedAt: Long = 0L,
): ChannelEntity = ChannelEntity(
    id = id,
    name = name,
    logoUrl = logoUrl,
    groupTitle = groupTitle,
    streamUrl = streamUrl,
    epgChannelId = epgChannelId,
    sortIndex = sortIndex,
    type = type.name,
    addedAt = addedMillis.takeIf { it > 0 } ?: addedAt,
    releaseKey = if (type == ContentType.TV || releaseKey > 0) releaseKey else nl.vanvrouwerff.iptv.data.releaseKey(null, name),
    archiveDays = archiveDays,
)
