package com.goreecloud.dispatch

import android.app.Activity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

fun words(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = if (size > 20) (-0.016).em else 0.em)

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, size: Int = 25, align: TextAlign = TextAlign.Start) =
    Text(text, modifier.semantics { heading() }, color = LocalLook.current.ink, textAlign = align,
        style = words(size, size * 6 / 5 + 1, FontWeight.ExtraBold))

@Composable
fun MainButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val look = LocalLook.current
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 58.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = look.button, contentColor = look.onButton)) {
        Text(text, style = words(18, 24, FontWeight.Bold), textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, color: Color = LocalLook.current.soft, bold: Boolean = false, onClick: () -> Unit) =
    TextButton(onClick, modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = color)) {
        Text(text, style = words(15, 20, if (bold) FontWeight.Bold else FontWeight.SemiBold), textAlign = TextAlign.Center)
    }

@Composable
fun GlyphButton(glyph: ImageVector, label: String, modifier: Modifier = Modifier, color: Color = LocalLook.current.soft, onClick: () -> Unit) =
    IconButton(onClick, modifier.size(48.dp)) { Icon(glyph, label, tint = color) }

/** Android's clock and buttons: light over the shade and at night, dark on cream. */
@Composable
fun BarSymbols(overShade: Boolean) {
    val view = LocalView.current
    val dark = LocalLook.current.dark
    LaunchedEffect(overShade, dark) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !overShade && !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}

/** A labelled switch. The whole row is the control. */
@Composable
fun SwitchRow(title: String, note: String, on: Boolean, modifier: Modifier = Modifier, change: (Boolean) -> Unit) {
    val look = LocalLook.current
    val knob by animateDpAsState(if (on) 26.dp else 4.dp, label = "knob")
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(on, role = Role.Switch, onValueChange = change), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, color = look.ink, style = words(16, 22, FontWeight.SemiBold))
            Text(note, color = look.soft, style = words(14, 20))
        }
        Box(Modifier.size(54.dp, 32.dp).clip(CircleShape).background(if (on) look.accent else look.soft)) {
            Box(Modifier.offset(x = knob, y = 5.dp).size(22.dp).background(look.ground, CircleShape))
        }
    }
}

/** One app in the plain list. */
@Composable
fun AppRow(app: Handler, note: String, chosen: Boolean, choose: () -> Unit) {
    val look = LocalLook.current
    Column(Modifier.fillMaxWidth().selectable(chosen, role = Role.RadioButton, onClick = choose)) {
        HairLine()
        Row(Modifier.fillMaxWidth().heightIn(min = 75.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app.id, 48.dp)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(app.label, color = look.ink, style = words(18, 24, FontWeight.SemiBold))
                Text(note, color = look.soft, style = words(14, 20))
            }
            Box(Modifier.padding(end = 4.dp).size(26.dp).border(2.5.dp, if (chosen) look.accent else look.soft, CircleShape), Alignment.Center) {
                if (chosen) Box(Modifier.size(12.dp).background(look.accent, CircleShape))
            }
        }
    }
}

@Composable
fun HairLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(LocalLook.current.line))

/** Two choices side by side. */
@Composable
fun EitherOr(first: String, second: String, secondChosen: Boolean, choose: (Boolean) -> Unit) {
    val look = LocalLook.current
    Row(Modifier.fillMaxWidth().background(look.tint, CircleShape).padding(4.dp)) {
        listOf(first to false, second to true).forEach { (text, value) ->
            val on = value == secondChosen
            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).background(if (on) look.button else Color.Transparent)
                .selectable(on, role = Role.RadioButton) { choose(value) }.padding(horizontal = 12.dp), Alignment.Center) {
                Text(text, color = if (on) look.onButton else look.soft, textAlign = TextAlign.Center,
                    style = words(16, 22, if (on) FontWeight.Bold else FontWeight.SemiBold))
            }
        }
    }
}
