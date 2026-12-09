package game.shadowknight.ir.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import game.shadowknight.ir.R

// Pure obsidian shadow & cold silver moonlight palette — ZERO purple/violet/magenta!
val ObsidianVoid = Color(0xFF060608)
val CharcoalDepth = Color(0xFF101216)
val ForgedSteel = Color(0xFF1A1D24)
val SteelBorder = Color(0xFF3A404D)
val AshMuted = Color(0xFF9CA3AF)
val BoneSilver = Color(0xFFE5E7EB)
val MoonlitWhite = Color(0xFFF8FAFC)
val CrimsonBlood = Color(0xFFDC2626)
val HealthEmerald = Color(0xFF16A34A)

// Natural elemental accents strictly for the 4 legendary Tianshang weapons
val EarthBronze = Color(0xFFD4A359)
val FlameAmber = Color(0xFFF97316)
val WindMist = Color(0xFFE2E8F0)
val StormIce = Color(0xFFBAE6FD)
val SoulGold = Color(0xFFEAB308)

val DisplayFontFamily = FontFamily(
    Font(R.font.lalezar, FontWeight.Normal),
    Font(R.font.lalezar, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.Bold),
    Font(R.font.vazirmatn, FontWeight.ExtraBold)
)

private val ShadowColorScheme = darkColorScheme(
    primary = BoneSilver,
    onPrimary = ObsidianVoid,
    primaryContainer = ForgedSteel,
    onPrimaryContainer = MoonlitWhite,
    secondary = EarthBronze,
    onSecondary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = BoneSilver,
    surface = CharcoalDepth,
    onSurface = BoneSilver,
    surfaceVariant = ForgedSteel,
    onSurfaceVariant = AshMuted,
    outline = SteelBorder,
    error = CrimsonBlood,
    onError = MoonlitWhite
)

private val ShadowTypography = Typography(
    displayLarge = TextStyle(fontFamily = DisplayFontFamily, fontSize = 44.sp, lineHeight = 50.sp),
    displayMedium = TextStyle(fontFamily = DisplayFontFamily, fontSize = 34.sp, lineHeight = 40.sp),
    displaySmall = TextStyle(fontFamily = DisplayFontFamily, fontSize = 26.sp, lineHeight = 32.sp),
    headlineMedium = TextStyle(fontFamily = DisplayFontFamily, fontSize = 22.sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    titleSmall = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    bodyMedium = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp)
)

@Composable
fun ShadowKnightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShadowColorScheme,
        typography = ShadowTypography,
        content = content
    )
}
