package valoric.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import valoric.tea.Msg
import valoric.tea.ValoricModel
import valoric.ui.components.LabelRole
import valoric.ui.components.VButton
import valoric.ui.components.VChip
import valoric.ui.components.VLabel
import valoric.ui.theme.LocalPalette
import valoric.kernel.project.Target

/**
 * Export surface — the payoff. The user picks a combo (or individual targets), runs the
 * projection against the active document, and gets a file tree of generated source they can
 * inspect and copy. Each file is a real, runnable artifact: Lit components, nanostores, CSS,
 * WebGPU/Metal/WASM. This is how an IR document becomes distributable media.
 */
@Composable
fun ExportPanel(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    val export = model.export

    Column(
        Modifier.fillMaxSize().background(p.colors.bg).padding(p.spacing.s24),
        verticalArrangement = Arrangement.spacedBy(p.spacing.s16),
    ) {
        // ---- Header ----
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            VLabel("Export", role = LabelRole.Title)
            Text("project the active document to runtime targets", color = p.colors.textDim, style = p.type.body)
            Spacer(Modifier.weight(1f))
            VLabel("Source: ${model.activeDoc?.name ?: "no document"}", role = LabelRole.Mono)
        }

        // ---- Combo picker ----
        ComboRow(model, dispatch)

        // ---- Target toggles ----
        TargetToggles(model, dispatch)

        // ---- Generate ----
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            VButton("Generate ${export.targets.size} target${if (export.targets.size == 1) "" else "s"}",
                onClick = { dispatch(Msg.RunExport) },
                enabled = model.activeDoc != null && export.targets.isNotEmpty())
            if (export.generated) {
                VLabel(
                    "✓ ${export.files.size} file${if (export.files.size == 1) "" else "s"} generated",
                    role = LabelRole.Mono,
                    color = p.colors.accent,
                )
            }
        }

        // ---- Output: file tree + preview ----
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(p.spacing.s16)) {
            FileTree(model, dispatch, Modifier.width(240.dp).fillMaxHeight())
            PreviewPane(model, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun ComboRow(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(p.spacing.s8),
    ) {
        Target.COMBOS.keys.sorted().forEach { key ->
            val active = model.export.combo == key
            VChip(key, active = active, onClick = { dispatch(Msg.SetCombo(key)) })
        }
    }
}

@Composable
private fun TargetToggles(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    val targets = model.export.targets
    Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
        Target.entries.groupBy { it.seam }.forEach { (seam, seamTargets) ->
            Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8), verticalAlignment = Alignment.CenterVertically) {
                VLabel(seam.uppercase(), role = LabelRole.Mono, color = p.colors.textFaint)
                seamTargets.forEach { target ->
                    val active = targets.contains(target)
                    Box(
                        Modifier.clip(RoundedCornerShape(p.radii.control))
                            .background(if (active) p.colors.accent.copy(alpha = 0.15f) else p.colors.surface2)
                            .border(Dp.Hairline, if (active) p.colors.accent else p.colors.border, RoundedCornerShape(p.radii.control))
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ) { dispatch(Msg.ToggleTarget(target)) }
                            .padding(horizontal = p.spacing.s12, vertical = p.spacing.s4),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
                            Text(if (active) "●" else "○", color = if (active) p.colors.accent else p.colors.textFaint, style = p.type.caption)
                            Text(target.label, color = if (active) p.colors.accent else p.colors.textDim, style = p.type.label)
                            Text(target.ext, color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileTree(model: ValoricModel, dispatch: (Msg) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val files = model.export.files
    val activePath = model.export.activeFile?.path
    Column(
        modifier.clip(RoundedCornerShape(p.radii.panel)).background(p.colors.surface)
            .border(Dp.Hairline, p.colors.border, RoundedCornerShape(p.radii.panel)).padding(p.spacing.s12),
        verticalArrangement = Arrangement.spacedBy(p.spacing.s8),
    ) {
        VLabel("FILES", role = LabelRole.Caption, color = p.colors.textFaint)
        if (files.isEmpty()) {
            Text(
                "Nothing generated yet.\nPick targets and hit Generate.",
                color = p.colors.textFaint, style = p.type.caption,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(p.spacing.s2)) {
                items(files) { file ->
                    val active = file.path == activePath
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.control))
                            .background(if (active) p.colors.accent.copy(alpha = 0.12f) else p.colors.surface)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ) { dispatch(Msg.PreviewFile(file.path)) }
                            .padding(horizontal = p.spacing.s8, vertical = p.spacing.s4),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(p.spacing.s4),
                    ) {
                        Text(file.target.ext, color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                        Text(file.path, color = if (active) p.colors.accent else p.colors.textDim, style = p.type.label, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPane(model: ValoricModel, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val file = model.export.activeFile
    Column(
        modifier.clip(RoundedCornerShape(p.radii.panel)).background(p.colors.surface)
            .border(Dp.Hairline, p.colors.border, RoundedCornerShape(p.radii.panel)).padding(p.spacing.s12),
        verticalArrangement = Arrangement.spacedBy(p.spacing.s8),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VLabel(file?.path ?: "Preview", role = LabelRole.Label)
            Spacer(Modifier.weight(1f))
            Text("${file?.target?.mime ?: "—"}", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        }
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(p.radii.card)).background(p.colors.bg).padding(p.spacing.s12)) {
            if (file == null) {
                Text("Select a file to preview the generated source.", color = p.colors.textFaint, style = p.type.body)
            } else {
                SelectionContainer {
                    LazyColumn {
                        item {
                            Text(
                                file.content,
                                color = p.colors.text,
                                style = p.type.caption.copy(fontFamily = FontFamily.Monospace),
                            )
                        }
                    }
                }
            }
        }
    }
}
