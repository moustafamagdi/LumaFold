package nl.vanvrouwerff.iptv.data.settings

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

fun xtreamHost(value: String): String? {
    val url = value.trim().toHttpUrlOrNull() ?: return null
    if (url.username.isNotEmpty() || url.password.isNotEmpty()) return null
    val path = url.encodedPath.trimEnd('/')
    val base = if (path.substringAfterLast('/').lowercase() in setOf("player_api.php","get.php","xmltv.php"))
        path.substringBeforeLast('/') else path
    return url.newBuilder().encodedPath(base.ifEmpty { "/" }).query(null).fragment(null).build().toString().trimEnd('/')
}
