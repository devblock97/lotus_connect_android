package devblock.tech.lotus_connect_android.ui.theme

import android.app.Activity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class AppExtraColors(
    val background: Color,
    val cardSurface: Color,
    val surfaceElevated: Color,
    val surfaceSheet: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val dividerSubtle: Color,
    val inkSolid: Color,
    val inkMuted: Color,
    val userBubbleBg: Color,
    val userBubbleFg: Color,
    val peerBubbleBg: Color,
    val peerBubbleFg: Color,
    val likeRed: Color,
    val actionBlue: Color
)

val LightColorScheme: ColorScheme = lightColorScheme(
    primary = LightPalette.Primary,
    onPrimary = LightPalette.OnPrimary,
    primaryContainer = LightPalette.PrimaryContainer,
    onPrimaryContainer = LightPalette.OnPrimaryContainer,
    secondary = LightPalette.Secondary,
    onSecondary = LightPalette.OnSecondary,
    secondaryContainer = LightPalette.SecondaryContainer,
    onSecondaryContainer = LightPalette.OnSecondaryContainer,
    tertiary = LightPalette.Tertiary,
    onTertiary = LightPalette.OnTertiary,
    tertiaryContainer = LightPalette.TertiaryContainer,
    onTertiaryContainer = LightPalette.OnTertiaryContainer,
    error = LightPalette.Error,
    onError = LightPalette.OnError,
    errorContainer = LightPalette.ErrorContainer,
    onErrorContainer = LightPalette.OnErrorContainer,
    background = LightPalette.Background,
    onBackground = LightPalette.TextPrimary,
    surface = LightPalette.Surface,
    onSurface = LightPalette.OnSurface,
    surfaceVariant = LightPalette.SurfaceContainerHighest,
    onSurfaceVariant = LightPalette.OnSurfaceVariant,
    surfaceContainerLow = LightPalette.SurfaceContainerLow,
    surfaceContainer = LightPalette.SurfaceContainer,
    surfaceContainerHigh = LightPalette.SurfaceContainerHigh,
    surfaceContainerHighest = LightPalette.SurfaceContainerHighest,
    outline = LightPalette.Outline,
    outlineVariant = LightPalette.OutlineVariant
)

val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkPalette.Primary,
    onPrimary = DarkPalette.OnPrimary,
    primaryContainer = DarkPalette.PrimaryContainer,
    onPrimaryContainer = DarkPalette.OnPrimaryContainer,
    secondary = DarkPalette.Secondary,
    onSecondary = DarkPalette.OnSecondary,
    secondaryContainer = DarkPalette.SecondaryContainer,
    onSecondaryContainer = DarkPalette.OnSecondaryContainer,
    tertiary = DarkPalette.Tertiary,
    onTertiary = DarkPalette.OnTertiary,
    tertiaryContainer = DarkPalette.TertiaryContainer,
    onTertiaryContainer = DarkPalette.OnTertiaryContainer,
    error = DarkPalette.Error,
    onError = DarkPalette.OnError,
    errorContainer = DarkPalette.ErrorContainer,
    onErrorContainer = DarkPalette.OnErrorContainer,
    background = DarkPalette.Background,
    onBackground = DarkPalette.TextPrimary,
    surface = DarkPalette.Surface,
    onSurface = DarkPalette.OnSurface,
    surfaceVariant = DarkPalette.SurfaceContainerHighest,
    onSurfaceVariant = DarkPalette.OnSurfaceVariant,
    surfaceContainerLow = DarkPalette.SurfaceContainerLow,
    surfaceContainer = DarkPalette.SurfaceContainer,
    surfaceContainerHigh = DarkPalette.SurfaceContainerHigh,
    surfaceContainerHighest = DarkPalette.SurfaceContainerHighest,
    outline = DarkPalette.Outline,
    outlineVariant = DarkPalette.OutlineVariant
)

val SepiaColorScheme: ColorScheme = lightColorScheme(
    primary = SepiaPalette.Primary,
    onPrimary = SepiaPalette.OnPrimary,
    primaryContainer = SepiaPalette.PrimaryContainer,
    onPrimaryContainer = SepiaPalette.OnPrimaryContainer,
    secondary = SepiaPalette.Secondary,
    onSecondary = SepiaPalette.OnSecondary,
    secondaryContainer = SepiaPalette.SecondaryContainer,
    onSecondaryContainer = SepiaPalette.OnSecondaryContainer,
    tertiary = SepiaPalette.Tertiary,
    onTertiary = SepiaPalette.OnTertiary,
    tertiaryContainer = SepiaPalette.TertiaryContainer,
    onTertiaryContainer = SepiaPalette.OnTertiaryContainer,
    error = SepiaPalette.Error,
    onError = SepiaPalette.OnError,
    errorContainer = SepiaPalette.ErrorContainer,
    onErrorContainer = SepiaPalette.OnErrorContainer,
    background = SepiaPalette.Background,
    onBackground = SepiaPalette.TextPrimary,
    surface = SepiaPalette.Surface,
    onSurface = SepiaPalette.OnSurface,
    surfaceVariant = SepiaPalette.SurfaceContainerHighest,
    onSurfaceVariant = SepiaPalette.OnSurfaceVariant,
    surfaceContainerLow = SepiaPalette.SurfaceContainerLow,
    surfaceContainer = SepiaPalette.SurfaceContainer,
    surfaceContainerHigh = SepiaPalette.SurfaceContainerHigh,
    surfaceContainerHighest = SepiaPalette.SurfaceContainerHighest,
    outline = SepiaPalette.Outline,
    outlineVariant = SepiaPalette.OutlineVariant
)

