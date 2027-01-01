package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** The setup is always in the brown of the icon, day and night. */
private val Cocoa = LightLook.copy(dark = true, ground = Color(0xFF4A2818), ink = Color(0xFFFFF3E2), soft = Color(0xFFE9CFB2),
    line = Color(0xFF8A6044), tint = Color(0xFF7A4A2E), button = Color(0xFFFFF3E2), onButton = Color(0xFF4A2818),
    front = Color(0xFFFFF3E2), onFront = Color(0xFF2B160C), onFrontSoft = Color(0xFF6B5344), warn = Color(0xFFFFC9A3))

/**
 * Four steps for the first start. [openAndroid] shows Android's own page for default apps; Dispatch cannot change that itself.
 * [linksComeHere] is read again when the person returns from there.
 */
@Composable
fun Setup(apps: List<Handler>, linksComeHere: Boolean, openAndroid: () -> Boolean, complete: (GuideState) -> Boolean) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf("") }
    val step = IntroStep.entries[index.coerceIn(0, IntroStep.entries.lastIndex)]
    fun finish(state: GuideState) { if (!complete(state)) problem = "That could not be saved. Try again." }
    fun turn(by: Int) { problem = ""; index = (index + by).coerceIn(0, IntroStep.entries.lastIndex) }
    BackHandler { if (index > 0) turn(-1) else finish(GuideState.DISMISSED) }
    LaunchedEffect(linksComeHere) { if (asked && linksComeHere && step == IntroStep.LINKS) { asked = false; turn(1) } }
    CompositionLocalProvider(LocalLook provides Cocoa) {
        BarSymbols(overShade = false)
        AnimatedContent(step, Modifier.fillMaxSize().background(Cocoa.ground), label = "step", transitionSpec = {
            val way = if (targetState > initialState) 1 else -1
            (slideInHorizontally { way * it / 5 } + fadeIn()) togetherWith fadeOut()
        }) { shown ->
            var chosen by remember(apps) { mutableIntStateOf(0) }
            BoxWithConstraints(Modifier.fillMaxSize(), Alignment.TopCenter) {
                val screen = maxHeight
                // The picture gives way when the screen is low.
                val room = if (shown == IntroStep.LINKS) (screen.value - 530f) / 330f else (screen.value - 440f) / 372f
                val size = minOf(maxWidth.value / 390f, room).coerceIn(0.5f, 1.25f)
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = screen)
                    .windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 56.dp).padding(start = 28.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Dots(shown.ordinal)
                        Spacer(Modifier.weight(1f))
                        if (shown == IntroStep.WELCOME) QuietButton("Skip") { finish(GuideState.DISMISSED) }
                        else GlyphButton(Glyph.back, "Back to the step before") { turn(-1) }
                    }
                    Spacer(Modifier.weight(1f))
                    when (shown) {
                        IntroStep.WELCOME -> Picture(size, 372) { Welcome() }
                        IntroStep.LINKS -> Picture(size, 330) { Flow() }
                        IntroStep.PRACTICE -> if (apps.isEmpty()) Picture(size, 372) { Welcome() } else {
                            HandOfCards(apps, chosen, { "" }, { chosen = it }, { }, Modifier.widthIn(max = 560.dp))
                            if (apps.size > 1) Icon(SetupGlyph.swipe, null, Modifier.padding(top = 14.dp).size(120.dp, 44.dp), tint = Cocoa.ink)
                        }
                        IntroStep.PRIVACY -> Picture(size, 320) { Private() }
                    }
                    Spacer(Modifier.weight(1f).heightIn(min = 20.dp))
                    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 28.dp)) {
                        val first = shown == IntroStep.WELCOME
                        Text(shown.heading, Modifier.semantics { heading() }, color = Cocoa.ink,
                            style = if (first) words(38, 43, FontWeight.ExtraBold) else words(34, 40, FontWeight.ExtraBold))
                        Text(shown.description, Modifier.padding(top = 12.dp, bottom = 22.dp), color = Cocoa.soft, style = words(17, 25))
                        if (problem.isNotEmpty()) Text(problem, Modifier.padding(bottom = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                            color = Cocoa.warn, style = words(15, 20, FontWeight.SemiBold))
                        when (shown) {
                            IntroStep.WELCOME -> MainButton("Show me how") { turn(1) }
                            IntroStep.LINKS -> if (linksComeHere) { MainButton("Links come here already") { turn(1) }; Below { } } else {
                                MainButton("Open Android settings") {
                                    asked = openAndroid()
                                    if (!asked) problem = "Android's settings did not open. Look for “Default apps” there."
                                }
                                Below { QuietButton("Not now") { turn(1) } }
                            }
                            IntroStep.PRACTICE -> {
                                MainButton(apps.getOrNull(chosen)?.let { "Open in ${it.label}" } ?: "Next") { turn(1) }
                                Below { QuietButton("Skip the practice") { turn(1) } }
                            }
                            IntroStep.PRIVACY -> {
                                MainButton("Start using Dispatch") { finish(GuideState.FINISHED) }
                                Below { Text("You can see this again in Settings", color = Cocoa.soft, style = words(15, 20), textAlign = TextAlign.Center) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Below(content: @Composable () -> Unit) = Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), Alignment.Center) { content() }

@Composable
private fun Dots(now: Int) = Row(Modifier.clearAndSetSemantics { contentDescription = "Step ${now + 1} of ${IntroStep.entries.size}" },
    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    IntroStep.entries.forEach { step ->
        val width by animateDpAsState(if (step.ordinal == now) 34.dp else 14.dp, label = "dot")
        val color by animateColorAsState(if (step.ordinal <= now) Cocoa.left else Cocoa.line, label = "dot")
        Box(Modifier.size(width, 6.dp).background(color, CircleShape))
    }
}

/** A picture on the drawing board of the approved screens, 390 wide. Left stays left, also in right-to-left languages. */
@Composable
private fun Picture(size: Float, height: Int, content: @Composable Board.() -> Unit) =
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.size((390 * size).dp, (height * size).dp).clearAndSetSemantics { }) { Board(size).content() }
    }

private class Board(val size: Float) {
    fun d(value: Number): Dp = (value.toFloat() * size).dp

    @Composable
    fun card(x: Int, y: Int, w: Int, h: Int, round: Int, color: Color, turn: Float = 0f, around: TransformOrigin = TransformOrigin.Center,
             edge: Color = Cocoa.ground, content: @Composable BoxScope.() -> Unit = { }) =
        Box(Modifier.offset(d(x), d(y)).size(d(w), d(h)).graphicsLayer { rotationZ = turn; transformOrigin = around }
            .background(edge, RoundedCornerShape(d(round))).padding(d(8)).background(color, RoundedCornerShape(d(round - 8))),
            Alignment.Center, content = content)
}

@Composable
private fun Board.Welcome() {
    val low = TransformOrigin(0.8f, 1.1f); val lowRight = TransformOrigin(0.2f, 1.1f)
    card(22, 96, 180, 236, 46, Cocoa.tint, -24f, low, Cocoa.tint)
    card(188, 96, 180, 236, 46, Cocoa.tint, 24f, lowRight, Cocoa.tint)
    card(52, 62, 196, 252, 46, Cocoa.left, -12f, low) {
        Image(painterResource(R.drawable.setup_gallery), null, Modifier.align(Alignment.TopStart).offset(d(10), d(24)).size(d(50)))
    }
    card(142, 62, 196, 252, 46, Cocoa.right, 12f, lowRight) {
        Image(painterResource(R.drawable.setup_viewer), null, Modifier.align(Alignment.TopEnd).offset(d(-10), d(24)).size(d(50)))
    }
    card(91, 20, 208, 272, 52, Cocoa.front) { Icon(Glyph.link, null, Modifier.size(d(150)), tint = Cocoa.ground) }
}

@Composable
private fun Board.Flow() {
    val scaled = this
    Canvas(Modifier.size(d(390), d(340))) {
        scale(size.width / 390f, Offset.Zero) {
            fun line(color: Color, from: Offset, one: Offset, two: Offset, to: Offset) = drawPath(Path().apply {
                moveTo(from.x, from.y); cubicTo(one.x, one.y, two.x, two.y, to.x, to.y) }, color, style = Stroke(7f, cap = StrokeCap.Round))
            line(Cocoa.left, Offset(72f, 66f), Offset(72f, 170f), Offset(120f, 176f), Offset(160f, 214f))
            line(Cocoa.front, Offset(195f, 66f), Offset(195f, 100f), Offset(195f, 136f), Offset(195f, 170f))
            line(Cocoa.right, Offset(318f, 66f), Offset(318f, 170f), Offset(270f, 176f), Offset(230f, 214f))
        }
    }
    listOf(Triple(34, Cocoa.left, SetupGlyph.chat), Triple(153, Cocoa.front, SetupGlyph.mail), Triple(272, Cocoa.right, SetupGlyph.news)).forEach { (x, color, glyph) ->
        card(x, 0, 84, 84, 28, color) { Icon(glyph, null, Modifier.size(scaled.d(44)), tint = Cocoa.ground) }
    }
    // The hand of the icon, at the size of the drawing. Its canvas is larger than the picture on it.
    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.offset(d(81), d(131)).requiredSize(d(229)))
}

