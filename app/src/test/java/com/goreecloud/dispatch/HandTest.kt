package com.goreecloud.dispatch
import org.junit.Assert.*
import org.junit.Test

class HandTest {
    @Test fun firstCardLiesInFront() { assertEquals(0f, Hand.distance(0, 0f, 4), 0f); assertEquals(1f, Hand.pose(0f, 1f).front, 0f) }
    @Test fun roundHandHasACardOnBothSides() {
        assertEquals(1f, Hand.distance(1, 0f, 4), 0f); assertEquals(-1f, Hand.distance(3, 0f, 4), 0f)
        assertEquals(1f, Hand.distance(1, 0f, 3), 0f); assertEquals(-1f, Hand.distance(2, 0f, 3), 0f)
    }
    @Test fun twoCardsHaveAnEnd() {
        assertEquals(1f, Hand.distance(1, 0f, 2), 0f); assertEquals(-1f, Hand.distance(0, 1f, 2), 0f)
        assertEquals(1f, Hand.rest(1.2f, 1f, 2f, 2), 0f); assertEquals(0f, Hand.rest(-0.2f, 0f, -2f, 2), 0f)
    }
    @Test fun oneCardStays() { assertEquals(0f, Hand.rest(0.9f, 0f, 3f, 1), 0f); assertEquals(0, Hand.front(0.4f, 1)) }
    @Test fun noCards() { assertEquals(-1, Hand.front(0f, 0)) }
    @Test fun roundHandNeverRunsOut() {
        for (count in 3..9) for (step in -30..30) assertEquals(step.mod(count), Hand.front(step.toFloat(), count))
    }
    @Test fun everyCardIsInExactlyOnePlace() {
        for (count in 3..9) for (turn in 0 until count) {
            val places = (0 until count).map { Hand.distance(it, turn.toFloat(), count) }
            assertEquals(count, places.distinct().size); assertEquals(1, places.count { it == 0f })
        }
    }
    @Test fun aFlickMovesOneCard() { assertEquals(1f, Hand.rest(0.1f, 0f, 9f, 5), 0f); assertEquals(-1f, Hand.rest(-0.1f, 0f, -9f, 5), 0f) }
    @Test fun distanceWinsOverAWrongSpeed() {
        assertEquals(1f, Hand.rest(1.2f, 0f, -9f, 2), 0f); assertEquals(0f, Hand.rest(-0.2f, 1f, 9f, 2), 0f)
        assertEquals(1f, Hand.rest(0.8f, 0f, -9f, 5), 0f); assertEquals(-1f, Hand.rest(-0.8f, 0f, 9f, 5), 0f)
    }
    @Test fun aSmallDragComesBack() { assertEquals(2f, Hand.rest(2.2f, 2f, 0f, 5), 0f); assertEquals(3f, Hand.rest(2.4f, 2f, 0f, 5), 0f) }
    @Test fun shortestWay() { assertEquals(-1f, Hand.towards(3, 0f, 4), 0f); assertEquals(4f, Hand.towards(0, 3f, 4), 0f) }
    @Test fun closedStackHasNoSpread() { val p = Hand.pose(1f, 0f); assertEquals(0f, p.x, 0f); assertEquals(0f, p.degrees, 0f) }
    @Test fun sidesMirror() {
        val l = Hand.pose(-1f, 1f); val r = Hand.pose(1f, 1f)
        assertEquals(-l.x, r.x, 0f); assertEquals(l.y, r.y, 0f); assertEquals(-l.degrees, r.degrees, 0f); assertEquals(0f, r.front, 0f)
    }
}
