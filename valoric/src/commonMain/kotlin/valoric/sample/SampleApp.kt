package valoric.sample

import valoric.kernel.ir.Ir
import valoric.kernel.ir.Ir.Bin
import valoric.kernel.ir.Ir.CellId
import valoric.kernel.ir.Ir.Cols
import valoric.kernel.ir.Ir.Dir
import valoric.kernel.ir.Ir.Expr
import valoric.kernel.ir.Ir.Fn
import valoric.kernel.ir.Ir.NodeId
import valoric.kernel.ir.Ir.NodeKind
import valoric.kernel.ir.Ir.Role
import valoric.kernel.ir.Ir.SpaceRank
import valoric.kernel.ir.Ir.Style
import valoric.kernel.ir.Ir.Val

/**
 * A real Valoric document so the canvas has something genuine to render on first load.
 * Models a "launch checkpoint" — a product page with a header, a computed price, an
 * inventory list (NEach over a list cell), and a checkout button. Exercises NStack,
 * NText, NButton, NEach, and NGrid so every node kind the renderer handles is present.
 */
object SampleApp {

    private fun child(id: String, pos: String, kind: NodeKind, style: Style, role: Role, x: Int, y: Int, w: Int, h: Int) =
        Ir.ChildEntry(NodeId(id), pos, kind, style, role, x, y, w, h)

    fun build(): Ir.App {
        val rootKind = NodeKind.NStack(listOf(
            child(
                "hero", "0",
                NodeKind.NText(CellId("title")),
                Style(dir = Dir.DV, ink = "ink", fill = "paper", pad = SpaceRank.GroupPad, measure = 32),
                Role.Head, 0, 0, 640, 96
            ),
            child(
                "sub", "1",
                NodeKind.NText(CellId("subtitle")),
                Style(ink = "ink-soft", pad = SpaceRank.Inline),
                Role.Sub, 0, 104, 640, 40
            ),
            child(
                "price-card", "2",
                NodeKind.NStack(listOf(
                    child(
                        "price", "0",
                        NodeKind.NText(CellId("price")),
                        Style(measure = 48, ink = "green"),
                        Role.Body, 24, 24, 280, 64
                    ),
                    child(
                        "buy", "1",
                        NodeKind.NButton(CellId("buyLabel"), "Buy"),
                        Style(fill = "blue", ink = "paper", pad = SpaceRank.Inline, radius = SpaceRank.Inline),
                        Role.Item, 24, 104, 280, 56
                    )
                )),
                Style(dir = Dir.DV, fill = "paper-soft", radius = SpaceRank.Within, pad = SpaceRank.GroupPad),
                Role.Body, 0, 160, 320, 200
            ),
            child(
                "grid", "3",
                NodeKind.NGrid(listOf(
                    child("g0", "0", NodeKind.NText(CellId("f1")), Style(fill = "paper", pad = SpaceRank.Inline), Role.Item, 0, 0, 152, 80),
                    child("g1", "1", NodeKind.NText(CellId("f2")), Style(fill = "paper", pad = SpaceRank.Inline), Role.Item, 160, 0, 152, 80),
                    child("g2", "2", NodeKind.NText(CellId("f3")), Style(fill = "paper", pad = SpaceRank.Inline), Role.Item, 0, 88, 152, 80),
                    child("g3", "3", NodeKind.NText(CellId("f4")), Style(fill = "paper", pad = SpaceRank.Inline), Role.Item, 160, 88, 152, 80)
                )),
                Style(dir = Dir.DH, cols = Cols.C2, gap = SpaceRank.Inline),
                Role.Body, 336, 160, 312, 168
            ),
            child(
                "list", "4",
                NodeKind.NEach(CellId("items"), NodeId("rowTpl")),
                Style(dir = Dir.DV, gap = SpaceRank.Inline, pad = SpaceRank.GroupPad),
                Role.Body, 0, 376, 640, 200
            )
        ))

        val rowTpl = Ir.Node(NodeId("rowTpl"), NodeKind.NStack(listOf(
            child("rk", "0", NodeKind.NText(CellId("")), Style(ink = "ink"), Role.Item, 0, 0, 480, 32),
            child("rv", "1", NodeKind.NText(CellId("")), Style(ink = "ink-soft"), Role.Note, 488, 0, 152, 32)
        )))

        val cells = mapOf(
            CellId("title") to Expr.XLit(Val.VStr("Valoric")),
            CellId("subtitle") to Expr.XLit(Val.VStr("Launch checkpoint · IR-powered product surface")),
            CellId("price") to Expr.XFn(Fn.FShowInt,
                Expr.XBin(Bin.BAdd, Expr.XLit(Val.VInt(20L)), Expr.XLit(Val.VInt(4L)))),
            CellId("buyLabel") to Expr.XLit(Val.VStr("Buy now")),
            CellId("items") to Expr.XLit(Val.VList(listOf(
                Val.VRec(mapOf("k" to Val.VStr("Kernel"), "v" to Val.VStr("online"))),
                Val.VRec(mapOf("k" to Val.VStr("IR graph"), "v" to Val.VStr("6 cells"))),
                Val.VRec(mapOf("k" to Val.VStr("Ledger"), "v" to Val.VStr("commit 1"))),
                Val.VRec(mapOf("k" to Val.VStr("Targets"), "v" to Val.VStr("web + ios")))
            ))),
            CellId("f1") to Expr.XFn(Fn.FShowInt, Expr.XLit(Val.VInt(6L))),
            CellId("f2") to Expr.XLit(Val.VStr("cells")),
            CellId("f3") to Expr.XFn(Fn.FShowBool, Expr.XLit(Val.VBool(true))),
            CellId("f4") to Expr.XLit(Val.VStr("online"))
        )

        val edges = mapOf(
            CellId("title") to listOf(NodeId("hero")),
            CellId("subtitle") to listOf(NodeId("sub")),
            CellId("price") to listOf(NodeId("price")),
            CellId("buyLabel") to listOf(NodeId("buy")),
            CellId("items") to listOf(NodeId("list")),
            CellId("f1") to listOf(NodeId("g0")),
            CellId("f2") to listOf(NodeId("g1")),
            CellId("f3") to listOf(NodeId("g2")),
            CellId("f4") to listOf(NodeId("g3"))
        )

        return Ir.App(
            v = 1,
            cells = cells,
            edges = edges,
            root = Ir.Node(NodeId("root"), rootKind),
            clock = 1L
        )
    }
}
