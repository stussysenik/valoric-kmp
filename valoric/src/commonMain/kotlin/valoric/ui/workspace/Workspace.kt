package valoric.ui.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import valoric.kernel.eval.Eval
import valoric.kernel.ir.Ir
import valoric.ui.components.LabelRole
import valoric.ui.components.StatusBar
import valoric.ui.components.VChip
import valoric.ui.components.VLabel
import valoric.ui.components.VPanel
import valoric.ui.theme.LocalPalette
import valoric.ui.theme.LocalThemeState
import valoric.ui.theme.Palettes

/**
 * System C — Resolve D24 Workspace. The unified surface implementing the Two Doorways:
 *   - Doorway 1 (front): the central canvas where the document is rendered & manipulated.
 *   - Doorway 2 (back): the Layers + Inspector panels — the structural devtools over the
 *     IR. Changes there reflect on the canvas instantly.
 *
 * Top toolbar has the three clusters from DESIGN.md (left/center/right). A theme switcher
 * in the right cluster flips the parametric palette at runtime. The whole surface is a
 * pure function of (theme, document): every pixel resolves from [LocalPalette].
 */
@Composable
fun Workspace(app: Ir.App) {
    val p = LocalPalette.current
    val eval = remember(app) { Eval(app) }
    var selected by remember { mutableStateOf<Ir.NodeId?>(null) }
    var layersOpen by remember { mutableStateOf(true) }
    var inspectorOpen by remember { mutableStateOf(true) }
    var zoom by remember { mutableStateOf("100%") }

    Column(Modifier.fillMaxSize().background(p.colors.bg)) {
        // ---- Top toolbar: three clusters ----
        WorkspaceToolbar(
            layersOpen = layersOpen,
            inspectorOpen = inspectorOpen,
            zoom = zoom,
            onToggleLayers = { layersOpen = !layersOpen },
            onToggleInspector = { inspectorOpen = !inspectorOpen },
            onZoom = { zoom = if (zoom == "100%") "140%" else "100%" },
        )

        // ---- Body: layers | canvas | inspector ----
        Row(Modifier.fillMaxSize().weight(1f)) {
            if (layersOpen) {
                VPanel(title = "Layers", width = 220.dp, modifier = Modifier.fillMaxHeight()) {
                    LayersTree(app, selected, depth = 0) { selected = it }
                }
            }

            // Canvas — Doorway 1.
            Box(
                Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .background(p.colors.bg)
                    .horizontalScroll(rememberScrollState())
                    .verticalScroll(rememberScrollState())
                    .padding(p.spacing.s24),
            ) {
                // Document frame — the launch surface rendered from the IR.
                Box(
                    Modifier
                        .width(680.dp)
                        .clip(RoundedCornerShape(p.radii.panel))
                        .background(p.colors.surface, RoundedCornerShape(p.radii.panel))
                        .border(Dp.Hairline, p.colors.border, RoundedCornerShape(p.radii.panel))
                        .padding(p.spacing.s24),
                ) {
                    NodeView(app.root, eval, selected = selected == app.root.id, onSelect = { selected = it })
                }
            }

            if (inspectorOpen) {
                VPanel(title = "Inspector", width = 260.dp, modifier = Modifier.fillMaxHeight()) {
                    Inspector(app, eval, selected)
                }
            }
        }

        StatusBar(left = "kernel online · ${app.cells.size} cells · clock ${app.clock}", right = "doorway 1+2 / system c")
    }
}

@Composable
private fun WorkspaceToolbar(
    layersOpen: Boolean,
    inspectorOpen: Boolean,
    zoom: String,
    onToggleLayers: () -> Unit,
    onToggleInspector: () -> Unit,
    onZoom: () -> Unit,
) {
    val p = LocalPalette.current
    val themeState = LocalThemeState.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(p.colors.surface)
            .border(Dp.Hairline, p.colors.border, RoundedCornerShape(0.dp))
            .padding(horizontal = p.spacing.s16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left cluster: project + panel toggles.
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8), verticalAlignment = Alignment.CenterVertically) {
            VLabel("VALORIC", role = LabelRole.Heading)
            VChip("D24", active = true)
            VChip("layers", active = layersOpen, onClick = onToggleLayers)
            VChip("inspector", active = inspectorOpen, onClick = onToggleInspector)
        }
        // Center cluster: canvas zoom.
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s4), verticalAlignment = Alignment.CenterVertically) {
            VChip("−", active = false, onClick = onZoom)
            VChip(zoom, active = true)
            VChip("+", active = false, onClick = onZoom)
        }
        // Right cluster: theme switcher + system readback.
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8), verticalAlignment = Alignment.CenterVertically) {
            val register = if (themeState.palette == Palettes.paper) "paper" else if (themeState.palette.isDark) "spec" else "spec-light"
            VChip("theme · $register", active = false, onClick = { themeState.toggleRegister() })
            Text("v1", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        }
    }
}

