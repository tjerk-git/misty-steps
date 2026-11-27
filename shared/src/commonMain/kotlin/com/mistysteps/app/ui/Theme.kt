package com.mistysteps.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography

val Ink = Color(0xFF2E3550)
val Dusk = Color(0xFF5B6B8C)
val Frost = Color(0xF2FAFBFF)
val Ember = Color(0xFFB4536A)

/** The one accent: the main button on a screen or sheet (start wandering, place, save, continue). Teal, white text reads at 4.8:1. */
val Accent = Color(0xFF18806F)

/**
 * The type scale: a golden-ratio scale (each step 1.618 times the one before) around a 16 sp body, as on typescale.com.
 * Four sizes carry the whole app: [caption] for fine print and labels, [body] for everything you read, [title] for
 * headings and [headline] for the big numbers. Never use all caps: write words as they are, with a capital first letter.
 */
object MistyType {
    private const val RATIO = 1.618f
    private const val BASE = 16f

    /** 9.9 sp: fine print and small labels. */
    val caption: TextUnit = (BASE / RATIO).sp

    /** 16 sp: body text, buttons, list rows. */
    val body: TextUnit = BASE.sp

    /** 25.9 sp: screen and card headings. */
    val title: TextUnit = (BASE * RATIO).sp

    /** 41.9 sp: the big number or headline on a page. */
    val headline: TextUnit = (BASE * RATIO * RATIO).sp

    // Line heights: about 1.4 times the size for fine print, 1.5 for body, 1.25 for large text.
    val captionLine: TextUnit = 14.sp
    val bodyLine: TextUnit = 24.sp
    val titleLine: TextUnit = 32.sp
    val headlineLine: TextUnit = 52.sp
}

/** Material's styles mapped onto the four sizes, so text that sets no size (buttons, dialogs) follows the scale too. */
private val MistyTypography = Typography(
    displayLarge = TextStyle(fontSize = MistyType.headline, lineHeight = MistyType.headlineLine),
    displayMedium = TextStyle(fontSize = MistyType.headline, lineHeight = MistyType.headlineLine),
    displaySmall = TextStyle(fontSize = MistyType.title, lineHeight = MistyType.titleLine),
    headlineLarge = TextStyle(fontSize = MistyType.title, lineHeight = MistyType.titleLine),
    headlineMedium = TextStyle(fontSize = MistyType.title, lineHeight = MistyType.titleLine),
    headlineSmall = TextStyle(fontSize = MistyType.title, lineHeight = MistyType.titleLine),
    titleLarge = TextStyle(fontSize = MistyType.title, lineHeight = MistyType.titleLine),
    titleMedium = TextStyle(fontSize = MistyType.body, lineHeight = MistyType.bodyLine),
    titleSmall = TextStyle(fontSize = MistyType.body, lineHeight = MistyType.bodyLine),
    bodyLarge = TextStyle(fontSize = MistyType.body, lineHeight = MistyType.bodyLine),
    bodyMedium = TextStyle(fontSize = MistyType.body, lineHeight = MistyType.bodyLine),
    bodySmall = TextStyle(fontSize = MistyType.caption, lineHeight = MistyType.captionLine),
    labelLarge = TextStyle(fontSize = MistyType.body, lineHeight = MistyType.bodyLine),
    labelMedium = TextStyle(fontSize = MistyType.caption, lineHeight = MistyType.captionLine),
    labelSmall = TextStyle(fontSize = MistyType.caption, lineHeight = MistyType.captionLine),
)

@Composable
fun MistyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        typography = MistyTypography,
        colorScheme = lightColorScheme(
            primary = Ink,
            onPrimary = Color.White,
            secondary = Dusk,
            surface = Frost,
            onSurface = Ink,
        ),
        content = content,
    )
}
