package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private enum class Page { HAND, LIST, INSIDE }

@Composable
fun OpenSheet(arrival: Arrival, waiting: Boolean, notice: String, finder: AppFinder, links: PreferenceStore, rules: RuleStore,
              types: MimePreferenceStore, openLink: (WebLink, String, Rect) -> Boolean, openFile: (FileRoute, String, Rect) -> Unit,
              copy: (WebLink) -> Unit, share: (WebLink) -> Unit, close: () -> Unit, tipsDue: Boolean, tipsDone: () -> Unit) {
    var page by remember { mutableStateOf(Page.HAND) }
    BackHandler { if (page == Page.HAND) close() else page = Page.HAND }
    when (arrival) {
        is Arrival.Link -> LinkArrival(arrival.link, page, { page = it }, notice, finder, links, rules, openLink, copy, share, close, tipsDue, tipsDone)
        is Arrival.File -> FileArrival(arrival.file, page, { page = it }, waiting, notice, finder, types, openFile, close)
        Arrival.Checking -> Sheet("Checking the file", close) { Waiting(close) }
        is Arrival.Refused -> Sheet("Cannot be opened", close) { Refused(arrival.why, close) }
    }
}

/** The sheet over the other app. It scrolls when the screen is low or the text is large. */
@Composable
fun Sheet(title: String, close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val look = LocalLook.current
    val shown = remember { Animatable(0f) }
    BarSymbols(overShade = true)
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(240, easing = LinearOutSlowInEasing)) }
    val high = LocalConfiguration.current.screenHeightDp.dp
    // Edge to edge on phones, a centered sheet on tablets.
    val widest = if (LocalConfiguration.current.screenWidthDp < 640) Dp.Unspecified else 520.dp
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(Color(0xA32B160C))
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Close without opening", onClick = close))
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max = widest).fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(top = 12.dp)
            .graphicsLayer { translationY = (1f - shown.value) * 0.35f * high.toPx(); alpha = shown.value }
            .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)).background(look.ground)
            .pointerInput(Unit) { }
            .semantics { paneTitle = title }
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))
            .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 24.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).background(look.line, CircleShape))
            content()
        }
    }
}

@Composable
fun Notice(text: String) {
    if (text.isNotEmpty()) Text(text, Modifier.fillMaxWidth().padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        color = LocalLook.current.accent, style = words(15, 20, FontWeight.SemiBold), textAlign = TextAlign.Center)
}

