package valoric.tea

import valoric.kernel.ir.Ir

/**
 * Brownfield diffing engine. Compares two [Ir.App] documents and produces
 * a list of [DiffEntry] describing what changed at each path. This is how
 * the shell shows the user the exact impact of an edit — no hand-waving,
 * every cell diff is named.
 *
 * The comparison walks both IR trees in parallel and reports:
 *   - cells added / removed / changed
 *   - nodes added / removed
 *   - structural changes (stack children count, grid dimensions)
 *
 * Pure function — same two docs always produce the same diff. Deterministic,
 * replayable, inspectable.
 */
object DiffEngine {

    fun compute(before: Ir.App, after: Ir.App): List<DiffEntry> {
        val diffs = mutableListOf<DiffEntry>()

        // Diff cells.
        val beforeCells = before.cells.keys.filter { it.v.isNotEmpty() }.toSet()
        val afterCells = after.cells.keys.filter { it.v.isNotEmpty() }.toSet()
        (beforeCells - afterCells).forEach { id ->
            diffs += DiffEntry("cell.${id.v}", describeCell(before.cells[id]), "(removed)")
        }
        (afterCells - beforeCells).forEach { id ->
            diffs += DiffEntry("cell.${id.v}", "(added)", describeCell(after.cells[id]))
        }
        (beforeCells intersect afterCells).forEach { id ->
            val b = describeCell(before.cells[id])
            val a = describeCell(after.cells[id])
            if (b != a) diffs += DiffEntry("cell.$id", b, a)
        }

        // Diff root structure.
        diffNode("", before.root, after.root, diffs)

        // Diff metadata.
        if (before.clock != after.clock) {
            diffs += DiffEntry("clock", before.clock.toString(), after.clock.toString())
        }
        if (before.cells.size != after.cells.size) {
            diffs += DiffEntry("cells.size", before.cells.size.toString(), after.cells.size.toString())
        }

        return diffs
    }

    private fun diffNode(path: String, before: Ir.Node, after: Ir.Node, diffs: MutableList<DiffEntry>) {
        val p = if (path.isEmpty()) "root" else path
        if (before.kind::class != after.kind::class) {
            diffs += DiffEntry("$p.kind", kindName(before.kind), kindName(after.kind))
            return
        }
        when (val bk = before.kind) {
            is Ir.NodeKind.NStack -> {
                val ak = after.kind as Ir.NodeKind.NStack
                if (bk.children.size != ak.children.size) {
                    diffs += DiffEntry("$p.children", "${bk.children.size} items", "${ak.children.size} items")
                }
                val n = minOf(bk.children.size, ak.children.size)
                for (i in 0 until n) {
                    val bc = bk.children[i]
                    val ac = ak.children[i]
                    diffNode("$p.child[${bc.id.v}]", Ir.Node(bc.id, bc.k), Ir.Node(ac.id, ac.k), diffs)
                }
            }
            is Ir.NodeKind.NGrid -> {
                val ak = after.kind as Ir.NodeKind.NGrid
                if (bk.children.size != ak.children.size) {
                    diffs += DiffEntry("$p.grid", "${bk.children.size} cells", "${ak.children.size} cells")
                }
            }
            else -> Unit
        }
    }

    private fun describeCell(expr: Ir.Expr?): String = when (expr) {
        null -> "(empty)"
        is Ir.Expr.XLit -> when (val v = expr.v) {
            is Ir.Val.VStr -> "\"${v.v}\""
            is Ir.Val.VInt -> v.v.toString()
            is Ir.Val.VBool -> v.v.toString()
            is Ir.Val.VList -> "[${v.v.size}]"
            is Ir.Val.VRec -> "{${v.v.keys.joinToString(",")}}"
        }
        is Ir.Expr.XCell -> "cell(${expr.id.v})"
        is Ir.Expr.XBin -> "${describeCell(expr.a)} ${expr.op::class.simpleName?.lowercase()} ${describeCell(expr.b)}"
        is Ir.Expr.XFn -> "${expr.op}(${describeCell(expr.arg)})"
        is Ir.Expr.XField -> "${describeCell(expr.obj)}.${expr.key}"
    }

    private fun kindName(k: Ir.NodeKind): String = when (k) {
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
}