private val LightExtraColors = AppExtraColors(
    background = LightPalette.Background,
    cardSurface = LightPalette.CardSurface,
    surfaceElevated = LightPalette.SurfaceElevated,
    surfaceSheet = LightPalette.SurfaceSheet,
    textPrimary = LightPalette.TextPrimary,
    textSecondary = LightPalette.TextSecondary,
    dividerSubtle = LightPalette.DividerSubtle,
    inkSolid = LightPalette.InkSolid,
    inkMuted = LightPalette.InkMuted,
    userBubbleBg = LightPalette.UserBubbleBg,
    userBubbleFg = LightPalette.UserBubbleFg,
    peerBubbleBg = LightPalette.PeerBubbleBg,
    peerBubbleFg = LightPalette.PeerBubbleFg,
    likeRed = LightPalette.LikeRed,
    actionBlue = LightPalette.ActionBlue
)

private val DarkExtraColors = AppExtraColors(
    background = DarkPalette.Background,
    cardSurface = DarkPalette.CardSurface,
    surfaceElevated = DarkPalette.SurfaceElevated,
    surfaceSheet = DarkPalette.SurfaceSheet,
    textPrimary = DarkPalette.TextPrimary,
    textSecondary = DarkPalette.TextSecondary,
    dividerSubtle = DarkPalette.DividerSubtle,
    inkSolid = DarkPalette.InkSolid,
    inkMuted = DarkPalette.InkMuted,
    userBubbleBg = DarkPalette.UserBubbleBg,
    userBubbleFg = DarkPalette.UserBubbleFg,
    peerBubbleBg = DarkPalette.PeerBubbleBg,
    peerBubbleFg = DarkPalette.PeerBubbleFg,
    likeRed = DarkPalette.LikeRed,
    actionBlue = DarkPalette.ActionBlue
)

private val SepiaExtraColors = AppExtraColors(
    background = SepiaPalette.Background,
    cardSurface = SepiaPalette.CardSurface,
    surfaceElevated = SepiaPalette.SurfaceElevated,
    surfaceSheet = SepiaPalette.SurfaceSheet,
    textPrimary = SepiaPalette.TextPrimary,
    textSecondary = SepiaPalette.TextSecondary,
    dividerSubtle = SepiaPalette.DividerSubtle,
    inkSolid = SepiaPalette.InkSolid,
    inkMuted = SepiaPalette.InkMuted,
    userBubbleBg = SepiaPalette.UserBubbleBg,
    userBubbleFg = SepiaPalette.UserBubbleFg,
    peerBubbleBg = SepiaPalette.PeerBubbleBg,
    peerBubbleFg = SepiaPalette.PeerBubbleFg,
    likeRed = SepiaPalette.LikeRed,
    actionBlue = SepiaPalette.ActionBlue
)

fun colorSchemeFor(mode: AppThemeMode): ColorScheme = when (mode) {
    AppThemeMode.LIGHT -> LightColorScheme
    AppThemeMode.DARK -> DarkColorScheme
    AppThemeMode.SEPIA -> SepiaColorScheme
}

fun extraColorsFor(mode: AppThemeMode): AppExtraColors = when (mode) {
    AppThemeMode.LIGHT -> LightExtraColors
    AppThemeMode.DARK -> DarkExtraColors
    AppThemeMode.SEPIA -> SepiaExtraColors
}

fun previewCardBackgroundFor(mode: AppThemeMode): Color = when (mode) {
    AppThemeMode.LIGHT -> LightPalette.CardSurface
    AppThemeMode.DARK -> DarkPalette.CardSurface
    AppThemeMode.SEPIA -> SepiaPalette.Surface
}

fun previewTextPrimaryFor(mode: AppThemeMode): Color = when (mode) {
    AppThemeMode.LIGHT -> LightPalette.TextPrimary
    AppThemeMode.DARK -> DarkPalette.TextPrimary
    AppThemeMode.SEPIA -> SepiaPalette.TextPrimary
}

val LocalAppThemeMode = staticCompositionLocalOf { AppThemeMode.DEFAULT }
val LocalAppExtraColors = staticCompositionLocalOf { DarkExtraColors }

object LotusTheme {
    val mode: AppThemeMode
        @Composable get() = LocalAppThemeMode.current

    val extraColors: AppExtraColors
        @Composable get() = LocalAppExtraColors.current
}

@Composable
fun LotusConnectTheme(
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeFor(themeMode)
    val extraColors = extraColorsFor(themeMode)
    val useLightSystemBars = !themeMode.isDark

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = useLightSystemBars
            insetsController.isAppearanceLightNavigationBars = useLightSystemBars
        }
    }

    CompositionLocalProvider(
        LocalAppThemeMode provides themeMode,
        LocalAppExtraColors provides extraColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
