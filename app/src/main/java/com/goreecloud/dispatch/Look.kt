package com.goreecloud.dispatch

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** The colors of the approved drawings. They come from the Dispatch icon. */
@Immutable
data class Look(
    val dark: Boolean, val ground: Color, val ink: Color, val soft: Color, val line: Color, val tint: Color,
    val button: Color, val onButton: Color, val front: Color, val onFront: Color, val onFrontSoft: Color,
    val accent: Color, val left: Color, val right: Color, val warn: Color)

val LightLook = Look(false, Color(0xFFFFFAF3), Color(0xFF2B160C), Color(0xFF6B5344), Color(0xFFEADBCB), Color(0xFFFFEFDA),
    Color(0xFF4A2818), Color(0xFFFFF3E2), Color(0xFF4A2818), Color(0xFFFFF3E2), Color(0xFFE9CFB2),
    Color(0xFF0E6B5E), Color(0xFFFF9A3D), Color(0xFF4FC3B0), Color(0xFFA3420A))
val DarkLook = Look(true, Color(0xFF1B120C), Color(0xFFF8E9D6), Color(0xFFC9B29C), Color(0xFF3A2A1E), Color(0xFF2D1F15),
    Color(0xFFF3DEC4), Color(0xFF2B160C), Color(0xFFF3DEC4), Color(0xFF2B160C), Color(0xFF6B5344),
    Color(0xFF74D9C7), Color(0xFFF08A2E), Color(0xFF43B09E), Color(0xFFFFB071))

val LocalLook = staticCompositionLocalOf { LightLook }

@Composable
fun DispatchTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val look = if (dark) DarkLook else LightLook
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(primary = look.button, onPrimary = look.onButton, secondary = look.accent, onSecondary = look.ground,
        background = look.ground, onBackground = look.ink, surface = look.ground, onSurface = look.ink,
        surfaceVariant = look.tint, onSurfaceVariant = look.soft, outline = look.soft, outlineVariant = look.line, error = look.warn)
    CompositionLocalProvider(LocalLook provides look) { MaterialTheme(colorScheme = scheme, content = content) }
}

/** Line icons of the drawings, 24 by 24. */
object Glyph {
    private fun line(path: String, width: Float = 2.2f, mirror: Boolean = false) =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f, autoMirror = mirror)
            .addPath(PathParser().parsePathString(path).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
    val close by lazy { line("M6 6L18 18M18 6L6 18") }
    val back by lazy { line("M15 5L8 12L15 19", mirror = true) }
    val look by lazy { line("M16.5 10.5A6 6 0 1 1 4.5 10.5A6 6 0 1 1 16.5 10.5ZM15 15L20 20") }
    val page by lazy { line("M6 3.5H14L18 7.5V20.5H6ZM14 3.5V7.5H18", 2f) }
    /** The link of the icon, drawn in a box of 56 by 56. */
    val link by lazy {
        ImageVector.Builder(defaultWidth = 56.dp, defaultHeight = 56.dp, viewportWidth = 56f, viewportHeight = 56f)
            .addGroup(rotate = -45f, pivotX = 28f, pivotY = 28f)
            .addPath(PathParser().parsePathString("M23 19.5H15.5A8.5 8.5 0 0 0 15.5 36.5H23M33 19.5H40.5A8.5 8.5 0 0 1 40.5 36.5H33M20 28H36").toNodes(),
                stroke = SolidColor(Color.Black), strokeLineWidth = 6.4f, strokeLineCap = StrokeCap.Round)
            .clearGroup().build()
    }
}
