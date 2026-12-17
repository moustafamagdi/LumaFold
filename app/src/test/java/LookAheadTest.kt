import nl.vanvrouwerff.iptv.player.LookAhead
import nl.vanvrouwerff.iptv.player.ScanStats
import org.junit.Assert.*
import org.junit.Test

class LookAheadTest {
    @Test fun earlyAndOverlapping(){
        val a=LookAhead()
        a.record(8000,2100,.95f)
        assertEquals(5900L,a.lead)
        assertFalse(a.blocked(4999))
        assertTrue(a.blocked(5000))
        a.record(8700,3500,.92f)
        assertTrue(a.blocked(9500))
        assertFalse(a.blocked(10200))
    }

    @Test fun seekAndLateResults(){
        val a=LookAhead()
        a.record(5000,3000,.89f)
        assertFalse(a.blocked(5000))
        a.record(8000,5500,.99f)
        assertTrue(a.blocked(5500))
        a.clear()
        assertFalse(a.blocked(8000))
        assertFalse(a.alreadyScanned(8000))
        a.record(8000,10000,.99f)
        assertFalse(a.blocked(10000))
    }

    @Test fun usesBufferedWindowAndAvoidsDuplicateReads(){
        val a=LookAhead()
        assertEquals(10000L,a.target(2000,25000,30000,0))
        assertNull(a.target(2000,25000,Long.MIN_VALUE,0))
        assertNull(a.target(2000,3300,30000,0))
        assertEquals(4900L,a.target(2000,5000,30000,0))
        assertEquals(4800L,a.target(2000,5000,4900,0))
        a.record(4900,2300,0f)
        assertNull(a.target(2400,5100,30000,0))
        assertFalse(a.alreadyScanned(2500))
        assertTrue(a.alreadyScanned(4820))
        assertFalse(a.alreadyScanned(5600))
    }

    @Test fun retriesWithoutDroppingScheduledCover(){
        val a=LookAhead()
        a.record(9000,3000,1f)
        a.failed(100)
        assertNull(a.target(4000,20000,30000,849))
        assertNotNull(a.target(4000,20000,30000,850))
        assertTrue(a.blocked(6000))
        assertNotNull(a.target(6000,20000,30000,5100))
        a.failed(5200)
        assertNull(a.target(7000,20000,30000,10199))
        a.clear()
        assertNotNull(a.target(7000,20000,30000,15200))
        assertFalse(a.blocked(7000))
    }

    @Test fun recordsStartWhenBothCoverAndMuteApplied(){
        val stats=ScanStats()
        stats.cover(true, 4000,false)
        assertFalse(stats.report(true,true,0,1,"").contains("cover + mute"))
        stats.cover(true, 4100,true)
        stats.cover(true, 6200,true)
        assertTrue(stats.report(true,true,0,1,"").contains("4.10 s"))
    }
    @Test fun slowDecoderKeepsSamplingAheadWithoutSkippingFiveSeconds() {
        val a = LookAhead()
        var previous = 0L
        for (step in 0..20) {
            val now = step * 1800L
            val target = requireNotNull(a.target(now, 60000, 60000, now))
            if (step > 0) assertTrue(target - previous in 450..2400)
            a.record(target, now + 1800, 0f)
            assertTrue(a.lead >= 5000)
            previous = target
        }
    }
}
