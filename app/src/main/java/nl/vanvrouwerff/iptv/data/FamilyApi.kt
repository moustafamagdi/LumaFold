package nl.vanvrouwerff.iptv.data

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

object FamilyApi {
    private val client = OkHttpClient.Builder().followRedirects(false)
        .followSslRedirects(false).callTimeout(15, TimeUnit.SECONDS).build()
    private val imdbPattern = Regex("tt[0-9]{7,10}")
    private class HttpFailure(val status: Int): IOException()
    private fun get(url: String, key: String? = null, github: Boolean = false): JsonObject {
        val request = Request.Builder().url(url)
            .header("User-Agent","LumaFold/0.1 (https://github.com/moustafamagdi/LumaFold)")
            .header("Accept",if (github) "application/vnd.github.raw+json" else "application/json")
        if (key != null) request.header("Authorization","Bearer $key")
        return client.newCall(request.build()).execute().use {
            if (!it.isSuccessful) throw HttpFailure(it.code)
            val body = requireNotNull(it.body)
            require(!body.source().request(2_000_001L))
            Json.parseToJsonElement(body.string()).jsonObject
        }
    }
    private fun JsonObject.str(k: String) = (get(k) as? JsonPrimitive)?.contentOrNull
    private fun failure(e: Exception): String = when(e) {
        is HttpFailure -> when(e.status) {
            401 -> "API key missing or invalid"
            403 -> "Access denied or approval pending"
            404 -> "No record found"
            429 -> "Rate limited. Try again later."
            else -> "HTTP ${e.status}"
        }
        is javax.net.ssl.SSLException -> "Secure connection failed"
        is IOException -> "Network unavailable or timed out"
        else -> "Unexpected response"
    }
    fun lookup(id: String, key: String?, suppliedImdb: String? = null, onPlan: (nl.vanvrouwerff.iptv.player.SkipPlan) -> Unit = {}): String {
        require(id.matches(Regex("[1-9][0-9]{0,9}")))
        val lines = mutableListOf("TMDB movie #$id")
        var imdb = suppliedImdb?.takeIf(imdbPattern::matches)
        try {
            val query = """SELECT DISTINCT ?imdb ?ratingLabel WHERE { ?item wdt:P4947 "$id"; wdt:P345 ?imdb. OPTIONAL { ?item wdt:P1657 ?rating } SERVICE wikibase:label { bd:serviceParam wikibase:language "en". } } LIMIT 5"""
            val url = "https://query.wikidata.org/sparql".toHttpUrl().newBuilder()
                .addQueryParameter("format","json").addQueryParameter("query",query).build()
            val rows = get(url.toString()).getValue("results").jsonObject.getValue("bindings").jsonArray
            fun values(name: String) = rows.mapNotNull { it.jsonObject[name]?.jsonObject?.str("value") }.distinct()
            val ids = values("imdb")
            if (ids.size > 1 || (imdb != null && ids.isNotEmpty() && imdb !in ids))
                return "Conflicting identifiers. Verify the movie before using any warnings."
            imdb = ids.singleOrNull()?.takeIf(imdbPattern::matches) ?: imdb
            lines += "Wikidata • US classification: "+values("ratingLabel").joinToString().ifBlank { "Unknown" }
        } catch (e: Exception) { lines += "Wikidata • "+failure(e) }
        if (!key.isNullOrBlank()) {
            try {
                val response = get("https://mediableach.com/api/v1/title?tmdb_id=$id",key)
                val external = response.getValue("external").jsonObject
                val other = external.str("imdb_id")?.takeIf(imdbPattern::matches)
                if (other != null && imdb != null && other != imdb) return "Conflicting IMDb IDs. Check movie identity."
                lines += bleach(response,id)
                imdb = imdb ?: other
            } catch (e: Exception) { lines += "MediaBleach • "+failure(e) }
        } else lines += "MediaBleach • Add a personal key for category warnings."
        lines += "IMDb: "+(imdb ?: "No match")
        if (imdb != null) {
            try {
                val data = get("https://api.github.com/repos/arman-kh/MovieHavenDB/contents/movies/$imdb.json",github=true)
                lines += scenes(data,imdb)
                nl.vanvrouwerff.iptv.player.skipPlan(data,imdb)?.let(onPlan)
            } catch (e: Exception) { lines += "MovieHavenDB • "+failure(e) }
        } else lines += "MovieHavenDB • No IMDb ID to check"
        lines += "Partial information only. Missing data does not mean safe. Only confirmed intervals can be skipped."
        return lines.joinToString("\n\n")
    }
    internal fun bleach(data: JsonObject, id: String): String {
        require(data.str("media_type")=="movie" && data.getValue("external").jsonObject.str("tmdb_id")==id)
        val warnings = data.getValue("triggers").jsonArray.map { row ->
            val item=row.jsonObject
            val name = item.str("name") ?: item.str("slug") ?: "Other"
            "• $name — severity ${item.str("max_severity") ?: "?"}/5 · count ${item.str("count") ?: "?"}"
        }
        return "MediaBleach • ${data.str("title").orEmpty()} (TMDB / IMDb)\n"+warnings.joinToString("\n").ifBlank { "No warnings reported" }
    }
    internal fun scenes(data: JsonObject, id: String): String {
        require(data.str("imdb_id")==id)
        val warnings = data.getValue("scenes").jsonArray.mapNotNull { row ->
            val item = row.jsonObject
            val start = item.str("start")?.toDoubleOrNull()?.takeIf { it in 0.0..86400.0 } ?: return@mapNotNull null
            val end = item.str("end")?.toDoubleOrNull()?.takeIf { it > start && it <= 86400.0 }
            "• ${item.str("reason") ?: "Other"} · ${start}s"+(end?.let { " – ${it}s" } ?: " · end unknown")
        }
        return "MovieHavenDB • ${data.str("title").orEmpty()} · unverified community times\n"+
            "Reference: ${data.str("version") ?: "unknown"} · ${data.str("duration") ?: "?"} s\n"+
            warnings.joinToString("\n").ifBlank { "No intervals reported" }
    }
}

