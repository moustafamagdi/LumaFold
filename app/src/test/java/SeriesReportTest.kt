import nl.vanvrouwerff.iptv.data.xtream.MovieReport
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class SeriesReportTest {
    @Test fun episodeFields() {
        val sample = """{"info":{"tmdb_id":987},"seasons":[{"season_number":1}],"episodes":{"1":[{"id":22,"info":{"imdb_id":"tt000001"},"direct_source":"https://example.invalid/video"}]}}"""
        val result = MovieReport.render(Json.parseToJsonElement(sample),"exampleuser","examplepass")
        assertFalse(result.contains("example.invalid"))
        val episode = Json.parseToJsonElement(result).jsonObject.getValue("episodes").jsonObject.getValue("1").jsonArray.first().jsonObject
        assertEquals("tt000001",episode.getValue("info").jsonObject.getValue("imdb_id").jsonPrimitive.content)
    }
}
