package valoric.ui.workspace

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import valoric.kernel.eval.Eval
import valoric.kernel.ir.Ir
import valoric.ui.theme.Ink
import valoric.ui.theme.Space
import valoric.ui.theme.Type

/**
 * System C — the Resolve D24 workspace. Top toolbar (left/center/right clusters),
 * collapsible Layers + Inspector panels, and an infinite canvas that renders the IR via
 * [NodeView]. This is Doorway 2; Doorway 1 (the launch surface) is the canvas content.
 */
@Composable
fun Workspace(app: Ir.App) {
    val eval = remember(app) { Eval(app) }
    var selected by remember { mutableStateOf<Ir.NodeId?>(null) }
    var layersOpen by remember { mutableStateOf(true) }
    var inspectorOpen by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().background(Ink.PaperInk)) {
        Toolbar(onToggleLayers = { layersOpen = !layersOpen }, onToggleInspector = { inspectorOpen = !inspectorOpen },
            layersOpen = layersOpen, inspectorOpen = inspectorOpen)
        Row(Modifier.fillMaxSize().weight(1f)) {
            if (layersOpen) Panel(width = 220.dp, title = "Layers") {
                LayersList(app, selected) { selected = it }
            }
            Box(Modifier.fillMaxHeight().weight(1f).background(Ink.PaperInk)) {
                Canvas(app, eval, selected) { selected = it }
            }
            if (inspectorOpen) Panel(width = 260.dp, title = "Inspector") {
                Inspector(app, eval, selected)
            }
        }
        StatusBar(app)
    }
}

@Composable
private fun Toolbar(onToggleLayers: () -> Unit, onToggleInspector: () -> Unit, layersOpen: Boolean, inspectorOpen: Boolean) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).background(Color(0xFF232019)).padding(horizontal = Space.lg),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left cluster: doorway + panel toggles
        Row(horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
            Text("VALORIC", color = Ink.Ink, style = Type.t3)
            Chip("D2", Ink.BlueSoft, active = true)
            Chip("layers", Ink.PaperSoft, active = layersOpen, onClick = onToggleLayers)
            Chip("inspector", Ink.PaperSoft, active = inspectorOpen, onClick = onToggleInspector)
        }
        // Center cluster: canvas controls
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
            Text("canvas", color = Ink.InkSoft, style = Type.t1)
            Chip("100%", Ink.PaperSoft, active = true)
        }
        // Right cluster: version / clock readback
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
            Text("v1 · clock 1", color = Ink.InkSoft, style = Type.mono)
        }
    }
}

@Composable
private fun Chip(label: String, tint: Color, active: Boolean, onClick: (() -> Unit)? = null) {
    val bg = if (active) tint else Color(0xFF2C2820)
    val fg = if (active) Ink.PaperInk else Ink.InkSoft
    Box(
        Modifier
            .background(bg, R8)
            .then(if (onClick != null) Modifier.clickable(
                indication = null,
                interactionSource = MutableInteractionSource(),
                onClick = onClick
            ) else Modifier)
            .padding(horizontal = Space.md, vertical = Space.xs)
    ) { Text(label, color = fg, style = Type.t1) }
}

private val R8 = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)

@Composable
private fun Panel(width: androidx.compose.ui.unit.Dp, title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.width(width).fillMaxHeight().background(Color(0xFF232019)).padding(Space.md)
    ) {
        Text(title, color = Ink.Ink, style = Type.t2)
        Box(Modifier.fillMaxSize().padding(top = Space.sm).verticalScroll(rememberScrollState())) { content() }
    }
}

@Composable
private fun LayersList(app: Ir.App, selected: Ir.NodeId?, onSelect: (Ir.NodeId) -> Unit) {
    @Composable
    fun walk(node: Ir.Node, depth: Int) {
        val pad = (depth * 12).dp
        val isSel = selected == node.id
        Box(
            Modifier
                .fillMaxWidth()
                .background(if (isSel) Ink.BlueSoft else Color.Transparent, R8)
                .clickable(
                    indication = null,
                    interactionSource = MutableInteractionSource(),
                    onClick = { onSelect(node.id) }
                )
                .padding(start = pad, top = Space.xs, bottom = Space.xs, end = Space.xs)
        ) {
            Text(node.id.v, color = if (isSel) Ink.Blue else Ink.InkSoft, style = Type.mono)
        }
        when (val k = node.kind) {
            is Ir.NodeKind.NStack -> k.children.forEach { walk(Ir.Node(it.id, it.k), depth + 1) }
            is Ir.NodeKind.NGrid -> k.children.forEach { walk(Ir.Node(it.id, it.k), depth + 1) }
            is Ir.NodeKind.NEach -> Unit
            else -> Unit
        }
    }
    Column(Modifier.fillMaxWidth()) { walk(app.root, 0) }
}

@Composable
private fun Inspector(app: Ir.App, eval: Eval, selected: Ir.NodeId?) {
    val node = selected?.let { findNode(app.root, it) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        if (node == null) {
            Text("nothing selected", color = Ink.InkSoft, style = Type.t1)
            return
        }
        Text("node", color = Ink.InkSoft, style = Type.t1)
        Text(node.id.v, color = Ink.Ink, style = Type.t2)
        Text("kind", color = Ink.InkSoft, style = Type.t1)
        Text(kindLabel(node.kind), color = Ink.Ink, style = Type.mono)
        when (val k = node.kind) {
            is Ir.NodeKind.NText -> readback("value", eval.resolve(k.cell).str)
            is Ir.NodeKind.NButton -> readback("label", k.label)
            else -> Unit
        }
    }
}

@Composable
private fun readback(label: String, value: String) {
    Text(label, color = Ink.InkSoft, style = Type.t1)
    Text(value, color = Ink.Ink, style = Type.mono)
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

@Composable
private fun Canvas(app: Ir.App, eval: Eval, selected: Ir.NodeId?, onSelect: (Ir.NodeId) -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .verticalScroll(rememberScrollState())
            .padding(Space.xl)
    ) {
        // Document frame — the launch surface lives inside this frame on the canvas.
        Box(
            Modifier
                .width(680.dp)
                .background(Ink.Paper, R8)
                .padding(Space.xl)
        ) {
            NodeView(app.root, eval, selected = selected == app.root.id, onSelect)
        }
    }
}

@Composable
private fun StatusBar(app: Ir.App) {
    Row(
        Modifier.fillMaxWidth().height(28.dp).background(Color(0xFF14120E)).padding(horizontal = Space.lg),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("kernel online · ${app.cells.size} cells", color = Ink.InkSoft, style = Type.mono)
        Text("doorway 2 / system c", color = Ink.InkSoft, style = Type.mono)
    }
}

private val Ir.Val.str: String get() = when (this) {
    is Ir.Val.VStr -> v; is Ir.Val.VInt -> v.toString()
    is Ir.Val.VBool -> v.toString(); else -> ""
}
