package valoric.kernel.ir

/**
 * Valoric Intermediate Representation — the portable document graph ADT.
 * Faithful translation of the reference kernel/ir/Ir.hx.
 *
 * An [App] is a versioned cell graph: `cells` map cell ids to expressions,
 * `edges` map cell ids to the node ids that read them, and `root` is the root
 * [Node]. Every render is `UI = f(eval(app))` — the kernel never owns pixels.
 */
object Ir {
    const val MAX_DEPTH = 4
    const val MAX_EXPR = 8

    // Fractional child-position base-62 charset (POS in the reference).
    private val POS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

    value class NodeId(val v: String)
    value class CellId(val v: String)

    enum class Dir { DH, DV }
    enum class Cols { C2, C3, C4, C6 }
    enum class SpaceRank { Micro, Inline, Within, GroupPad, Between, Sections, Page }

    sealed class Ty {
        data object TInt : Ty(); data object TStr : Ty(); data object TBool : Ty()
        data object TList : Ty(); data object TRec : Ty()
    }

    sealed class Val {
        data class VInt(val v: Long) : Val()
        data class VStr(val v: String) : Val()
        data class VBool(val v: Boolean) : Val()
        data class VList(val v: List<Val>) : Val()
        data class VRec(val v: Map<String, Val>) : Val()
    }

    sealed class Bin { data object BAdd : Bin(); data object BSub : Bin(); data object BMul : Bin(); data object BDiv : Bin(); data object BMod : Bin() }
    sealed class Fn {
        data object FIdStr : Fn(); data object FUpper : Fn(); data object FShowInt : Fn()
        data object FShowBool : Fn(); data object FReadInt : Fn(); data object FCount : Fn()
        data object FProject : Fn(); data object FSort : Fn(); data object FFilter : Fn()
    }

    sealed class Expr {
        data class XLit(val v: Val) : Expr()
        data class XCell(val id: CellId) : Expr()
        data class XField(val obj: Expr, val key: String) : Expr()
        data class XBin(val op: Bin, val a: Expr, val b: Expr) : Expr()
        data class XFn(val op: Fn, val arg: Expr) : Expr()
    }

    enum class Role { Head, Sub, Body, Note, Nav, Item, Media, None }

    data class Style(
        val dir: Dir? = null, val cols: Cols? = null, val gap: SpaceRank? = null,
        val pad: SpaceRank? = null, val ink: String? = null, val fill: String? = null,
        val radius: SpaceRank? = null, val measure: Int? = null
    )

    data class ChildEntry(
        val id: NodeId, val pos: String, val k: NodeKind, val style: Style,
        val role: Role, val x: Int, val y: Int, val w: Int, val h: Int
    )

    sealed class NodeKind {
        data class NStack(val children: List<ChildEntry>) : NodeKind()
        data class NText(val cell: CellId) : NodeKind()
        data class NButton(val cell: CellId, val label: String) : NodeKind()
        data class NInput(val cell: CellId, val label: String) : NodeKind()
        data class NEach(val src: CellId, val tpl: NodeId) : NodeKind()
        data class NImg(val cell: CellId) : NodeKind()
        data class NGrid(val children: List<ChildEntry>) : NodeKind()
        data class NScreen(val name: String) : NodeKind()
        data class NCheckout(val cell: CellId) : NodeKind()
    }

    data class Node(val id: NodeId, val kind: NodeKind)

    data class App(
        val v: Int,
        val cells: Map<CellId, Expr>,
        val edges: Map<CellId, List<NodeId>>,
        val root: Node,
        val clock: Long
    )

    // --- Position arithmetic (fractional child ordering) --------------------------

    fun mid(a: String, b: String): String {
        val max = maxOf(a.length, b.length); val p = a.padEnd(max, '0'); val q = b.padEnd(max, '0')
        val out = StringBuilder(); var carry = 0
        for (i in 0 until max) {
            val da = POS.indexOf(p[i]); val db = POS.indexOf(q[i])
            val sum = da + db + carry; carry = sum / 62; out.append(POS[sum % 62])
        }
        if (carry > 0) out.append(POS[carry])
        // halve by dividing the base-62 digit stream by 2
        val half = StringBuilder(); var rem = 0
        for (c in out) {
            val cur = rem * 62 + POS.indexOf(c); half.append(POS[cur / 2]); rem = cur % 2
        }
        return half.trimStart('0').ifEmpty { "0" }.toString()
    }

    fun spread(base: String, n: Int): List<String> {
        if (n <= 0) return emptyList()
        if (n == 1) return listOf(base)
        val step = mid("0", base)
        return (0 until n).map { i ->
            val sb = StringBuilder(base); val s = step.padStart(base.length, '0')
            var carry = 0
            for (j in sb.indices.reversed()) {
                val d = POS.indexOf(s.getOrElse(j) { '0' }) + carry
                val cur = POS.indexOf(sb[j]) + d
                sb[j] = POS[cur % 62]; carry = cur / 62
            }
            sb.toString()
        }
    }

    // --- Type equality ------------------------------------------------------------

    fun eqTy(a: Ty, b: Ty): Boolean = a == b

    fun eqVal(a: Val, b: Val): Boolean = when {
        a is Val.VInt && b is Val.VInt -> a.v == b.v
        a is Val.VStr && b is Val.VStr -> a.v == b.v
        a is Val.VBool && b is Val.VBool -> a.v == b.v
        a is Val.VList && b is Val.VList -> a.v.size == b.v.size && a.v.zip(b.v).all { (x, y) -> eqVal(x, y) }
        a is Val.VRec && b is Val.VRec -> a.v == b.v
        else -> false
    }

    fun eqValList(a: List<Val>, b: List<Val>): Boolean =
        a.size == b.size && a.zip(b).all { (x, y) -> eqVal(x, y) }

    // --- Bounds -------------------------------------------------------------------

    fun clamp(v: Long, lo: Long, hi: Long): Long = v.coerceIn(lo, hi)

    // --- Hand-rolled int parse (cross-target parity, no locale) -------------------

    fun readInt(raw: String): Long {
        val s = raw.trim(); if (s.isEmpty()) return 0
        var i = 0; var neg = false
        if (s[0] == '-') { neg = true; i = 1 } else if (s[0] == '+') { i = 1 }
        var acc = 0L
        while (i < s.length) {
            val d = s[i].code - '0'.code
            if (d < 0 || d > 9) return acc * if (neg) -1 else 1
            acc = acc * 10 + d; i++
        }
        return if (neg) -acc else acc
    }
}
