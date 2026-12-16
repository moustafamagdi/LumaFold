package nl.vanvrouwerff.iptv.player

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.serialization.json.*
import kotlinx.coroutines.flow.first
import nl.vanvrouwerff.iptv.IptvApp
import nl.vanvrouwerff.iptv.data.remote.HttpClient
import nl.vanvrouwerff.iptv.data.settings.SourceConfig
import nl.vanvrouwerff.iptv.data.xtream.XtreamApi

private val profanity=Regex("""(?iu)(?<![\p{L}\p{N}])(?:f+u+c+k+(?:ing|ed|er|ers|s)?|motherfucker|bullshit|shit|asshole|bitch|cunt|كس(?:مك|م)|احا|زبك|شرموطة|نيك|خول)(?![\p{L}\p{N}])""")
fun flagged(text:String)=profanity.containsMatchIn(text.take(2048).replace(Regex("[ـً-ْ]"),"").replace('أ','ا'))
fun visualHold(score:Float?,now:Long,until:Long)=if(score!=null && score>=0.90f)now+1500 else until

fun Community.autoMatch(info:JsonObject,name:String):SkipPlan? {
    fun field(k:String)=(info[k] as? JsonPrimitive)?.contentOrNull
    val seconds=field("duration_secs")?.toLongOrNull()?.takeIf { it in 1L..86400L } ?: return null
    val plan=match(field("tmdb_id").orEmpty(),field("imdb_id"),seconds*1000) ?: return null
    val year=Regex("""\b(?:19|20)\d{2}\b""")
    val expected=year.findAll(plan.title).lastOrNull()?.value ?: return null
    if(listOfNotNull(field("releasedate")?.take(4),year.findAll(name).lastOrNull()?.value).any {
        year.matches(it) && it!=expected
    })return null
    if(Regex("extended|director.s cut|unrated|alternate cut",RegexOption.IGNORE_CASE).containsMatchIn(name))return null
    return plan.takeIf { it.canBind() }
}

private val catalog by lazy {
    Community(Json.parseToJsonElement(IptvApp.get().assets.open("community.json").bufferedReader().use { it.readText() }).jsonObject)
}

suspend fun providerPlan(id:String,name:String,url:String):SkipPlan? {
    if(!id.startsWith("xt-vod:"))return null
    val config=IptvApp.get().settings.sourceConfig.first() as? SourceConfig.Xtream ?: return null
    val base=config.host.toHttpUrlOrNull() ?: return null
    val stream=url.toHttpUrlOrNull() ?: return null
    if(stream.scheme!=base.scheme || stream.host!=base.host || stream.port!=base.port)return null
    val api=HttpClient.retrofitFor(config.host).create(XtreamApi::class.java)
    val info=api.getVodInfo(config.username,config.password,vodId=id.removePrefix("xt-vod:"))
        .jsonObject["info"] as? JsonObject ?: return null
    return catalog.autoMatch(info,name)
}
