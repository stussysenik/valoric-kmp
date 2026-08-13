package valoric.ui.loop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Text
import valoric.ui.components.LabelRole
import valoric.ui.components.VButton
import valoric.ui.components.VChip
import valoric.ui.components.VInput
import valoric.ui.components.VLabel
import valoric.ui.theme.LocalPalette

/**
 * System A — Launch Loop (Media Factory). Professional dark-mode continuous generative
 * pipeline. Three rails:
 *   - Left  (Pipeline): 01–09 stages.
 *   - Center (Production Round Trip): typed proposal boundary CHAT → GENERATE (Doorway 1),
 *     the lower half a live document / editorial view.
 *   - Right (Document Status): fold state + provenance (Doorway 2 overlay).
 */
private data class PipelineStage(val index: String, val name: String)

private val STAGES = listOf(
    PipelineStage("01", "Ingest"), PipelineStage("02", "Editorial"), PipelineStage("03", "Graphics"),
    PipelineStage("04", "Audio"), PipelineStage("05", "Review"), PipelineStage("06", "Playout"),
    PipelineStage("07", "Archive"), PipelineStage("08", "Rights"), PipelineStage("09", "QC"),
)

@Composable
fun LaunchLoop(onGenerate: (String) -> Unit = {}) {
    val p = LocalPalette.current
    var activeStage by remember { mutableStateOf(0) }
    var prompt by remember { mutableStateOf("") }
    val doc = remember {
        listOf(
            "title" to "Valoric Launch",
            "clock" to "1",
            "fold" to "VALID",
            "deterministic" to "true",
            "targets" to "web + ios",
        )
    }

    Row(Modifier.fillMaxSize().background(p.colors.bg)) {
        // ---- Left rail: pipeline stages ----
        Column(
            Modifier.width(180.dp).fillMaxHeight().background(p.colors.surface).padding(p.spacing.s12),
            verticalArrangement = Arrangement.spacedBy(p.spacing.s4),
        ) {
            VLabel("PIPELINE", role = LabelRole.Label, color = p.colors.textFaint)
            Spacer(Modifier.height(p.spacing.s4))
            STAGES.forEachIndexed { i, s ->
                val active = i == activeStage
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(p.radii.control))
                        .background(if (active) p.colors.accent else p.colors.surface2)
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { activeStage = i }
                        .padding(horizontal = p.spacing.s8, vertical = p.spacing.s8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(p.spacing.s8),
                ) {
                    Text(s.index, color = if (active) p.colors.bg else p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                    Text(s.name, color = if (active) p.colors.bg else p.colors.text, style = p.type.label)
                }
            }
            Spacer(Modifier.weight(1f))
            VLabel("doorway 1", role = LabelRole.Mono, color = p.colors.textFaint)
        }

        // ---- Center: production round trip ----
        Column(Modifier.weight(1f).fillMaxHeight().padding(p.spacing.s24)) {
            // Proposal boundary — CHAT → GENERATE (Doorway 1).
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.panel)).background(p.colors.surface).padding(p.spacing.s16),
                verticalArrangement = Arrangement.spacedBy(p.spacing.s12),
            ) {
                VLabel("Proposal", role = LabelRole.Heading)
                VInput(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = "Describe the next production change…",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
                    VButton("Generate", onClick = { if (prompt.isNotBlank()) onGenerate(prompt) })
                    VChip("CHAT", active = true)
                    VChip("→ GENERATE", active = false)
                }
            }

            Spacer(Modifier.height(p.spacing.s16))

            // Live document / editorial view.
            Column(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(p.radii.panel)).background(p.colors.surface).padding(p.spacing.s16),
                verticalArrangement = Arrangement.spacedBy(p.spacing.s4),
            ) {
                VLabel("Document", role = LabelRole.Heading)
                Spacer(Modifier.height(p.spacing.s4))
                doc.forEach { (k, v) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.control)).background(p.colors.surface2).padding(horizontal = p.spacing.s12, vertical = p.spacing.s8),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(k, color = p.colors.textDim, style = p.type.label.copy(fontFamily = FontFamily.Monospace))
                        Text(v, color = p.colors.text, style = p.type.label)
                    }
                }
            }
        }

        // ---- Right rail: document status / provenance (Doorway 2) ----
        Column(
            Modifier.width(220.dp).fillMaxHeight().background(p.colors.surface).padding(p.spacing.s12),
            verticalArrangement = Arrangement.spacedBy(p.spacing.s12),
        ) {
            VLabel("STATUS", role = LabelRole.Label, color = p.colors.textFaint)
            statusRow("fold", "VALID")
            statusRow("canonical", "deterministic")
            statusRow("provenance", "commit 1")
            statusRow("targets", "web + ios")
            Spacer(Modifier.weight(1f))
            VLabel("doorway 2", role = LabelRole.Mono, color = p.colors.textFaint)
        }
    }
}

@Composable
private fun statusRow(key: String, value: String) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.control)).border(Dp.Hairline, p.colors.border, RoundedCornerShape(p.radii.control)).padding(horizontal = p.spacing.s8, vertical = p.spacing.s8),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(key, color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        Text(value, color = p.colors.text, style = p.type.caption)
    }
}
