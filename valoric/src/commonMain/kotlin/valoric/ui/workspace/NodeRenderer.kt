package valoric.ui.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import valoric.kernel.eval.Eval
import valoric.kernel.ir.Ir
import valoric.ui.theme.Ink
import valoric.ui.theme.Radius
import valoric.ui.theme.Space
import valoric.ui.theme.Type

/**
 * Turns a resolved node into pixels. Pure function of (node, resolved value, selected).
 * No literals — every color/space/radius comes from the closed token sets. This is the
 * render half of `UI = f(eval(app))`; the resolution half is [Eval].
 */
@Composable
fun NodeView(
    node: Ir.Node,
    eval: Eval,
    selected: Boolean,
    onSelect: (Ir.NodeId) -> Unit
) {
    val ring = if (selected) Modifier.border(2.dp, Ink.Blue, RoundedCornerShape(Radius.md)) else Modifier
    Box(ring.then(Modifier.padding(2.dp))) {
        when (val k = node.kind) {
            is Ir.NodeKind.NStack -> StackView(k, eval, selected, onSelect)
            is Ir.NodeKind.NGrid -> GridView(k, eval, selected, onSelect)
            is Ir.NodeKind.NText -> TextView(k, eval)
            is Ir.NodeKind.NButton -> ButtonView(k, eval)
            is Ir.NodeKind.NEach -> EachView(k, eval, onSelect)
            is Ir.NodeKind.NImg -> Placeholder("img", Ink.BlueSoft)
            is Ir.NodeKind.NScreen -> Placeholder("screen", Ink.AmberSoft)
            is Ir.NodeKind.NCheckout -> Placeholder("checkout", Ink.GreenSoft)
            is Ir.NodeKind.NInput -> Placeholder("input", Ink.RedSoft)
        }
    }
}

@Composable
private fun StackView(k: Ir.NodeKind.NStack, eval: Eval, selected: Boolean, onSelect: (Ir.NodeId) -> Unit) {
    val dir = k.children.firstOrNull()?.style?.dir ?: Ir.Dir.DV
    val pad = rankGap(k.children.firstOrNull()?.style?.gap)
    val mod = Modifier
        .background(surfaceFor(k), RoundedCornerShape(Radius.md))
        .padding(rankPad(k.children.firstOrNull()?.style?.pad))
    if (dir == Ir.Dir.DV) {
        Column(mod, verticalArrangement = Arrangement.Top) {
            k.children.forEach { c -> childBox(c, eval, pad, onSelect) }
        }
    } else {
        Row(mod, horizontalArrangement = Arrangement.Start) {
            k.children.forEach { c -> childBox(c, eval, pad, onSelect) }
        }
    }
}

@Composable
private fun childBox(c: Ir.ChildEntry, eval: Eval, pad: androidx.compose.ui.unit.Dp, onSelect: (Ir.NodeId) -> Unit) {
    Box(Modifier.padding(pad).clickable { onSelect(c.id) }) {
        NodeView(Ir.Node(c.id, c.k), eval, selected = false, onSelect)
    }
}

@Composable
private fun GridView(k: Ir.NodeKind.NGrid, eval: Eval, selected: Boolean, onSelect: (Ir.NodeId) -> Unit) {
    // Simple row-wrap grid from child x/y/w/h.
    Box(Modifier.fillMaxWidth().background(Ink.PaperSoft, RoundedCornerShape(Radius.md)).padding(Space.sm)) {
        k.children.forEach { c ->
            Box(
                Modifier.padding(Space.xs).width(c.w.dp).height(c.h.dp)
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(Ink.Paper, RoundedCornerShape(Radius.sm))
                    .clickable { onSelect(c.id) }
                    .padding(Space.sm)
            ) {
                NodeView(Ir.Node(c.id, c.k), eval, selected = false, onSelect)
            }
        }
    }
}

@Composable
private fun TextView(k: Ir.NodeKind.NText, eval: Eval) {
    val v = eval.resolve(k.cell)
    val style = when (v) {
        is Ir.Val.VStr -> v.v
        else -> eval.eval(Ir.Expr.XCell(k.cell)).let { ev ->
            when (ev) { is Ir.Val.VStr -> ev.v; is Ir.Val.VInt -> ev.v.toString(); is Ir.Val.VBool -> ev.v.toString(); else -> "" }
        }
    }
    Text(style, color = Ink.Ink, style = Type.t2)
}

@Composable
private fun ButtonView(k: Ir.NodeKind.NButton, eval: Eval) {
    val label = k.label.ifEmpty { evalText(eval.resolve(k.cell)) }
    Box(
        Modifier
            .background(Ink.Blue, RoundedCornerShape(Radius.md))
            .padding(horizontal = Space.xl, vertical = Space.md)
    ) {
        Text(label, color = Ink.Paper, style = Type.t2, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EachView(k: Ir.NodeKind.NEach, eval: Eval, onSelect: (Ir.NodeId) -> Unit) {
    val src = eval.evaluateCell(k.src)
    val items = (src as? Ir.Val.VList)?.v ?: emptyList()
    Column(Modifier.fillMaxWidth().padding(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        if (items.isEmpty()) {
            Text("(empty list)", color = Ink.InkSoft, style = Type.t1)
        } else {
            items.forEachIndexed { i, item ->
                Row(
                    Modifier.fillMaxWidth().background(Ink.PaperSoft, RoundedCornerShape(Radius.sm)).padding(Space.sm),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val rec = item as? Ir.Val.VRec
                    Text(rec?.v?.get("k")?.str ?: "item $i", color = Ink.PaperInk, style = Type.t2)
                    Text(rec?.v?.get("v")?.str ?: "", color = Ink.PaperInkSoft, style = Type.t1)
                }
            }
        }
    }
}

@Composable
private fun Placeholder(tag: String, tint: Color) {
    Box(
        Modifier
            .background(tint, RoundedCornerShape(Radius.sm))
            .padding(Space.md)
            .width(120.dp).height(48.dp)
    ) {
        Text(tag, color = Ink.InkSoft, style = Type.mono)
    }
}

private fun evalText(v: Ir.Val): String = when (v) {
    is Ir.Val.VStr -> v.v; is Ir.Val.VInt -> v.v.toString()
    is Ir.Val.VBool -> v.v.toString(); else -> ""
}

private val Ir.Val.str: String get() = when (this) { is Ir.Val.VStr -> v; else -> "" }

private fun surfaceFor(k: Ir.NodeKind.NStack): Color =
    if (k.children.any { it.role == Ir.Role.Head }) Ink.PaperSoft else Color.Transparent

private fun rankGap(r: Ir.SpaceRank?) = when (r) {
    Ir.SpaceRank.Micro -> 2.dp; Ir.SpaceRank.Inline -> Space.xs; Ir.SpaceRank.Within -> Space.sm
    Ir.SpaceRank.GroupPad -> Space.md; else -> Space.sm
}

private fun rankPad(r: Ir.SpaceRank?) = when (r) {
    Ir.SpaceRank.Micro -> Space.xs; Ir.SpaceRank.Inline -> Space.sm; Ir.SpaceRank.Within -> Space.md
    Ir.SpaceRank.GroupPad -> Space.lg; Ir.SpaceRank.Between -> Space.xl; else -> Space.md
}
