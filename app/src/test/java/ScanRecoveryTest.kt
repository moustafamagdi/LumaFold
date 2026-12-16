package nl.vanvrouwerff.iptv.player

import org.junit.Assert.*
import org.junit.Test

class ScanRecoveryTest {
    @Test fun failedCurrentCaptureClearsOnNextCurrentResultOnly() {
        val stats = ScanStats()
        stats.unavailable("Frame capture timed out")
        val score = FrameScores(.1f, null, FloatArray(6))
        stats.accept(score, true, 1, null)
        assertTrue(stats.report(true,true,2,1,"").contains("Frame capture timed out"))
        stats.accept(score, false, 3, null)
        val report = stats.report(true,true,4,1,"")
        assertFalse(report.contains("Frame capture timed out"))
        assertTrue(report.contains("Failed  1"))
        assertTrue(report.contains("TinyCLIP  2"))
    }

    @Test fun missingBaseModelDoesNotCountOrDisableViolenceModel() {
        val frame = FrameScores(Float.NaN, null, floatArrayOf(0f,0f,.08f,0f,0f,0f))
        val result = frame.hit { 1 }
        assertEquals(FilterKind.FIGHT, result)
        val stats = ScanStats()
        stats.unavailable()
        stats.accept(frame, false, 100, result)
        val report = stats.report(true,true,200,1,"Scanning")
        assertTrue(report.contains("NSFW  0"))
        assertTrue(report.contains("TinyCLIP  1"))
        assertTrue(report.contains("Look-ahead failed"))
        assertTrue(report.contains("Flagged samples  1"))
    }
}
