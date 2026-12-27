package com.goreecloud.dispatch

import android.app.Activity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
fun MainButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val look = LocalLook.current
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 58.dp), enabled = enabled, shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = look.button, contentColor = look.onButton,
            disabledContainerColor = look.line, disabledContentColor = look.soft)) {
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
    DisposableEffect(overShade, dark) {
        val bars = (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        val before = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = !overShade && !dark
        bars?.isAppearanceLightNavigationBars = !dark
        // A sheet over a page gives the page its clock back.
        onDispose { if (bars != null && before != null) bars.isAppearanceLightStatusBars = before }
    }
}

/** A labelled switch. The whole row is the control. */
@Composable
fun SwitchRow(title: String, note: String, on: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, change: (Boolean) -> Unit) {
    val look = LocalLook.current
    val knob by animateDpAsState(if (on) 26.dp else 4.dp, label = "knob")
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = change), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, color = look.ink, style = words(16, 22, FontWeight.SemiBold))
            Text(note, color = look.soft, style = words(14, 20))
        }
        Box(Modifier.size(54.dp, 32.dp).clip(CircleShape).background(if (on) look.accent else look.soft)) {
            Box(Modifier.offset(x = knob, y = 5.dp).size(22.dp).background(look.ground, CircleShape))
        }
    }
}

/** The round mark of a choice in a list. */
@Composable
private fun Mark(on: Boolean) {
    val look = LocalLook.current
    Box(Modifier.padding(end = 4.dp).size(26.dp).border(2.5.dp, if (on) look.accent else look.soft, CircleShape), Alignment.Center) {
        if (on) Box(Modifier.size(12.dp).background(look.accent, CircleShape))
    }
}

/** One of several answers. */
@Composable
fun PickRow(title: String, note: String, on: Boolean, choose: () -> Unit) {
    val look = LocalLook.current
    Column(Modifier.fillMaxWidth().selectable(on, role = Role.RadioButton, onClick = choose)) {
        HairLine()
        Row(Modifier.fillMaxWidth().heightIn(min = 67.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 16.dp)) {
                Text(title, color = look.ink, style = words(18, 24, FontWeight.SemiBold))
                if (note.isNotEmpty()) Text(note, color = look.soft, style = words(14, 20))
            }
            Mark(on)
        }
    }
}

/** A line that leads somewhere. */
@Composable
fun GoRow(title: String, note: String, end: String? = null, onClick: () -> Unit) {
    val look = LocalLook.current
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        HairLine()
        Row(Modifier.fillMaxWidth().heightIn(min = 59.dp).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 14.dp)) {
                Text(title, color = look.ink, style = words(17, 23, FontWeight.SemiBold))
                if (note.isNotEmpty()) Text(note, color = look.soft, style = words(14, 20))
            }
            if (end == null) Icon(Glyph.go, null, Modifier.size(20.dp), tint = look.soft)
            else Text(end, color = look.accent, style = words(15, 20, FontWeight.Bold))
        }
    }
}

@Composable
fun Small(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, color = LocalLook.current.soft, style = words(15, 20, FontWeight.Bold))

/** One line or more of text to type, on the soft ground of the drawings. */
@Composable
fun Typed(value: String, change: (String) -> Unit, name: String, modifier: Modifier = Modifier, hint: String = "", lines: Int = 1,
          keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default, end: @Composable () -> Unit = { }) {
    val look = LocalLook.current
    val style = words(17, 24).copy(color = look.ink)
    BasicTextField(value, change, modifier.semantics { contentDescription = name }, textStyle = style, singleLine = lines == 1, minLines = lines,
        maxLines = if (lines == 1) 1 else 8, keyboardOptions = keyboard, keyboardActions = actions, cursorBrush = SolidColor(look.accent)) { field ->
        Row(Modifier.fillMaxWidth().background(look.tint, RoundedCornerShape(if (lines == 1) 29.dp else 24.dp)).heightIn(min = if (lines == 1) 58.dp else 52.dp)
            .padding(start = if (lines == 1) 22.dp else 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            // A long text ends before the button beside it, not against it.
            Box(Modifier.weight(1f).padding(end = if (lines == 1) 12.dp else 0.dp).padding(vertical = if (lines == 1) 0.dp else 8.dp)) {
                if (value.isEmpty() && hint.isNotEmpty()) Text(hint, Modifier.clearAndSetSemantics { }, color = look.soft, style = words(17, 24))
                field()
            }
            end()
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
            Mark(chosen)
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
