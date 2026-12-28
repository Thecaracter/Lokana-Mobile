package id.lokana.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/** Lokana Mobile theme: calm orange glass on cream, like desktop v0.3.19-6. */
private val LokanaColorScheme = lightColorScheme(
    primary = LkAccent,
    onPrimary = LkOnAccent,
    primaryContainer = LkAccentDim,
    onPrimaryContainer = LkAccent,
    secondary = LkMuted,
    onSecondary = LkText,
    background = LkBg,
    onBackground = LkText,
    surface = LkChrome,
    onSurface = LkText,
    surfaceVariant = LkRaised,
    onSurfaceVariant = LkMuted,
    surfaceContainer = LkPanel,
    surfaceContainerHigh = LkRaised,
    outline = LkBorderStrong,
    outlineVariant = LkBorder,
    error = LkDangerText,
    onError = LkText,
    errorContainer = LkDangerBg,
)

@Composable
fun LokanaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LokanaColorScheme,
        typography = Typography,
        content = content,
    )
}
