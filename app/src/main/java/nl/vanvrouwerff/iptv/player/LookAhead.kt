package nl.vanvrouwerff.iptv.player

/** All frame and cover boundaries use the media clock, including while paused. */
internal class LookAhead {
    private val hits = mutableListOf<Long>()
    private val samples = mutableListOf<Long>()
    private var lastTarget = -1L
    private var retryAt = 0L
    private var failures = 0
    var lead = 0L
        private set

    fun target(position: Long, buffered: Long, duration: Long, now: Long): Long? {
        if (now < retryAt) return null
        if (duration <= position || buffered <= position) return null
        val end = minOf(buffered, duration) - 100
        if (end - position < 1500) return null
        val desired = minOf(position + HORIZON, end)
        // Keep pace with slower decoders. A fixed 1.1 s step used to lose lead
        // every cycle and then jump across several seconds of unscanned video.
        if (lastTarget > position && desired < lastTarget + 450) return null
        if (lastTarget <= position) return desired
        val step = ((desired - lastTarget) * 3 / 4).coerceIn(1100L, 2400L)
        return minOf(desired, lastTarget + step)
    }

    fun failed(now: Long) {
        // A temporary extractor failure must not erase queued blocks or stop scanning forever.
        retryAt = now + (if (failures == 0) 750L else 2500L shl failures)
        failures = minOf(4, failures + 1)
    }

    fun record(target: Long, current: Long, score: Float) {
        failures = 0
        retryAt = 0
        lead = target - current
        lastTarget = target
        if (lead > -500) samples.add(target)
        if (score >= 0.90f && lead > -POST_ROLL) hits.add(target)
    }

    fun alreadyScanned(position: Long): Boolean {
        samples.removeAll { position > it + 550 }
        return samples.any { position in (it - 550)..(it + 550) }
    }

    fun blocked(at: Long): Boolean {
        hits.removeAll { at >= it + POST_ROLL }
        return hits.any { at >= it - PRE_ROLL && at < it + POST_ROLL }
    }

    fun clear() {
        hits.clear()
        samples.clear()
        lastTarget = -1
        lead = 0
        failures = 0
        retryAt = 0
    }

    companion object {
        const val HORIZON = 8000L
        const val PRE_ROLL = 3000L
        const val POST_ROLL = 1500L
    }
}
