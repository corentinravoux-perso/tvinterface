package fr.tvinterface.calme.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import fr.tvinterface.calme.R

object Palette {
    /** Behind the photograph while it loads. */
    val Night = Color(0xFF141917)

    /** Text: a warm paper white, never pure white on a TV panel. */
    val Paper = Color(0xFFF3EFE6)
    val Lichen = Color(0xFFD9C79A)
}

/** A soft shadow under all text, so it holds on bright skies. */
private val Lift = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 1f), blurRadius = 10f)

@OptIn(ExperimentalTextApi::class)
private fun fraunces(weight: Int, opticalSize: Float) = FontFamily(
    Font(
        R.font.fraunces,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.Setting("opsz", opticalSize),
            FontVariation.Setting("SOFT", 100f),
        ),
    ),
)

@OptIn(ExperimentalTextApi::class)
private fun karla(weight: Int) = FontFamily(
    Font(
        R.font.karla,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    ),
)

private fun style(family: FontFamily, size: Float, spacing: Float = 0f, alpha: Float = 1f) = TextStyle(
    fontFamily = family,
    fontSize = size.sp,
    letterSpacing = spacing.em,
    color = Palette.Paper.copy(alpha = alpha),
    shadow = Lift,
)

object Type {
    val Clock = style(fraunces(300, 144f), 64f, -0.02f)
    val Date = style(karla(400), 15f, 0.01f, 0.85f)
    val Entry = style(fraunces(380, 36f), 25f, -0.005f)
    val Settings = style(karla(500), 15f, 0.02f)
    val Note = style(karla(400), 12f)
    val Place = style(fraunces(400, 24f), 15f)
}
