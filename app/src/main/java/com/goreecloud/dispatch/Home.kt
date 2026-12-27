package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goreecloud.ui.material3.GoreeBehindGlass
import com.goreecloud.ui.material3.GoreeGlassDensity
import com.goreecloud.ui.material3.GoreeGlassSurface
import java.time.ZoneId

/** What the home screen asks of Android and of the other screens. */
class HomeDoors(
    val openLink: (WebLink) -> Unit, val copiedLink: () -> WebLink?, val openFile: () -> Unit, val openDefaultApps: () -> Boolean,
    val share: (String) -> Boolean, val guideAgain: () -> Unit, val version: String)

enum class Place {
    CHOICES, SETTINGS, PROFILES, LOOK, SHOTS, AI, REPORT, ABOUT;
    val main get() = this == CHOICES || this == SETTINGS
}

/** What is remembered in one profile, read again when [seen] changes. */
class Kept(val links: PreferenceStore, val kinds: MimePreferenceStore, val rules: RuleStore) {
    fun count(now: Long) = Choices.count(links.all(now).size + kinds.all(now).size, rules.read().size)
    fun clear(): Boolean = listOf(links.clear(), kinds.clear(), rules.clear()).all { it }
}

@Composable
fun Home(finder: AppFinder, kept: (DispatchProfile) -> Kept, profile: DispatchProfile, switch: (DispatchProfile) -> Boolean, linksComeHere: Boolean,
         checkingFile: Boolean, fileProblem: String, seen: Int, doors: HomeDoors) {
    var place by rememberSaveable { mutableStateOf(Place.CHOICES) }
    var changed by remember { mutableIntStateOf(0) }
    var opened by remember(profile) { mutableStateOf<Choice?>(null) }
    var ruling by remember(profile) { mutableStateOf<Rule?>(null) }
    var newRule by rememberSaveable(profile) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val store = remember(profile) { kept(profile) }
    val look = LocalLook.current
    BarSymbols(overShade = false)
    if (newRule || ruling != null) {
        RulePage(ruling, profile, store, finder) { newRule = false; ruling = null; changed++ }
        return
    }
    BackHandler(place != Place.CHOICES) { place = if (place.main) Place.CHOICES else Place.SETTINGS }
    Box(Modifier.fillMaxSize().background(look.ground)) {
        GoreeBehindGlass(Modifier.fillMaxSize()) {
            AnimatedContent(place, Modifier.fillMaxSize().background(look.ground), label = "place", transitionSpec = {
                val way = if (targetState > initialState) 1 else -1
                (slideInHorizontally { way * it / 8 } + fadeIn()) togetherWith fadeOut()
            }) { shown ->
                when (shown) {
                    Place.CHOICES -> ChoicesPage(finder, store, profile, seen + changed, checkingFile, fileProblem, doors, { menu = true }) {
                        if (it is Choice.Page) ruling = it.rule else opened = it
                    }
                    Place.SETTINGS -> SettingsPage(linksComeHere, doors) { place = it }
                    Place.PROFILES -> ProfilesPage(kept, profile, switch, seen + changed, { changed++ }) { place = Place.SETTINGS }
                    Place.LOOK -> AppearancePage { place = Place.SETTINGS }
                    Place.SHOTS -> ScreenshotsPage { place = Place.SETTINGS }
                    Place.AI -> AiPage { place = Place.SETTINGS }
                    Place.REPORT -> ReportPage(doors) { place = Place.SETTINGS }
                    Place.ABOUT -> AboutPage(doors) { place = Place.SETTINGS }
                }
            }
        }
        if (place.main) Row(Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, end = 24.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            GoreeGlassSurface(shape = RoundedCornerShape(32.dp), density = GoreeGlassDensity.Bar, shadowElevation = 8.dp) {
                Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BarPlace("Choices", Glyph.cards, place == Place.CHOICES) { place = Place.CHOICES }
                    BarPlace("Settings", Glyph.gear, place == Place.SETTINGS) { place = Place.SETTINGS }
                }
            }
            Spacer(Modifier.weight(1f))
            if (place == Place.CHOICES) Box(Modifier.size(64.dp).shadow(8.dp, RoundedCornerShape(24.dp)).background(look.left)
                .clickable(role = Role.Button) { newRule = true }.semantics { contentDescription = "New rule" }, Alignment.Center) {
                Icon(Glyph.plus, null, Modifier.size(28.dp), tint = Color(0xFF2B160C))
            }
        }
        if (menu) ProfileMenu(profile, { menu = false }) { switch(it); menu = false }
        opened?.let { choice -> ChoiceSheet(choice, finder, store) { opened = null; changed++ } }
    }
}

