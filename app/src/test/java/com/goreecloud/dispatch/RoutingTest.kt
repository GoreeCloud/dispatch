package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class RoutingTest {
    private val link = WebLink.parse("https://example.com/video/1?token=synthetic#x")!!
    private val handlers = listOf(Handler("a", "App A"), Handler("b", "App B"))
    private fun rule(id: String = "r", target: String = "a", host: String = "example.com", path: String = "/", priority: Int = 0,
                     expiry: Long? = null, enabled: Boolean = true) = Rule(id, host, path, target, priority, expiry, enabled)
    @Test fun originalPreserved() { assertEquals("https://example.com/video/1?token=synthetic#x", link.original) }
    @Test fun diagnosticsRedacted() { assertFalse(link.toString().contains("synthetic")) }
    @Test fun mixedCaseHost() { assertEquals("example.com", WebLink.parse("HTTPS://EXAMPLE.COM/x")!!.host) }
    @Test fun portSupported() { assertNotNull(WebLink.parse("https://example.com:8443/")) }
    @Test fun unsafeSchemesRejected() { for (v in listOf("javascript:alert(1)", "file:///tmp/x", "intent://example.com", "content://example.com")) assertNull(WebLink.parse(v)) }
    @Test fun malformedRejected() { for (v in listOf("", "example.com", "https://", "https://example.com/%zz", "https://example.com/\nfoo", "https://example.com/ a", "https://example.com\\evil")) assertNull(WebLink.parse(v)) }
    @Test fun ambiguousAuthorityRejected() { for (v in listOf("https://example.com@other.com/", "https://example.com:/", "https://example.com:99999/", "https://example.com./", "https://127.0.0.1/", "https://[::1]/")) assertNull(WebLink.parse(v)) }
    @Test fun oversizedRejected() { assertNull(WebLink.parse("https://example.com/" + "a".repeat(8192))) }
    @Test fun defaultChooser() { assertEquals(Reason.CHOOSE, Routing.resolve(link, handlers, emptySet()).reason) }
    @Test fun explicitOverridesRule() { assertEquals("b", Routing.resolve(link, handlers, emptySet(), listOf(rule()), "b").targetId) }
    @Test fun explicitMissing() { assertEquals(Reason.UNAVAILABLE, Routing.resolve(link, handlers, emptySet(), explicit = "missing").reason) }
    @Test fun exactHostOnly() { assertEquals(Reason.CHOOSE, Routing.resolve(link, handlers, emptySet(), listOf(rule(host = "ample.com"))).reason) }
    @Test fun pathBoundary() { assertEquals(Reason.CHOOSE, Routing.resolve(link, handlers, emptySet(), listOf(rule(path = "/vid"))).reason) }
    @Test fun longestPathWins() { assertEquals("b", Routing.resolve(link, handlers, emptySet(), listOf(rule(), rule("r2", "b", path = "/video"))).targetId) }
    @Test fun priorityWins() { assertEquals("a", Routing.resolve(link, handlers, emptySet(), listOf(rule(priority = 2), rule("r2", "b", path = "/video"))).targetId) }
    @Test fun tiePrompts() { assertEquals(Reason.AMBIGUOUS, Routing.resolve(link, handlers, emptySet(), listOf(rule(), rule("r2", "b"))).reason) }
    @Test fun sameTargetTie() { assertEquals("a", Routing.resolve(link, handlers, emptySet(), listOf(rule(), rule("r2"))).targetId) }
    @Test fun expiredAndDisabledIgnored() { assertEquals(Reason.CHOOSE, Routing.resolve(link, handlers, emptySet(), listOf(rule(expiry = 10), rule("r2", enabled = false)), now = 10).reason) }
    @Test fun missingRuleTargetPrompts() { assertEquals(Reason.UNAVAILABLE, Routing.resolve(link, handlers, emptySet(), listOf(rule(target = "missing"))).reason) }
    @Test fun selfExcluded() { assertEquals(Reason.NO_HANDLER, Routing.resolve(link, handlers, setOf("a", "b")).reason) }
    @Test fun deterministicCandidates() { assertEquals(Routing.resolve(link, handlers, emptySet()), Routing.resolve(link, handlers.reversed() + handlers.first(), emptySet())) }
    @Test fun sharedHandlerEligibility() {
        val input = listOf(Handler("b","B"), Handler("a","Z"), Handler("a","A"), Handler("","Invalid"), Handler("self","Self"))
        assertEquals(listOf(Handler("a","A"),Handler("b","B")), Routing.eligibleHandlers(input, setOf("self")))
        assertEquals(Routing.eligibleHandlers(input, setOf("self")), Routing.eligibleHandlers(input.reversed(), setOf("self")))
    }
}
