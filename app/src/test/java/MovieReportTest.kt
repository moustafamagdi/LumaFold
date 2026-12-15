import nl.vanvrouwerff.iptv.data.xtream.MovieReport
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class MovieReportTest {
    private fun report(input:String) = MovieReport.render(Json.parseToJsonElement(input),"testuser","s3cr+et")
    @Test fun preservesUnknownFields() {
        val raw = """{"info":{"imdb_id":"tt123","tmdb_id":888,"age":"PG","custom":[false,null,"اختبار"]}}"""
        assertEquals(Json.parseToJsonElement(raw),Json.parseToJsonElement(report(raw)))
    }
    @Test fun masksSecrets() {
        val out = report("""{"details":[{"api_key":"sample","direct_source":"hidden_path","plot":"testuser s3cr%2Bet","link":"https://host.example/movie/a/b/55.mp4","password":"hello"}]}""")
        for (value in listOf("sample","hidden_path","testuser","s3cr","host.example","hello")) assertFalse(out.contains(value))
    }
    @Test fun numericCredentials() {
        assertFalse(MovieReport.render(Json.parseToJsonElement("""{"unmapped":12345678}"""),"12345678","pass").contains("12345678"))
    }
    @Test fun handlesEmptyResponse() { assertEquals("{}",report("{}")) }
}
