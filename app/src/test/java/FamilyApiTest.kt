import nl.vanvrouwerff.iptv.data.FamilyApi
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class FamilyApiTest {
    private fun obj(raw:String)=Json.parseToJsonElement(raw).jsonObject
    @Test fun trigger() {
        val data=obj("""{"media_type":"movie","external":{"tmdb_id":597},"triggers":[{"name":"Example","max_severity":3,"count":2}]}""")
        assertTrue(FamilyApi.bleach(data,"597").contains("Example — severity 3/5"))
        assertTrue(runCatching {FamilyApi.bleach(data,"12")}.isFailure)
    }
    @Test fun boundaries() {
        val data=obj("""{"imdb_id":"tt0000001","scenes":[{"start":10.5,"end":12.8},{"start":15}]}""")
        val text=FamilyApi.scenes(data,"tt0000001")
        assertTrue(text.contains("10.5s – 12.8s"))
        assertTrue(text.contains("end unknown"))
        assertTrue(runCatching {FamilyApi.scenes(data,"tt0000002")}.isFailure)
    }
    @Test fun invalidId() { assertTrue(runCatching {FamilyApi.lookup("12&password=x",null)}.isFailure) }
    @Test fun optionalLive() {
        org.junit.Assume.assumeTrue(System.getenv("LUMAFOLD_API_TEST")=="1")
        val text=FamilyApi.lookup("12",null)
        println(text)
        println(FamilyApi.lookup("597",null))
        assertTrue(text.contains("tt0266543") && text.contains("frightening"))
    }
}

