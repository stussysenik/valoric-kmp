package valoric.tea

import valoric.kernel.ir.Ir

/**
 * Minimal JS interop for JSON serialization. Converts a [ValoricModel] to/from a plain
 * JS object that JSON.stringify can serialize. No kotlinx.serialization dependency —
 * just plain JS interop. This is the leanest persistence seam: ~100 lines, zero deps,
 * survives reload.
 */

val globalJSON: dynamic = js("JSON")

// --- JS object helpers -------------------------------------------------------

private fun jsObj(): dynamic = js("{}")

private fun <V> toJsObj(map: Map<String, V>, VtoJs: (V) -> Any?): dynamic {
    val obj = jsObj()
    for ((k, v) in map) obj[k] = VtoJs(v)
    return obj
}

// --- ValoricModel serialization ----------------------------------------------

fun ValoricModel.toJs(): dynamic {
    val obj = jsObj()
    obj["v"] = 1  // schema version
    obj["section"] = section.name
    obj["activeDocId"] = activeDocId ?: ""
    obj["documents"] = documents.map { it.toJs() }.toTypedArray()
    obj["chat"] = chat.toJs()
    return obj
}

fun modelFromJs(obj: dynamic): ValoricModel {
    if (obj == null) return ValoricModel()
    val section = try { Section.valueOf(obj["section"] as String) } catch (_: Throwable) { Section.Generate }
    val activeDocId = (obj["activeDocId"] as? String)?.ifEmpty { null }
    val docsArray = obj["documents"] as? Array<dynamic> ?: emptyArray()
    val documents = docsArray.map { docFromJs(it) }
    val chat = try { chatFromJs(obj["chat"]) } catch (_: Throwable) { ChatModel() }
    return ValoricModel(
        section = section,
        chat = chat,
        documents = documents,
        activeDocId = activeDocId,
    )
}

// --- DocEntry ---------------------------------------------------------------

private fun DocEntry.toJs(): dynamic {
    val obj = jsObj()
    obj["id"] = id
    obj["name"] = name
    obj["app"] = app.toJs()
    obj["createdAt"] = createdAt.toDouble()
    obj["rev"] = rev
    obj["source"] = source.name
    return obj
}

private fun docFromJs(obj: dynamic): DocEntry = DocEntry(
    id = obj["id"] as String,
    name = obj["name"] as String,
    app = appFromJs(obj["app"]),
    createdAt = (obj["createdAt"] as Number).toLong(),
    rev = (obj["rev"] as Number).toInt(),
    source = try { DocSource.valueOf(obj["source"] as String) } catch (_: Throwable) { DocSource.Generated },
)

// --- ChatModel --------------------------------------------------------------

private fun ChatModel.toJs(): dynamic {
    val obj = jsObj()
    obj["messages"] = messages.map { it.toJs() }.toTypedArray()
    obj["input"] = input
    return obj
}

private fun chatFromJs(obj: dynamic): ChatModel {
    val msgs = (obj["messages"] as? Array<dynamic>)?.map { chatMessageFromJs(it) } ?: emptyList()
    return ChatModel(
        messages = msgs,
        input = obj["input"] as? String ?: "",
    )
}

private fun ChatMessage.toJs(): dynamic {
    val obj = jsObj()
    obj["id"] = id
    obj["role"] = role.name
    obj["content"] = content
    obj["timestamp"] = timestamp.toDouble()
    obj["generatedDoc"] = generatedDoc?.toJs()
    obj["docName"] = docName ?: ""
    return obj
}

private fun chatMessageFromJs(obj: dynamic): ChatMessage = ChatMessage(
    id = obj["id"] as String,
    role = try { ChatRole.valueOf(obj["role"] as String) } catch (_: Throwable) { ChatRole.Assistant },
    content = obj["content"] as String,
    timestamp = (obj["timestamp"] as Number).toLong(),
    generatedDoc = (obj["generatedDoc"] as? dynamic)?.let { appFromJs(it) },
    docName = (obj["docName"] as? String)?.ifEmpty { null },
)

// --- Ir.App ------------------------------------------------------------------

private fun Ir.App.toJs(): dynamic {
    val obj = jsObj()
    obj["v"] = v
    obj["clock"] = clock.toDouble()
    obj["cells"] = toJsObj(cells.mapKeys { it.key.v }) { it.toJs() }
    obj["edges"] = toJsObj(edges.mapKeys { it.key.v }) { v -> v.map { it.v } }
    obj["root"] = root.toJs()
    return obj
}

