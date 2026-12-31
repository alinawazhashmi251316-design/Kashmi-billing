package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// Kashmi Electric Store brand palette (preserved from original CSS variables)
val KashmiPrimary = Color(0xFF0F296B)
val KashmiPrimaryBright = Color(0xFF1D4ED8)
val KashmiAccentTeal = Color(0xFF0F766E)
val KashmiBackground = Color(0xFFEEF2F7)
val KashmiSurface = Color(0xFFFFFFFF)
val KashmiSurfaceSoft = Color(0xFFF8FAFC)
val KashmiIceBlue = Color(0xFFEFF6FF)
val KashmiIceBorder = Color(0xFFDBEAFE)
val KashmiInk = Color(0xFF0F172A)
val KashmiBodySlate = Color(0xFF334155)
val KashmiMuted = Color(0xFF64748B)
val KashmiLine = Color(0xFFCBD5E1)
val KashmiSubtleLine = Color(0xFFE2E8F0)
val KashmiDanger = Color(0xFFDC2626)
val KashmiDangerBg = Color(0xFFFEE2E2)
val KashmiWhatsApp = Color(0xFF16A34A)
val KashmiSaveBlue = Color(0xFF0369A1)
val KashmiNeutralButton = Color(0xFF475569)

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val NotoNastaliqUrdu = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal)
)

private val KashmiLightColorScheme = lightColorScheme(
    primary = KashmiPrimary,
    onPrimary = Color.White,
    primaryContainer = KashmiIceBlue,
    onPrimaryContainer = KashmiPrimary,
    secondary = KashmiAccentTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF0F4C46),
    tertiary = KashmiPrimaryBright,
    onTertiary = Color.White,
    tertiaryContainer = KashmiIceBorder,
    onTertiaryContainer = KashmiPrimary,
    background = KashmiBackground,
    onBackground = KashmiInk,
    surface = KashmiSurface,
    onSurface = KashmiInk,
    surfaceVariant = KashmiSurfaceSoft,
    onSurfaceVariant = KashmiMuted,
    outline = KashmiLine,
    outlineVariant = KashmiSubtleLine,
    error = KashmiDanger,
    onError = Color.White,
    errorContainer = KashmiDangerBg,
    onErrorContainer = KashmiDanger
)

val KashmiTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.2.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 14.sp
    )
)

val KashmiShapes = Shapes(
    small = RoundedCornerShape(9.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun KashmiBillingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KashmiLightColorScheme,
        typography = KashmiTypography,
        shapes = KashmiShapes,
        content = content
    )
}