@Composable
private fun LayersTree(app: Ir.App, selected: Ir.NodeId?, depth: Int, onSelect: (Ir.NodeId) -> Unit) {
    @Composable
    fun walk(node: Ir.Node, d: Int) {
        val p = LocalPalette.current
        val pad = (d * 12).dp
        val isSel = selected == node.id
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(p.radii.control))
                .background(if (isSel) p.colors.accent.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(node.id) }
                .padding(start = pad, top = p.spacing.s4, bottom = p.spacing.s4, end = p.spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(node.id.v, color = if (isSel) p.colors.accent else p.colors.textDim, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
            Text(kindLabel(node.kind), color = p.colors.textFaint, style = p.type.caption)
        }
        when (val k = node.kind) {
            is Ir.NodeKind.NStack -> k.children.forEach { walk(Ir.Node(it.id, it.k), d + 1) }
            is Ir.NodeKind.NGrid -> k.children.forEach { walk(Ir.Node(it.id, it.k), d + 1) }
            else -> Unit
        }
    }
    Column(Modifier.fillMaxWidth()) { walk(app.root, depth) }
}

@Composable
private fun Inspector(app: Ir.App, eval: Eval, selected: Ir.NodeId?) {
    val p = LocalPalette.current
    val node = selected?.let { findNode(app.root, it) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
        if (node == null) {
            VLabel("nothing selected", role = LabelRole.Caption)
            return
        }
        VLabel("node", role = LabelRole.Caption)
        Text(node.id.v, color = p.colors.text, style = p.type.label.copy(fontFamily = FontFamily.Monospace))
        VLabel("kind", role = LabelRole.Caption)
        Text(kindLabel(node.kind), color = p.colors.textDim, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        when (val k = node.kind) {
            is Ir.NodeKind.NText -> readback("value", eval.resolve(k.cell).render)
            is Ir.NodeKind.NButton -> readback("label", k.label)
            is Ir.NodeKind.NInput -> readback("label", k.label)
            else -> Unit
        }
    }
}

@Composable
private fun readback(label: String, value: String) {
    val p = LocalPalette.current
    VLabel(label, role = LabelRole.Caption)
    Text(value, color = p.colors.text, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
}

private fun kindLabel(k: Ir.NodeKind): String = when (k) {
    is Ir.NodeKind.NStack -> "stack"
    is Ir.NodeKind.NText -> "text"
    is Ir.NodeKind.NButton -> "button"
    is Ir.NodeKind.NInput -> "input"
    is Ir.NodeKind.NEach -> "each"
    is Ir.NodeKind.NImg -> "img"
    is Ir.NodeKind.NGrid -> "grid"
    is Ir.NodeKind.NScreen -> "screen"
    is Ir.NodeKind.NCheckout -> "checkout"
}

private fun findNode(root: Ir.Node, id: Ir.NodeId): Ir.Node? {
    if (root.id == id) return root
    return when (val k = root.kind) {
        is Ir.NodeKind.NStack -> k.children.firstNotNullOfOrNull { findNode(Ir.Node(it.id, it.k), id) }
        is Ir.NodeKind.NGrid -> k.children.firstNotNullOfOrNull { findNode(Ir.Node(it.id, it.k), id) }
        else -> null
    }
}

val Ir.Val.render: String
    get() = when (this) {
        is Ir.Val.VStr -> v
        is Ir.Val.VInt -> v.toString()
        is Ir.Val.VBool -> v.toString()
        is Ir.Val.VList -> "[${v.size}]"
        is Ir.Val.VRec -> v.entries.joinToString(", ") { "${it.key}=${it.value.render}" }
    }
