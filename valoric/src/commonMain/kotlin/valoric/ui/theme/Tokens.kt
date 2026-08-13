package valoric.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The closed token surface. Two layers:
 *
 *  1. [ValoricDesign] — the abstract, exhaustive token *names* (Bg, Surface, Accent, …).
 *     A component never asks for a color/space/radius; it asks for one of these. Adding a
 *     new name is a decision that touches every consumer.
 *
 *  2. [ParametricPalette] — a concrete mapping of every token to a value, per theme.
 *     Swapping the palette at the root re-skins the whole shell without a single component
 *     changing. This is what makes the UI target-agnostic and theme-switchable.
 *
 * Nothing outside this file invents a hex, a px, or a sp. `UI = f(theme, document)`.
 */

// ---------------------------------------------------------------------------
// Color tokens — the 12 neutrals + accent set from DESIGN.md (dark + light).
// ---------------------------------------------------------------------------

data class ValoricColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val accent: Color,
    val accentHover: Color,
    val accentPressed: Color,
    val danger: Color,
)

// ---------------------------------------------------------------------------
// Typography — 6 strict integer-px sizes. Weights: 400 default, 500 label, 600 title.
// ---------------------------------------------------------------------------

data class ValoricType(
    val display: TextStyle,   // 28 / 34
    val title: TextStyle,     // 20 / 26
    val heading: TextStyle,   // 15 / 20
    val body: TextStyle,      // 13 / 18
    val label: TextStyle,     // 12 / 16
    val caption: TextStyle,   // 11 / 14
)

// ---------------------------------------------------------------------------
// Spacing — strict 8-pt grid (extended). No value outside this set.
// ---------------------------------------------------------------------------

data class ValoricSpacing(
    val s2: androidx.compose.ui.unit.Dp = 2.dp,
    val s4: androidx.compose.ui.unit.Dp = 4.dp,
    val s8: androidx.compose.ui.unit.Dp = 8.dp,
    val s12: androidx.compose.ui.unit.Dp = 12.dp,
    val s16: androidx.compose.ui.unit.Dp = 16.dp,
    val s24: androidx.compose.ui.unit.Dp = 24.dp,
    val s32: androidx.compose.ui.unit.Dp = 32.dp,
    val s48: androidx.compose.ui.unit.Dp = 48.dp,
    val s64: androidx.compose.ui.unit.Dp = 64.dp,
)

// ---------------------------------------------------------------------------
// Radii — closed set.
// ---------------------------------------------------------------------------

data class ValoricRadii(
    val control: androidx.compose.ui.unit.Dp = 2.dp,   // inputs, small tags
    val card: androidx.compose.ui.unit.Dp = 4.dp,      // standard components
    val panel: androidx.compose.ui.unit.Dp = 6.dp,     // modal interior, docks
    val dialog: androidx.compose.ui.unit.Dp = 8.dp,    // large overlays
    val pill: androidx.compose.ui.unit.Dp = 50.dp,     // actions, chips (999 → big)
)

// ---------------------------------------------------------------------------
// Motion — precise ms durations, closed expression set.
// ---------------------------------------------------------------------------

data class ValoricMotion(
    val instant: Int = 0,
    val fast: Int = 90,
    val base: Int = 150,
    val slow: Int = 240,
    val deliberate: Int = 360,
)

/**
 * The full parametric palette. Every visual primitive the shell needs, in one immutable
 * value. [isDark] drives Material3 scheme generation for the few native surfaces that
 * still lean on it; everything custom reads from [colors] directly.
 */
data class ParametricPalette(
    val isDark: Boolean,
    val colors: ValoricColors,
    val type: ValoricType,
    val spacing: ValoricSpacing = ValoricSpacing(),
    val radii: ValoricRadii = ValoricRadii(),
    val motion: ValoricMotion = ValoricMotion(),
)

// ---------------------------------------------------------------------------
// The two canonical palettes. `spec` == DESIGN.md verbatim. `paper` == the warm
// ink-on-paper register already used by the canvas. Switchable at runtime.
// ---------------------------------------------------------------------------

object Palettes {

    // DESIGN.md is dark-first; the light variant is carried so the runtime switcher can
    // flip between them. Same closed token names, different concrete values.
    private val specDark = ValoricColors(
        bg = Color(0xFF0E0E10), surface = Color(0xFF17171C), surface2 = Color(0xFF1F1F26),
        border = Color(0xFF2C2C35), borderStrong = Color(0xFF3A3A45),
        text = Color(0xFFEDEDF0), textDim = Color(0xFF9A9AA6), textFaint = Color(0xFF63636E),
        accent = Color(0xFF5C7CFF), accentHover = Color(0xFF7192FF), accentPressed = Color(0xFF4665E0),
        danger = Color(0xFFFF5C5C),
    )
    private val specLightColors = ValoricColors(
        bg = Color(0xFFFFFFFF), surface = Color(0xFFF7F7F8), surface2 = Color(0xFFE5E5E8),
        border = Color(0xFFD4D4D9), borderStrong = Color(0xFFC2C2CC),
        text = Color(0xFF111118), textDim = Color(0xFF575766), textFaint = Color(0xFF8E8E99),
        accent = Color(0xFF5C7CFF), accentHover = Color(0xFF4665E0), accentPressed = Color(0xFF2C4299),
        danger = Color(0xFFE53935),
    )

    val spec = ParametricPalette(isDark = true, colors = specDark, type = typeScale())
    val specLight = ParametricPalette(isDark = false, colors = specLightColors, type = typeScale())

    /** Warm paper/ink register — the original canvas aesthetic, as a second palette. */
    val paper = ParametricPalette(
        isDark = false,
        colors = ValoricColors(
            bg = Color(0xFF14120E), surface = Color(0xFF232019), surface2 = Color(0xFF2C2820),
            border = Color(0xFF3A352B), borderStrong = Color(0xFF524B3B),
            text = Color(0xFFF0EDE6), textDim = Color(0xFF9A9488), textFaint = Color(0xFF6B6458),
            accent = Color(0xFF2D6CDF), accentHover = Color(0xFF3F7FEF), accentPressed = Color(0xFF1F4FA8),
            danger = Color(0xFFD8543C),
        ),
        type = typeScale(),
    )

    private fun typeScale() = ValoricType(
        display = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
        title = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
        heading = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        body = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
        label = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
        caption = TextStyle(fontSize = 11.sp, lineHeight = 14.sp),
    )
}