private fun appFromJs(obj: dynamic): Ir.App {
    val v = (obj["v"] as? Number)?.toInt() ?: 1
    val clock = (obj["clock"] as? Number)?.toLong() ?: 1L

    val cellsRaw = obj["cells"] as? dynamic ?: jsObj()
    val cells = mutableMapOf<Ir.CellId, Ir.Expr>()
    val cellsKeys = js("Object.keys(cellsRaw)") as Array<String>
    for (k in cellsKeys) cells[Ir.CellId(k)] = exprFromJs(cellsRaw[k])

    val edgesRaw = obj["edges"] as? dynamic ?: jsObj()
    val edges = mutableMapOf<Ir.CellId, List<Ir.NodeId>>()
    val edgesKeys = js("Object.keys(edgesRaw)") as Array<String>
    for (k in edgesKeys) {
        val nodeIds = edgesRaw[k] as? Array<String> ?: emptyArray()
        edges[Ir.CellId(k)] = nodeIds.map { Ir.NodeId(it) }
    }

    val root = if (obj["root"] != null) nodeFromJs(obj["root"]) else Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(emptyList()))

    return Ir.App(v = v, cells = cells, edges = edges, root = root, clock = clock)
}

private fun Ir.Node.toJs(): dynamic {
    val obj = jsObj()
    obj["id"] = id.v
    obj["kind"] = kind.toJs()
    return obj
}

private fun nodeFromJs(obj: dynamic): Ir.Node = Ir.Node(
    id = Ir.NodeId(obj["id"] as String),
    kind = nodeKindFromJs(obj["kind"]),
)

private fun Ir.NodeKind.toJs(): dynamic {
    val obj = jsObj()
    when (this) {
        is Ir.NodeKind.NStack -> { obj["t"] = "NStack"; obj["children"] = children.map { it.toJs() }.toTypedArray() }
        is Ir.NodeKind.NText -> { obj["t"] = "NText"; obj["cell"] = cell.v }
        is Ir.NodeKind.NButton -> { obj["t"] = "NButton"; obj["cell"] = cell.v; obj["label"] = label }
        is Ir.NodeKind.NInput -> { obj["t"] = "NInput"; obj["cell"] = cell.v; obj["label"] = label }
        is Ir.NodeKind.NEach -> { obj["t"] = "NEach"; obj["src"] = src.v; obj["tpl"] = tpl.v }
        is Ir.NodeKind.NImg -> { obj["t"] = "NImg"; obj["cell"] = cell.v }
        is Ir.NodeKind.NGrid -> { obj["t"] = "NGrid"; obj["children"] = children.map { it.toJs() }.toTypedArray() }
        is Ir.NodeKind.NScreen -> { obj["t"] = "NScreen"; obj["name"] = name }
        is Ir.NodeKind.NCheckout -> { obj["t"] = "NCheckout"; obj["cell"] = cell.v }
    }
    return obj
}

private fun nodeKindFromJs(obj: dynamic): Ir.NodeKind = when (obj["t"] as String) {
    "NStack" -> Ir.NodeKind.NStack((obj["children"] as Array<dynamic>).map { childEntryFromJs(it) })
    "NText" -> Ir.NodeKind.NText(Ir.CellId(obj["cell"] as String))
    "NButton" -> Ir.NodeKind.NButton(Ir.CellId(obj["cell"] as String), obj["label"] as String)
    "NInput" -> Ir.NodeKind.NInput(Ir.CellId(obj["cell"] as String), obj["label"] as String)
    "NEach" -> Ir.NodeKind.NEach(Ir.CellId(obj["src"] as String), Ir.NodeId(obj["tpl"] as String))
    "NImg" -> Ir.NodeKind.NImg(Ir.CellId(obj["cell"] as String))
    "NGrid" -> Ir.NodeKind.NGrid((obj["children"] as Array<dynamic>).map { childEntryFromJs(it) })
    "NScreen" -> Ir.NodeKind.NScreen(obj["name"] as String)
    "NCheckout" -> Ir.NodeKind.NCheckout(Ir.CellId(obj["cell"] as String))
    else -> Ir.NodeKind.NStack(emptyList())
}

private fun Ir.ChildEntry.toJs(): dynamic {
    val obj = jsObj()
    obj["id"] = id.v
    obj["pos"] = pos
    obj["kind"] = k.toJs()
    obj["style"] = style.toJs()
    obj["role"] = role.name
    obj["x"] = x; obj["y"] = y; obj["w"] = w; obj["h"] = h
    return obj
}

private fun childEntryFromJs(obj: dynamic): Ir.ChildEntry = Ir.ChildEntry(
    id = Ir.NodeId(obj["id"] as String),
    pos = obj["pos"] as String,
    k = nodeKindFromJs(obj["kind"]),
    style = styleFromJs(obj["style"]),
    role = try { Ir.Role.valueOf(obj["role"] as String) } catch (_: Throwable) { Ir.Role.None },
    x = (obj["x"] as Number).toInt(),
    y = (obj["y"] as Number).toInt(),
    w = (obj["w"] as Number).toInt(),
    h = (obj["h"] as Number).toInt(),
)

