package th.family.slipledger.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val sans =
    FontFamily(
        Font(R.font.plex_sans_regular, FontWeight.Normal),
        Font(R.font.plex_sans_medium, FontWeight.Medium),
    )

val blinker = FontFamily(Font(R.font.blinker_semibold, FontWeight.SemiBold))
val bitcount = FontFamily(Font(R.font.bitcount_single, FontWeight.SemiBold))
val serif = FontFamily(Font(R.font.instrument_serif))
val mono =
    FontFamily(
        Font(R.font.plex_mono_regular, FontWeight.Normal),
        Font(R.font.plex_mono, FontWeight.Medium),
    )
/** Default lime accent. */
val accent = Color(0xFFD4F55B)

/** Dark ink used on light backgrounds. */
val darkInk = Color(0xFF1C1C1C)
val graphColors = listOf(accent, Color(0xFFAEB9FF), Color(0xFFFFDD61), Color(0xFFFF8A65))

data class AppTheme(val name: String, val blue: Boolean, val stops: List<Pair<Float, Color>>) {
    val accent: Color
        get() = if (blue) Color(0xFF8FA4FF) else th.family.slipledger.designsystem.accent

    val brush: Brush
        get() = Brush.verticalGradient(*stops.toTypedArray())

    val ink: Color
        get() = if (stops.first().second.luminance() < .18f) Color.White else darkInk
}

val appThemes =
    listOf(
        AppTheme("Mist", false, listOf(0.29f to Color(0xFFABABAB), 0.86f to Color(0xFF555555))),
        AppTheme(
            "Graphite",
            false,
            listOf(
                0.21f to Color(0xFF080808),
                0.8f to Color(0xFF545454),
                1.0f to Color(0xFFABABAB),
            ),
        ),
        AppTheme(
            "Dusk",
            false,
            listOf(
                0.15f to Color(0xFF120E24),
                0.6f to Color(0xFF3D3470),
                1.0f to Color(0xFFA79FD6),
            ),
        ),
        AppTheme(
            "Deep sea",
            false,
            listOf(
                0.12f to Color(0xFF04161D),
                0.6f to Color(0xFF1E4B57),
                1.0f to Color(0xFF86B6C0),
            ),
        ),
        AppTheme(
            "Blue grey",
            false,
            listOf(
                0.14f to Color(0xFF27313D),
                0.6f to Color(0xFF56677C),
                1.0f to Color(0xFFB3C0CF),
            ),
        ),
        AppTheme(
            "Lime haze",
            false,
            listOf(0.1f to Color(0xFFE9F3BE), 0.6f to Color(0xFFBFD08A), 1.0f to Color(0xFF7E8C5A)),
        ),
        AppTheme(
            "Blush",
            false,
            listOf(0.1f to Color(0xFFF2E4E1), 0.6f to Color(0xFFCDB0AC), 1.0f to Color(0xFF7B6461)),
        ),
        AppTheme(
            "Cloud",
            true,
            listOf(0.1f to Color(0xFFF7F7FA), 0.6f to Color(0xFFE6E9F7), 1.0f to Color(0xFFC9D0F2)),
        ),
        AppTheme(
            "Periwinkle",
            true,
            listOf(0.1f to Color(0xFFE9EDFF), 0.6f to Color(0xFFB7C2FA), 1.0f to Color(0xFF7D8FE8)),
        ),
        AppTheme(
            "Lilac",
            true,
            listOf(0.1f to Color(0xFFF4EEFB), 0.6f to Color(0xFFD9C8F2), 1.0f to Color(0xFFA68CE0)),
        ),
        AppTheme(
            "Indigo",
            true,
            listOf(
                0.14f to Color(0xFF0C1030),
                0.6f to Color(0xFF283A9C),
                1.0f to Color(0xFF9AA8EE),
            ),
        ),
        AppTheme(
            "Violet",
            true,
            listOf(
                0.14f to Color(0xFF160C38),
                0.6f to Color(0xFF4B34B8),
                1.0f to Color(0xFFD7B6F0),
            ),
        ),
        AppTheme(
            "Ocean",
            true,
            listOf(
                0.12f to Color(0xFF06173A),
                0.6f to Color(0xFF1E4FB8),
                1.0f to Color(0xFFA9C7F5),
            ),
        ),
        AppTheme(
            "Midnight",
            true,
            listOf(
                0.2f to Color(0xFF05060F),
                0.75f to Color(0xFF1A1F4D),
                1.0f to Color(0xFF6A76C9),
            ),
        ),
    )
val LocalAppTheme = staticCompositionLocalOf { appThemes.first() }

val prototypeTypography =
    Typography(
        displayLarge =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = bitcount,
                fontWeight = FontWeight.SemiBold,
                fontSize = 52.sp,
            ),
        displayMedium =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = bitcount,
                fontWeight = FontWeight.SemiBold,
                fontSize = 42.sp,
            ),
        displaySmall =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = bitcount,
                fontWeight = FontWeight.SemiBold,
                fontSize = 34.sp,
            ),
        headlineLarge =
            TextStyle(fontSynthesis = FontSynthesis.None, fontFamily = serif, fontSize = 32.sp),
        headlineMedium =
            TextStyle(fontSynthesis = FontSynthesis.None, fontFamily = serif, fontSize = 28.sp),
        headlineSmall =
            TextStyle(fontSynthesis = FontSynthesis.None, fontFamily = serif, fontSize = 24.sp),
        titleLarge =
            TextStyle(fontSynthesis = FontSynthesis.None, fontFamily = serif, fontSize = 22.sp),
        titleMedium =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = sans,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
            ),
        titleSmall =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
            ),
        bodyLarge =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
            ),
        bodyMedium =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
            ),
        bodySmall =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
            ),
        labelLarge =
            TextStyle(
                fontSynthesis = FontSynthesis.None,
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
            ),
        labelMedium =
            TextStyle(fontSynthesis = FontSynthesis.None, fontFamily = mono, fontSize = 11.sp),
        labelSmall =
            TextStyle(fontSynthesis = FontSynthesis.None, fontFamily = mono, fontSize = 10.sp),
    )

/** Reference ink is sampled at each element's vertical position, not only at the top. */
fun AppTheme.inkAt(y: Float): Color {
    val point = (y / 844f).coerceIn(0f, 1f)
    val right = stops.indexOfFirst { it.first >= point }
    val color =
        when {
            right == 0 -> stops.first().second
            right < 0 -> stops.last().second
            else -> {
                val a = stops[right - 1]
                val b = stops[right]
                lerp(a.second, b.second, (point - a.first) / (b.first - a.first))
            }
        }
    return if (color.luminance() < .18f) Color.White else darkInk
}
