package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class SupportTest {
    private val valid = BugDraft("Synthetic problem", "Synthetic description")
    @Test fun requiredFields() {
        assertNull(BugDraft().render("1"))
        assertNull(valid.copy(summary=" ").render("1"))
        assertNull(valid.copy(description=" ").render("1"))
    }
    @Test fun reportContainsReviewedFields() {
        val r=valid.copy(steps="Step one", expected="Expected", actual="Actual").render("1")!!
        listOf("Synthetic problem","Synthetic description","Step one","Expected","Actual").forEach { assertTrue(r.contains(it)) }
    }
    @Test fun versionExcludedByDefault() { assertFalse(valid.render("syntheticVersion")!!.contains("syntheticVersion")) }
    @Test fun explicitVersionOptIn() { assertTrue(valid.copy(includeVersion=true).render("syntheticVersion")!!.contains("Version: syntheticVersion")) }
    @Test fun bounds() {
        assertFalse(valid.copy(summary="x".repeat(121)).valid())
        assertFalse(valid.copy(description="x".repeat(2001)).valid())
        assertFalse(valid.copy(steps="x".repeat(2001)).valid())
        assertFalse(valid.copy(expected="x".repeat(2001)).valid())
        assertFalse(valid.copy(actual="x".repeat(2001)).valid())
    }
    @Test fun boundaryAccepted() { assertTrue(valid.copy(summary="x".repeat(120),description="x".repeat(2000)).valid()) }
}
