package com.vikasdeswal.goofyfish.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.vikasdeswal.goofyfish.R

/** goofyfish yellow (DECISIONS.md). */
val GoofyYellow = Color(0xFFFDE68A)
val GoofyYellowDeep = Color(0xFFF59E0B)
val OffWhite = Color(0xFFFFFCF3)
val Ink = Color(0xFF1C1917)
val InkSoft = Color(0xFF57534E)

/** Balsamiq Sans, converted from upstream public/fonts/balsamiq-sans.woff2 by sync-games.sh. */
val Balsamiq = FontFamily(Font(R.font.balsamiq_sans, FontWeight.Normal))

private val colors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    secondary = GoofyYellowDeep,
    secondaryContainer = GoofyYellow,
    onSecondaryContainer = Ink,
    background = OffWhite,
    onBackground = Ink,
    surface = OffWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF5F0E1),
    onSurfaceVariant = InkSoft,
    surfaceContainerLow = Color.White,
    outlineVariant = Color(0xFFE7E1CF),
)

private val typography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontFamily = Balsamiq),
        titleLarge = titleLarge.copy(fontFamily = Balsamiq),
        titleMedium = titleMedium.copy(fontFamily = Balsamiq),
    )
}

/** The launcher is always light (off-white + yellow), matching the games' white backgrounds. */
@Composable
fun GoofyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