@Composable
private fun Board.Private() {
    card(105, 0, 180, 312, 42, Cocoa.tint, edge = Cocoa.front)
    card(74, 112, 120, 152, 36, Cocoa.left, -13f)
    card(196, 112, 120, 152, 36, Cocoa.right, 13f)
    card(127, 78, 136, 176, 42, Cocoa.front) { Icon(SetupGlyph.lock, null, Modifier.size(d(76)), tint = Cocoa.ground) }
}

private object SetupGlyph {
    val chat by lazy { Glyph.line("M4 6H20V17H11L7 20.5V17H4Z", 2.4f) }
    val mail by lazy { Glyph.line("M3.5 6H20.5V18.5H3.5ZM4 6.5L12 13L20 6.5", 2.4f) }
    val news by lazy { Glyph.line("M5 4H19V20H5ZM9 9H15M9 13H15", 2.4f) }
    val lock by lazy { Glyph.line("M5.5 10.5H18.5V20H5.5ZM8.5 10.5V7.5A3.5 3.5 0 0 1 15.5 7.5V10.5M12 14.2V16.4", 2.4f) }
    val swipe by lazy {
        ImageVector.Builder(defaultWidth = 120.dp, defaultHeight = 44.dp, viewportWidth = 120f, viewportHeight = 44f)
            .addPath(PathParser().parsePathString("M12 22H108M24 9L11 22L24 35M96 9L109 22L96 35").toNodes(),
                stroke = androidx.compose.ui.graphics.SolidColor(Color.Black), strokeLineWidth = 5f, strokeLineCap = StrokeCap.Round,
                strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round).build()
    }
}