@Composable
private fun LinkArrival(original: WebLink, page: Page, go: (Page) -> Unit, notice: String, finder: AppFinder, links: PreferenceStore,
                        rules: RuleStore, open: (WebLink, String, Rect) -> Boolean, copy: (WebLink) -> Unit, share: (WebLink) -> Unit, close: () -> Unit,
                        tipsDue: Boolean, tipsDone: () -> Unit) {
    val lens = remember(original) { Lens.inspect(original) }
    // The original stays chosen until the person decides otherwise.
    var clean by remember(original) { mutableStateOf(false) }
    val link = if (clean) lens.candidate ?: original else original
    var saved by remember(original) { mutableStateOf(links.read(original.host, System.currentTimeMillis())) }
    var look by remember { mutableIntStateOf(0) }
    val shown = remember(link, look) {
        Order.forLink(link, finder.find(finder.viewIntent(link)), rules.read(), links.read(link.host, System.currentTimeMillis()), System.currentTimeMillis())
    }
    var chosen by remember(look) { mutableStateOf(shown.apps.firstOrNull()?.id) }
    var problem by remember { mutableStateOf("") }
    var card by remember { mutableStateOf(Rect.Zero) }
    val app = shown.apps.firstOrNull { it.id == chosen } ?: shown.apps.firstOrNull()

    val spots = remember { TipSpots() }
    val reveal = remember { BringIntoViewRequester() }
    var tips by remember { mutableStateOf(false) }
    // The tips wait until the cards are dealt. They need a second card to swipe to.
    LaunchedEffect(tipsDue, spots.ready, page, shown.apps.size) {
        tips = false
        if (tipsDue && spots.ready && page == Page.HAND && shown.apps.size > 1) { delay(900); reveal.bringIntoView(); tips = true }
    }
    if (page == Page.INSIDE) { Inside(original, lens, clean, { clean = it }, notice, { copy(link) }) { go(Page.HAND) }; return }
    Box(if (tips) Modifier.clearAndSetSemantics { } else Modifier) { Sheet(if (page == Page.LIST) "Open with" else "Open a link", close) {
        if (app == null) {
            Empty("No app here opens this link", "A browser on this phone may be switched off. You can still copy the link or share it.", close) {
                Notice(notice)
                MainButton("Copy the link") { copy(link) }
                QuietButton("Share it instead", Modifier.fillMaxWidth()) { share(link) }
            }
            return@Sheet
        }
        val ruled = shown.why == Reason.RULE && !shown.saved
        fun why(item: Handler) = when {
            item.id == shown.first && ruled -> "First, by your rule"
            item.id == saved?.targetId -> "First for this site"
            else -> "Can open this link"
        }
        if (page == Page.LIST) {
            ListTitle({ go(Page.HAND) }, close)
            shown.apps.forEach { item -> AppRow(item, why(item), item.id == app.id) { chosen = item.id } }
            Spacer(Modifier.height(20.dp))
        } else {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(top = 6.dp)) {
                    Heading(link.host)
                    if (link.rawPath != "/") Text(link.rawPath, color = LocalLook.current.soft, style = words(15, 20), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                GlyphButton(Glyph.look, "Look inside this link", Modifier.onGloballyPositioned { spots.inside = it.boundsInRoot() }) { go(Page.INSIDE) }
                GlyphButton(Glyph.close, "Close without opening", Modifier.offset(x = 12.dp)) { close() }
            }
            if (lens.status == LensStatus.CLEANUP_AVAILABLE) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                val count = lens.removedNames.size
                Box(Modifier.size(10.dp).background(if (clean) LocalLook.current.accent else LocalLook.current.left, CircleShape))
                Text(if (clean) "Opens without tracking tags" else if (count == 1) "1 tracking tag in this link" else "$count tracking tags in this link",
                    Modifier.weight(1f).padding(horizontal = 10.dp), color = LocalLook.current.ink, style = words(15, 20))
                QuietButton(if (clean) "Keep them" else if (count == 1) "Remove it" else "Remove them", Modifier.offset(x = 12.dp), LocalLook.current.accent, true) { clean = !clean }
            } else Spacer(Modifier.height(12.dp))
            HandOfCards(shown.apps, shown.apps.indexOf(app), ::why, { chosen = shown.apps[it].id }, { card = it; spots.card = it }, Modifier.padding(top = 10.dp))
            if (shown.apps.size > 1) QuietButton("Swipe the cards, or see all ${shown.apps.size} apps", Modifier.align(Alignment.CenterHorizontally)) { go(Page.LIST) }
            Spacer(Modifier.height(16.dp))
        }
        if (shown.why == Reason.AMBIGUOUS) Text("Two of your rules disagree here, so nothing was put first.", color = LocalLook.current.warn, style = words(14, 20))
        SwitchRow("Put ${app.label} first for this site",
            if (ruled) "Your rule for this page still comes before it" else "You still tap to open, every time", saved?.targetId == app.id,
            Modifier.bringIntoViewRequester(reveal).onGloballyPositioned { spots.first = it.boundsInRoot() }) { on ->
            val now = System.currentTimeMillis()
            val done = if (on) PreferenceCodec.create(link.host, app.id, null)?.let { links.save(it, now) } == true else links.forget(link.host)
            problem = if (done) "" else "That could not be saved."
            saved = links.read(link.host, now)
        }
        Notice(problem.ifEmpty { notice })
        MainButton("Open in ${app.label}", Modifier.padding(top = 12.dp)) {
            if (!open(link, app.id, if (page == Page.HAND) card else Rect.Zero)) {
                problem = "${app.label} is no longer available. Choose another app."; look++
            }
        }
    } }
    if (tips) Tips(spots, tipsDone)
}

