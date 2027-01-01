package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class ProviderRequestGateTest {
    @Test fun acceptsOnlyOnce() {
        val g = ProviderRequestGate(); val t = g.begin()
        assertTrue(g.finish(t)); assertFalse(g.finish(t))
    }
    @Test fun newerRequestWins() {
        val g = ProviderRequestGate(); val old = g.begin(); val next = g.begin()
        assertFalse(g.finish(old)); assertTrue(g.finish(next))
    }
    @Test fun cancellationRejectsLateResult() {
        val g = ProviderRequestGate(); val t = g.begin()
        g.invalidate(); assertFalse(g.finish(t)); assertTrue(g.finish(g.begin()))
    }
    @Test fun unrelatedResultDoesNotConsumeActive() {
        val g = ProviderRequestGate(); val t = g.begin()
        assertFalse(g.finish(t + 1)); assertTrue(g.finish(t))
    }
}
