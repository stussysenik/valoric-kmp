package valoric.tea

import valoric.kernel.ir.Ir

/**
 * The Valoric TEA app — the root of the shell. Implements [TeaApp] so it can
 * be hosted by [TeaRender]. Owns the initial state and delegates all updates
 * to [AppUpdate]. The initial state seeds the shell with one sample document
 * so the workspace has something real to render on first load.
 */
object ValoricApp : TeaApp<ValoricModel, Msg> {

    override val initial: ValoricModel = ValoricModel(
        section = Section.Generate,
        chat = ChatModel(
            messages = listOf(
                ChatMessage.welcome(),
            ),
        ),
        documents = listOf(
            DocEntry(
                id = "doc-seed",
                name = "Welcome Document",
                app = createSeedDocument(),
                createdAt = 0L,
                rev = 1,
                source = DocSource.Generated,
            ),
        ),
        activeDocId = "doc-seed",
    )

    override fun update(model: ValoricModel, msg: Msg): ValoricModel =
        AppUpdate.update(model, msg)

    /**
     * Creates the seed document — a real IR product surface so the canvas has
     * something genuine to render on first load. Exercises NStack, NText,
     * NButton, NEach, and NGrid.
     */
    private fun createSeedDocument(): Ir.App {
        val cells = mapOf(
            Ir.CellId("title") to Ir.Expr.XLit(Ir.Val.VStr("Valoric")),
            Ir.CellId("subtitle") to Ir.Expr.XLit(Ir.Val.VStr("Launch checkpoint · IR-powered product surface")),
            Ir.CellId("price") to Ir.Expr.XFn(Ir.Fn.FShowInt,
                Ir.Expr.XBin(Ir.Bin.BAdd, Ir.Expr.XLit(Ir.Val.VInt(20L)), Ir.Expr.XLit(Ir.Val.VInt(4L)))),
            Ir.CellId("buyLabel") to Ir.Expr.XLit(Ir.Val.VStr("Buy now")),
            Ir.CellId("items") to Ir.Expr.XLit(Ir.Val.VList(listOf(
                Ir.Val.VRec(mapOf("k" to Ir.Val.VStr("Kernel"), "v" to Ir.Val.VStr("online"))),
                Ir.Val.VRec(mapOf("k" to Ir.Val.VStr("IR graph"), "v" to Ir.Val.VStr("6 cells"))),
                Ir.Val.VRec(mapOf("k" to Ir.Val.VStr("Ledger"), "v" to Ir.Val.VStr("commit 1"))),
                Ir.Val.VRec(mapOf("k" to Ir.Val.VStr("Targets"), "v" to Ir.Val.VStr("web + ios"))),
            ))),
            Ir.CellId("f1") to Ir.Expr.XFn(Ir.Fn.FShowInt, Ir.Expr.XLit(Ir.Val.VInt(6L))),
            Ir.CellId("f2") to Ir.Expr.XLit(Ir.Val.VStr("cells")),
            Ir.CellId("f3") to Ir.Expr.XFn(Ir.Fn.FShowBool, Ir.Expr.XLit(Ir.Val.VBool(true))),
            Ir.CellId("f4") to Ir.Expr.XLit(Ir.Val.VStr("online")),
        )

        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("hero", "0", Ir.NodeKind.NText(Ir.CellId("title")),
                Ir.Style(dir = Ir.Dir.DV, pad = Ir.SpaceRank.GroupPad, measure = 32), Ir.Role.Head, 0, 0, 640, 96),
            child("sub", "1", Ir.NodeKind.NText(Ir.CellId("subtitle")),
                Ir.Style(pad = Ir.SpaceRank.Inline), Ir.Role.Sub, 0, 104, 640, 40),
            child("price-card", "2", Ir.NodeKind.NStack(listOf(
                child("price", "0", Ir.NodeKind.NText(Ir.CellId("price")),
                    Ir.Style(measure = 48, ink = "green"), Ir.Role.Body, 24, 24, 280, 64),
                child("buy", "1", Ir.NodeKind.NButton(Ir.CellId("buyLabel"), "Buy"),
                    Ir.Style(fill = "blue", ink = "paper", pad = Ir.SpaceRank.Inline, radius = Ir.SpaceRank.Inline),
                    Ir.Role.Item, 24, 104, 280, 56),
            )), Ir.Style(dir = Ir.Dir.DV, fill = "paper-soft", radius = Ir.SpaceRank.Within, pad = Ir.SpaceRank.GroupPad),
                Ir.Role.Body, 0, 160, 320, 200),
            child("grid", "3", Ir.NodeKind.NGrid(listOf(
                child("g0", "0", Ir.NodeKind.NText(Ir.CellId("f1")), Ir.Style(fill = "paper", pad = Ir.SpaceRank.Inline), Ir.Role.Item, 0, 0, 152, 80),
                child("g1", "1", Ir.NodeKind.NText(Ir.CellId("f2")), Ir.Style(fill = "paper", pad = Ir.SpaceRank.Inline), Ir.Role.Item, 160, 0, 152, 80),
                child("g2", "2", Ir.NodeKind.NText(Ir.CellId("f3")), Ir.Style(fill = "paper", pad = Ir.SpaceRank.Inline), Ir.Role.Item, 0, 88, 152, 80),
                child("g3", "3", Ir.NodeKind.NText(Ir.CellId("f4")), Ir.Style(fill = "paper", pad = Ir.SpaceRank.Inline), Ir.Role.Item, 160, 88, 152, 80),
            )), Ir.Style(dir = Ir.Dir.DH, cols = Ir.Cols.C2, gap = Ir.SpaceRank.Within),
                Ir.Role.Body, 336, 160, 312, 168),
            child("list", "4", Ir.NodeKind.NEach(Ir.CellId("items"), Ir.NodeId("rowTpl")),
                Ir.Style(dir = Ir.Dir.DV, gap = Ir.SpaceRank.Inline, pad = Ir.SpaceRank.GroupPad),
                Ir.Role.Body, 0, 376, 640, 200),
        )))

        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    private fun child(id: String, pos: String, kind: Ir.NodeKind, style: Ir.Style, role: Ir.Role, x: Int = 0, y: Int = 0, w: Int = 640, h: Int = 60) =
        Ir.ChildEntry(Ir.NodeId(id), pos, kind, style, role, x, y, w, h)
}
