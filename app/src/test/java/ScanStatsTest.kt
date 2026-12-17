package nl.vanvrouwerff.iptv.player

import org.junit.Assert.*
import org.junit.Test

class ScanStatsTest {
    @Test fun firstDrawRequiresPredictionAndMute() {
        val stats = ScanStats()
        fun report() = stats.report(true, true, 0, 1, "")
        stats.drawn(1000, true)
        assertFalse(report().contains("First draw"))
        stats.cover(true, 19000, true)
        stats.drawn(19005, false)
        assertFalse(report().contains("First draw"))
        stats.drawn(19024, true)
        stats.drawn(19050, true)
        assertTrue(report().contains("19.024 s"))
        stats.cover(false, 21000, false)
        stats.cover(true, 30000, true)
        assertFalse(report().contains("First draw"))
    }

    private fun frame(value: Float) = FrameScores(0f, null, floatArrayOf(0f,0f,value,0f,0f,0f))

    @Test fun reportedThresholdMatchesPolicy() {
        assertNull(frame(.2f).hit { 0 })
        for (mode in 1..2) {
            val threshold = fightThreshold(mode)!!
            assertEquals(FilterKind.FIGHT, frame(threshold).hit { mode })
            assertNull(frame(threshold - .0001f).hit { mode })
        }
    }

    @Test fun absentAndStaleSamplesAreExplicit() {
        val stats = ScanStats()
        assertTrue(stats.summary(false,true,0).contains("off"))
        assertTrue(stats.summary(true,false,0).contains("live"))
        stats.unavailable()
        assertTrue(stats.summary(true,true,0).contains("No successful"))
        stats.accept(FrameScores(0f,null,null),false,100,null)
        assertTrue(stats.summary(true,true,101).contains("No recent TinyCLIP"))
        stats.accept(frame(.01f),true,200,null)
        assertEquals("TinyCLIP · 1 samples",stats.summary(true,true,201))
        assertTrue(stats.summary(true,true,5300).contains("No recent samples"))
    }

    @Test fun peakAndFlagCountsSurviveLaterNegativeSample() {
        val stats = ScanStats()
        stats.accept(frame(.04f),true,200,FilterKind.FIGHT)
        stats.accept(frame(-.05f),false,300,null)
        val text = stats.report(true,true,400,2,"Scanning")
        for (field in listOf("TinyCLIP  2","Flagged samples  1","0.0150","Peak  0.0400","Latest  -0.0500"))
            assertTrue(field,text.contains(field))
    }
}
