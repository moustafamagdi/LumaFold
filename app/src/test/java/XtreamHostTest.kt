import nl.vanvrouwerff.iptv.data.settings.xtreamHost
import org.junit.Assert.*
import org.junit.Test

class XtreamHostTest {
    @Test fun path() = assertEquals("https://example.org:8443/tv", xtreamHost("https://example.org:8443/tv/player_api.php/"))
    @Test fun playlist() = assertEquals("http://example.org", xtreamHost("http://example.org/get.php?username=demo&password=test"))
    @Test fun subpath() = assertEquals("https://example.org/tv", xtreamHost("https://example.org/tv/"))
    @Test fun invalid() = assertNull(xtreamHost("file:///tmp"))
}
