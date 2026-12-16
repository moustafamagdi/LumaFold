package nl.vanvrouwerff.iptv.player

import nl.vanvrouwerff.iptv.data.ContentType
import org.junit.Assert.*
import org.junit.Test

class VideoOutputTest {
    @Test fun autoFollowsDeviceForMoviesAndSeries() {
        for (type in listOf(ContentType.MOVIE, ContentType.SERIES)) {
            assertTrue(VideoOutput.AUTO.useTexture(type, true))
            assertFalse(VideoOutput.AUTO.useTexture(type, false))
        }
    }

    @Test fun overrideWinsAndLiveKeepsOriginalOutput() {
        assertTrue(VideoOutput.TV.useTexture(ContentType.MOVIE, false))
        assertFalse(VideoOutput.STANDARD.useTexture(ContentType.SERIES, true))
        for (mode in VideoOutput.values()) {
            assertFalse(mode.useTexture(ContentType.TV, true))
            assertFalse(mode.useTexture(ContentType.TV, false))
        }
    }

    @Test fun oldInstallDefaultsToAutoAndSavedValuesRoundTrip() {
        assertEquals(VideoOutput.AUTO, VideoOutput.saved(null))
        assertEquals(VideoOutput.AUTO, VideoOutput.saved("obsolete"))
        for (mode in VideoOutput.values()) assertEquals(mode, VideoOutput.saved(mode.name))
    }
}
