import java.io.File
import kotlinx.serialization.json.*
import nl.vanvrouwerff.iptv.player.*
import org.junit.Assert.*
import org.junit.Test

class AutomaticTest {
    @Test fun ratingsAreSeparate(){
        val ratings=File("src/main/assets/ratings.tsv").useLines { Ratings(it) }
        assertTrue(ratings.lookup(true,"Narcos (2015)")!!.contains("TV-MA"))
        assertTrue(ratings.lookup(false,"The Revenant (2015) HD")!!.contains("2015 • R"))
        assertNull(ratings.lookup(true,"Narcos (2021)"))
        assertNull(Ratings(sequenceOf("M\tA\t2019\tPG","M\tA\t1980\tR")).lookup(false,"A"))
    }
    @Test fun automaticMovie(){
        val catalog=Community(Json.parseToJsonElement(File("src/main/assets/community.json").readText()).jsonObject)
        val info=Json.parseToJsonElement("""{"tmdb_id":"597","duration_secs":11193}""").jsonObject
        assertEquals(3,catalog.autoMatch(info,"Titanic (1997)")!!.rows.size)
        assertNull(catalog.autoMatch(info,"Titanic (1953)"))
        assertNull(catalog.autoMatch(info,"Titanic extended"))
        assertNull(catalog.autoMatch(JsonObject(emptyMap()),"Titanic"))
        val long=catalog.match("14836",null,6000000)!!.rows
        assertEquals(4,long.single().action)
        assertEquals(0L,evaluate(long,2800000,6000000,0,0,true).seek)
    }
    @Test fun sampledFrames(){
        assertEquals(1600L,visualHold(.93f,100,0))
        assertEquals(1600L,visualHold(.3f,200,1600))
        assertEquals(0L,visualHold(null,100,0))
    }
    @Test fun captions(){
        assertTrue(flagged("Shit!"))
        assertTrue(flagged("يا شرموطة"))
        assertFalse(flagged("classical music"))
    }
}

