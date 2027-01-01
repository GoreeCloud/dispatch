package com.goreecloud.dispatch
import org.junit.Assert.*
import org.junit.Test

class OrderTest {
    private val link = WebLink.parse("https://docs.example.org/manuals/radio")!!
    private val apps = listOf(Handler("a.b/.Zeta", "Zeta"), Handler("a.b/.Alpha", "alpha"), Handler("a.b/.Mid", "Mid"))
    private fun rule(path: String, target: String, priority: Int = 10) = Rule(path + target, "docs.example.org", path, target, priority)
    @Test fun byNameWithoutAChoice() {
        val s = Order.forLink(link, apps, emptyList(), null, 1)
        assertEquals(listOf("alpha", "Mid", "Zeta"), s.apps.map { it.label }); assertNull(s.first); assertEquals(Reason.CHOOSE, s.why); assertFalse(s.saved)
    }
    @Test fun savedChoiceComesFirst() {
        val s = Order.forLink(link, apps, emptyList(), SavedPreference("docs.example.org", "a.b/.Zeta", null), 1)
        assertEquals("a.b/.Zeta", s.apps.first().id); assertTrue(s.saved); assertEquals(3, s.apps.size)
    }
    @Test fun aRuleBeatsASavedChoice() {
        val s = Order.forLink(link, apps, listOf(rule("/manuals", "a.b/.Mid")), SavedPreference("docs.example.org", "a.b/.Zeta", null), 1)
        assertEquals("a.b/.Mid", s.first); assertFalse(s.saved)
    }
    @Test fun rulesThatDisagreePutNothingFirst() {
        val s = Order.forLink(link, apps, listOf(rule("/manuals", "a.b/.Mid"), rule("/manuals", "a.b/.Zeta")), null, 1)
        assertNull(s.first); assertEquals(Reason.AMBIGUOUS, s.why); assertEquals("alpha", s.apps.first().label)
    }
    @Test fun aMissingAppIsNotShown() {
        val s = Order.forLink(link, apps, emptyList(), SavedPreference("docs.example.org", "gone.app/.Main", null), 1)
        assertNull(s.first); assertEquals(3, s.apps.size)
    }
    @Test fun expiredChoiceIsIgnored() { assertNull(Order.forLink(link, apps, emptyList(), SavedPreference("docs.example.org", "a.b/.Zeta", 5), 5).first) }
    @Test fun noApps() { assertEquals(Reason.NO_HANDLER, Order.forLink(link, emptyList(), emptyList(), null, 1).why) }
    @Test fun files() {
        val s = Order.forFile("application/pdf", apps, MimePreference("application/pdf", "a.b/.Mid", null), 1)
        assertEquals("a.b/.Mid", s.apps.first().id)
        assertNull(Order.forFile("image/png", apps, MimePreference("application/pdf", "a.b/.Mid", null), 1).first)
    }
}
