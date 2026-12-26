package io.github.dhritishkalita.digit.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.dhritishkalita.digit.R

/** 100% SIL Open Font License 1.1 typography stack — zero proprietary fonts. */
object DigitFonts {
    val Display = FontFamily(
        Font(R.font.antonio_regular, FontWeight.Normal),
        Font(R.font.antonio_bold, FontWeight.Bold)
    )

    val Body = FontFamily(
        Font(R.font.plus_jakarta_regular, FontWeight.Normal),
        Font(R.font.plus_jakarta_bold, FontWeight.Bold)
    )

    val Mono = FontFamily(
        Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(R.font.jetbrains_mono_extrabold, FontWeight.ExtraBold)
    )
}
