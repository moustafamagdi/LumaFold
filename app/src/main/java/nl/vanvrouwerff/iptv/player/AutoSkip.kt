package nl.vanvrouwerff.iptv.player

import kotlinx.serialization.json.*
import kotlin.math.roundToLong

data class SkipPlan(val title:String, val imdb:String, val rows:List<Scene>, val source:String="MovieHavenDB")

fun skipPlan(data:JsonObject, imdb:String):SkipPlan? {
    fun JsonObject.text(key:String) = (get(key) as? JsonPrimitive)?.contentOrNull
    fun JsonObject.ms(key:String) = text(key)?.toDoubleOrNull()?.takeIf { it in 0.0..86400.0 }?.let { (it*1000).roundToLong() }
    if (data.text("imdb_id") != imdb || !imdb.matches(Regex("tt[0-9]{7,10}"))) return null
    val duration=data.ms("duration")?.takeIf { it>0 } ?: return null
    val title=data.text("title")?.takeIf { it.isNotBlank() } ?: return null
    val scenes=data["scenes"] as? JsonArray ?: return null
    val rows=scenes.mapNotNull {
        val scene=it as? JsonObject ?: return@mapNotNull null
        val start=scene.ms("start") ?: return@mapNotNull null
        val end=scene.ms("end") ?: return@mapNotNull null
        if(end>duration || end-start !in 1L..180000L) return@mapNotNull null
        Scene(start,end,0,("Community • "+(scene.text("reason") ?: "Other")).take(60),
            scene.text("severity")?.toIntOrNull()?.coerceIn(1,5) ?: 1,duration)
    }.distinctBy { it.start to it.end }.sortedBy { it.start }
    if (rows.isEmpty() || rows.size>2000) return null
    return SkipPlan(title,imdb,rows)
}

fun withCommunity(local:List<Scene>, community:List<Scene>):List<Scene> =
    (local + community.filter { c -> local.none { it.start<c.end && maxOf(it.start+1,it.end)>c.start } }).sortedBy { it.start }

fun movieKey(url:String)=java.util.UUID.nameUUIDFromBytes(url.toByteArray()).toString()
fun communityKey(url:String,title:String)=movieKey(url)+"-auto-"+movieKey(title.trim())

fun encodeScenes(rows:List<Scene>) = buildJsonArray {
    for (row in rows) add(buildJsonArray {
        add(row.start); add(row.end); add(row.action); add(row.category); add(row.severity); add(row.duration)
    })
}.toString()
