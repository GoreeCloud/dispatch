package com.goreecloud.dispatch

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goreecloud.ui.material3.GoreeScreenshotMode

@Composable
fun SettingsPage(linksComeHere: Boolean, doors: HomeDoors, go: (Place) -> Unit) = MainPage {
    val app = DispatchApp.of(LocalContext.current)
    var problem by remember { mutableStateOf("") }
    val glass = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Heading("Settings", size = 34)
    Small("Opening", Modifier.padding(top = 11.dp, bottom = 5.dp))
    GoRow("Links come to Dispatch", if (linksComeHere) "Android asks Dispatch first" else "Android asks another app first", if (linksComeHere) "On" else "Off") {
        problem = if (doors.openDefaultApps()) "" else "Android's settings did not open. Look for “Default apps” there."
    }
    Notice(problem)
    GoRow("Profiles", DispatchProfile.entries.joinToString { it.title }) { go(Place.PROFILES) }
    Small("Look and privacy", Modifier.padding(top = 11.dp, bottom = 5.dp))
    GoRow("Appearance", app.appearance.choice.title()) { go(Place.LOOK) }
    HairLine()
    SwitchRow("Frosted glass", if (glass) "On menus and the bar below" else "Needs Android 12 or later", app.glass.isOn && glass, enabled = glass) { app.glass.choose(it) }
    GoRow("Screenshots", when (app.screenshots.choices.app) {
        GoreeScreenshotMode.Always -> "Always allowed"; GoreeScreenshotMode.UntilLeaving -> "Allowed until you leave"; GoreeScreenshotMode.Block -> "Blocked" }) { go(Place.SHOTS) }
    GoRow("AI", "Nothing here uses AI yet") { go(Place.AI) }
    Small("Support", Modifier.padding(top = 11.dp, bottom = 5.dp))
    GoRow("Setup guide and tips", "See them again", onClick = doors.guideAgain)
    GoRow("Report a bug", "You read it before it is sent") { go(Place.REPORT) }
    GoRow("About Dispatch", "Version, source code, licenses") { go(Place.ABOUT) }
}

/** The frame of the pages behind Settings. */
@Composable
private fun SubPage(title: String, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) = BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
    val screen = maxHeight
    Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = screen)
        .windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 24.dp, end = 24.dp, bottom = 20.dp)) {
        GlyphButton(Glyph.back, "Back to Settings", Modifier.offset(x = (-14).dp), LocalLook.current.ink, back)
        if (title.isNotEmpty()) Heading(title, Modifier.padding(top = 6.dp, bottom = 14.dp), 32)
        content()
    }
}

@Composable
private fun Plain(text: String, modifier: Modifier = Modifier, small: Boolean = false, align: TextAlign = TextAlign.Start) =
    Text(text, modifier, color = LocalLook.current.soft, style = if (small) words(14, 20) else words(16, 24), textAlign = align)

@Composable
fun ProfilesPage(kept: (DispatchProfile) -> Kept, profile: DispatchProfile, switch: (DispatchProfile) -> Boolean, seen: Int, cleared: () -> Unit, back: () -> Unit) {
    val counts = remember(seen) { val now = System.currentTimeMillis(); DispatchProfile.entries.associateWith { kept(it).count(now) } }
    var asking by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize()) {
        SubPage("Profiles", back) {
            Plain("Each profile keeps its own choices and rules. They are not separate accounts, so anyone using this phone can switch.", Modifier.padding(bottom = 18.dp))
            DispatchProfile.entries.forEach { PickRow(it.title, counts.getValue(it), it == profile) { problem = if (switch(it)) "" else "The profile could not be changed." } }
            Spacer(Modifier.weight(1f).heightIn(min = 20.dp))
            Notice(problem)
            QuietButton("Clear everything in ${profile.title}", Modifier.fillMaxWidth(), LocalLook.current.warn, true) { asking = true }
        }
        if (asking) {
            BackHandler { asking = false }
            Sheet("Clear ${profile.title}?", { asking = false }) {
                Title("Clear ${profile.title}?") { asking = false }
                Plain("All its choices and rules go. The other profiles, your apps and Android's settings stay as they are.", Modifier.padding(top = 4.dp, bottom = 20.dp))
                MainButton("Clear it") { problem = if (kept(profile).clear()) "" else "Not everything could be cleared."; asking = false; cleared() }
                QuietButton("Keep it", Modifier.fillMaxWidth()) { asking = false }
            }
        }
    }
}