@Composable
private fun FileArrival(file: FileRoute, page: Page, go: (Page) -> Unit, busy: Boolean, notice: String, finder: AppFinder,
                        types: MimePreferenceStore, open: (FileRoute, String, Rect) -> Unit, close: () -> Unit) {
    var saved by remember(file) { mutableStateOf(types.read(file.mime, System.currentTimeMillis())) }
    val shown = remember(file, notice) {
        Order.forFile(file.mime, finder.find(finder.viewIntent(file)), types.read(file.mime, System.currentTimeMillis()), System.currentTimeMillis())
    }
    var chosen by remember(file) { mutableStateOf(shown.apps.firstOrNull()?.id) }
    var problem by remember { mutableStateOf("") }
    var card by remember { mutableStateOf(Rect.Zero) }
    val app = shown.apps.firstOrNull { it.id == chosen } ?: shown.apps.firstOrNull()
    Sheet(if (page == Page.LIST) "Open with" else "Open a file", close) {
        if (app == null) {
            Empty("No app here opens this file", "Install an app for this type of file, then share the file again.", close, Glyph.page) { MainButton("Close", onClick = close) }
            return@Sheet
        }
        fun why(item: Handler) = if (item.id == saved?.targetId) "First for ${LinkParts.fileShort(file.mime)}" else "Can open this file"
        if (page == Page.LIST) {
            ListTitle({ go(Page.HAND) }, close)
            shown.apps.forEach { item -> AppRow(item, why(item), item.id == app.id) { chosen = item.id } }
            Spacer(Modifier.height(20.dp))
        } else {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(top = 6.dp)) {
                    Heading(LinkParts.fileName(file.mime))
                    Text("The app can read it, not change it", color = LocalLook.current.soft, style = words(15, 20))
                }
                GlyphButton(Glyph.close, "Close without opening", Modifier.offset(x = 12.dp)) { close() }
            }
            HandOfCards(shown.apps, shown.apps.indexOf(app), ::why, { chosen = shown.apps[it].id }, { card = it }, Modifier.padding(top = 16.dp))
            if (shown.apps.size > 1) QuietButton("Swipe the cards, or see all ${shown.apps.size} apps", Modifier.align(Alignment.CenterHorizontally)) { go(Page.LIST) }
            Spacer(Modifier.height(16.dp))
        }
        SwitchRow("Put ${app.label} first for ${LinkParts.fileShort(file.mime)}", "You still tap to open, every time", saved?.targetId == app.id) { on ->
            val now = System.currentTimeMillis()
            val done = if (on) MimePreferences.create(file.mime, app.id, null)?.let { types.save(it, now) } == true else types.forget(file.mime)
            problem = if (done) "" else "That could not be saved."
            saved = types.read(file.mime, now)
        }
        Notice(problem.ifEmpty { notice })
        MainButton(if (busy) "Checking the file" else "Open in ${app.label}", Modifier.padding(top = 12.dp)) {
            open(file, app.id, if (page == Page.HAND) card else Rect.Zero)
        }
    }
}

@Composable
private fun ListTitle(back: () -> Unit, close: () -> Unit) =
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        GlyphButton(Glyph.back, "Back to the cards", Modifier.offset(x = (-14).dp), LocalLook.current.ink, back)
        Heading("Open with", Modifier.weight(1f).offset(x = (-10).dp))
        GlyphButton(Glyph.close, "Close without opening", Modifier.offset(x = 12.dp), onClick = close)
    }

@Composable
private fun ColumnScope.Waiting(cancel: () -> Unit) {
    SmallHand(Glyph.page, 56.dp, shuffling = true, filled = true, Modifier.padding(top = 30.dp))
    Heading("Checking the file", Modifier.fillMaxWidth().padding(top = 16.dp), 27, TextAlign.Center)
    Text("Dispatch waits five seconds at most.", Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 48.dp),
        color = LocalLook.current.soft, style = words(16, 23), textAlign = TextAlign.Center)
    QuietButton("Cancel", Modifier.fillMaxWidth(), onClick = cancel)
}

