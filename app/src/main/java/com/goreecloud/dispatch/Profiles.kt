package com.goreecloud.dispatch

/** Local routing contexts, not authenticated users or Android work profiles. */
enum class DispatchProfile(val key: String, val title: String) {
    PERSONAL("personal", "Personal"),
    FAMILY("family", "Family"),
    LEARNING("learning", "Learning"),
    DEVELOPMENT("development", "Development");

    // Retain the original files for Personal; no migration or copying.
    val preferenceFile: String get() = if (this == PERSONAL) "routing_preferences_v1" else "routing_preferences_v1_$key"
    val ruleFile: String get() = if (this == PERSONAL) "studio_rules_v1" else "studio_rules_v1_$key"

    val mimePreferenceFile: String get() = "mime_preferences_v1_$key"

    companion object {
        fun decode(value: String?): DispatchProfile = entries.firstOrNull { it.key == value } ?: PERSONAL
    }
}
