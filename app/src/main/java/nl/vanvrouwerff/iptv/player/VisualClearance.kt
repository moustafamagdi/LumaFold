package nl.vanvrouwerff.iptv.player

/** A prediction expiring does not mean the content has cleared. Keep checking
 * the underlying video, with a bounded grace period if frame capture fails. */
internal class VisualClearance {
    private var active = false
    private var lastClear = -1L
    private var waitingFrom = -1L

    fun sampled(framePosition: Long, flagged: Boolean) {
        lastClear = if (flagged) -1L else framePosition
    }

    fun protect(position: Long, detection: Boolean): Boolean {
        if (detection) {
            active = true
            waitingFrom = -1L
        } else if (active) {
            if (waitingFrom < 0) waitingFrom = position
            if ((lastClear >= 0 && position - lastClear in 0..400L) ||
                position - waitingFrom >= 1500L) reset()
        }
        return active
    }

    fun reset() {
        active = false
        lastClear = -1L
        waitingFrom = -1L
    }
}
