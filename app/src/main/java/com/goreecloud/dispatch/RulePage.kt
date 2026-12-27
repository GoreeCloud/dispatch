package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.UUID

private enum class Asking { NOTHING, SITE, PAGE, APP, DELETE }

/** A rule as one sentence. Its three parts are the controls. [old] is null for a new rule. */
@Composable
fun RulePage(old: Rule?, profile: DispatchProfile, store: Kept, finder: AppFinder, close: () -> Unit) {
    val look = LocalLook.current
    val id = rememberSaveable(old?.id) { old?.id ?: UUID.randomUUID().toString() }
    var host by rememberSaveable(id) { mutableStateOf(old?.host.orEmpty()) }
    var path by rememberSaveable(id) { mutableStateOf(old?.pathPrefix ?: "/") }
    var target by rememberSaveable(id) { mutableStateOf(old?.targetId.orEmpty()) }
    var strong by rememberSaveable(id) { mutableStateOf(Choices.strong(old?.priority ?: Choices.PLAIN)) }
    var enabled by rememberSaveable(id) { mutableStateOf(old?.enabled ?: true) }
    var asking by rememberSaveable(id) { mutableStateOf(Asking.NOTHING) }
    var problem by remember { mutableStateOf("") }
    val apps = remember(host, path) { if (host.isEmpty()) emptyList() else finder.forSite(host, path) }
    val label = apps.firstOrNull { it.id == target }?.label ?: target.takeIf { it.isNotEmpty() }?.let(finder::label)
    // A number that already means the same stays as it is.
    val priority = if (old != null && Choices.strong(old.priority) == strong) old.priority else if (strong) Choices.STRONG else Choices.PLAIN
    val draft = if (label == null) null else Studio.create(id, host, path, target, priority, enabled)
    val others = remember(id) { store.rules.read().filterNot { it.id == id } }
    BackHandler { if (asking != Asking.NOTHING) asking = Asking.NOTHING else close() }
    Box(Modifier.fillMaxSize().background(look.ground), Alignment.TopCenter) {
        BoxWithConstraints(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            val screen = maxHeight
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = screen).windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 24.dp, bottom = 20.dp)) {
                GlyphButton(Glyph.close, "Close without saving", Modifier.offset(x = (-14).dp), look.ink, close)
                Small(if (old == null) "New rule in ${profile.title}" else "A rule in ${profile.title}", Modifier.padding(top = 6.dp, bottom = 16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Words("When a link is from")
                    Chip(host.ifEmpty { "a site" }, "Site", Color(0xFFFFC48C)) { asking = Asking.SITE }
                    Words("and the page starts with")
                    Chip(if (path == "/") "anything" else path, "Start of the page", Color(0xFFFFC48C)) { asking = Asking.PAGE }
                    Words("put")
                    Chip(label ?: if (target.isEmpty()) "an app" else "a missing app", "App", Color(0xFFA9E3D8), target) { if (host.isEmpty()) asking = Asking.SITE else asking = Asking.APP }
                    Words("first.")
                }
                if (draft != null) {
                    Small("What it would do", Modifier.padding(top = 26.dp, bottom = 4.dp))
                    if (!enabled) Text("Nothing, while it is off.", Modifier.padding(vertical = 12.dp), color = look.soft, style = words(16, 22))
                    else Choices.effects(draft, others, apps).forEach { effect ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 13.dp).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            Icon(if (effect.changes) Glyph.done else Glyph.none, null, Modifier.size(24.dp), tint = if (effect.changes) look.accent else look.soft)
                            Text(effect.path, Modifier.weight(1f), color = look.ink, style = words(16, 22), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(effect.text, color = if (effect.changes) look.ink else look.soft, style = words(15, 20, if (effect.changes) FontWeight.Bold else FontWeight.Normal))
                        }
                        HairLine()
                    }
                }
                Spacer(Modifier.height(14.dp))
                SwitchRow("Wins over other rules", "Used when two rules fit the same link", strong) { strong = it }
                if (old != null) SwitchRow("This rule is on", "Turn it off to keep it for later", enabled, Modifier.padding(top = 6.dp)) { enabled = it }
                Spacer(Modifier.weight(1f).heightIn(min = 20.dp))
                Notice(problem)
                MainButton("Save rule", Modifier.padding(top = 8.dp), enabled = draft != null) {
                    if (draft != null && store.rules.save(draft)) close()
                    else problem = if (others.size >= Studio.LIMIT) "There is room for ${Studio.LIMIT} rules. Delete one first." else "That could not be saved."
                }
                if (old != null) QuietButton("Delete this rule", Modifier.fillMaxWidth(), look.warn, true) { asking = Asking.DELETE }
            }
        }
        when (asking) {
            Asking.SITE -> Question("Which site?", "The name of the site, such as example.org. It counts for exactly this name.", host, "example.org",
                { value -> hostOf(value) }, "That is not the name of a site.", { asking = Asking.NOTHING }) { host = it; asking = Asking.NOTHING }
            Asking.PAGE -> Question("How does the page start?", "Such as /manuals. Leave it empty for the whole site. It is kept on this phone, so leave out anything secret.",
                if (path == "/") "" else path, "/manuals", ::pathOf, "Use letters, numbers and / . _ ~ - only.", { asking = Asking.NOTHING }) { path = it; asking = Asking.NOTHING }
            Asking.APP -> Sheet("Which app?", { asking = Asking.NOTHING }) {
                Title("Which app?") { asking = Asking.NOTHING }
                if (apps.isEmpty()) Text("No app here opens links from this site.", Modifier.padding(vertical = 16.dp), color = look.soft, style = words(16, 23))
                apps.forEach { app -> AppRow(app, "Can open this link", app.id == target) { target = app.id; asking = Asking.NOTHING } }
            }
            Asking.DELETE -> Sheet("Delete this rule?", { asking = Asking.NOTHING }) {
                Title("Delete this rule?") { asking = Asking.NOTHING }
                Text("Only this rule goes. Your other choices stay.", Modifier.padding(top = 4.dp, bottom = 20.dp), color = look.soft, style = words(16, 23))
                MainButton("Delete it") { if (store.rules.delete(id)) close() else { problem = "That could not be deleted."; asking = Asking.NOTHING } }
                QuietButton("Keep it", Modifier.fillMaxWidth()) { asking = Asking.NOTHING }
            }
            Asking.NOTHING -> Unit
        }
    }
}

