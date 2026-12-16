package nl.vanvrouwerff.iptv.player

import kotlinx.serialization.json.*

fun stamp(ms:Long) = String.format(java.util.Locale.ROOT,"%d:%02d:%02d.%03d",
    ms/3600000,ms/60000%60,ms/1000%60,ms%1000)

class Community(private val index:JsonObject) {
    fun match(tmdb:String, supplied:String?, duration:Long):SkipPlan? {
        val mapped=index.entries.singleOrNull { it.value.jsonObject["tmdb"]?.jsonPrimitive?.content==tmdb && tmdb.isNotBlank() }?.key
        val imdb=supplied?.takeIf { it.matches(Regex("tt[0-9]{7,10}")) } ?: mapped ?: return null
        if(mapped!=null && mapped!=imdb)return null
        val movie=index[imdb]?.jsonObject ?: return null
        if(movie.getValue("tmdb").jsonPrimitive.content.let { it.isNotEmpty() && it!=tmdb })return null
        val rows=movie.getValue("rows").jsonArray.map {
            val fields=it.jsonArray
            val severity=when(fields[3].jsonPrimitive.content) { "high" -> 5; "low" -> 1; else -> 3 }
            val start=fields[0].jsonPrimitive.long
            val end=fields[1].jsonPrimitive.long
            Scene(start,end,if(end-start>179300L)4 else 0,
                "VideoSkip • "+fields[2].jsonPrimitive.content,severity,duration)
        }.sortedBy { it.start }
        if(rows.isEmpty() || rows.any { it.start<0 || it.end-it.start !in 1..600000L })return null
        return SkipPlan(movie.getValue("title").jsonPrimitive.content,imdb,rows,"VideoSkip via CleanStream")
    }
}

fun SkipPlan.canBind()=rows.all { it.duration in 1L..86400000L && it.end<=it.duration }
fun SkipPlan.times()=rows.joinToString("\n") { "${if(it.action==4)"Warn" else "Skip"} • ${stamp(it.start)} – ${stamp(it.end)}  ${it.category}" }

