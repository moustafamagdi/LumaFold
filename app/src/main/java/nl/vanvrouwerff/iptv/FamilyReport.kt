package nl.vanvrouwerff.iptv

import android.app.AlertDialog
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

fun showFamilyReport(context: Context, report: String? = null, demo: Boolean = false) {
    val activity = context as? ComponentActivity ?: return
    val prefs = context.getSharedPreferences("warning_api",Context.MODE_PRIVATE)
    val info = runCatching { Json.parseToJsonElement(report.orEmpty()).jsonObject["info"]?.jsonObject }.getOrNull()
    fun field(name:String) = (info?.get(name) as? JsonPrimitive)?.contentOrNull
    val original = if (demo) "12" else field("tmdb_id").orEmpty()
    val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(28,10,28,18) }
    fun label(value:String) = TextView(context).apply { text = value; textSize=16f; box.addView(this) }
    fun button(value:String, action:()->Unit) = Button(context).apply {
        text=value; isAllCaps=false; setOnClickListener { action() }; box.addView(this)
    }
    fun link(value:String,url:String) = button(value) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }
            .onFailure { Toast.makeText(context,url,Toast.LENGTH_LONG).show() }
    }
    label(if (demo) "Try Finding Nemo (12) or Titanic (597)." else "Provider rating: "+(field("rating_mpaa") ?: field("age") ?: "Unknown"))
    val id = EditText(context).apply {
        inputType=2; hint="TMDB movie ID"; setText(original); box.addView(this)
    }
    val output=TextView(context).apply { textSize=17f; setPadding(0,12,0,16); setTextIsSelectable(true) }
    var job: Job? = null
    lateinit var check:Button
    check=button("Check content warnings") {
        val number=id.text.toString().trim()
        if (!number.matches(Regex("[1-9][0-9]{0,9}"))) {
            id.error="Enter a numeric TMDB movie ID"; return@button
        }
        val supplied=if (number==original) field("imdb_id") else null
        check.isEnabled=false
        output.text="Looking up movie #$number…"
        job=activity.lifecycleScope.launch {
            try {
                val result=withContext(Dispatchers.IO) {
                    val key=prefs.getString("key",null)?.let { runCatching { Secret.open(it) }.getOrNull() }
                    FamilyApi.lookup(number,key,supplied)
                }
                output.text="Results for TMDB #$number\n$result"
            } finally { check.isEnabled=true }
        }
    }
    box.addView(output)
    output.text="On request, public movie IDs go to Wikidata and GitHub, plus MediaBleach if configured. No IPTV credentials or stream URLs."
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
    link("MovieHavenDB • arman-kh • reformatted","https://github.com/arman-kh/MovieHavenDB")
    link("Scene data license • CC BY 4.0","https://creativecommons.org/licenses/by/4.0/")
    AlertDialog.Builder(context).setTitle("Family Report").setView(ScrollView(context).apply { addView(box) })
        .setNegativeButton("Close",null).setOnDismissListener { job?.cancel() }.show()
}
