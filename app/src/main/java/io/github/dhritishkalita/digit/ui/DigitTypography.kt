package io.github.dhritishkalita.digit.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.dhritishkalita.digit.R

/**
 * 100% SIL Open Font License 1.1 typography pairing:
 * - Hero3D: Big Shoulders Display (matches the 3D extruded glyph meshes)
 * - Display / Body: Schibsted Grotesk (UI, headings, cards, Settings, dialogs)
 * - Mono: Google Sans Code (expression tape, keypad, technical readouts & history)
 */
object DigitFonts {
    val Hero3D = FontFamily(
        Font(R.font.big_shoulders_display_bold, FontWeight.Bold),
        Font(R.font.big_shoulders_display_extrabold, FontWeight.ExtraBold),
        Font(R.font.big_shoulders_display_black, FontWeight.Black)
    )

    val Display = FontFamily(
        Font(R.font.schibsted_grotesk_semibold, FontWeight.SemiBold),
        Font(R.font.schibsted_grotesk_bold, FontWeight.Bold),
        Font(R.font.schibsted_grotesk_extrabold, FontWeight.ExtraBold)
    )

    val Body = FontFamily(
        Font(R.font.schibsted_grotesk_regular, FontWeight.Normal),
        Font(R.font.schibsted_grotesk_semibold, FontWeight.SemiBold),
        Font(R.font.schibsted_grotesk_bold, FontWeight.Bold)
    )

    val Mono = FontFamily(
        Font(R.font.google_sans_code_regular, FontWeight.Normal),
        Font(R.font.google_sans_code_semibold, FontWeight.SemiBold),
        Font(R.font.google_sans_code_bold, FontWeight.Bold),
        Font(R.font.google_sans_code_extrabold, FontWeight.ExtraBold)
    )
}
