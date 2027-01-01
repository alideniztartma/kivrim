package me.alideniz.kivrim

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// The typefaces of alideniz.me: Bricolage Grotesque, Manrope and DM Mono.
// Static cuts, with their axis values listed in docs/TASARIM.md.
internal val KivrimText = FontFamily(
    Font(R.font.kivrim_text,FontWeight.Normal),
    Font(R.font.kivrim_text_medium,FontWeight.Medium),
    Font(R.font.kivrim_text_semibold,FontWeight.SemiBold))
internal val KivrimTitle = FontFamily(Font(R.font.kivrim_title,FontWeight.Bold))
internal val KivrimMono = FontFamily(Font(R.font.kivrim_mono,FontWeight.Normal))

// Material's tracking is tuned for Roboto. Manrope is already open, so drop it.
private fun TextStyle.text() = copy(fontFamily=KivrimText,letterSpacing=0.sp)
private fun TextStyle.title() = copy(fontFamily=KivrimTitle,fontWeight=FontWeight.Bold,letterSpacing=(-0.3).sp)

// Every style is set, so dialogs, menus and buttons follow without extra work.
internal val KivrimType = Typography().run {
    copy(displayLarge=displayLarge.title(),displayMedium=displayMedium.title(),displaySmall=displaySmall.title(),
        headlineLarge=headlineLarge.title(),headlineMedium=headlineMedium.title(),headlineSmall=headlineSmall.title(),
        titleLarge=titleLarge.title(),titleMedium=titleMedium.text(),titleSmall=titleSmall.text(),
        bodyLarge=bodyLarge.text(),bodyMedium=bodyMedium.text(),bodySmall=bodySmall.text(),
        labelLarge=labelLarge.text(),labelMedium=labelMedium.text(),labelSmall=labelSmall.text())
}
