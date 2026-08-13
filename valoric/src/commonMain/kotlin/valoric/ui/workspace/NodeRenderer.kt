package valoric.ui.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import valoric.kernel.eval.Eval
import valoric.kernel.ir.Ir
import valoric.ui.theme.LocalPalette

/**
 * Turns a resolved node into pixels — the render half of `UI = f(theme, document)`.
 * Resolution is [Eval]; styling is 100% from [LocalPalette]. Because every color resolves
 * from the active palette, the canvas re-skins automatically when the theme swaps. The
 * [eval] is threaded to every child so cells resolve against the real document graph.
 */
@Composable
fun NodeView(
    node: Ir.Node,
    eval: Eval,
    selected: Boolean,
    onSelect: (Ir.NodeId) -> Unit,
) {
    val p = LocalPalette.current
    val ring = if (selected) Modifier.border(Dp.Hairline, p.colors.accent, RoundedCornerShape(p.radii.card)) else Modifier
    Box(ring.then(Modifier.padding(p.spacing.s4))) {
        when (val k = node.kind) {
            is Ir.NodeKind.NStack -> StackView(k, eval, onSelect)
            is Ir.NodeKind.NGrid -> GridView(k, eval, onSelect)
            is Ir.NodeKind.NText -> TextView(k, eval)
            is Ir.NodeKind.NButton -> ButtonView(k, eval)
            is Ir.NodeKind.NEach -> EachView(k, eval)
            is Ir.NodeKind.NImg -> Placeholder("img", p.colors.accent.copy(alpha = 0.25f))
            is Ir.NodeKind.NScreen -> Placeholder("screen", p.colors.accent.copy(alpha = 0.18f))
            is Ir.NodeKind.NCheckout -> Placeholder("checkout", p.colors.accent.copy(alpha = 0.3f))
            is Ir.NodeKind.NInput -> Placeholder("input", p.colors.danger.copy(alpha = 0.25f))
        }
    }
}

@Composable
private fun StackView(k: Ir.NodeKind.NStack, eval: Eval, onSelect: (Ir.NodeId) -> Unit) {
    val p = LocalPalette.current
    val dir = k.children.firstOrNull()?.style?.dir ?: Ir.Dir.DV
    val pad = rankGap(k.children.firstOrNull()?.style?.gap)
    val ground = if (k.children.any { it.role == Ir.Role.Head }) p.colors.surface2 else androidx.compose.ui.graphics.Color.Transparent
    val mod = Modifier
        .clip(RoundedCornerShape(p.radii.card))
        .background(ground)
        .padding(rankPad(k.children.firstOrNull()?.style?.pad))
    if (dir == Ir.Dir.DV) {
        Column(mod, verticalArrangement = Arrangement.Top) { k.children.forEach { childBox(it, eval, pad, onSelect) } }
    } else {
        Row(mod, horizontalArrangement = Arrangement.Start) { k.children.forEach { childBox(it, eval, pad, onSelect) } }
    }
}

@Composable
private fun childBox(c: Ir.ChildEntry, eval: Eval, pad: Dp, onSelect: (Ir.NodeId) -> Unit) {
    Box(Modifier.padding(pad).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(c.id) }) {
        NodeView(Ir.Node(c.id, c.k), eval, selected = false, onSelect)
    }
}

@Composable
private fun GridView(k: Ir.NodeKind.NGrid, eval: Eval, onSelect: (Ir.NodeId) -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.card)).background(p.colors.surface2).padding(p.spacing.s8)) {
        k.children.forEach { c ->
            Box(
                Modifier.padding(p.spacing.s4).width(c.w.dp).height(c.h.dp)
                    .clip(RoundedCornerShape(p.radii.control))
                    .background(p.colors.surface, RoundedCornerShape(p.radii.control))
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSelect(c.id) }
                    .padding(p.spacing.s8),
            ) { NodeView(Ir.Node(c.id, c.k), eval, selected = false, onSelect) }
        }
    }
}

@Composable
private fun TextView(k: Ir.NodeKind.NText, eval: Eval) {
    val p = LocalPalette.current
    val v = eval.resolve(k.cell)
    val style = when (v) {
        is Ir.Val.VStr -> v.v
        else -> eval.eval(Ir.Expr.XCell(k.cell)).let { ev ->
            when (ev) { is Ir.Val.VStr -> ev.v; is Ir.Val.VInt -> ev.v.toString(); is Ir.Val.VBool -> ev.v.toString(); else -> "" }
        }
    }
    Text(style, color = p.colors.text, style = p.type.body)
}

@Composable
private fun ButtonView(k: Ir.NodeKind.NButton, eval: Eval) {
    val p = LocalPalette.current
    val label = k.label.ifEmpty { evalText(eval.resolve(k.cell)) }
    Box(
        Modifier
            .clip(RoundedCornerShape(p.radii.control))
            .background(p.colors.accent)
            .padding(horizontal = p.spacing.s16, vertical = p.spacing.s8),
    ) {
        Text(label, color = p.colors.bg, style = p.type.label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EachView(k: Ir.NodeKind.NEach, eval: Eval) {
    val p = LocalPalette.current
    val src = eval.evaluateCell(k.src)
    val items = (src as? Ir.Val.VList)?.v ?: emptyList()
    Column(Modifier.fillMaxWidth().padding(p.spacing.s4), verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
        if (items.isEmpty()) {
            Text("(empty list)", color = p.colors.textFaint, style = p.type.caption)
        } else {
            items.forEachIndexed { i, item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.control)).background(p.colors.surface2).padding(p.spacing.s8),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val rec = item as? Ir.Val.VRec
                    Text(rec?.v?.get("k")?.render ?: "item $i", color = p.colors.text, style = p.type.body)
                    Text(rec?.v?.get("v")?.render ?: "", color = p.colors.textDim, style = p.type.caption)
                }
            }
        }
    }
}

@Composable
private fun Placeholder(tag: String, tint: androidx.compose.ui.graphics.Color) {
    val p = LocalPalette.current
    Box(
        Modifier
            .clip(RoundedCornerShape(p.radii.control))
            .background(tint)
            .padding(p.spacing.s12)
            .width(120.dp).height(48.dp),
    ) {
        Text(tag, color = p.colors.textDim, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
    }
}

private fun evalText(v: Ir.Val): String = when (v) {
    is Ir.Val.VStr -> v.v; is Ir.Val.VInt -> v.v.toString()
    is Ir.Val.VBool -> v.v.toString(); else -> ""
}

private fun rankGap(r: Ir.SpaceRank?): Dp = when (r) {
    Ir.SpaceRank.Micro -> 2.dp; Ir.SpaceRank.Inline -> 4.dp; Ir.SpaceRank.Within -> 8.dp
    Ir.SpaceRank.GroupPad -> 12.dp; else -> 8.dp
}

private fun rankPad(r: Ir.SpaceRank?): Dp = when (r) {
    Ir.SpaceRank.Micro -> 4.dp; Ir.SpaceRank.Inline -> 8.dp; Ir.SpaceRank.Within -> 12.dp
    Ir.SpaceRank.GroupPad -> 16.dp; Ir.SpaceRank.Between -> 24.dp; else -> 12.dp
}
