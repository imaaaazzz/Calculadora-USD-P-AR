package app.currencyconvert.pen2ars.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val Background = Color(0xFFF5F6F8)
    val Surface = Color.White
    val Ink = Color(0xFF14181F)
    val Muted = Color(0xFF5B6472)
    val Line = Color(0xFFE3E7ED)
    val Primary = Color(0xFF0F6CBD)
    val KeyFn = Color(0xFFE9ECF1)
    val Navy = Color(0xFF0B2545)
    val NavyMuted = Color(0xFFA9B8CF)
    val Ok = Color(0xFF15803D)
    val Warn = Color(0xFF9A5B00)
    val WarnBg = Color(0xFFFFF3DC)
    val Off = Color(0xFFB42318)
    val OffBg = Color(0xFFFDECEA)
}

private val Scheme = lightColorScheme(
    primary = AppColors.Primary,
    onPrimary = Color.White,
    background = AppColors.Background,
    onBackground = AppColors.Ink,
    surface = AppColors.Surface,
    onSurface = AppColors.Ink,
    onSurfaceVariant = AppColors.Muted,
)

@Composable
fun CurrencyConvertTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Typography(), content = content)
}
