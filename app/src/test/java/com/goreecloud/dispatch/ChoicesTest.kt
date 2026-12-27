package com.goreecloud.dispatch

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class ChoicesTest {
    private val zone = ZoneId.of("America/Chicago")
    private val now = ZonedDateTime.of(2026, 12, 26, 16, 30, 0, 0, zone).toInstant().toEpochMilli()
    private val minute = 60_000L
    private val browser = Handler("org.example.browser/.Main", "Browser")
    private val viewer = Handler("org.example.viewer/.Main", "Viewer")
    private fun rule(n: Int, path: String = "/", target: Handler = viewer, priority: Int = Choices.PLAIN, enabled: Boolean = true) =
        Studio.create("00000000-0000-0000-0000-00000000000$n", "docs.example.org", path, target.id, priority, enabled)!!
    private fun left(ms: Long?) = Choices.left(ms?.plus(now), now, zone, Locale.US)

    @Test fun howLongIsLeft() {
        assertEquals("until you change it", left(null))
        assertEquals("1 minute left", left(10_000)); assertEquals("40 minutes left", left(40 * minute)); assertEquals("59 minutes left", left(59 * minute))
        assertEquals("until 5:30 PM today", left(60 * minute)); assertEquals("until tomorrow", left(24 * 60 * minute))
    }
    @Test fun exactMoments() {
        assertEquals("until tomorrow at 4:30 PM", Choices.moment(now + 24 * 60 * minute, now, zone, Locale.US))
        assertEquals("until 5:30 PM today", Choices.moment(now + 60 * minute, now, zone, Locale.US))
    }
    @Test fun sitesAndRulesInOneOrder() {
        val sites = listOf(SavedPreference("recipes.example.org", browser.id, null), SavedPreference("docs.example.org", browser.id, null))
        assertEquals(listOf("docs.example.org", "docs.example.org/manuals", "recipes.example.org"), Choices.sites(sites, listOf(rule(1, "/manuals"))).map(Choices::title))
    }
    @Test fun notesSayWhatHappens() {
        fun note(choice: Choice, label: String? = "Viewer") = Choices.note(choice, label, now, zone, Locale.US)
        assertEquals("Viewer first, until you change it", note(Choice.Site(SavedPreference("example.org", viewer.id, null))))
        assertEquals("Viewer first, by your rule", note(Choice.Page(rule(1), false)))
        assertEquals("Another rule says something else", note(Choice.Page(rule(1), true)))
        assertEquals("Your rule for Viewer is off", note(Choice.Page(rule(1, enabled = false), false)))
        assertEquals("Its app is no longer here", note(Choice.Page(rule(1), false), null))
    }
    @Test fun disagreeingRulesAreMarked() {
        val both = Choices.sites(emptyList(), listOf(rule(1, "/a"), rule(2, "/a", browser)))
        assertTrue(both.all { (it as Choice.Page).disagrees })
        assertFalse(Choices.sites(emptyList(), listOf(rule(1, "/a"), rule(2, "/a", browser, Choices.STRONG))).any { (it as Choice.Page).disagrees })
    }
    @Test fun effectsComeFromTheRealRouting() {
        val apps = listOf(browser, viewer)
        assertEquals(listOf(Choices.Effect("/manuals/page", "Viewer first", true), Choices.Effect("/other/page", "Not changed", false)), Choices.effects(rule(1, "/manuals"), emptyList(), apps))
        assertEquals(listOf(Choices.Effect("/any/page", "Viewer first", true)), Choices.effects(rule(1), emptyList(), apps))
        assertEquals("Rules disagree", Choices.effects(rule(1, "/a"), listOf(rule(2, "/a", browser)), apps).first().text)
        assertEquals("Browser stays first", Choices.effects(rule(1), listOf(rule(2, "/", browser, Choices.STRONG)), apps).first().text)
        assertEquals("Viewer first", Choices.effects(rule(1, "/", viewer, Choices.STRONG), listOf(rule(2, "/", browser)), apps).first().text)
    }
    @Test fun counts() {
        assertEquals("Nothing chosen yet", Choices.count(0, 0)); assertEquals("6 choices, 1 rule", Choices.count(6, 1))
        assertEquals("1 choice", Choices.count(1, 0)); assertEquals("3 rules", Choices.count(0, 3))
    }
    @Test fun olderPrioritiesKeepTheirMeaning() { assertFalse(Choices.strong(10)); assertFalse(Choices.strong(0)); assertTrue(Choices.strong(100)); assertTrue(Choices.strong(Choices.STRONG)) }
    @Test fun aSiteMayBeTypedOrPasted() {
        assertEquals("example.org", hostOf(" Example.org ")); assertEquals("docs.example.org", hostOf("https://docs.example.org/manuals?x=1"))
        listOf("", "example", "not a site", "javascript:alert(1)", "https://user@example.org", "192.168.1.1").forEach { assertNull(it, hostOf(it)) }
    }
    @Test fun aPageMayBeTypedLoosely() {
        assertEquals("/", pathOf("")); assertEquals("/", pathOf("/")); assertEquals("/manuals", pathOf("manuals/")); assertEquals("/a/b", pathOf("/a/b"))
        listOf("/a b", "/a?x=1", "/../a", "/a//b", "/a|b").forEach { assertNull(it, pathOf(it)) }
    }
    @Test fun appearance() {
        assertEquals(LookChoice.PHONE, LookChoice.decode(null)); assertEquals(LookChoice.PHONE, LookChoice.decode("broken")); assertEquals(LookChoice.DARK, LookChoice.decode("DARK"))
        assertTrue(LookChoice.PHONE.dark(true)); assertFalse(LookChoice.LIGHT.dark(true)); assertTrue(LookChoice.DARK.dark(false))
    }
    @Test fun reportLeavesOutWhatIsEmpty() { assertFalse(BugDraft("A", "B").render("1")!!.contains("Expected behavior")) }
}
