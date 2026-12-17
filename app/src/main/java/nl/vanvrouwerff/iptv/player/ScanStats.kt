package nl.vanvrouwerff.iptv.player

import java.util.Locale

/** Session-only counters. No images, media identifiers or URLs. */
internal class ScanStats {
    private var current = 0
    private var ahead = 0
    private var failures = 0
    private var nsfw = 0
    private var captureError: String? = null
    private var aheadError = false
    private var tiny = 0
    private var nano = 0
    private var lastSuccess = -1L
    private var lastTiny = -1L
    private var highest: Float? = null
    private var last: Float? = null
    private var covering = false
    private var lastCoverMs: Long? = null
    private var drawnMs: Long? = null

    fun drawn(position: Long, muted: Boolean) {
        if (covering && muted && drawnMs == null) drawnMs = position
    }

    fun cover(predicted: Boolean, position: Long, hiddenAndMuted: Boolean) {
        val active = predicted && hiddenAndMuted
        if (active && !covering) {
            lastCoverMs = position
            drawnMs = null
        }
        covering = active
    }

    private var flags = 0
    private var lastFlag: String? = null

    fun accept(frame: FrameScores, future: Boolean, now: Long, hit: FilterKind?) {
        if (future) ahead++ else current++
        if (!future) captureError = null
        if (frame.nsfw.isFinite()) nsfw++
        lastSuccess = now
        if (frame.nano != null) nano++
        frame.fightMargin?.let {
            tiny++
            lastTiny = now
            last = it
            highest = maxOf(highest ?: it, it)
        }
        if (hit != null) {
            flags++
            lastFlag = hit.label
        }
    }

    fun unavailable(reason: String? = null) {
        failures++
        if (reason != null) captureError = reason else aheadError = true
    }

    private fun format(value: Float?) = value?.let { String.format(Locale.US, "%.4f", it) } ?: "—"

    fun summary(enabled: Boolean, supported: Boolean, now: Long): String = when {
        !enabled -> "AI off · Filters disabled"
        !supported -> "AI unavailable for live TV"
        lastSuccess < 0 && failures > 0 -> "No successful samples"
        lastSuccess < 0 -> "Waiting for first sample"
        now - lastSuccess > 5000 -> "No recent samples"
        lastTiny < 0 || now - lastTiny > 5000 -> "No recent TinyCLIP results"
        else -> "TinyCLIP · $tiny samples"
    }

    fun report(enabled: Boolean, supported: Boolean, now: Long, mode: Int, path: String): String {
        val threshold = fightThreshold(mode)
        val level = when (mode) { 1 -> "Standard"; 2 -> "Sensitive"; else -> "Off" }
        return buildString {
            appendLine(summary(enabled, supported, now))
            if (!enabled || !supported) return@buildString
            appendLine("Current frame  $current    •    Ahead  $ahead    •    Failed  $failures")
            appendLine("NSFW  $nsfw    •    Nano  $nano    •    TinyCLIP  $tiny")
            captureError?.let { appendLine("Current frame · $it") }
            if (aheadError) appendLine("Look-ahead failed earlier in this session")
            if (lastTiny >= 0) appendLine("Last TinyCLIP result  ${(now - lastTiny) / 1000}s ago")
            lastCoverMs?.let { appendLine("Last early cover + mute at " + String.format(Locale.US, "%.2f s", it / 1000.0)) }
            drawnMs?.let { appendLine("First draw while muted at " + String.format(Locale.US, "%.3f s", it / 1000.0)) }
            if (path.isNotBlank()) appendLine("Last scan status  $path")
            appendLine("Flagged samples  $flags" + (lastFlag?.let { "    •    Last  $it" } ?: ""))
            appendLine()
            appendLine("Physical violence  ·  $level")
            if (threshold != null) appendLine("Trigger margin  ${format(threshold)}")
            if (tiny > 0) appendLine("Latest  ${format(last)}    •    Peak  ${format(highest)}")
            appendLine("Margins are model scores, not percentages.")
            appendLine()
            append("Snapshot for this playback. The menu pauses scanning. Play for 10 seconds and reopen to compare counts. Fast action may be missed.")
        }
    }
}