private fun LookChoice.title() = when (this) { LookChoice.PHONE -> "Same as the phone"; LookChoice.LIGHT -> "Always light"; LookChoice.DARK -> "Always dark" }

@Composable
fun AppearancePage(back: () -> Unit) = SubPage("Appearance", back) {
    val appearance = DispatchApp.of(LocalContext.current).appearance
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 26.dp).clearAndSetSemantics { }, Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)) {
        listOf(LightLook, DarkLook).forEach { look ->
            Box(Modifier.size(118.dp, 170.dp).background(look.ground, RoundedCornerShape(28.dp)).border(2.dp, look.line, RoundedCornerShape(28.dp)), Alignment.Center) {
                Box(Modifier.size(60.dp, 78.dp).background(look.front, RoundedCornerShape(20.dp)), Alignment.Center) { Icon(Glyph.link, null, Modifier.size(44.dp), tint = look.onFront) }
            }
        }
    }
    LookChoice.entries.forEach { PickRow(it.title(), if (it == LookChoice.PHONE) "Changes with it, day and night" else "", it == appearance.choice) { appearance.choose(it) } }
}

@Composable
fun ScreenshotsPage(back: () -> Unit) = SubPage("Screenshots", back) {
    val shots = DispatchApp.of(LocalContext.current).screenshots
    val now = shots.choices
    Plain("You decide whether Dispatch can be captured. This also covers screen recording and sharing your screen.", Modifier.padding(bottom = 18.dp))
    PickRow("Always allow", "", now.app == GoreeScreenshotMode.Always) { shots.choose(GoreeScreenshotMode.Always) }
    PickRow("Allow until I leave Dispatch", "Blocked again next time", now.app == GoreeScreenshotMode.UntilLeaving) { shots.choose(GoreeScreenshotMode.UntilLeaving) }
    PickRow("Block", "Captures show an empty screen", now.app == GoreeScreenshotMode.Block) { shots.choose(GoreeScreenshotMode.Block) }
    if (now.app == GoreeScreenshotMode.Always && shots.canHideFromRecents) {
        HairLine()
        SwitchRow("Hide the picture in recent apps", "Android shows the last screen there", now.hideFromRecents) { shots.hideFromRecents(it) }
    }
    Plain("Links can show private things, such as a search or an order number.", Modifier.padding(top = 20.dp), small = true)
}

@Composable
fun AiPage(back: () -> Unit) = SubPage("AI", back) {
    SmallHand(Glyph.spark, 72.dp, shuffling = false, filled = false, Modifier.padding(top = 40.dp))
    Heading("Dispatch does not use AI", Modifier.fillMaxWidth().padding(top = 20.dp), align = TextAlign.Center)
    Plain("There is nothing to connect. If that ever changes, it stays off until you connect your own GoreeCloud AI server or OpenRouter key here.",
        Modifier.fillMaxWidth().padding(top = 10.dp), align = TextAlign.Center)
}

