package valoric.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Runtime theme state. The active [ParametricPalette] is hoisted here and pushed down
 * through [LocalPalette]; every component reads tokens from it, so swapping [palette]
 * re-skins the entire shell with zero component changes. This is the parametric core:
 * the same component tree renders in any register (spec/specLight/paper, or a custom
 * palette injected at the root).
 */
class ValoricThemeState(
    initial: ParametricPalette = Palettes.spec,
) {
    var palette by mutableStateOf(initial)
    fun toggleRegister() {
        palette = when (palette) {
            Palettes.spec -> Palettes.paper
            Palettes.paper -> Palettes.specLight
            else -> Palettes.spec
        }
    }
    fun set(p: ParametricPalette) { palette = p }
}

/** CompositionLocal — the only legal way components reach the token surface. */
val LocalPalette = staticCompositionLocalOf { Palettes.spec }
/** Convenience handle for the runtime switcher (used by the toolbar theme control). */
val LocalThemeState = staticCompositionLocalOf<ValoricThemeState> { error("no theme state") }

private fun MaterialThemeScheme(p: ParametricPalette) = with(p.colors) {
    if (p.isDark) darkColorScheme(
        primary = accent, onPrimary = bg,
        background = bg, onBackground = text,
        surface = surface, onSurface = text,
        surfaceVariant = surface2, onSurfaceVariant = textDim,
        outline = border, outlineVariant = borderStrong,
        error = danger,
    ) else lightColorScheme(
        primary = accent, onPrimary = bg,
        background = bg, onBackground = text,
        surface = surface, onSurface = text,
        surfaceVariant = surface2, onSurfaceVariant = textDim,
        outline = border, outlineVariant = borderStrong,
        error = danger,
    )
}

@Composable
fun ValoricTheme(
    palette: ParametricPalette = Palettes.spec,
    content: @Composable () -> Unit,
) {
    val state = remember { ValoricThemeState(palette) }
    // Re-seed if the caller changes the palette from outside (e.g. system dark flip).
    state.set(palette)
    CompositionLocalProvider(LocalPalette provides state.palette, LocalThemeState provides state) {
        MaterialTheme(colorScheme = MaterialThemeScheme(state.palette), content = content)
    }
}

/** Convenience: resolve the system-dark default, then hand off to [ValoricTheme]. */
@Composable
fun ValoricThemeDefault(content: @Composable () -> Unit) {
    ValoricTheme(palette = if (isSystemInDarkTheme()) Palettes.spec else Palettes.specLight, content = content)
}
