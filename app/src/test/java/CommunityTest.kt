import kotlinx.serialization.json.*
import nl.vanvrouwerff.iptv.player.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CommunityTest {
    private val catalog=Community(Json.parseToJsonElement(File("src/main/assets/community.json").readText()).jsonObject)
    @Test fun titanic() {
        val duration=11193000L
        val plan=catalog.match("597",null,duration)!!
        assertEquals("tt0120338",plan.imdb)
        assertTrue(plan.canBind())
        assertEquals(3,plan.rows.size)
        listOf(4923740L to 5048990L,5433770L to 5442880L,5471750L to 5527360L).forEach { (start,target) ->
            fun seek(at:Long,len:Long=duration)=evaluate(plan.rows,at,len,0,350,true).seek
            assertEquals(0L,seek(start-351))
            assertEquals(target,seek(start-350))
            assertEquals(0L,seek(target))
            assertEquals(0L,seek(start,11640000))
        }
    }
    @Test fun rejectWrongMovieOrMissingRuntime(){
        assertNull(catalog.match("597","tt0266543",11193000))
        assertFalse(catalog.match("597",null,0)!!.canBind())
        assertFalse(catalog.match("597",null,5000000)!!.canBind())
    }
}
