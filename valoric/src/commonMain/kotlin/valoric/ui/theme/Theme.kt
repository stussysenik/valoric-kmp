package valoric.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Face Law token surface — the closed color set. No literals reach a component; every
 * color is one of these twelve. Dark mode is the product default (System C is a devtool);
 * light is provided for Doorway 1 surfaces.
 */
object Ink {
    val Paper = Color(0xFFF4F1EA)      // canvas ground
    val PaperSoft = Color(0xFFECE7DD)
    val PaperInk = Color(0xFF1A1815)   // text on paper
    val PaperInkSoft = Color(0xFF5C574F)

    val Ink = Color(0xFFF0EDE6)        // canvas fg (dark ground)
    val InkSoft = Color(0xFF9A9488)

    val Blue = Color(0xFF2D6CDF)
    val BlueSoft = Color(0xFF1B2A4A)
    val Amber = Color(0xFFE8A13A)
    val AmberSoft = Color(0xFF4A3512)
    val Green = Color(0xFF3CA866)
    val GreenSoft = Color(0xFF163A24)
    val Red = Color(0xFFD8543C)
    val RedSoft = Color(0xFF4A1A12)
}

/** Closed type scale (chrome Ts0-Ts4, display Ts5-Ts7, mono). Line heights track sizes. */
object Type {
    val t0 = TextStyle(fontSize = 11.sp, lineHeight = 14.sp)   // micro
    val t1 = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)   // caption
    val t2 = TextStyle(fontSize = 15.sp, lineHeight = 22.sp)   // body
    val t3 = TextStyle(fontSize = 18.sp, lineHeight = 26.sp)   // subhead
    val t4 = TextStyle(fontSize = 22.sp, lineHeight = 30.sp)   // head
    val t5 = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold) // display
    val t6 = TextStyle(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold)
    val t7 = TextStyle(fontSize = 56.sp, lineHeight = 64.sp, fontWeight = FontWeight.Bold)
    val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp)
}

/** Closed spacing scale. */
object Space {
    val xs = 4.dp; val sm = 8.dp; val md = 12.dp; val lg = 16.dp
    val xl = 24.dp; val x2 = 32.dp; val x3 = 48.dp; val x4 = 64.dp
}

/** Closed radius scale. */
object Radius {
    val none = 0.dp; val sm = 4.dp; val md = 8.dp; val lg = 12.dp; val pill = 999.dp
}

private val DarkColors = darkColorScheme(
    primary = Ink.Blue, onPrimary = Ink.Paper,
    background = Ink.PaperInk, onBackground = Ink.Ink,
    surface = Color(0xFF232019), onSurface = Ink.Ink,
    surfaceVariant = Color(0xFF2C2820), onSurfaceVariant = Ink.InkSoft,
    outline = Color(0xFF3A352B)
)

private val LightColors = lightColorScheme(
    primary = Ink.Blue, onPrimary = Ink.Paper,
    background = Ink.Paper, onBackground = Ink.PaperInk,
    surface = Ink.PaperSoft, onSurface = Ink.PaperInk,
    surfaceVariant = Color(0xFFE0DBCE), onSurfaceVariant = Ink.PaperInkSoft,
    outline = Color(0xFFC7C0B0)
)

@Composable
fun ValoricTheme(content: @Composable () -> Unit) {
    // System C is a dark devtool by default; flip via isSystemInDoorway1 for launch surfaces.
    val dark = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
