import kotlinx.serialization.json.*
import nl.vanvrouwerff.iptv.player.*
import org.junit.Assert.*
import org.junit.Test

class AutoSkipTest {
    val raw=Json.parseToJsonElement("""{"title":"Example","imdb_id":"tt1234567","duration":6000,"scenes":[{"start":10.5,"end":12.8,"reason":"frightening"},{"start":60},{"start":123,"end":119},{"start":220,"end":600}]}""").jsonObject
    val plan=skipPlan(raw,"tt1234567")!!
    @Test fun completeOnly(){
        assertEquals(1,plan.rows.size)
        assertEquals(10500L,plan.rows.single().start)
        assertEquals(12800L,evaluate(plan.rows,10500,6000000,0,0,true).seek)
        assertEquals(0L,evaluate(plan.rows,12800,6000000,0,0,true).seek)
    }
    @Test fun mismatch(){
        assertNull(skipPlan(raw,"tt0000000"))
        assertEquals(0L,evaluate(plan.rows,11000,5997999,0,0,true).seek)
        assertEquals(0L,evaluate(plan.rows,11000,-1,0,0,true).seek)
    }
    @Test fun localWins(){
        val own=plan.rows.first().copy(action=4)
        assertEquals(listOf(own),withCommunity(listOf(own),plan.rows))
        assertNotEquals(communityKey("same","Title A"),communityKey("same","Title B"))
    }
    @Test fun jsonRoundTrip(){
        val row=Json.parseToJsonElement(encodeScenes(plan.rows)).jsonArray.first().jsonArray
        assertEquals("12800",row[1].toString())
        assertEquals("6000000",row[5].toString())
    }
}
