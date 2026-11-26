package dev.zoltex.h2eau.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.zoltex.h2eau.R

object H2Colors {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Accent = Color(0xFF6EC1FF)
    val AccentLight = Color(0xFFBFE6FF)
    val AccentDark = Color(0xFF2B6A96)
    val Grey = Color(0xFF8A8A8A)
    val GreyDim = Color(0xFF666666)
    val LockedBody = Color(0xFF2C2C2C)
    val LockedDetail = Color(0xFF4A4A4A)
    val Border = White.copy(alpha = 0.12f)
    val BorderSoft = White.copy(alpha = 0.08f)
    val BorderStrong = White.copy(alpha = 0.25f)
    val Fill = White.copy(alpha = 0.08f)
}

@OptIn(ExperimentalTextApi::class)
private fun variable(resource: Int, weight: Int) =
    Font(resource, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val Unbounded = FontFamily(variable(R.font.unbounded, 800))

val Inter = FontFamily(
    variable(R.font.inter, 400),
    variable(R.font.inter, 500),
    variable(R.font.inter, 600),
    variable(R.font.inter, 700),
)

object H2Type {
    private const val TABULAR = "tnum"

    val Brand = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight(800), fontSize = 20.sp, color = H2Colors.White)
    val Hero = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight(800), fontSize = 58.sp, lineHeight = 60.sp, fontFeatureSettings = TABULAR, color = H2Colors.White)
    val Title = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight(800), fontSize = 24.sp, lineHeight = 28.sp, color = H2Colors.White)
    val Number = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight(800), fontSize = 18.sp, fontFeatureSettings = TABULAR, color = H2Colors.White)
    val Label = TextStyle(fontFamily = Inter, fontWeight = FontWeight(600), fontSize = 11.sp, letterSpacing = 1.6.sp, color = H2Colors.Grey)
    val Body = TextStyle(fontFamily = Inter, fontWeight = FontWeight(400), fontSize = 15.sp, lineHeight = 21.sp, fontFeatureSettings = TABULAR, color = H2Colors.White)
    val BodyStrong = Body.copy(fontWeight = FontWeight(600))
    val Small = TextStyle(fontFamily = Inter, fontWeight = FontWeight(500), fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = TABULAR, color = H2Colors.Grey)
    val Mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontFeatureSettings = TABULAR, color = H2Colors.Grey)
    val Button = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight(800), fontSize = 15.sp, letterSpacing = 0.5.sp, color = H2Colors.Black)
}

object H2Motion {
    const val FAST = 150
    const val NORMAL = 300
    const val ENTER = 400

    fun <T> snappy(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    fun <T> press(): SpringSpec<T> = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessHigh)
}

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun H2eauTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val colors = darkColorScheme(
        primary = H2Colors.Accent,
        onPrimary = H2Colors.Black,
        secondary = H2Colors.White,
        onSecondary = H2Colors.Black,
        background = H2Colors.Black,
        onBackground = H2Colors.White,
        surface = H2Colors.Black,
        onSurface = H2Colors.White,
        surfaceVariant = H2Colors.Black,
        onSurfaceVariant = H2Colors.Grey,
        surfaceContainer = H2Colors.Black,
        surfaceContainerLow = H2Colors.Black,
        surfaceContainerHigh = H2Colors.Black,
        surfaceContainerHighest = H2Colors.Black,
        outline = H2Colors.Border,
        outlineVariant = H2Colors.BorderSoft,
        error = H2Colors.White,
    )
    val typography = Typography(
        bodyLarge = H2Type.Body,
        bodyMedium = H2Type.Body,
        bodySmall = H2Type.Small,
        labelLarge = H2Type.BodyStrong,
        titleLarge = H2Type.Title,
    )
    MaterialTheme(colorScheme = colors, typography = typography) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides null,
            LocalReduceMotion provides reduceMotion,
            content = content,
        )
    }
}
