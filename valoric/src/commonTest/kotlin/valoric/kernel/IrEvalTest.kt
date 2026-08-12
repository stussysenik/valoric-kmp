package valoric.kernel

import kotlin.test.Test
import kotlin.test.assertEquals
import valoric.kernel.ir.Ir
import valoric.kernel.ir.Ir.CellId
import valoric.kernel.ir.Ir.Cols
import valoric.kernel.ir.Ir.Dir
import valoric.kernel.ir.Ir.Expr
import valoric.kernel.ir.Ir.NodeId
import valoric.kernel.ir.Ir.NodeKind
import valoric.kernel.ir.Ir.Role
import valoric.kernel.ir.Ir.SpaceRank
import valoric.kernel.ir.Ir.Style
import valoric.kernel.ir.Ir.Val
import valoric.kernel.eval.Eval

class IrEvalTest {

    private fun sampleApp(): Ir.App {
        val root = Ir.Node(
            NodeId("root"),
            NodeKind.NStack(listOf(
                Ir.ChildEntry(NodeId("title"), "0", NodeKind.NText(CellId("t")),
                    Style(dir = Dir.DV, ink = "ink", fill = "paper", pad = SpaceRank.Inline),
                    Role.Head, 0, 0, 320, 48),
                Ir.ChildEntry(NodeId("price"), "1", NodeKind.NText(CellId("p")),
                    Style(measure = 24), Role.Body, 0, 56, 320, 32)
            ))
        )
        return Ir.App(
            v = 1,
            cells = mapOf(
                CellId("t") to Expr.XLit(Val.VStr("Valoric Kernel")),
                CellId("p") to Expr.XBin(Ir.Bin.BAdd, Expr.XLit(Val.VInt(20L)), Expr.XLit(Val.VInt(4L)))
            ),
            edges = mapOf(CellId("t") to listOf(NodeId("title")), CellId("p") to listOf(NodeId("price"))),
            root = root,
            clock = 0L
        )
    }

    @Test fun evalLiteralAndBin() {
        val app = sampleApp()
        val e = Eval(app)
        assertEquals(Val.VStr("Valoric Kernel"), e.eval(Expr.XCell(CellId("t"))))
        assertEquals(Val.VInt(24L), e.eval(Expr.XCell(CellId("p"))))
    }

    @Test fun readIntAndUpper() {
        assertEquals(123L, Ir.readInt("  123 "))
        assertEquals(-5L, Ir.readInt("-5"))
        val app = Ir.App(1, mapOf(CellId("s") to Expr.XLit(Val.VStr("hi"))), emptyMap(),
            Ir.Node(NodeId("r"), NodeKind.NStack(emptyList())), 0L)
        assertEquals(Val.VStr("HI"), Eval(app).eval(Expr.XFn(Ir.Fn.FUpper, Expr.XCell(CellId("s")))))
    }

    @Test fun midPosition() {
        val m = Ir.mid("0", "1")
        assertEquals(true, m.isNotEmpty())
    }
}