private fun Ir.Style.toJs(): dynamic {
    val obj = jsObj()
    dir?.let { obj["dir"] = it.name }
    cols?.let { obj["cols"] = it.name }
    gap?.let { obj["gap"] = it.name }
    pad?.let { obj["pad"] = it.name }
    ink?.let { obj["ink"] = ink }
    fill?.let { obj["fill"] = fill }
    radius?.let { obj["radius"] = it.name }
    measure?.let { obj["measure"] = measure }
    return obj
}

private fun styleFromJs(obj: dynamic): Ir.Style = Ir.Style(
    dir = (obj["dir"] as? String)?.let { try { Ir.Dir.valueOf(it) } catch (_: Throwable) { null } },
    cols = (obj["cols"] as? String)?.let { try { Ir.Cols.valueOf(it) } catch (_: Throwable) { null } },
    gap = (obj["gap"] as? String)?.let { try { Ir.SpaceRank.valueOf(it) } catch (_: Throwable) { null } },
    pad = (obj["pad"] as? String)?.let { try { Ir.SpaceRank.valueOf(it) } catch (_: Throwable) { null } },
    ink = obj["ink"] as? String,
    fill = obj["fill"] as? String,
    radius = (obj["radius"] as? String)?.let { try { Ir.SpaceRank.valueOf(it) } catch (_: Throwable) { null } },
    measure = (obj["measure"] as? Number)?.toInt(),
)

private fun Ir.Expr.toJs(): dynamic {
    val result = jsObj()
    when (this) {
        is Ir.Expr.XLit -> { result["t"] = "XLit"; result["v"] = v.toJs() }
        is Ir.Expr.XCell -> { result["t"] = "XCell"; result["id"] = id.v }
        is Ir.Expr.XField -> { result["t"] = "XField"; result["obj"] = obj.toJs(); result["key"] = key }
        is Ir.Expr.XBin -> { result["t"] = "XBin"; result["op"] = op.name; result["a"] = a.toJs(); result["b"] = b.toJs() }
        is Ir.Expr.XFn -> { result["t"] = "XFn"; result["op"] = op.name; result["arg"] = arg.toJs() }
    }
    return result
}

private fun exprFromJs(obj: dynamic): Ir.Expr = when (obj["t"] as String) {
    "XLit" -> Ir.Expr.XLit(valFromJs(obj["v"]))
    "XCell" -> Ir.Expr.XCell(Ir.CellId(obj["id"] as String))
    "XField" -> Ir.Expr.XField(exprFromJs(obj["obj"]), obj["key"] as String)
    "XBin" -> Ir.Expr.XBin(Ir.Bin.valueOf(obj["op"] as String), exprFromJs(obj["a"]), exprFromJs(obj["b"]))
    "XFn" -> Ir.Expr.XFn(Ir.Fn.valueOf(obj["op"] as String), exprFromJs(obj["arg"]))
    else -> Ir.Expr.XLit(Ir.Val.VStr(""))
}

private fun Ir.Val.toJs(): dynamic {
    val obj = jsObj()
    when (this) {
        is Ir.Val.VInt -> { obj["t"] = "VInt"; obj["v"] = v.toDouble() }
        is Ir.Val.VStr -> { obj["t"] = "VStr"; obj["v"] = v }
        is Ir.Val.VBool -> { obj["t"] = "VBool"; obj["v"] = v }
        is Ir.Val.VList -> { obj["t"] = "VList"; obj["v"] = this.v.map { it.toJs() }.toTypedArray() }
        is Ir.Val.VRec -> { obj["t"] = "VRec"; obj["v"] = toJsObj(v) { it.toJs() } }
    }
    return obj
}

private fun valFromJs(obj: dynamic): Ir.Val = when (obj["t"] as String) {
    "VInt" -> Ir.Val.VInt((obj["v"] as Number).toLong())
    "VStr" -> Ir.Val.VStr(obj["v"] as String)
    "VBool" -> Ir.Val.VBool(obj["v"] as Boolean)
    "VList" -> Ir.Val.VList((obj["v"] as Array<dynamic>).map { valFromJs(it) })
    "VRec" -> {
        val m = mutableMapOf<String, Ir.Val>()
        val keys = js("Object.keys(obj[\"v\"])") as Array<String>
        for (k in keys) m[k] = valFromJs(obj["v"][k])
        Ir.Val.VRec(m)
    }
    else -> Ir.Val.VStr("")
}
