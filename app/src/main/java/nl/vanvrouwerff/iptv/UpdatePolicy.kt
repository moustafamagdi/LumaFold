package nl.vanvrouwerff.iptv

internal object UpdatePolicy {
    // The release pipeline uses the alpha number as Android versionCode.
    fun code(tag: String): Int = requireNotNull(
        Regex("""v0\.1\.0-alpha\.([1-9][0-9]*)""").matchEntire(tag)
            ?.groupValues?.get(1)?.toIntOrNull()
    )

    fun asset(abis: List<String>, available: Set<String>): String {
        val choices = when (abis.firstOrNull()) {
            "arm64-v8a" -> listOf("LumaFold-arm64.apk", "LumaFold-ARM.apk")
            "armeabi-v7a" -> listOf("LumaFold-arm32.apk", "LumaFold-ARM.apk")
            else -> emptyList()
        }
        return (choices + "LumaFold.apk").first { it in available }
    }

    fun validate(code: Long, expected: Int, installed: Long, sameApp: Boolean, sameSigner: Boolean) {
        require(sameApp && sameSigner && code == expected.toLong() && code > installed)
    }

    const val INTERVAL_HOURS = 6L
    fun due(now: Long, last: Long) = last <= 0 || now < last || now - last >= INTERVAL_HOURS * 3600_000L
    fun unseen(code: Int, current: Int, seen: Int) = code > current && code > seen
}
