package nl.vanvrouwerff.iptv

import org.junit.Assert.*
import org.junit.Test

class UpdatePolicyTest {
    private val all = setOf("LumaFold-ARM.apk", "LumaFold-arm64.apk", "LumaFold-arm32.apk", "LumaFold.apk")

    @Test fun preferOsAbiOverChip() {
        assertEquals("LumaFold-arm32.apk", UpdatePolicy.asset(listOf("armeabi-v7a"), all))
        assertEquals("LumaFold-arm64.apk", UpdatePolicy.asset(listOf("arm64-v8a", "armeabi-v7a"), all))
        assertEquals("LumaFold.apk", UpdatePolicy.asset(listOf("x86_64", "arm64-v8a"), all))
    }

    @Test fun fallbackOnlyToCompatibleFiles() {
        assertEquals("LumaFold-ARM.apk", UpdatePolicy.asset(listOf("armeabi-v7a"), all - "LumaFold-arm32.apk"))
        assertEquals("LumaFold.apk", UpdatePolicy.asset(emptyList(), all))
        assertTrue(runCatching { UpdatePolicy.asset(listOf("x86"), all - "LumaFold.apk") }.isFailure)
    }

    @Test fun rejectsWrongTags() {
        assertEquals(24, UpdatePolicy.code("v0.1.0-alpha.24"))
        listOf("v0.1.0-alpha.0", "../24", "v0.1.0-alpha.24/test", "v0.1.0-alpha.99999999999").forEach {
            assertTrue(runCatching { UpdatePolicy.code(it) }.isFailure)
        }
    }

    @Test fun verifyIdentityAndPreventReplay() {
        UpdatePolicy.validate(24, 24, 23, true, true)
        assertTrue(runCatching { UpdatePolicy.validate(24, 24, 23, false, true) }.isFailure)
        assertTrue(runCatching { UpdatePolicy.validate(24, 24, 23, true, false) }.isFailure)
        assertTrue(runCatching { UpdatePolicy.validate(24, 24, 24, true, true) }.isFailure)
        assertTrue(runCatching { UpdatePolicy.validate(23, 24, 22, true, true) }.isFailure)
        assertTrue(runCatching { UpdatePolicy.validate(23, 23, 24, true, true) }.isFailure)
    }

    @Test fun throttleAndClockRollback() {
        assertFalse(UpdatePolicy.due(21600099, 100))
        assertTrue(UpdatePolicy.due(100, 0))
        assertTrue(UpdatePolicy.due(100, 101))
        assertFalse(UpdatePolicy.due(101, 100))
        assertTrue(UpdatePolicy.due(21600100, 100))
    }

    @Test fun alertOnlyForNewerUnseenVersions() {
        assertFalse(UpdatePolicy.unseen(26, 26, 0))
        assertFalse(UpdatePolicy.unseen(25, 26, 0))
        assertTrue(UpdatePolicy.unseen(27, 26, 0))
        assertFalse(UpdatePolicy.unseen(27, 26, 27))
        assertTrue(UpdatePolicy.unseen(28, 26, 27))
    }
}
