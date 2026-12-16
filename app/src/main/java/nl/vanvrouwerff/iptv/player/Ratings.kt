package nl.vanvrouwerff.iptv.player

import nl.vanvrouwerff.iptv.IptvApp

class Ratings(lines:Sequence<String>) {
    private data class Entry(val year:String,val rating:String)
    private val entries=lines.map { it.split('\t') }.filter { it.size==4 }
        .groupBy({it[0]+":"+it[1].lowercase()},{Entry(it[2],it[3])})
    fun lookup(series:Boolean,title:String):String? {
        val cleaned=title.trim().replace(Regex("""(?i)\s*\[?(?:1080p|720p|2160p|4k|FHD|HD)\]?$"""),"").trim()
        val year=Regex("""\s+[(\[]((?:19|20)\d{2})[)\]]$""").find(cleaned)
        val name=cleaned.substringBeforeLast(year?.value ?: "\u0000").trim().lowercase()
        val matches=entries[(if(series)"S:" else "M:")+name] ?: return null
        val match=matches.singleOrNull { year==null || year.groupValues[1]==it.year } ?: return null
        return "VODU • ${if(series)"Series" else "Movie"} ${match.year} • ${match.rating}"+if(year==null)" (title match)" else ""
    }
}
val familyRatings by lazy {
    IptvApp.get().assets.open("ratings.tsv").bufferedReader().useLines { Ratings(it) }
}
