package com.goreecloud.dispatch

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizeTest {
    @Test fun wideRow() { assertEquals(WidgetSize.WIDE, WidgetSize.of(340, 84)) }
    @Test fun wideAndHigh() { assertEquals(WidgetSize.WIDE, WidgetSize.of(340, 180)) }
    @Test fun square() { assertEquals(WidgetSize.SMALL, WidgetSize.of(163, 163)) }
    @Test fun narrowRow() { assertEquals(WidgetSize.BUTTON, WidgetSize.of(163, 84)) }
    @Test fun edges() {
        assertEquals(WidgetSize.WIDE, WidgetSize.of(WidgetSize.WIDE_AT, 60))
        assertEquals(WidgetSize.SMALL, WidgetSize.of(WidgetSize.WIDE_AT - 1, WidgetSize.SMALL_AT))
        assertEquals(WidgetSize.BUTTON, WidgetSize.of(WidgetSize.WIDE_AT - 1, WidgetSize.SMALL_AT - 1))
    }
}
