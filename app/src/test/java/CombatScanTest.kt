import nl.vanvrouwerff.iptv.player.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CombatScanTest {
    @Test fun strongestEligibleClassWins() {
        val frame = FrameScores(0f, null, floatArrayOf(.04f,.072f,.055f,.09f,.06f,.11f))
        assertEquals(FilterKind.PARTIAL, frame.hit { 1 })
        assertEquals(FilterKind.BLOOD, frame.hit { if (it == FilterKind.PARTIAL) 0 else 1 })
        assertEquals(FilterKind.FIGHT, frame.hit { if (it == FilterKind.FIGHT) 1 else 0 })
        assertNull(frame.hit { 0 })
        assertNull(FrameScores(0f, null, floatArrayOf()).hit { 1 })
    }

    @Test fun moderatePunchIsFlaggedAndCanBeDisabled() {
        val frame = FrameScores(0f, null, floatArrayOf(0f,0f,.029f,0f,0f,0f))
        assertEquals(FilterKind.FIGHT, frame.hit { 1 })
        assertNull(frame.hit { if (it == FilterKind.FIGHT) 0 else 1 })
    }

    @Test fun tableAndFramesShareBoundedCache() {
        val pages = RangePages()
        fun fill(at: Long) = pages.forPosition(at).apply { start = at; count = bytes.size }
        val index = fill(0)
        val oldest = fill(524288)
        fill(1048576)
        repeat(30) {
            assertSame(index, pages.forPosition(10))
            assertTrue(pages.forPosition(1048577).contains(1048577))
        }
        assertSame(oldest, pages.forPosition(1572864))
        assertFalse(index.contains(524288))
    }

    @Test fun packagedVectorsAndPreviewCadence() {
        assertEquals(37L * 512 * 4, File("src/main/assets/prompts.bin").length())
        val look = LookAhead()
        look.record(8000, 180, 0f)
        assertNull(look.target(380, 18000, 20000, 380))
        assertEquals(8420L, look.target(420, 18000, 20000, 420))
    }
}
