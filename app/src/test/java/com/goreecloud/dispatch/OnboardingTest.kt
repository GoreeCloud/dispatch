package com.goreecloud.dispatch
import org.junit.Assert.*
import org.junit.Test

class OnboardingTest {
    @Test fun orderedSteps() { assertEquals(listOf("WELCOME","LINKS","PRACTICE","PRIVACY"), IntroStep.entries.map { it.name }) }
    @Test fun boundaries() { assertNull(IntroStep.WELCOME.previous()); assertNull(IntroStep.PRIVACY.next()) }
    @Test fun forwardAndBack() { IntroStep.entries.dropLast(1).forEach { assertEquals(it,it.next()!!.previous()) } }
    @Test fun firstUse() { assertTrue(GuideState.decode(null).showAutomatically); assertTrue(GuideState.decode("NEW").showAutomatically) }
    @Test fun invalidPreference() { assertEquals(GuideState.NEW,GuideState.decode("corrupt")) }
    @Test fun completedAndSkipped() { listOf(GuideState.FINISHED,GuideState.DISMISSED).forEach { assertFalse(GuideState.decode(it.name).showAutomatically) } }
}
