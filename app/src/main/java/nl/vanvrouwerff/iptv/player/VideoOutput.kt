package nl.vanvrouwerff.iptv.player

import nl.vanvrouwerff.iptv.data.ContentType

internal enum class VideoOutput(val title: String) {
    AUTO("Auto"), TV("TV mode"), STANDARD("Standard");

    fun useTexture(type: ContentType, television: Boolean): Boolean =
        type != ContentType.TV && (this == TV || (this == AUTO && television))

    companion object {
        fun saved(name: String?) = values().firstOrNull { it.name == name } ?: AUTO
    }
}
