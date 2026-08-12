package valoric.kernel.eval

import valoric.kernel.ir.Ir
import valoric.kernel.ir.Ir.CellId
import valoric.kernel.ir.Ir.Expr
import valoric.kernel.ir.Ir.NodeId
import valoric.kernel.ir.Ir.Role
import valoric.kernel.ir.Ir.Val

/**
 * Pure-functional expression runtime. Resolves an [Expr] against the cell map of an
 * [Ir.App], producing a [Val]. No side effects, no IO — so it compiles identically on
 * every KMP target. This is what turns the IR graph into concrete text/numbers/bools
 * the UI layer renders.
 */
class Eval(val app: Ir.App) {

    /** Resolve a cell id to its current value, memoizing within a single render. */
    private val memo = HashMap<CellId, Val>()

    fun resolve(cell: CellId): Val = memo.getOrPut(cell) {
        val expr = app.cells[cell] ?: Expr.XLit(Val.VStr("?"))
        eval(expr)
    }

    fun evaluateCell(cell: CellId): Val = resolve(cell)

    fun eval(expr: Expr): Val = when (expr) {
        is Expr.XLit -> expr.v
        is Expr.XCell -> resolve(expr.id)
        is Expr.XField -> {
            val r = eval(expr.obj)
            (r as? Val.VRec)?.v[expr.key] ?: Val.VStr("?")
        }
        is Expr.XBin -> bin(expr.op, eval(expr.a), eval(expr.b))
        is Expr.XFn -> fn(expr.op, eval(expr.arg))
    }

    private fun bin(op: Ir.Bin, a: Val, b: Val): Val = when (op) {
        Ir.Bin.BAdd -> Val.VInt(int(a) + int(b))
        Ir.Bin.BSub -> Val.VInt(int(a) - int(b))
        Ir.Bin.BMul -> Val.VInt(int(a) * int(b))
        Ir.Bin.BDiv -> Val.VInt(if (int(b) == 0L) 0L else int(a) / int(b))
        Ir.Bin.BMod -> Val.VInt(if (int(b) == 0L) 0L else int(a) % int(b))
    }

    private fun fn(op: Ir.Fn, a: Val): Val = when (op) {
        Ir.Fn.FIdStr -> a
        Ir.Fn.FUpper -> Val.VStr(str(a).uppercase())
        Ir.Fn.FShowInt -> Val.VStr(int(a).toString())
        Ir.Fn.FShowBool -> Val.VStr(bool(a).toString())
        Ir.Fn.FReadInt -> Val.VInt(Ir.readInt(str(a)))
        Ir.Fn.FCount -> Val.VInt((a as? Val.VList)?.v?.size?.toLong() ?: 0L)
        Ir.Fn.FProject -> a  // projection handled at collection layer; identity here
        Ir.Fn.FSort -> a
        Ir.Fn.FFilter -> a
    }

    private fun int(v: Val): Long = when (v) {
        is Val.VInt -> v.v
        is Val.VBool -> if (v.v) 1L else 0L
        is Val.VStr -> Ir.readInt(v.v)
        else -> 0L
    }
    private fun str(v: Val): String = when (v) {
        is Val.VStr -> v.v
        is Val.VInt -> v.v.toString()
        is Val.VBool -> v.v.toString()
        is Val.VList -> v.v.joinToString(", ") { str(it) }
        is Val.VRec -> v.v.entries.joinToString(", ") { "${it.key}=${str(it.value)}" }
    }
    private fun bool(v: Val): Boolean = when (v) {
        is Val.VBool -> v.v
        is Val.VInt -> v.v != 0L
        is Val.VStr -> v.v.isNotEmpty()
        is Val.VList -> v.v.isNotEmpty()
        is Val.VRec -> v.v.isNotEmpty()
    }
}