@Composable
private fun BarPlace(name: String, glyph: ImageVector, on: Boolean, go: () -> Unit) {
    val look = LocalLook.current
    val ground by animateColorAsState(if (on) look.button else look.button.copy(alpha = 0f), label = "place")
    val ink = if (on) look.onButton else look.ink
    Row(Modifier.clip(RoundedCornerShape(26.dp)).background(ground).selectable(on, role = Role.Tab, onClick = go).heightIn(min = 52.dp).padding(horizontal = 17.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(glyph, null, Modifier.size(24.dp), tint = ink)
        Text(name, color = ink, style = words(15, 20, FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun BoxScope.ProfileMenu(now: DispatchProfile, close: () -> Unit, choose: (DispatchProfile) -> Unit) {
    val look = LocalLook.current
    BackHandler(onBack = close)
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close the menu", onClick = close))
    Box(Modifier.align(Alignment.TopCenter).widthIn(max = 640.dp).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(end = 16.dp, top = 58.dp), Alignment.TopEnd) {
        GoreeGlassSurface(Modifier.width(IntrinsicSize.Max), RoundedCornerShape(28.dp), shadowElevation = 10.dp) {
            Column(Modifier.padding(8.dp)) {
                DispatchProfile.entries.forEach { profile ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).selectable(profile == now, role = Role.RadioButton) { choose(profile) }
                        .heightIn(min = 52.dp).padding(start = 16.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(profile.title, Modifier.weight(1f).padding(end = 28.dp), color = look.ink, style = words(17, 23, FontWeight.SemiBold), maxLines = 1)
                        Box(Modifier.size(24.dp)) { if (profile == now) Icon(Glyph.done, null, tint = look.accent) }
                    }
                }
            }
        }
    }
}

/** The frame of the two main pages. The bar floats over the end of them. */
@Composable
fun MainPage(content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
    Column(Modifier.widthIn(max = 640.dp).fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 112.dp), content = content)
}

@Composable
private fun ChoicesPage(finder: AppFinder, store: Kept, profile: DispatchProfile, seen: Int, checkingFile: Boolean, fileProblem: String, doors: HomeDoors,
                        menu: () -> Unit, open: (Choice) -> Unit) = MainPage {
    val look = LocalLook.current
    val now = remember(seen, store) { System.currentTimeMillis() }
    val sites = remember(seen, store) { Choices.sites(store.links.all(now), store.rules.read()) }
    val kinds = remember(seen, store) { store.kinds.all(now).map { Choice.Kind(it) } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Heading("Your choices", Modifier.weight(1f), 34)
        Row(Modifier.clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Switch profile", onClick = menu).heightIn(min = 48.dp).padding(start = 12.dp),
            Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Text(profile.title, Modifier.semantics { contentDescription = "Profile: ${profile.title}" }, color = look.accent, style = words(15, 20, FontWeight.Bold))
            Icon(Glyph.down, null, Modifier.size(20.dp), tint = look.accent)
        }
    }
    TryALink(doors)
    if (sites.isNotEmpty()) {
        Small("Sites", Modifier.padding(top = 22.dp, bottom = 8.dp))
        sites.forEach { ChoiceRow(it, finder, now) { open(it) } }
    }
    Row(Modifier.fillMaxWidth().padding(top = if (sites.isEmpty() && kinds.isEmpty()) 10.dp else 6.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (kinds.isNotEmpty()) Small("Files", Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
        QuietButton(if (checkingFile) "Checking the file" else "Open a file", Modifier.offset(x = 12.dp), look.accent, true) { if (!checkingFile) doors.openFile() }
    }
    if (fileProblem.isNotEmpty()) Notice(fileProblem)
    kinds.forEach { ChoiceRow(it, finder, now) { open(it) } }
    if (sites.isEmpty() && kinds.isEmpty()) {
        SmallHand(Glyph.link, 76.dp, shuffling = false, filled = true, Modifier.padding(top = 26.dp))
        Heading("Nothing here for ${profile.title}", Modifier.fillMaxWidth().padding(top = 18.dp), align = TextAlign.Center)
        Text("Open a link and put an app first, or make a rule with the plus button.", Modifier.fillMaxWidth().padding(top = 8.dp, start = 16.dp, end = 16.dp),
            color = look.soft, style = words(16, 23), textAlign = TextAlign.Center)
    }
}

@Composable
private fun TryALink(doors: HomeDoors) {
    val look = LocalLook.current
    var typed by rememberSaveable { mutableStateOf("") }
    var problem by remember { mutableStateOf("") }
    fun show() {
        val text = typed.trim()
        val link = WebLink.parse(text) ?: WebLink.parse("https://$text")
        if (link == null) problem = "That is not a web link." else { problem = ""; doors.openLink(link) }
    }
    Typed(typed, { typed = it.take(8192); problem = "" }, "Web link", Modifier.fillMaxWidth().padding(top = 16.dp), "Try a link",
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go, autoCorrectEnabled = false), actions = KeyboardActions(onGo = { show() })) {
        Row(Modifier.clip(CircleShape).background(look.left).clickable(role = Role.Button) {
            if (typed.isNotBlank()) show() else {
                val link = doors.copiedLink()
                if (link == null) problem = "No link was copied." else { problem = ""; doors.openLink(link) }
            }
        }.heightIn(min = 46.dp).padding(horizontal = 18.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            if (typed.isBlank()) Icon(Glyph.paste, null, Modifier.size(20.dp), tint = Color(0xFF2B160C))
            Text(if (typed.isBlank()) "Paste" else "Show apps", color = Color(0xFF2B160C), style = words(15, 20, FontWeight.Bold), maxLines = 1)
        }
    }
    Notice(problem)
}

@Composable
private fun ChoiceRow(choice: Choice, finder: AppFinder, now: Long, open: () -> Unit) {
    val look = LocalLook.current
    val label = remember(choice.targetId) { finder.label(choice.targetId) }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = open)) {
        HairLine()
        Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(vertical = 11.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            AppIcon(choice.targetId, 46.dp)
            Column(Modifier.weight(1f)) {
                Text(Choices.title(choice), color = look.ink, style = words(17, 23, FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(Choices.note(choice, label, now, ZoneId.systemDefault()), color = look.soft, style = words(14, 20))
            }
            Icon(Glyph.go, null, Modifier.size(20.dp), tint = look.soft)
        }
    }
}

/** One remembered app: change it, change for how long, or forget it. */
@Composable
private fun ChoiceSheet(choice: Choice, finder: AppFinder, store: Kept, close: () -> Unit) {
    val now = remember(choice) { System.currentTimeMillis() }
    val zone = ZoneId.systemDefault()
    val look = LocalLook.current
    val ends = when (choice) { is Choice.Site -> choice.saved.expiresAt; is Choice.Kind -> choice.saved.expiresAt; is Choice.Page -> null }
    val apps = remember(choice) { when (choice) { is Choice.Site -> finder.forSite(choice.saved.host); is Choice.Kind -> finder.forKind(choice.saved.mime); is Choice.Page -> emptyList() } }
    var target by remember(choice) { mutableStateOf(choice.targetId) }
    var picking by remember(choice) { mutableStateOf(false) }
    // 0 keeps the end it already has.
    var hours by remember(choice) { mutableIntStateOf(if (ends == null) -1 else 0) }
    var problem by remember(choice) { mutableStateOf("") }
    val hour = 3_600_000L
    BackHandler { if (picking) picking = false else close() }
    fun save() {
        val at = System.currentTimeMillis()
        val until = when (hours) { -1 -> null; 0 -> ends; else -> PreferenceCodec.expiry(at, hours * hour) }
        val done = when (choice) {
            is Choice.Site -> PreferenceCodec.create(choice.saved.host, target, until)?.let { store.links.save(it, at) }
            is Choice.Kind -> MimePreferences.create(choice.saved.mime, target, until)?.let { store.kinds.save(it, at) }
            is Choice.Page -> null
        } == true
        if (done) close() else problem = "That could not be saved."
    }
    Sheet(Choices.title(choice), close) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (picking) GlyphButton(Glyph.back, "Back to this choice", Modifier.offset(x = (-14).dp), look.ink) { picking = false }
            Heading(Choices.title(choice), Modifier.weight(1f))
            GlyphButton(Glyph.close, "Close without saving", Modifier.offset(x = 12.dp), onClick = close)
        }
        if (picking) {
            Spacer(Modifier.height(8.dp))
            apps.forEach { app -> AppRow(app, "Can open this", app.id == target) { target = app.id; picking = false } }
            return@Sheet
        }
        val label = apps.firstOrNull { it.id == target }?.label ?: finder.label(target)
        Row(Modifier.fillMaxWidth().clickable(enabled = apps.isNotEmpty(), role = Role.Button) { picking = true }.heightIn(min = 84.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            AppIcon(target, 60.dp)
            Column(Modifier.weight(1f)) {
                Text(if (label == null) "Its app is no longer here" else "$label comes first", color = look.ink, style = words(19, 25, FontWeight.Bold))
                if (apps.isNotEmpty()) Text("Pick another app", color = look.accent, style = words(15, 20, FontWeight.SemiBold))
            }
        }
        Small("For how long", Modifier.padding(top = 8.dp, bottom = 4.dp))
        if (ends != null) PickRow("As it is now", Choices.moment(ends, now, zone).replaceFirstChar { it.uppercase() }, hours == 0) { hours = 0 }
        PickRow("Until I change it", "", hours == -1) { hours = -1 }
        PickRow("One day", Choices.moment(now + 24 * hour, now, zone).replaceFirstChar { it.uppercase() }, hours == 24) { hours = 24 }
        PickRow("One hour", Choices.moment(now + hour, now, zone).replaceFirstChar { it.uppercase() }, hours == 1) { hours = 1 }
        Notice(problem)
        MainButton("Save", Modifier.padding(top = 14.dp), enabled = label != null) { save() }
        QuietButton("Forget this choice", Modifier.fillMaxWidth(), look.warn, true) {
            val done = when (choice) { is Choice.Site -> store.links.forget(choice.saved.host); is Choice.Kind -> store.kinds.forget(choice.saved.mime); is Choice.Page -> false }
            if (done) close() else problem = "That could not be removed."
        }
    }
}
