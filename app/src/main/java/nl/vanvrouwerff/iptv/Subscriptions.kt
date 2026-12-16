package nl.vanvrouwerff.iptv

import android.content.Context
import nl.vanvrouwerff.iptv.data.settings.*
import org.json.JSONArray

class Subscriptions(context:Context) {
    private val prefs=context.getSharedPreferences("subscriptions",0)
    fun read(id:String):SourceConfig?=runCatching {
        val row=JSONArray(Secret.open(requireNotNull(prefs.getString(id,null))))
        if(row.length()==1)SourceConfig.M3u(row.getString(0))
        else SourceConfig.Xtream(row.getString(0),row.getString(1),row.getString(2))
    }.getOrNull()
    fun all()=prefs.all.keys.mapNotNull { id->read(id)?.let { id to it } }
    fun forget(id:String){ prefs.edit().remove(id).apply() }
    fun save(source:SourceConfig,previous:SourceConfig?=null){
        val saved=all()
        val id=saved.firstOrNull { it.second==source }?.first
            ?:java.util.UUID.randomUUID().toString()
        val data=when(source){
            is SourceConfig.M3u->JSONArray().put(source.url)
            is SourceConfig.Xtream->JSONArray().put(source.host).put(source.username).put(source.password)
        }
        val editor=prefs.edit().putString(id,Secret.seal(data.toString()))
        saved.filter { it.second==previous && it.first!=id }.forEach { editor.remove(it.first) }
        editor.apply()
    }
    fun label(source:SourceConfig):String {
        val url=if(source is SourceConfig.M3u)source.url else (source as SourceConfig.Xtream).host
        val host=android.net.Uri.parse(url).host ?: "Provider"
        return if(source is SourceConfig.Xtream)"Xtream   ·   $host   ·   •••"+source.username.takeLast(2) else "M3U   ·   $host"
    }
}