@Composable
private fun ColumnScope.Empty(title: String, text: String, close: () -> Unit, glyph: ImageVector = Glyph.link, actions: @Composable () -> Unit) {
    GlyphButton(Glyph.close, "Close", Modifier.align(Alignment.End).offset(x = 12.dp), onClick = close)
    SmallHand(glyph, if (glyph === Glyph.page) 56.dp else 76.dp, shuffling = false, filled = false)
    Heading(title, Modifier.fillMaxWidth().padding(top = 14.dp), 27, TextAlign.Center)
    Text(text, Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 40.dp), color = LocalLook.current.soft, style = words(16, 23), textAlign = TextAlign.Center)
    actions()
}

@Composable
private fun ColumnScope.Refused(why: Arrival.Why, close: () -> Unit) {
    val (title, text) = when (why) {
        Arrival.Why.LINK -> "This is not a web link" to "Dispatch opens one link that starts with http or https. Nothing was opened."
        Arrival.Why.NOT_COPIED -> "No link was copied" to "Copy one link that starts with http or https, then paste again."
        Arrival.Why.FILE -> "This file cannot be passed on" to "Dispatch needs one supported file and permission to read it. Try sharing it again from its app."
        Arrival.Why.SEVERAL -> "One file at a time" to "Several files were shared. Share them one by one."
    }
    Empty(title, text, close, if (why == Arrival.Why.LINK || why == Arrival.Why.NOT_COPIED) Glyph.link else Glyph.page) { MainButton("Close", onClick = close) }
}

@Composable
private fun Inside(original: WebLink, lens: LensResult, clean: Boolean, choose: (Boolean) -> Unit, notice: String, copy: () -> Unit, back: () -> Unit) {
    val look = LocalLook.current
    val removable = lens.status == LensStatus.CLEANUP_AVAILABLE
    val parts = remember(original) { LinkParts.read(original, lens) }
    BarSymbols(overShade = false)
    Box(Modifier.fillMaxSize().background(look.ground), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 600.dp).fillMaxSize().semantics { paneTitle = "Inside this link" }.verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            GlyphButton(Glyph.back, "Back", Modifier.offset(x = (-14).dp), look.ink, back)
            Heading("Inside this link", size = 32)
            Text(buildAnnotatedString {
                val start = original.original.indexOf(original.host, ignoreCase = true).coerceAtLeast(0)
                append(original.original.substring(0, start))
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append(original.original.substring(start, start + original.host.length)) }
                val rest = original.original.substring(start + original.host.length)
                val query = rest.indexOf('?')
                if (removable && query >= 0) {
                    append(rest.substring(0, query))
                    withStyle(SpanStyle(background = Color(0xFFFFD9AE), color = Color(0xFF5C2A05))) { append(rest.substring(query)) }
                } else append(rest)
            }, Modifier.padding(top = 14.dp, bottom = 18.dp), color = look.ink, style = words(20, 30, FontWeight.Medium).copy(letterSpacing = words(15, 20).letterSpacing),
                maxLines = 10, overflow = TextOverflow.Ellipsis)
            parts.forEach { part ->
                HairLine()
                val gone = part.kind == LinkPart.Kind.TAG && clean
                Row(Modifier.fillMaxWidth().padding(vertical = 13.dp).semantics(mergeDescendants = true) { if (gone) stateDescription = "Left out" }) {
                    Box(Modifier.padding(top = 7.dp).size(10.dp).background(when (part.kind) {
                        LinkPart.Kind.SITE -> look.button; LinkPart.Kind.PAGE -> look.right; LinkPart.Kind.TAG -> look.left; LinkPart.Kind.OTHER -> look.soft }, CircleShape))
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(part.text, color = look.ink, style = words(16, 22, FontWeight.SemiBold), maxLines = 3, overflow = TextOverflow.Ellipsis,
                            textDecoration = if (gone) TextDecoration.LineThrough else null)
                        Text(part.note, color = look.soft, style = words(14, 20))
                    }
                }
            }
            if (removable) { Spacer(Modifier.height(12.dp)); EitherOr("Original", "Without tags", clean, choose) }
            Text("Checked on this phone. Dispatch cannot use the internet.", Modifier.padding(top = 14.dp, bottom = 24.dp), color = look.soft, style = words(14, 20))
            Spacer(Modifier.weight(1f))
            Notice(notice)
            MainButton("Use this link", onClick = back)
            QuietButton("Copy it", Modifier.fillMaxWidth(), onClick = copy)
        }
    }
}
