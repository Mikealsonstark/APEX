package com.example.apex.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apex.R

// Apex brand palette: night-corridor dark with racing green accents.
val ApexGreen = Color(0xFF00D26A)
val ApexGreenDim = Color(0xFF3DE29B)
val ApexAlert = Color(0xFFFF4E50)
val ApexAmber = Color(0xFFFFB454)

/** Available visual styles, selectable on the Settings tab. */
enum class AppTheme(
    val label: String,
    val description: String,
    val isLight: Boolean,
    val previewBg: Color,
    val previewAccent: Color,
) {
    APEX_GREEN(
        "Apex Green",
        "Dark racing green — the original",
        isLight = false,
        previewBg = Color(0xFF111A2E),
        previewAccent = ApexGreen,
    ),
    MINIMAL_VINTAGE(
        "Minimal Vintage",
        "Warm paper, ink borders, sunburst orange",
        isLight = true,
        previewBg = Color(0xFFFAEFDF),
        previewAccent = Color(0xFFE4572E),
    ),
    RETRO_FUTURE(
        "Retro-Futuristic",
        "Black chrome, red signals, HUD vibes",
        isLight = false,
        previewBg = Color(0xFF151010),
        previewAccent = Color(0xFFE8532B),
    ),
    SKEUOMORPH(
        "Skeuomorphic",
        "Soft light panels with tactile roundness",
        isLight = true,
        previewBg = Color(0xFFEDF1F7),
        previewAccent = Color(0xFFFF5A2C),
    ),
}

private val DarkColors = darkColorScheme(
    primary = ApexGreen,
    onPrimary = Color(0xFF04110B),
    secondary = ApexGreenDim,
    onSecondary = Color(0xFF04110B),
    tertiary = ApexAmber,
    onTertiary = Color(0xFF1B1204),
    error = ApexAlert,
    onError = Color(0xFF1B0404),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFE7EEF9),
    surface = Color(0xFF111A2E),
    onSurface = Color(0xFFE7EEF9),
    surfaceVariant = Color(0xFF1B2540),
    onSurfaceVariant = Color(0xFF97A3B8),
    outline = Color(0xFF2A3550),
    outlineVariant = Color(0xFF242E48),
)

/** Minimal Vintage: warm cream paper, ink text, thin squared borders. */
private val VintageColors = lightColorScheme(
    primary = Color(0xFFE4572E),
    onPrimary = Color(0xFFFFF6EC),
    secondary = Color(0xFFC98A4B),
    onSecondary = Color(0xFF2D2117),
    tertiary = Color(0xFFF2A93B),
    onTertiary = Color(0xFF2D2117),
    error = Color(0xFFC0392B),
    onError = Color(0xFFFFF6EC),
    background = Color(0xFFFBF3EA),
    onBackground = Color(0xFF2D2117),
    surface = Color(0xFFFFF9F2),
    onSurface = Color(0xFF2D2117),
    surfaceVariant = Color(0xFFF3E7D8),
    onSurfaceVariant = Color(0xFF8A7462),
    outline = Color(0xFFD9C3AC),
    outlineVariant = Color(0xFFE2D2BE),
)

/** Retro-Futuristic: near-black chrome, red-orange signal accents. */
private val RetroColors = darkColorScheme(
    primary = Color(0xFFE8532B),
    onPrimary = Color(0xFF0A0808),
    secondary = Color(0xFFC9A87C),
    onSecondary = Color(0xFF0A0808),
    tertiary = Color(0xFFEFA94A),
    onTertiary = Color(0xFF0A0808),
    error = Color(0xFFFF3B30),
    onError = Color(0xFF200A05),
    background = Color(0xFF0A0808),
    onBackground = Color(0xFFEAD9C7),
    surface = Color(0xFF151010),
    onSurface = Color(0xFFEAD9C7),
    surfaceVariant = Color(0xFF231713),
    onSurfaceVariant = Color(0xFFB09784),
    outline = Color(0xFF4A2E20),
    outlineVariant = Color(0xFF332017),
)