/** What a person types or pastes for a site: its name, or a whole link to it. */
internal fun hostOf(typed: String): String? {
    val text = typed.trim()
    return (WebLink.parse(text) ?: WebLink.parse("https://$text"))?.host?.takeIf(PreferenceCodec::validHost)
}

internal fun pathOf(typed: String): String? {
    val text = typed.trim()
    if (text.isEmpty() || text == "/") return "/"
    return ("/" + text.trim('/')).takeIf(Studio::validPath)
}

@Composable
fun Title(text: String, close: () -> Unit) = Row(Modifier.padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Heading(text, Modifier.weight(1f))
    GlyphButton(Glyph.close, "Close", Modifier.offset(x = 12.dp), onClick = close)
}

@Composable
private fun Question(title: String, help: String, start: String, hint: String, read: (String) -> String?, wrong: String, close: () -> Unit, done: (String) -> Unit) = Sheet(title, close) {
    var typed by rememberSaveable { mutableStateOf(start) }
    var problem by remember { mutableStateOf("") }
    fun finish() { val value = read(typed); if (value == null) problem = wrong else done(value) }
    Title(title, close)
    Text(help, Modifier.padding(bottom = 16.dp), color = LocalLook.current.soft, style = words(16, 23))
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { field.requestFocus() }
    Typed(typed, { typed = it.take(2048); problem = "" }, title, Modifier.fillMaxWidth().focusRequester(field), hint,
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done, autoCorrectEnabled = false), actions = KeyboardActions(onDone = { finish() }))
    Notice(problem)
    MainButton("Done", Modifier.padding(top = 16.dp)) { finish() }
}

/** Every word on its own, so the sentence wraps like a sentence. A screen reader hears the group once. */
@Composable
private fun Words(text: String) = text.split(' ').forEachIndexed { index, word ->
    Text(word, if (index == 0) Modifier.semantics { contentDescription = text } else Modifier.clearAndSetSemantics { }, color = LocalLook.current.ink, style = words(27, 48, FontWeight.Medium))
}

@Composable
private fun Chip(text: String, what: String, color: Color, app: String = "", onClick: () -> Unit) =
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(color).clickable(role = Role.Button, onClickLabel = "Change", onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = "$what: $text" }.heightIn(min = 48.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (app.isNotEmpty()) AppIcon(app, 32.dp)
        Text(text, Modifier.clearAndSetSemantics { }, color = Color(0xFF2B160C), style = words(27, 34, FontWeight.ExtraBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
