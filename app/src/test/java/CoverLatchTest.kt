import nl.vanvrouwerff.iptv.player.CoverLatch
import org.junit.Assert.*
import org.junit.Test

class CoverLatchTest {
    private val latch = CoverLatch()

    @Test fun shortClearFrameDoesNotFlashOrUnmute() {
        latch.update(1000, true, true)
        latch.update(1100, false, false)
        latch.update(1449, false, false)
        assertTrue(latch.hidden && latch.muted)
        latch.update(1450, true, true)
        latch.update(1600, false, false)
        assertTrue(latch.hidden && latch.muted)
        latch.update(1950, false, false)
        assertFalse(latch.hidden || latch.muted)
    }

    @Test fun hideOnlyAndMuteOnlyStayIndependent() {
        latch.update(0, false, true)
        assertFalse(latch.hidden)
        latch.update(10, true, false)
        latch.update(20, false, false)
        assertTrue(latch.hidden)
        assertFalse(latch.muted)
        latch.update(1000, false, false)
        assertFalse(latch.hidden)
    }

    @Test fun pauseAndSeekReset() {
        latch.update(5000, true, true)
        repeat(100) { latch.update(5010, false, false) }
        assertTrue(latch.hidden)
        latch.clear()
        assertFalse(latch.hidden || latch.muted)
        latch.update(6200, true, false)
        latch.update(6300, false, false)
        latch.update(4000, false, false)
        assertFalse(latch.hidden)
    }
}
