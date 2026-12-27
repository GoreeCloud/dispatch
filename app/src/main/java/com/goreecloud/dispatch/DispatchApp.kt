package com.goreecloud.dispatch

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.goreecloud.ui.material3.GoreeFrostedGlassChoice
import com.goreecloud.ui.material3.GoreeScreenshots

/** What every screen of Dispatch shares. Kept on this phone only. */
class DispatchApp : Application() {
    lateinit var screenshots: GoreeScreenshots private set
    lateinit var glass: GoreeFrostedGlassChoice private set
    lateinit var appearance: Appearance private set

    override fun onCreate() {
        super.onCreate()
        screenshots = GoreeScreenshots.install(this, startsBlocked = false)
        glass = GoreeFrostedGlassChoice.load(this, startsOn = true)
        appearance = Appearance(getSharedPreferences("dispatch_appearance_v1", MODE_PRIVATE))
    }

    companion object { fun of(context: Context) = context.applicationContext as DispatchApp }
}

enum class LookChoice {
    PHONE, LIGHT, DARK;
    fun dark(phone: Boolean) = if (this == PHONE) phone else this == DARK
    companion object { fun decode(value: Any?): LookChoice = entries.firstOrNull { it.name == value } ?: PHONE }
}

@Stable
class Appearance(private val prefs: SharedPreferences) {
    var choice by mutableStateOf(LookChoice.decode(prefs.all["look"]))
        private set
    fun choose(next: LookChoice) { choice = next; prefs.edit().putString("look", next.name).apply() }
}

/** The setup and the tips: whether the person has seen them. */
class Guide(context: Context) {
    private val prefs = context.getSharedPreferences("dispatch_guidance_v1", Context.MODE_PRIVATE)
    val setupDue: Boolean get() = GuideState.decode(prefs.all["state"] as? String).showAutomatically
    val tipsDue: Boolean get() = prefs.all["tips_seen"] != true
    fun finishSetup(state: GuideState): Boolean = prefs.edit().putString("state", state.name).commit()
    fun finishTips() { prefs.edit().putBoolean("tips_seen", true).apply() }
    fun tipsAgain() { prefs.edit().remove("tips_seen").apply() }
}
