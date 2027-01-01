package com.goreecloud.dispatch

import org.junit.Assert.*
import org.junit.Test

class ProfilesTest {
    @Test fun personalRetainsLegacyStores() {
        assertEquals("routing_preferences_v1", DispatchProfile.PERSONAL.preferenceFile)
        assertEquals("studio_rules_v1", DispatchProfile.PERSONAL.ruleFile)
    }
    @Test fun allNamespacesAreDistinct() {
        val names = DispatchProfile.entries.flatMap { listOf(it.preferenceFile, it.ruleFile) }
        assertEquals(8, names.toSet().size)
    }
    @Test fun selectionRoundTrips() {
        DispatchProfile.entries.forEach { assertEquals(it, DispatchProfile.decode(it.key)) }
    }
    @Test fun unknownSelectionUsesPersonal() {
        listOf(null, "", "FAMILY", "../family", "unknown").forEach { assertEquals(DispatchProfile.PERSONAL, DispatchProfile.decode(it)) }
    }
    @Test fun supportedContexts() {
        assertEquals(listOf("Personal", "Family", "Learning", "Development"), DispatchProfile.entries.map { it.title })
    }
}
