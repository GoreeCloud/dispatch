package com.goreecloud.dispatch

enum class IntroStep(val heading: String, val description: String) {
    WELCOME("Welcome to Dispatch", "Choose which installed application opens a link or a selected document. You stay in control of each handoff."),
    LINKS("Your links, your choice", "Find compatible apps, select one, and open once. Dispatch Lens offers optional cleanup for supported tracking parameters; original links remain available."),
    FILES("Choose files safely", "Use the Android document picker. Only the selected file is passed to your chosen app with temporary read access."),
    PRIVACY("Local by default", "No account is needed for local routing. Remembered preferences and rules stay on this device. Settings contains support and this guide.");
    fun next(): IntroStep? = entries.getOrNull(ordinal + 1)
    fun previous(): IntroStep? = entries.getOrNull(ordinal - 1)
}

enum class GuideState {
    NEW, FINISHED, DISMISSED;
    val showAutomatically: Boolean get() = this == NEW
    companion object {
        fun decode(value: String?): GuideState = entries.firstOrNull { it.name == value } ?: NEW
    }
}
