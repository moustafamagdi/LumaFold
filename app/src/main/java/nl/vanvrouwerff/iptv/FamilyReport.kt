package nl.vanvrouwerff.iptv

import android.app.AlertDialog
import nl.vanvrouwerff.iptv.player.*
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import nl.vanvrouwerff.iptv.data.FamilyApi
import nl.vanvrouwerff.iptv.data.settings.Secret

fun showFamilyReport(context: Context, report: String? = null, demo: Boolean = false, movie: nl.vanvrouwerff.iptv.data.Channel? = null) {
    val activity = context as? ComponentActivity ?: return
    val prefs = context.getSharedPreferences("warning_api",Context.MODE_PRIVATE)
    val info = runCatching { Json.parseToJsonElement(report.orEmpty()).jsonObject["info"]?.jsonObject }.getOrNull()
    fun field(name:String) = (info?.get(name) as? JsonPrimitive)?.contentOrNull
    val original = if (demo) "12" else field("tmdb_id").orEmpty()
    val box = LinearLayout(context).apply { orientation=LinearLayout.VERTICAL; setPadding(context.px(20),10,context.px(20),18) }
    fun label(value:String) = TextView(context).apply { text = value; textSize=16f; box.addView(this) }
    fun button(value:String, action:()->Unit) = Button(context).apply {
        text=value; styleAction(value=="Check content warnings"); setOnClickListener { action() }; box.addView(this)
    }
    fun link(value:String,url:String) = button(value) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }
            .onFailure { Toast.makeText(context,url,Toast.LENGTH_LONG).show() }
    }
    label(if (demo) "Try Finding Nemo (12) or Titanic (597)." else "Provider rating: "+(field("rating_mpaa") ?: field("age") ?: "Unknown"))
    label("TMDB movie ID").apply { textSize=13f;setTextColor(0xff70e6d0.toInt()) }
    val id = EditText(context).apply {
        inputType=2; hint="TMDB movie ID"; setText(original); box.addView(this)
    }
    val output=TextView(context).apply { textSize=15f; setTextColor(0xffc3cee1.toInt()); setPadding(0,12,0,16); setTextIsSelectable(true) }
    val store=context.getSharedPreferences("family",0)
    val storageKey=movie?.streamUrl?.let { communityKey(it,movie.name) }
    var plan: SkipPlan? = null
    var checkedId=""
    lateinit var enable: Button
    lateinit var remove: Button
    fun renderButtons() {
        enable.visibility=if (storageKey!=null && plan!=null) 0 else 8
        remove.visibility=if (storageKey!=null) 0 else 8
        if(storageKey!=null)remove.text=if(store.getBoolean(storageKey+"off",false))
            "Restore automatic skips for this movie" else "Turn off automatic skips for this movie"
    }
    var job: Job? = null
    val duration=field("duration_secs")?.toLongOrNull()?.takeIf { it in 1L..86400L }?.times(1000) ?: 0L
    val catalog=lazy { context.assets.open("community.json").bufferedReader().use {
        Community(Json.parseToJsonElement(it.readText()).jsonObject)
    } }
    val extra=CheckBox(context).apply { text="Also check online ratings for offline matches" }
    lateinit var check:Button
    check=button("Check content warnings") {
        val number=id.text.toString().trim()
        if (!number.matches(Regex("[1-9][0-9]{0,9}"))) {
            id.error="Enter a numeric TMDB movie ID"; return@button
        }
        val supplied=if (number==original) field("imdb_id") else null
        plan=null
        renderButtons()
        check.isEnabled=false
        id.isEnabled=false
        output.text="Looking up movie #$number…"
        val online=extra.isChecked
        job=activity.lifecycleScope.launch {
            try {
                val result=withContext(Dispatchers.IO) {
                    val key=prefs.getString("key",null)?.let { runCatching { Secret.open(it) }.getOrNull() }
                    var found: SkipPlan? = null
                    val offline=catalog.value.match(number,supplied,duration)
                    val message=if(offline!=null && key.isNullOrBlank() && !online) "" else
                        FamilyApi.lookup(number,key,supplied) { found=it }
                    val resolved=Regex("IMDb: (tt[0-9]+)").find(message)?.groupValues?.get(1)
                    val local=if(message.startsWith("Conflicting")) null else
                        catalog.value.match(number,resolved ?: supplied,duration)
                    val summary=if(local!=null && found==null) {
                        if(local.canBind())found=local
                        "${local.title} • ${local.imdb}\n${local.source} • Partial, unverified. No reference cut. Check timing against your copy.\n${local.times()}\n"+
                            (if(!local.canBind() && !demo)"Missing or incompatible provider runtime. Review only." else "")
                    } else ""
                    val combined=listOf(summary,message).filter { it.isNotBlank() }.joinToString("\n")
                    combined to found
                }
                checkedId=number
                plan=result.second
                output.text="Results for TMDB #$number\n${result.first}" +
                    (if (plan==null && !result.first.contains("VideoSkip")) "\nNo usable skip intervals found." else if (demo) "\nOpen Family Report on the movie to enable skipping." else "")
                renderButtons()
            } finally { check.isEnabled=true; id.isEnabled=true }
        }
    }
    box.addView(output)
    enable=button("Review and save custom timing plan") {
        val candidate=plan ?: return@button
        val target=storageKey ?: return@button
        if (id.text.toString().trim()!=checkedId) { id.error="Check this ID first"; return@button }
        val ref=candidate.rows.first().duration
        val preview=candidate.times()
        val caution=if(candidate.source=="MovieHavenDB") "Confirm the same cut." else
            "No source runtime. The listed duration is from your IPTV provider. Only enable if you checked these times on this copy."
        AlertDialog.Builder(context).setTitle("Confirm movie and edition")
            .setMessage("$caution\nLibrary: ${movie.name}\nSource: ${candidate.source} • ${candidate.title} • ${candidate.imdb}\nTMDB #$checkedId · ${ref/1000.0}s · ${candidate.rows.size} intervals\n$preview\n\nUnverified community times. A runtime difference over 2 seconds disables automatic skips. Your manual scenes take priority. Default padding is 350 ms unless you set a custom value.")
            .setPositiveButton("Timing checked • Enable") { _,_ ->
                store.edit().remove(target+"off").putString(target,encodeScenes(candidate.rows)).putString(target+"source","${candidate.source} • ${candidate.imdb} • TMDB $checkedId").apply()
                plan=null
                renderButtons()
                Toast.makeText(context,"Auto Skip saved. Press Play to use it.",Toast.LENGTH_LONG).show()
            }.setNegativeButton("Cancel",null).show()
    }
    remove=button("Turn off automatic skips for this movie") {
        storageKey?.let { store.edit().putBoolean(it+"off",!store.getBoolean(it+"off",false)).apply() }
        renderButtons()
    }
    renderButtons()
    box.addView(extra)
    output.text="Xtream movie skips are automatic when matched. Family → Disable filters everywhere stops all filtering. On request, public movie IDs go to Wikidata and GitHub, plus MediaBleach if configured. No IPTV credentials or stream URLs."
    val keyStatus=label("")
    fun status() { keyStatus.text=if(prefs.contains("key")) "Personal key saved" else "Optional key for detailed warnings" }
    status()
    button("MediaBleach API key") {
        val entry=EditText(context).apply { hint="Paste personal key"; inputType=129; isSaveEnabled=false }
        AlertDialog.Builder(context).setTitle("MediaBleach • personal use").setView(entry)
            .setPositiveButton("Save"){_,_->
                val value=entry.text.toString().trim()
                if(value.isNotEmpty()) runCatching {
                    prefs.edit().putString("key",Secret.seal(value)).apply()
                    status()
                }.onFailure { Toast.makeText(context,"Could not protect key",Toast.LENGTH_SHORT).show() }
            }.setNeutralButton("Remove"){_,_-> prefs.edit().remove("key").apply(); status() }
            .setNegativeButton("Cancel",null).show()
    }
    link("Request key • mediableach.com","https://mediableach.com/api-keys")
    link("Warnings by MediaBleach","https://mediableach.com/")
    link("VideoSkip via CleanStream • MIT","https://github.com/ameen-roayan/stremio-cleanstream")
    link("MovieHavenDB • arman-kh • reformatted","https://github.com/arman-kh/MovieHavenDB")
    link("Scene data license • CC BY 4.0","https://creativecommons.org/licenses/by/4.0/")
    AlertDialog.Builder(context).setTitle("Family Report").setView(ScrollView(context).apply { addView(box) })
        .setNegativeButton("Close",null).setOnDismissListener { job?.cancel() }.show()
}



