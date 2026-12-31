package com.stevecorner65.miro.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.stevecorner65.miro.core.model.AppLanguage
import com.stevecorner65.miro.core.model.UiProfile

private val DartotsuColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF06201D),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    background = Color(0xFF0B1117),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF111923),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF1B2635),
    onSurfaceVariant = Color(0xFF9FB0C4),
    outline = Color(0xFF304156),
)

private val YugenColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF1E3A8A),
    background = Color(0xFF110F18),
    onBackground = Color(0xFFF3EFFA),
    surface = Color(0xFF191625),
    onSurface = Color(0xFFF3EFFA),
    surfaceVariant = Color(0xFF272238),
    onSurfaceVariant = Color(0xFFB7AECB),
    outline = Color(0xFF453D5F),
)

private val YorumiColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFB7185),
    onPrimary = Color(0xFF3B0712),
    primaryContainer = Color(0xFF881337),
    onPrimaryContainer = Color(0xFFFFE4E6),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF422006),
    background = Color(0xFF0A0A0C),
    onBackground = Color(0xFFFAF5F6),
    surface = Color(0xFF141317),
    onSurface = Color(0xFFFAF5F6),
    surfaceVariant = Color(0xFF231F26),
    onSurfaceVariant = Color(0xFFC8BFC6),
    outline = Color(0xFF3F3640),
)

private fun shapesForProfile(profile: UiProfile): Shapes = when (profile) {
    UiProfile.DARTOTSU -> Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
    )
    UiProfile.YUGEN -> Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
    )
    UiProfile.YORUMI -> Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
    )
}

private val MiroTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
)

@Composable
fun MiroTheme(
    profile: UiProfile,
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (profile) {
        UiProfile.DARTOTSU -> DartotsuColorScheme
        UiProfile.YUGEN -> YugenColorScheme
        UiProfile.YORUMI -> YorumiColorScheme
    }
    val direction = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MiroTypography,
            shapes = shapesForProfile(profile),
            content = content,
        )
    }
}
