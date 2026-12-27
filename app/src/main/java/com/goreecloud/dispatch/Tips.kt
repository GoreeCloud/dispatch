package com.goreecloud.dispatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Where the three things of the tips are on the screen. */
@Stable
class TipSpots {
    var card by mutableStateOf(Rect.Zero)
    var first by mutableStateOf(Rect.Zero)
    var inside by mutableStateOf(Rect.Zero)
    val ready get() = !card.isEmpty && !first.isEmpty && !inside.isEmpty
}

private enum class Tip(val title: String, val text: String) {
    SWIPE("The front card opens your link", "Swipe left or right for another app."),
    FIRST("Put an app first", "It will be the front card next time. Dispatch still waits for your tap."),
    INSIDE("Curious what is in a link?", "Look inside to see every part of it, and to drop the tags that follow you.")
}

private val Orange = Color(0xFFFF9A3D)
private val Cocoa = Color(0xFF2B160C)

/** Three tips that point at the real controls. They are shown once, and again when the person asks in Settings. */
@Composable
fun Tips(spots: TipSpots, done: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val tip = Tip.entries[step]
    BackHandler { if (step > 0) step-- else done() }
    // Nothing under the tips can be touched meanwhile.
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        val spot = when (tip) { Tip.SWIPE -> spots.card; Tip.FIRST -> spots.first; Tip.INSIDE -> spots.inside }
        Layout({
            Box(Modifier.fillMaxSize().drawBehind {
                val ring = ring(spot, tip, density)
                val round = CornerRadius(if (tip == Tip.SWIPE) 54.dp.toPx() else if (tip == Tip.FIRST) 36.dp.toPx() else ring.width / 2)
                drawPath(Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, size)); addRoundRect(RoundRect(ring, round)) }, Color(0x991B120C))
                drawRoundRect(Orange, ring.topLeft, ring.size, round, Stroke(4.dp.toPx()))
            })
            Bubble(tip, { if (step == Tip.entries.lastIndex) done() else step++ }, done)
            Box(Modifier.size(34.dp, 20.dp).drawBehind {
                val up = tip == Tip.INSIDE; val w = size.width; val h = size.height
                drawPath(Path().apply { if (up) { moveTo(w / 2, 0f); lineTo(w, h); lineTo(0f, h) } else { moveTo(0f, 0f); lineTo(w, 0f); lineTo(w / 2, h) }; close() }, Orange)
            })
        }, Modifier.fillMaxSize()) { parts, limits ->
            val shade = parts[0].measure(limits)
            val wide = minOf(limits.maxWidth - 48.dp.roundToPx(), 420.dp.roundToPx())
            val bubble = parts[1].measure(limits.copy(minWidth = wide, maxWidth = wide, minHeight = 0))
            val arrow = parts[2].measure(limits.copy(minWidth = 0, minHeight = 0))
            val ring = ring(spot, tip, density)
            layout(limits.maxWidth, limits.maxHeight) {
                shade.place(0, 0)
                val gap = 8.dp.roundToPx(); val overlap = 2.dp.roundToPx()
                val x = (ring.center.x - wide / 2f).roundToInt().coerceIn(24.dp.roundToPx(), (limits.maxWidth - wide - 24.dp.roundToPx()).coerceAtLeast(24.dp.roundToPx()))
                val tipX = (ring.center.x - arrow.width / 2f).roundToInt().coerceIn(x + 28.dp.roundToPx(), x + wide - 28.dp.roundToPx() - arrow.width)
                if (tip == Tip.INSIDE) {
                    val y = ring.bottom.roundToInt() + gap
                    arrow.place(tipX, y)
                    bubble.place(x, y + arrow.height - overlap)
                } else {
                    val y = ring.top.roundToInt() - gap - arrow.height
                    arrow.place(tipX, y)
                    bubble.place(x, (y - bubble.height + overlap).coerceAtLeast(32.dp.roundToPx()))
                }
            }
        }
    }
}

private fun ring(spot: Rect, tip: Tip, density: Float): Rect = when (tip) {
    Tip.SWIPE -> spot
    Tip.FIRST -> Rect(spot.left - 14 * density, spot.top - 9 * density, spot.right + 14 * density, spot.bottom + 9 * density)
    Tip.INSIDE -> spot.inflate(6 * density)
}

@Composable
private fun Bubble(tip: Tip, next: () -> Unit, stop: () -> Unit) =
    Column(Modifier.semantics { paneTitle = "Tip ${tip.ordinal + 1} of ${Tip.entries.size}" }.background(Orange, RoundedCornerShape(30.dp)).padding(start = 22.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)) {
        Text(tip.title, Modifier.semantics { heading() }, color = Cocoa, style = words(21, 27, FontWeight.ExtraBold))
        Text(tip.text, Modifier.padding(top = 4.dp), color = Cocoa, style = words(16, 22))
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${tip.ordinal + 1} of ${Tip.entries.size}", Modifier.weight(1f), color = Cocoa, style = words(14, 20, FontWeight.SemiBold))
            if (tip == Tip.SWIPE) TextButton(stop, Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = Cocoa)) { Text("No tips", style = words(15, 20, FontWeight.Bold)) }
            Button(next, Modifier.heightIn(min = 48.dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Cocoa, contentColor = Color(0xFFFFF3E2))) {
                Text(if (tip == Tip.INSIDE) "Done" else "Next", style = words(15, 20, FontWeight.Bold))
            }
        }
    }
