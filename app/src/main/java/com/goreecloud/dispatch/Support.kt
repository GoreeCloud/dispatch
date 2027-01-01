package com.goreecloud.dispatch

/** Local report draft: no automatic diagnostics, identifiers, URLs, or attachments. */
data class BugDraft(val summary: String = "", val description: String = "", val steps: String = "",
                    val expected: String = "", val actual: String = "", val includeVersion: Boolean = false) {
    fun valid(): Boolean = summary.isNotBlank() && summary.length <= 120 &&
        description.isNotBlank() && description.length <= 2000 &&
        listOf(steps, expected, actual).all { it.length <= 2000 }
    fun render(version: String): String? {
        if (!valid()) return null
        val sections = listOf("Summary" to summary, "Description" to description, "Reproduction steps" to steps,
            "Expected behavior" to expected, "Actual behavior" to actual)
        return buildString {
            append("GoreeCloud Dispatch — bug report")
            if (includeVersion) append("\nVersion: ").append(version.take(80))
            sections.filter { it.second.isNotBlank() }.forEach { (label, value) -> append("\n\n").append(label).append("\n").append(value.trim()) }
        }
    }
}
