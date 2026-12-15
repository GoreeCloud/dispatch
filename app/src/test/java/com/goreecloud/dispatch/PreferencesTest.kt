package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class PreferencesTest {
    private val host = "example.com"
    private val target = "org.example.browser/.Main"
    @Test fun permanentRoundTrip() {
        val value = PreferenceCodec.create(host, target, null)!!
        assertEquals(value, PreferenceCodec.decode(host, PreferenceCodec.encode(value)))
        assertTrue(value.active(Long.MAX_VALUE))
    }
    @Test fun expiringRoundTrip() {
        val value = PreferenceCodec.create(host, target, 42L)!!
        assertEquals(value, PreferenceCodec.decode(host, PreferenceCodec.encode(value)))
        assertTrue(value.active(41)); assertFalse(value.active(42))
    }
    @Test fun rejectsUnknownVersion() { assertNull(PreferenceCodec.decode(host, "2|$target|")) }
    @Test fun rejectsMalformedRecord() {
        listOf("", "1|$target", "1|$target|abc", "1|$target|-1", "1|$target|0", "1|$target||").forEach { assertNull(PreferenceCodec.decode(host, it)) }
    }
    @Test fun rejectsInvalidHosts() {
        listOf("EXAMPLE.COM", "example.com/path", "example.com?secret", "example.com#fragment", "example.com:80", "localhost", "127.0.0.1", "other@example.com").forEach { assertNull(PreferenceCodec.create(it, target, null)) }
    }
    @Test fun rejectsInvalidTargets() {
        listOf("", "https://example.com", "org.example/.Main|extra", "org.example/.Main\n", "org.example/" + "x".repeat(600)).forEach { assertNull(PreferenceCodec.create(host, it, null)) }
    }
    @Test fun noLinkDataInEncoding() {
        val link = WebLink.parse("https://example.com/private?token=secret#fragment")!!
        val raw = PreferenceCodec.encode(PreferenceCodec.create(link.host, target, null)!!)
        assertFalse(raw.contains("secret")); assertFalse(raw.contains("private")); assertFalse(raw.contains("fragment"))
    }
    @Test fun expiryCalculation() { assertEquals(105L, PreferenceCodec.expiry(100, 5)); assertNull(PreferenceCodec.expiry(100, null)) }
    @Test(expected = IllegalArgumentException::class) fun overflowRejected() { PreferenceCodec.expiry(Long.MAX_VALUE, 1) }
    @Test(expected = IllegalArgumentException::class) fun negativeDurationRejected() { PreferenceCodec.expiry(100, -1) }
    @Test fun preferenceDoesNotMatchSubdomain() {
        val rule = PreferenceCodec.create(host, target, null)!!.asRule()
        val result = Routing.resolve(WebLink.parse("https://sub.example.com/")!!, listOf(Handler(target, "Browser")), emptySet(), listOf(rule))
        assertEquals(Reason.CHOOSE, result.reason)
    }
    @Test fun expiredPreferenceDoesNotRoute() {
        val rule = PreferenceCodec.create(host, target, 100)!!.asRule()
        assertEquals(Reason.CHOOSE, Routing.resolve(WebLink.parse("https://example.com/")!!, listOf(Handler(target,"Browser")), emptySet(), listOf(rule), now = 100).reason)
    }
    @Test fun missingPreferencePrompts() {
        val rule = PreferenceCodec.create(host, target, null)!!.asRule()
        assertEquals(Reason.UNAVAILABLE, Routing.resolve(WebLink.parse("https://example.com/")!!, listOf(Handler("other", "Other")), emptySet(), listOf(rule)).reason)
    }
    @Test fun explicitChoiceWins() {
        val rule = PreferenceCodec.create(host, target, null)!!.asRule()
        assertEquals("other", Routing.resolve(WebLink.parse("https://example.com/")!!, listOf(Handler(target,"Browser"),Handler("other","Other")), emptySet(), listOf(rule), explicit="other").targetId)
    }
}
