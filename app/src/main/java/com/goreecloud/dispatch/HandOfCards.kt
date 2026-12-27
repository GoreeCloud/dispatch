package com.goreecloud.dispatch

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private val SLOW_IN_OUT = CubicBezierEasing(0.5f, 0f, 0.2f, 1f)

@Composable
fun AppIcon(id: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val pixels = with(LocalDensity.current) { size.toPx().roundToInt() }.coerceIn(1, 512)
    val icon by produceState<ImageBitmap?>(null, id, pixels) {
        value = withContext(Dispatchers.IO) {
            try {
                ComponentName.unflattenFromString(id)?.let { context.packageManager.getActivityIcon(it).toBitmap(pixels, pixels).asImageBitmap() }
            } catch (_: PackageManager.NameNotFoundException) { null } catch (_: RuntimeException) { null }
        }
    }
    Box(modifier.size(size)) { icon?.let { Image(it, null, Modifier.fillMaxSize()) } }
}

/**
 * The apps as a hand of cards: swipe to bring another one to the front. The plain list has the same choice.
 * Nothing opens from here; the button below does that.
 */
@Composable
fun HandOfCards(apps: List<Handler>, chosen: Int, note: (Handler) -> String, choose: (Int) -> Unit, frontBounds: (Rect) -> Unit, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val scope = rememberCoroutineScope()
    val count = apps.size
    val turn = remember(apps) { Animatable(chosen.coerceAtLeast(0).toFloat()) }
    val rise = remember { Animatable(0f) }
    val spread = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        rise.animateTo(1f, spring(0.72f, 380f, 0.004f))
    }
    LaunchedEffect(Unit) {
        spread.animateTo(1f, keyframes { durationMillis = 620; 0f at 210; 1.06f at 480 using SLOW_IN_OUT })
    }
    LaunchedEffect(chosen, apps) {
        if (chosen in apps.indices && Hand.front(turn.targetValue, count) != chosen)
            turn.animateTo(Hand.towards(chosen, turn.value, count), tween(380, easing = SLOW_IN_OUT))
    }
    fun go(target: Float, speed: Float = 0f) {
        choose(Hand.front(target, count))
        scope.launch { turn.animateTo(target, spring(0.82f, 320f, 0.002f), speed) }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val step = with(LocalDensity.current) { 150.dp.toPx() } * if (rtl) -1f else 1f
    var start by remember { mutableFloatStateOf(0f) }
    // The finger's place is kept apart from the drawing, so nothing of a quick swipe is lost when frames are slow.
    var held by remember { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { delta ->
        val next = held - delta / step
        val place = if (Hand.goesRound(count)) next else next.coerceIn(-0.25f, count - 0.75f)
        held = place
        scope.launch { turn.snapTo(place) }
    }
    // A busy phone can report only the start of a quick swipe, and the rest when the finger lifts. Dragging leaves that rest out,
    // so the whole way of the finger is measured here.
    var way by remember { mutableFloatStateOf(0f) }
    Box(modifier.fillMaxWidth().height(262.dp).pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            way = 0f
            do {
                val finger = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                way = finger.position.x - down.position.x
            } while (finger.pressed)
        }
    }.draggable(drag, Orientation.Horizontal, enabled = count > 1,
        onDragStarted = { start = turn.value; held = start },
        onDragStopped = { velocity -> val speed = -velocity / step; go(Hand.rest(start - way / step, start, speed / 4f, count), speed) }), Alignment.TopCenter) {
        apps.forEachIndexed { index, app ->
            val far = Hand.distance(index, turn.value, count)
            if (abs(far) < 2f) {
                val pose = Hand.pose(far, spread.value)
                val isFront = index == Hand.front(turn.value, count)
                AppCard(app, note(app), pose, far, isFront, look,
                    Modifier.zIndex(10f - abs(far)).graphicsLayer {
                        translationX = pose.x.dp.toPx() * if (rtl) -1f else 1f
                        translationY = (pose.y + 470f * (1f - rise.value)).dp.toPx()
                        rotationZ = pose.degrees * if (rtl) -1f else 1f
                        scaleX = pose.scale; scaleY = pose.scale; alpha = pose.alpha
                    }.then(if (isFront) Modifier.onGloballyPositioned { frontBounds(it.boundsInWindow()) }.semantics(mergeDescendants = true) {
                        contentDescription = "${app.label}, app ${index + 1} of $count" + note(app).let { if (it.isEmpty()) "" else ". $it" }
                        liveRegion = LiveRegionMode.Polite
                        if (count > 1) customActions = listOf(
                            CustomAccessibilityAction("Next app") { go(turn.targetValue + 1f); true },
                            CustomAccessibilityAction("Previous app") { go(turn.targetValue - 1f); true })
                    } else Modifier.clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Bring to the front") {
                        go(Hand.towards(index, turn.value, count))
                    }.semantics(mergeDescendants = true) { contentDescription = "Bring ${app.label} to the front" }))
            }
        }
    }
}

