import nl.vanvrouwerff.iptv.player.LookAhead
import org.junit.Assert.*
import org.junit.Test

class LookAheadTest {
    @Test fun earlyAndOverlapping(){
        val a=LookAhead()
        a.record(5000,2100,.95f)
        assertEquals(2900L,a.lead)
        assertFalse(a.blocked(3999))
        assertTrue(a.blocked(4000))
        a.record(5700,3500,.92f)
        assertTrue(a.blocked(6500))
        assertFalse(a.blocked(7200))
    }
    @Test fun seekAndLateResults(){
        val a=LookAhead()
        a.record(5000,3000,.89f)
        assertFalse(a.blocked(5000))
        a.record(8000,5500,.99f)
        a.clear()
        assertFalse(a.blocked(8000))
        a.record(8000,10000,.99f)
        assertFalse(a.blocked(10000))
    }
}
