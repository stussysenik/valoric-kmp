package valoric

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import valoric.sample.SampleApp
import valoric.ui.checkpoint.Checkpoint
import valoric.ui.components.VChip
import valoric.ui.loop.LaunchLoop
import valoric.ui.theme.LocalPalette
import valoric.ui.theme.ValoricThemeDefault
import valoric.ui.workspace.Workspace

/**
 * Root shell. Hosts the parametric [ValoricThemeDefault] and routes between the three
 * systems. The nav rail is the top-level doorway picker (Loop / Checkpoint / Workspace);
 * the active system fills the rest. Because the theme wraps everything, flipping the
 * palette re-skins all three systems at once — target-agnostic, runtime-switchable.
 */
enum class System { Loop, Checkpoint, Workspace }

@Composable
fun ValoricApp() {
    ValoricThemeDefault {
        var system by remember { mutableStateOf(System.Workspace) }
        val app = remember { SampleApp.build() }

        Row(Modifier.fillMaxSize()) {
            NavRail(system) { system = it }
            Box(Modifier.fillMaxHeight().weight(1f)) {
                when (system) {
                    System.Loop -> LaunchLoop()
                    System.Checkpoint -> Checkpoint()
                    System.Workspace -> Workspace(app)
                }
            }
        }
    }
}

@Composable
private fun NavRail(current: System, onPick: (System) -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.width(120.dp).fillMaxHeight().background(p.colors.surface).padding(p.spacing.s12),
        verticalArrangement = Arrangement.spacedBy(p.spacing.s8),
    ) {
        Text("VALORIC", color = p.colors.text, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        Spacer(Modifier.height(p.spacing.s8))
        System.entries.forEach { s -> VChip(s.name, active = s == current, onClick = { onPick(s) }) }
        Spacer(Modifier.weight(1f))
        Text("shell", color = p.colors.textFaint, style = p.type.caption)
    }
}