@Composable
fun ReportPage(doors: HomeDoors, back: () -> Unit) {
    var what by rememberSaveable { mutableStateOf("") }
    var happened by rememberSaveable { mutableStateOf("") }
    var steps by rememberSaveable { mutableStateOf("") }
    var expected by rememberSaveable { mutableStateOf("") }
    var version by rememberSaveable { mutableStateOf(true) }
    var more by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf("") }
    val look = LocalLook.current
    val draft = BugDraft(what, happened, steps, expected, includeVersion = version)
    val text = draft.render(doors.version)
    if (reading && text != null) {
        BackHandler { reading = false }
        SubPage("Read it first", { reading = false }) {
            Plain("This is all that is shared. You choose where it goes on the next screen.", Modifier.padding(bottom = 16.dp))
            SelectionContainer { Text(text, Modifier.fillMaxWidth().background(look.tint, RoundedCornerShape(24.dp)).padding(18.dp), color = look.ink, style = words(16, 23)) }
            Spacer(Modifier.weight(1f).heightIn(min = 20.dp))
            Notice(problem)
            MainButton("Share it") { problem = if (doors.share(text)) "" else "No app can share this." }
            QuietButton("Change it", Modifier.fillMaxWidth()) { reading = false }
        }
        return
    }
    SubPage("Report a bug", back) {
        Field("What went wrong", what, 120, 1) { what = it }
        Field("What happened", happened, 2000, 3) { happened = it }
        HairLine()
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { more = !more }.semantics { stateDescription = if (more) "Open" else "Closed" }.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Add steps and what you expected", Modifier.weight(1f), color = look.ink, style = words(16, 22, FontWeight.SemiBold))
            Icon(Glyph.down, null, Modifier.size(22.dp).rotate(if (more) 180f else 0f), tint = look.soft)
        }
        AnimatedVisibility(more) { Column(Modifier.padding(top = 8.dp)) {
            Field("Steps to see it again", steps, 2000, 3) { steps = it }
            Field("What you expected", expected, 2000, 2) { expected = it }
        } }
        HairLine()
        SwitchRow("Add the version of Dispatch", doors.version, version, Modifier.padding(vertical = 4.dp)) { version = it }
        Plain("Nothing else is added: no links, files or phone details. Reports on GitHub are public, so leave out private things.", Modifier.padding(top = 4.dp, bottom = 12.dp), small = true)
        // GoreeCloud Support is the one address for security problems, in every product.
        GoRow("Report a security problem", "Private, to GoreeCloud Support. Needs a GitHub account") {
            WebLink.parse("https://github.com/GoreeCloud/support/security/advisories/new")?.let(doors.openLink)
        }
        Spacer(Modifier.weight(1f).heightIn(min = 20.dp))
        MainButton("Read it before sharing", enabled = text != null) { reading = true }
        QuietButton("Discard", Modifier.fillMaxWidth(), look.warn, true) { what = ""; happened = ""; steps = ""; expected = ""; back() }
    }
}

@Composable
private fun Field(name: String, value: String, most: Int, lines: Int, change: (String) -> Unit) = Column(Modifier.padding(bottom = 14.dp)) {
    Row(Modifier.padding(bottom = 6.dp).clearAndSetSemantics { }) {
        Text(name, Modifier.weight(1f), color = LocalLook.current.soft, style = words(14, 20, FontWeight.Bold))
        Text("${value.length} of $most", color = LocalLook.current.soft, style = words(14, 20))
    }
    Typed(value, { change(it.take(most)) }, name, Modifier.fillMaxWidth(), lines = lines)
}

@Composable
fun AboutPage(doors: HomeDoors, back: () -> Unit) = SubPage("", back) {
    val look = LocalLook.current
    val source = "https://github.com/GoreeCloud/dispatch"
    fun open(link: String) { WebLink.parse(link)?.let(doors.openLink) }
    androidx.compose.foundation.Image(painterResource(R.drawable.widget_icon), null, Modifier.align(Alignment.CenterHorizontally).size(132.dp))
    Heading("Dispatch", Modifier.fillMaxWidth().padding(top = 14.dp), 32, TextAlign.Center)
    Plain("Your links. Your apps. Your choice.", Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 26.dp), align = TextAlign.Center)
    Fact("Version", doors.version)
    Fact("Status", "Development preview")
    Fact("Internet access", "None")
    GoRow("Source code", "") { open(source) }
    GoRow("Changes", "") { open("$source/blob/development/android-foundation/docs/CHANGELOGS.md") }
    GoRow("Known problems", "") { open("$source/issues") }
    GoRow("Licenses", "") { open("$source/blob/development/android-foundation/NOTICE.md") }
    Spacer(Modifier.weight(1f).heightIn(min = 20.dp))
    Plain("Made for the GoreeCloud family. Free software under Apache-2.0.", Modifier.fillMaxWidth(), small = true, align = TextAlign.Center)
}

@Composable
private fun Fact(name: String, value: String) = Column(Modifier.semantics(mergeDescendants = true) { }) {
    HairLine()
    Row(Modifier.fillMaxWidth().heightIn(min = 55.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = LocalLook.current.ink, style = words(17, 23, FontWeight.SemiBold))
        Text(value, color = LocalLook.current.soft, style = words(16, 22))
    }
}
