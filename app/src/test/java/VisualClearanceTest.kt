import nl.vanvrouwerff.iptv.player.VisualClearance
import org.junit.Assert.*
import org.junit.Test

class VisualClearanceTest {
    @Test fun expiringPredictionDoesNotExposeAnOngoingScene() {
        val gate = VisualClearance()
        assertTrue(gate.protect(19000, true))
        gate.sampled(21000, false)
        assertTrue(gate.protect(24000, false))
        gate.sampled(24300, true)
        assertTrue(gate.protect(24400, true))
        assertTrue(gate.protect(26000, false))
        gate.sampled(27000, false)
        assertFalse(gate.protect(27100, false))
    }

    @Test fun stalledCaptureDoesNotTrapTheUser() {
        val gate = VisualClearance()
        assertTrue(gate.protect(500, true))
        repeat(30) { assertTrue(gate.protect(1200, false)) }
        assertTrue(gate.protect(2699, false))
        assertFalse(gate.protect(2700, false))
        assertTrue(gate.protect(3000, true))
        gate.reset()
        assertFalse(gate.protect(3001, false))
    }
}
