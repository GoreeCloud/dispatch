package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class MimePreferencesTest {
    private val target = "com.example.viewer/.Viewer"
    private val other = "com.example.reader/.Reader"
    private val handlers = listOf(Handler(target, "Viewer"), Handler(other, "Reader"))
    private val pref = MimePreferences.create("text/plain", target, null)!!

    @Test fun exactSupportedTypesRoundTrip() {
        for (mime in FileRoute.supportedTypes) {
            val value = MimePreferences.create(mime, target, 12345L)!!
            assertEquals(value, MimePreferences.decode(mime, MimePreferences.encode(value)))
        }
    }
    @Test fun permanentRoundTrip() { assertEquals(pref, MimePreferences.decode(pref.mime, MimePreferences.encode(pref))) }
    @Test fun unsupportedOrWildcardRejected() {
        for (mime in listOf("*/*", "text/*", "TEXT/PLAIN", "application/octet-stream", "text/plain; charset=utf-8"))
            assertNull(MimePreferences.create(mime, target, null))
    }
    @Test fun invalidTargetRejected() {
        for (value in listOf("", "a/b", "com.example.viewer/.Viewer|0", "com.example.viewer/" + "a".repeat(513)))
            assertNull(MimePreferences.create("text/plain", value, null))
    }
    @Test fun invalidExpiryRejected() {
        assertNull(MimePreferences.create("text/plain", target, 0))
        assertNull(MimePreferences.decode("text/plain", "1|$target|invalid"))
    }
    @Test fun malformedVersionOrFieldsRejected() {
        for (raw in listOf("2|$target|", "1|$target", "1|$target||extra", "x".repeat(551)))
            assertNull(MimePreferences.decode("text/plain", raw))
    }
    @Test fun exactPreference() { assertEquals(target, MimePreferences.preferred("text/plain", handlers, pref, 10)) }
    @Test fun differentMimeNeverMatches() { assertNull(MimePreferences.preferred("application/pdf", handlers, pref, 10)) }
    @Test fun missingHandlerFallsBack() { assertNull(MimePreferences.preferred("text/plain", handlers.drop(1), pref, 10)) }
    @Test fun expiredAtBoundary() {
        val temporary = pref.copy(expiresAt = 100L)
        assertEquals(target, MimePreferences.preferred("text/plain", handlers, temporary, 99L))
        assertNull(MimePreferences.preferred("text/plain", handlers, temporary, 100L))
    }
    @Test fun profileNamespacesDistinctFromWebRules() {
        val names = DispatchProfile.entries.flatMap { listOf(it.preferenceFile, it.ruleFile, it.mimePreferenceFile) }
        assertEquals(12, names.toSet().size)
    }
    @Test fun invalidForgedPreferenceNotSelected() {
        assertNull(MimePreferences.preferred("text/plain", listOf(Handler("bad", "Bad")), pref.copy(targetId = "bad"), 10))
    }
}
