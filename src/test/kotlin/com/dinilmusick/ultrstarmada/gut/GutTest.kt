package com.dinilmusick.ultrstarmada.gut

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GutTest {
    @Test
    fun `UrlValidator accepts valid https and rejects http`() {
        val ok = UrlValidator.validateHttps("https://api.example.com/v1/health")
        assertTrue(ok.isOk)
        assertEquals("https://api.example.com/v1/health", ok.getOrNull())

        val insecure = UrlValidator.validateHttps("http://api.example.com/v1/health")
        assertTrue(insecure.isErr)
        assertEquals("INSECURE_SCHEME", insecure.errorOrNull()?.code)
    }

    @Test
    fun `Semver parses and compares precedence`() {
        val v1 = Semver.parse("v1.2.3-alpha.1").getOrNull()!!
        val v2 = Semver.parse("1.2.3").getOrNull()!!
        val v3 = Semver.parse("1.3.0").getOrNull()!!
        assertTrue(v1 < v2)
        assertTrue(v2 < v3)
        assertEquals("1.2.3-alpha.1", v1.toString())
    }

    @Test
    fun `BackoffPolicy calculates bounded exponential delays`() {
        val policy = BackoffPolicy(baseDelayMs = 100L, maxDelayMs = 1000L, factor = 2.0, jitterRatio = 0.0)
        assertEquals(100L, policy.delayForAttempt(0))
        assertEquals(200L, policy.delayForAttempt(1))
        assertEquals(1000L, policy.delayForAttempt(5))
    }

    @Test
    fun `GutStrings truncates and slugifies`() {
        assertEquals("hello-world", GutStrings.slugify("  Hello, World! "))
        assertEquals("abc...", GutStrings.truncate("abcdefg", 6))
    }
}
