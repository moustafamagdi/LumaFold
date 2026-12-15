package nl.vanvrouwerff.iptv.data.xtream

import kotlinx.serialization.json.*
import java.net.URLEncoder

/** Keep unknown fields and JSON types. Never include request URLs, headers or error bodies. */
object MovieReport {
    private val pretty = Json { prettyPrint = true }
    private val privateField = Regex("password|passwd|username|token|secret|apikey|authorization|cookie|directsource|streamurl|playbackurl|streamlink|serverinfo|userinfo|sessionid|acces[s]?key|signature|licensekey|requestheaders|email|phone|deviceid|macaddress")
    private val privateNames = setOf("user","pass","pwd","auth","key","login","mac","ip","headers","host","server","session","account","source","credentials")
    private val link = Regex("""(?i)(?:[a-z][a-z0-9+.-]*:/{2}|//|https?%3a|/movie/|/live/|/series/|[?&](?:password|username|token)=)\S+""")
    private val contact = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")
    private const val hidden = "[redacted]"

    fun render(root: JsonElement, user: String, password: String): String {
        val secrets = listOf(user, password).filter { it.isNotBlank() }.flatMap {
            val encoded = URLEncoder.encode(it,"UTF-8")
            listOf(it,encoded,encoded.replace("+","%20"))
        }.distinct().sortedByDescending { it.length }
        fun scrub(text: String): String {
            var value = text.replace(link,hidden).replace(contact, hidden)
            for (secret in secrets) {
                value = if (secret.length >= 4) value.replace(secret,hidden,true)
                else value.replace(Regex("(?<![A-Za-z0-9])"+Regex.escape(secret)+"(?![A-Za-z0-9])"),hidden)
            }
            return value
        }
        fun clean(node: JsonElement): JsonElement = when(node) {
            is JsonObject -> buildJsonObject {
                for ((key, value) in node) {
                    val normalized = key.lowercase().filter { it.isLetterOrDigit() }
                    val sensitive = normalized in privateNames || privateField.containsMatchIn(normalized)
                    put(scrub(key), if (sensitive && value !is JsonNull) JsonPrimitive(hidden) else clean(value))
                }
            }
            is JsonArray -> JsonArray(node.map(::clean))
            is JsonPrimitive -> when {
                node is JsonNull -> node
                node.content in secrets -> JsonPrimitive(hidden)
                node.isString -> JsonPrimitive(scrub(node.content))
                else -> node
            }
        }
        return pretty.encodeToString(JsonElement.serializer(),clean(root))
    }
}
