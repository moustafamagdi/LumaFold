package nl.vanvrouwerff.iptv.player

/** Wait for a short continuous clear stretch on the media clock before revealing video. */
internal class CoverLatch {
    var hidden = false
        private set
    var muted = false
        private set
    private var clearSince = -1L

    fun update(position: Long, hide: Boolean, mute: Boolean) {
        if (hide) {
            hidden = true
            muted = mute
            clearSince = -1
        } else if (hidden) {
            if (clearSince < 0) clearSince = position
            if (position - clearSince >= GAP_MS || position < clearSince) clear()
        }
    }

    fun clear() {
        hidden = false
        muted = false
        clearSince = -1
    }

    companion object {
        const val GAP_MS = 350L
    }
}
