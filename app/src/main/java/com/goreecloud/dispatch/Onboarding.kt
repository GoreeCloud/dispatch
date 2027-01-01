package com.goreecloud.dispatch

/** The four steps of the setup, in the words of the approved drawings. */
enum class IntroStep(val heading: String, val description: String) {
    WELCOME("Your links.\nYour apps.\nYour choice.", "Tap a link and Dispatch shows the apps that can open it. You pick the card."),
    LINKS("Let links come here first", "Android calls this “Browser app”. Choose Dispatch there, and web links come here. You can change it back at any time." +
        "\n\nFor files, Android asks when you open one. Pick Dispatch, then Always."),
    PRACTICE("Swipe, then tap", "This is a practice link. Swipe to bring another app to the front, then open it. Nothing real is opened here."),
    PRIVACY("It all stays on this phone", "No account and no internet access. Your choices are kept here, and only you can clear them.");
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
