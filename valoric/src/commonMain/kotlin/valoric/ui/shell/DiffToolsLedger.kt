package valoric.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import valoric.tea.DiffEntry
import valoric.tea.DiffModel
import valoric.tea.GenerationStage
import valoric.tea.Msg
import valoric.tea.Section
import valoric.tea.ToolsTab
import valoric.tea.ValoricModel
import valoric.ui.components.VButton
import valoric.ui.components.VLabel
import valoric.ui.components.LabelRole
import valoric.ui.theme.LocalPalette

/**
 * Diff viewer — shows the before/after between two document revisions.
 * Each diff entry is a path + before value + after value, styled as a
 * unified diff. This is how the user sees the exact impact of a generation
 * or edit — every change is named, nothing is hidden.
 */
@Composable
fun DiffViewer(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    val diff = model.diff

    Column(
        Modifier
            .fillMaxSize()
            .background(p.colors.bg)
            .padding(p.spacing.s16),
    ) {
        // Header.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            VLabel("Diff", role = LabelRole.Heading)
            Spacer(Modifier.weight(1f))
            VButton("Compare latest", onClick = { dispatch(Msg.StartDiff) })
            VButton("Clear", onClick = { dispatch(Msg.ClearDiff) })
        }

        Spacer(Modifier.height(p.spacing.s12))

        if (diff.diffs.isEmpty()) {
            Text(
                "No diff to show. Generate at least two documents to compare.",
                color = p.colors.textFaint,
                style = p.type.body,
            )
            return
        }

        // Document labels.
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            val before = model.documents.firstOrNull { it.id == diff.beforeId }
            val after = model.documents.firstOrNull { it.id == diff.afterId }
            if (before != null && after != null) {
                Text("◂ ${before.name}", color = p.colors.danger, style = p.type.caption)
                Spacer(Modifier.weight(1f))
                Text("${after.name} ▸", color = p.colors.accent, style = p.type.caption)
            }
        }

        Spacer(Modifier.height(p.spacing.s8))

        // Diff entries.
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(p.spacing.s4),
        ) {
            items(diff.diffs) { entry ->
                DiffEntryRow(entry)
            }
        }
    }
}

@Composable
private fun DiffEntryRow(entry: DiffEntry) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(p.radii.control))
            .background(p.colors.surface)
            .padding(p.spacing.s12),
    ) {
        Text(entry.path, color = p.colors.accent, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        Spacer(Modifier.height(p.spacing.s4))
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            Text("−", color = p.colors.danger, style = p.type.caption)
            Text(entry.before, color = p.colors.textDim, style = p.type.caption, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            Text("+", color = p.colors.accent, style = p.type.caption)
            Text(entry.after, color = p.colors.text, style = p.type.caption, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * Tools panel — dev/utility surface. Gives the user insight into the
 * generation pipeline, design tokens, kernel stats, and system metrics.
 */
@Composable
fun ToolsPanel(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current

    Column(
        Modifier
            .fillMaxSize()
            .background(p.colors.bg)
            .padding(p.spacing.s16),
    ) {
        VLabel("Tools", role = LabelRole.Heading)
        Spacer(Modifier.height(p.spacing.s12))

        // Tab row.
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            ToolsTab.entries.forEach { tab ->
                val active = model.tools.activeTab == tab
                Text(
                    tab.label,
                    color = if (active) p.colors.accent else p.colors.textFaint,
                    style = p.type.label,
                    modifier = Modifier
                        .clip(RoundedCornerShape(p.radii.control))
                        .background(if (active) p.colors.accent.copy(alpha = 0.12f) else p.colors.surface)
                        .padding(horizontal = p.spacing.s12, vertical = p.spacing.s8),
                )
            }
        }

        Spacer(Modifier.height(p.spacing.s12))

        when (model.tools.activeTab) {
            ToolsTab.Pipeline -> PipelineView(model)
            ToolsTab.Tokens -> TokensView()
            ToolsTab.Kernel -> KernelView(model)
            ToolsTab.Stats -> StatsView(model)
        }
    }
}

@Composable
private fun PipelineView(model: ValoricModel) {
    val p = LocalPalette.current
    val stages = listOf("Ingest", "Parse", "Compile", "Validate", "Render")
    Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
        stages.forEachIndexed { i, stage ->
            val done = i < GenerationStage.Done.ordinal
            val active = i == model.generation.stage.ordinal && model.chat.isGenerating
            val color = when {
                done -> p.colors.accent
                active -> p.colors.accent
                else -> p.colors.textFaint
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
                Text(if (done) "✓" else if (active) "●" else "○", color = color, style = p.type.caption)
                Text(stage, color = color, style = p.type.label)
            }
        }
    }
}

@Composable
private fun TokensView() {
    val p = LocalPalette.current
    val tokens = listOf(
        "bg" to p.colors.bg, "surface" to p.colors.surface, "surface2" to p.colors.surface2,
        "border" to p.colors.border, "text" to p.colors.text, "textDim" to p.colors.textDim,
        "accent" to p.colors.accent, "danger" to p.colors.danger,
    )
    Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
        tokens.forEach { (name, color) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
                Spacer(Modifier.width(12.dp).height(12.dp).background(color, RoundedCornerShape(2.dp)))
                Text(name, color = p.colors.text, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
            }
        }
    }
}

@Composable
private fun KernelView(model: ValoricModel) {
    val p = LocalPalette.current
    val doc = model.activeDoc
    Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
        statRow("IR version", doc?.app?.v?.toString() ?: "—")
        statRow("Cells", doc?.app?.cells?.size?.toString() ?: "—")
        statRow("Clock", doc?.app?.clock?.toString() ?: "—")
        statRow("Rev", doc?.rev?.toString() ?: "—")
        statRow("Source", doc?.source?.name ?: "—")
    }
}

@Composable
private fun StatsView(model: ValoricModel) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
        statRow("Documents", model.documents.size.toString())
        statRow("Messages", model.chat.messages.size.toString())
        statRow("Generations", model.documents.count { it.source.name == "Generated" }.toString())
        statRow("Edits", model.documents.count { it.source.name == "Edited" }.toString())
    }
}

@Composable
private fun statRow(label: String, value: String) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.control)).background(p.colors.surface).padding(p.spacing.s8),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = p.colors.textDim, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        Text(value, color = p.colors.text, style = p.type.caption)
    }
}

/**
 * Ledger panel — shows the event-sourced version history.
 */
@Composable
fun LedgerPanel(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current

    Column(
        Modifier
            .fillMaxSize()
            .background(p.colors.bg)
            .padding(p.spacing.s16),
    ) {
        VLabel("Ledger", role = LabelRole.Heading)
        Spacer(Modifier.height(p.spacing.s12))

        if (model.documents.isEmpty()) {
            Text("No versions yet.", color = p.colors.textFaint, style = p.type.body)
            return
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
            items(model.documents.reversed()) { doc ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.control)).background(p.colors.surface).padding(p.spacing.s12),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(doc.name, color = p.colors.text, style = p.type.label)
                        Text("rev ${doc.rev} · ${doc.source.name.lowercase()}", color = p.colors.textFaint, style = p.type.caption)
                    }
                    Text("clock ${doc.app.clock}", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                }
            }
        }
    }
}