@Composable
private fun AppCard(app: Handler, note: String, pose: Hand.Pose, far: Float, isFront: Boolean, look: Look, modifier: Modifier) {
    val side = if (far < 0f) look.left else look.right
    val near = 1f - pose.front
    val sign = if (far < 0f) -1f else 1f
    Box(modifier.size(194.dp, 248.dp).background(look.ground, RoundedCornerShape(54.dp)).padding(8.dp)
        .clip(RoundedCornerShape(46.dp)).background(side)
        .drawBehind { if (pose.front > 0f) drawCircle(look.front, radius = 170.dp.toPx() * pose.front) }, Alignment.Center) {
        // A card has a fixed size. The full text size is on the button and in the plain list.
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.25f))) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon(app.id, 100.dp, Modifier.graphicsLayer {
                    translationX = 50.dp.toPx() * near * sign; translationY = -34.dp.toPx() * near
                    scaleX = 1f - 0.38f * near; scaleY = scaleX
                })
                Column(Modifier.graphicsLayer { alpha = (1f - 2f * near).coerceIn(0f, 1f) }.padding(horizontal = 12.dp).clearAndSetSemantics { },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(app.label, color = look.onFront, style = words(23, 28, FontWeight.ExtraBold).copy(lineHeight = 1.2.em), maxLines = if (isFront) 2 else 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 23.sp, stepSize = 1.sp),
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    if (note.isNotEmpty()) Text(note, color = look.onFrontSoft, style = words(14, 20), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

/** The small hand of the waiting and empty screens. It shuffles while something is being checked. */
@Composable
fun SmallHand(glyph: ImageVector, glyphSize: Dp, shuffling: Boolean, filled: Boolean, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val time = if (shuffling) rememberInfiniteTransition(label = "shuffle").animateFloat(0f, 2f,
        infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "shuffle").value else 0f
    fun swing(from: Float): Float {
        val t = time - from
        if (t !in 0f..1f) return 0f
        return SLOW_IN_OUT.transform(1f - abs(t * 2f - 1f))
    }
    val left = swing(0f); val right = swing(1f)
    Box(modifier.fillMaxWidth().height(168.dp), Alignment.TopCenter) {
        @Composable fun side(way: Float, out: Float) {
            val shape = RoundedCornerShape(26.dp)
            val color = if (way < 0) look.left else look.right
            Box(Modifier.offset(x = (60 * way).dp, y = 38.dp).graphicsLayer {
                translationX = (26f * out * way).dp.toPx(); translationY = (-4f * out).dp.toPx(); rotationZ = way * (13f + 8f * out)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (way < 0) 0.7f else 0.3f, 1f)
            }.size(98.dp, 120.dp).then(if (filled) Modifier.background(color, shape)
                else Modifier.drawBehind {
                    val stroke = 3.dp.toPx()
                    drawRoundRect(color, androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                        androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        androidx.compose.ui.geometry.CornerRadius(25.dp.toPx()), androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                }))
        }
        side(-1f, left); side(1f, right)
        Box(Modifier.offset(y = 6.dp).graphicsLayer { translationY = -10.dp.toPx() * maxOf(left, right) }.size(124.dp, 156.dp)
            .background(look.ground, RoundedCornerShape(42.dp)).padding(8.dp).background(look.front, RoundedCornerShape(34.dp)), Alignment.Center) {
            Icon(glyph, null, Modifier.size(glyphSize), tint = look.onFront)
        }
    }
}
