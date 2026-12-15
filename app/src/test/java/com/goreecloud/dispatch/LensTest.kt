package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class LensTest {
    private fun inspect(s: String) = Lens.inspect(WebLink.parse(s)!!)
    @Test fun noQuery() { assertEquals(LensStatus.NO_QUERY, inspect("https://example.com/path").status) }
    @Test fun emptyQuery() { assertEquals(LensStatus.NO_TRACKERS, inspect("https://example.com/?").status) }
    @Test fun removesOnlyAllowlistedQuery() {
        val input = WebLink.parse("HTTPS://Example.COM:8443/a%2Fb?utm_source=mail&gclid=abc")!!
        val r = Lens.inspect(input)
        assertEquals(LensStatus.CLEANUP_AVAILABLE, r.status)
        assertEquals("HTTPS://Example.COM:8443/a%2Fb", r.candidate!!.original)
        assertEquals(listOf("utm_source", "gclid"), r.removedNames)
        assertTrue(input.original.endsWith("gclid=abc"))
    }
    @Test fun mixedQueryPreserved() { assertEquals(LensStatus.PRESERVED, inspect("https://example.com/?utm_source=mail&id=1").status) }
    @Test fun unknownQueryNotModified() { assertEquals(LensStatus.NO_TRACKERS, inspect("https://example.com/?id=1").status) }
    @Test fun signedQueryPreserved() {
        for (key in listOf("sig","signature","token","X-Amz-Signature","code","state","auth","expires")) {
            val r=inspect("https://example.com/?utm_source=x&$key=synthetic")
            assertEquals(LensStatus.PRESERVED,r.status); assertNull(r.candidate)
        }
    }
    @Test fun fragmentPreserved() { assertEquals(LensStatus.PRESERVED, inspect("https://example.com/?utm_source=x#access_token=synthetic").status) }
    @Test fun encodedNamePreserved() { assertEquals(LensStatus.PRESERVED, inspect("https://example.com/?%75tm_source=x").status) }
    @Test fun duplicatePreserved() { assertEquals(LensStatus.PRESERVED, inspect("https://example.com/?utm_source=x&utm_source=y").status) }
    @Test fun separatorsPreserved() {
        for (q in listOf("utm_source=x;token=y", "utm_source=x&", "utm_source", "utm_source=x=y", "&utm_source=x"))
            assertEquals(LensStatus.PRESERVED, inspect("https://example.com/?$q").status)
    }
    @Test fun encodedValueAccepted() { assertEquals("https://example.com/a", inspect("https://example.com/a?utm_campaign=hello%20world").candidate!!.original) }
    @Test fun uppercaseNotAssumedTracker() { assertEquals(LensStatus.NO_TRACKERS, inspect("https://example.com/?UTM_SOURCE=x").status) }
    @Test fun noSensitiveDiagnostic() { assertFalse(inspect("https://example.com/?utm_source=syntheticSecret").toString().contains("syntheticSecret")) }
    @Test fun originalPathQuestionEncoded() { assertEquals("https://example.com/a%3Fb", inspect("https://example.com/a%3Fb?fbclid=x").candidate!!.original) }
    @Test fun pathNeverRewritten() { assertEquals("https://example.com/a/../b", inspect("https://example.com/a/../b?utm_id=abc").candidate!!.original) }
    @Test fun encodedAmbiguousValuePreserved() {
        for (v in listOf("%26", "%3B", "%00", "%0A", "%25", "%3D"))
            assertEquals(LensStatus.PRESERVED, inspect("https://example.com/?utm_source=$v").status)
    }
    @Test fun valueBound() {
        assertEquals(LensStatus.CLEANUP_AVAILABLE, inspect("https://example.com/?utm_source=" + "x".repeat(2048)).status)
        assertEquals(LensStatus.PRESERVED, inspect("https://example.com/?utm_source=" + "x".repeat(2049)).status)
    }
}
