package io.github.dhritishkalita.digit.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.dhritishkalita.digit.R

/** 100% SIL Open Font License 1.1 Google Sans Code monospace typography stack. */
object DigitFonts {
    val Display = FontFamily(
        Font(R.font.google_sans_code_regular, FontWeight.Normal),
        Font(R.font.google_sans_code_semibold, FontWeight.SemiBold),
        Font(R.font.google_sans_code_bold, FontWeight.Bold),
        Font(R.font.google_sans_code_extrabold, FontWeight.ExtraBold)
    )

    val Body = FontFamily(
        Font(R.font.google_sans_code_regular, FontWeight.Normal),
        Font(R.font.google_sans_code_semibold, FontWeight.SemiBold),
        Font(R.font.google_sans_code_bold, FontWeight.Bold)
    )

    val Mono = FontFamily(
        Font(R.font.google_sans_code_regular, FontWeight.Normal),
        Font(R.font.google_sans_code_semibold, FontWeight.SemiBold),
        Font(R.font.google_sans_code_bold, FontWeight.Bold),
        Font(R.font.google_sans_code_extrabold, FontWeight.ExtraBold)
    )
}