/** Skeuomorphic: soft light panels, tactile coral accents. */
private val SkeuoColors = lightColorScheme(
    primary = Color(0xFFFF5A2C),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF7A87A0),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFF2A93B),
    onTertiary = Color(0xFF2A3450),
    error = Color(0xFFE5484D),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFE2E7F0),
    onBackground = Color(0xFF2A3450),
    surface = Color(0xFFEDF1F7),
    onSurface = Color(0xFF2A3450),
    surfaceVariant = Color(0xFFDFE5EE),
    onSurfaceVariant = Color(0xFF6A7590),
    outline = Color(0xFFC6CEDC),
    outlineVariant = Color(0xFFCBD3E0),
)

private val DefaultShapes = Shapes()
private val SquaredShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(5.dp),
    large = RoundedCornerShape(7.dp),
    extraLarge = RoundedCornerShape(9.dp),
)
private val TactileShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private fun monoType() = Typography().let { base ->
    base.copy(
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.Monospace),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.sp),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Monospace),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Monospace),
    )
}

/** Pixelify Sans (static instances) — the Retro-Futuristic identity font. */
private val PixelifyFamily = FontFamily(
    Font(R.font.pixelify_400, FontWeight.Normal),
    Font(R.font.pixelify_500, FontWeight.Medium),
    Font(R.font.pixelify_600, FontWeight.SemiBold),
    Font(R.font.pixelify_700, FontWeight.Bold),
)

/** Geo — the Skeuomorphic identity font (regular only; weights synthesize). */
private val GeoFamily = FontFamily(Font(R.font.geo))

private fun withFont(base: Typography, family: FontFamily) = base.copy(
    displayLarge = base.displayLarge.copy(fontFamily = family),
    displayMedium = base.displayMedium.copy(fontFamily = family),
    displaySmall = base.displaySmall.copy(fontFamily = family),
    headlineLarge = base.headlineLarge.copy(fontFamily = family),
    headlineMedium = base.headlineMedium.copy(fontFamily = family),
    headlineSmall = base.headlineSmall.copy(fontFamily = family),
    titleLarge = base.titleLarge.copy(fontFamily = family),
    titleMedium = base.titleMedium.copy(fontFamily = family),
    titleSmall = base.titleSmall.copy(fontFamily = family),
    bodyLarge = base.bodyLarge.copy(fontFamily = family),
    bodyMedium = base.bodyMedium.copy(fontFamily = family),
    bodySmall = base.bodySmall.copy(fontFamily = family),
    labelLarge = base.labelLarge.copy(fontFamily = family),
    labelMedium = base.labelMedium.copy(fontFamily = family),
    labelSmall = base.labelSmall.copy(fontFamily = family),
)

/**
 * Applies one of the four selectable styles. The app originally shipped
 * dark-only (it is used inside cars); the light styles are for daylight.
 */
@Composable
fun ApexTheme(
    theme: AppTheme = AppTheme.APEX_GREEN,
    content: @Composable () -> Unit,
) {
    when (theme) {
        AppTheme.APEX_GREEN -> MaterialTheme(
            colorScheme = DarkColors,
            shapes = DefaultShapes,
            content = content,
        )
        AppTheme.MINIMAL_VINTAGE -> MaterialTheme(
            colorScheme = VintageColors,
            shapes = SquaredShapes,
            typography = monoType(),
            content = content,
        )
        AppTheme.RETRO_FUTURE -> MaterialTheme(
            colorScheme = RetroColors,
            shapes = SquaredShapes,
            typography = withFont(Typography(), PixelifyFamily),
            content = content,
        )
        AppTheme.SKEUOMORPH -> MaterialTheme(
            colorScheme = SkeuoColors,
            shapes = TactileShapes,
            typography = withFont(Typography(), GeoFamily),
            content = content,
        )
    }
}
