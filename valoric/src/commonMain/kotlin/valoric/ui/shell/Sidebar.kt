package valoric.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import valoric.tea.DocEntry
import valoric.tea.Section
import valoric.tea.ToolsTab
import valoric.tea.ValoricModel
import valoric.tea.Msg
import valoric.ui.components.VLabel
import valoric.ui.components.LabelRole
import valoric.ui.theme.LocalPalette

/**
 * The left sidebar — the OS navigation rail. Three regions:
 *   - Brand (top): logo + version
 *   - Sections (middle): the top-level navigation
 *   - Documents (bottom): the document registry with active highlight
 *   - Status (tail): kernel clock + ledger rev readback
 *
 * Every interaction dispatches a [Msg]; the sidebar itself holds no state.
 * It is a pure function of [ValoricModel] + the dispatch callback.
 */
@Composable
fun Sidebar(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier
            .width(240.dp)
            .fillMaxHeight()
            .background(p.colors.surface)
            .padding(p.spacing.s16),
        verticalArrangement = Arrangement.spacedBy(p.spacing.s8),
    ) {
        // ---- Brand ----
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(p.colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("V", color = p.colors.bg, style = p.type.caption, fontWeight = FontWeight.Bold)
            }
            VLabel("VALORIC", role = LabelRole.Heading)
            Spacer(Modifier.weight(1f))
            Text("v0", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        }

        Spacer(Modifier.height(p.spacing.s8))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.colors.border))
        Spacer(Modifier.height(p.spacing.s4))

        // ---- Sections ----
        Section.entries.forEach { section ->
            SectionRow(section, active = model.section == section) {
                dispatch(Msg.Navigate(section))
            }
        }

        Spacer(Modifier.height(p.spacing.s8))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.colors.border))
        Spacer(Modifier.height(p.spacing.s4))

        // ---- Documents ----
        VLabel("DOCUMENTS", role = LabelRole.Caption, color = p.colors.textFaint)
        Spacer(Modifier.height(p.spacing.s4))

        if (model.documents.isEmpty()) {
            Text(
                "No documents yet.\nGenerate one to begin.",
                color = p.colors.textFaint,
                style = p.type.caption,
            )
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(p.spacing.s4),
            ) {
                items(model.documents) { doc ->
                    DocumentRow(doc, active = model.activeDocId == doc.id, dispatch)
                }
            }
        }

        // ---- Status ----
        Spacer(Modifier.height(p.spacing.s8))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.colors.border))
        Spacer(Modifier.height(p.spacing.s4))
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s4), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(p.colors.accent))
            Text("kernel online", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        }
        val activeDoc = model.activeDoc
        if (activeDoc != null) {
            Text("rev ${activeDoc.rev} · ${activeDoc.app.cells.size} cells", color = p.colors.textFaint,
                style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        }
    }
}

@Composable
private fun SectionRow(section: Section, active: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val bg = if (active) p.colors.accent.copy(alpha = 0.15f) else Color.Transparent
    val fg = if (active) p.colors.accent else p.colors.text
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(p.radii.control))
            .background(bg)
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClick() }
            .padding(horizontal = p.spacing.s12, vertical = p.spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(p.spacing.s8),
    ) {
        Text(section.glyph, color = fg, style = p.type.body)
        Text(section.label, color = fg, style = p.type.label, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun DocumentRow(doc: DocEntry, active: Boolean, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    val bg = if (active) p.colors.accent.copy(alpha = 0.12f) else Color.Transparent
    val fg = if (active) p.colors.accent else p.colors.textDim
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(p.radii.control))
            .background(bg)
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { dispatch(Msg.SelectDoc(doc.id)) }
            .padding(horizontal = p.spacing.s8, vertical = p.spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("▸", color = fg, style = p.type.caption)
        Spacer(Modifier.width(p.spacing.s4))
        Text(
            doc.name,
            color = fg,
            style = p.type.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
