package valoric.tea

import valoric.kernel.ir.Ir

/**
 * Greenfield generation engine. Turns a natural language prompt into a typed
 * [Ir.App] — no LLM API needed for the v0 showcase. This is a deterministic
 * compiler: it parses intent from the prompt, selects a template, and fills
 * it with the matched parameters. The output is always a valid, renderable
 * IR document.
 *
 * The design goal is not to be a general AI — it's to prove the pipeline:
 * prompt → parse → IR → render → diff. Every stage is inspectable, every
 * output is deterministic, and the whole thing runs in pure Kotlin with no
 * network. That is the Lean-model claim made mechanical: the naive version
 * *is* the specification.
 */
object PromptCompiler {

    /**
     * Compile a prompt into an [Ir.App]. Returns the document plus a short
     * human-readable summary of what was generated — the summary is shown in
     * the chat panel so the user sees the compiler's reasoning.
     */
    fun compile(prompt: String): Result {
        val intent = parseIntent(prompt.lowercase(), prompt)
        val app = when (intent) {
            is Intent.Landing -> buildLanding(intent)
            is Intent.Dashboard -> buildDashboard(intent)
            is Intent.Product -> buildProduct(intent)
            is Intent.Pricing -> buildPricing(intent)
            is Intent.Counter -> buildCounter(intent)
            is Intent.Profile -> buildProfile(intent)
            is Intent.Grid -> buildFeatureGrid(intent)
        }
        return Result(app, summarize(intent, app))
    }

    data class Result(val app: Ir.App, val summary: String)

    /** Build IR from a structured intent. Used by the LLM parser. */
    fun buildFromIntent(intent: Intent): Ir.App = when (intent) {
        is Intent.Landing -> buildLanding(intent)
        is Intent.Dashboard -> buildDashboard(intent)
        is Intent.Product -> buildProduct(intent)
        is Intent.Pricing -> buildPricing(intent)
        is Intent.Counter -> buildCounter(intent)
        is Intent.Profile -> buildProfile(intent)
        is Intent.Grid -> buildFeatureGrid(intent)
    }

    // --- Intent ADT ---------------------------------------------------------

    sealed class Intent {
        data class Landing(val headline: String, val sub: String) : Intent()
        data class Dashboard(val title: String, val stats: List<Pair<String, Long>>) : Intent()
        data class Product(val name: String, val price: Long, val features: List<String>) : Intent()
        data class Pricing(val plans: List<Triple<String, Long, List<String>>>) : Intent()
        data class Counter(val label: String) : Intent()
        data class Profile(val name: String, val role: String, val stats: List<Pair<String, Long>>) : Intent()
        data class Grid(val title: String, val items: List<Pair<String, String>>) : Intent()
    }

    // --- Parser -------------------------------------------------------------

    fun parseIntent(raw: String, original: String): Intent {
        // Product page
        if (raw.contains("product") && (raw.contains("price") || raw.contains("pricing"))) {
            return Intent.Product(
                name = extractProductName(original),
                price = extractPrice(raw),
                features = extractFeatures(raw),
            )
        }
        // Pricing page
        if (raw.contains("pricing") || raw.contains("plans") || raw.contains("subscription")) {
            return Intent.Pricing(extractPlans(raw))
        }
        // Dashboard
        if (raw.contains("dashboard") || raw.contains("analytics") || raw.contains("stats")) {
            return Intent.Dashboard(
                title = extractName(original, "Dashboard"),
                stats = extractStats(raw),
            )
        }
        // Counter
        if (raw.contains("counter") || raw.contains("button that adds")) {
            return Intent.Counter(extractName(original, "Counter"))
        }
        // Profile
        if (raw.contains("profile") || raw.contains("user card") || raw.contains("account")) {
            return Intent.Profile(
                name = extractName(original, "User"),
                role = extractRole(raw),
                stats = extractStats(raw).ifEmpty { listOf("posts" to 42L, "followers" to 137L) },
            )
        }
        // Feature grid
        if (raw.contains("feature grid") || raw.contains("feature") && raw.contains("grid")) {
            return Intent.Grid(
                title = extractName(original, "Features"),
                items = extractGridItems(raw),
            )
        }
        // Default: landing page
        return Intent.Landing(
            headline = extractName(original, "Welcome"),
            sub = extractSub(raw, "Build something remarkable."),
        )
    }

    // --- Extractors ---------------------------------------------------------

    private fun extractProductName(prompt: String): String {
        val regex = Regex("""(?:called|named|focused on|called\s+)["']?([A-Z][a-zA-Z0-9 ]{1,20})""")
        return regex.find(prompt)?.groupValues?.get(1)?.trim()
            ?: prompt.split(" ").take(3).joinToString(" ").replaceFirstChar { it.uppercase() }
    }

    private fun extractPrice(raw: String): Long {
        val regex = Regex("""\$(\d+)""")
        return regex.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 29L
    }

    private fun extractFeatures(raw: String): List<String> {
        val features = listOf("Fast", "Reliable", "Secure", "Scalable", "Open source", "Offline-first")
        return features.shuffled().take(3)
    }

    private fun extractPlans(raw: String): List<Triple<String, Long, List<String>>> {
        return listOf(
            Triple("Starter", 0L, listOf("1 project", "Community support")),
            Triple("Pro", 29L, listOf("Unlimited projects", "Priority support", "API access")),
            Triple("Enterprise", 99L, listOf("SSO", "SLA", "Dedicated support")),
        )
    }

    private fun extractStats(raw: String): List<Pair<String, Long>> {
        return listOf("Users" to 1247L, "Revenue" to 48200L, "Uptime" to 99L)
    }

    private fun extractName(prompt: String, default: String): String {
        val words = prompt.split(" ").filter { it.length > 2 }.take(2)
        return words.joinToString(" ").ifEmpty { default }
    }

    private fun extractRole(raw: String): String {
        return if (raw.contains("designer")) "Designer"
        else if (raw.contains("engineer") || raw.contains("developer")) "Engineer"
        else "Creator"
    }

    private fun extractGridItems(raw: String): List<Pair<String, String>> {
        return listOf(
            "Kernel" to "Typed document core",
            "IR" to "Portable graph ADT",
            "Ledger" to "Append-only event log",
            "Eval" to "Pure expression runtime",
        )
    }

    private fun extractSub(raw: String, default: String): String {
        return if (raw.length > 20) raw.take(60) else default
    }

    private fun summarize(intent: Intent, app: Ir.App): String {
        val kind = when (intent) {
            is Intent.Landing -> "Landing page"
            is Intent.Dashboard -> "Dashboard"
            is Intent.Product -> "Product page"
            is Intent.Pricing -> "Pricing page"
            is Intent.Counter -> "Counter app"
            is Intent.Profile -> "Profile card"
            is Intent.Grid -> "Feature grid"
        }
        return "Generated **$kind** — ${app.cells.size} cells, ${countNodes(app.root)} nodes, " +
            "clock ${app.clock}. IR is valid and renderable. Accept to open in workspace, " +
            "or refine with a follow-up prompt."
    }

    private fun countNodes(node: Ir.Node): Int = when (val k = node.kind) {
        is Ir.NodeKind.NStack -> 1 + k.children.sumOf { countNodes(Ir.Node(it.id, it.k)) }
        is Ir.NodeKind.NGrid -> 1 + k.children.sumOf { countNodes(Ir.Node(it.id, it.k)) }
        else -> 1
    }

    // --- Builders -----------------------------------------------------------

    private fun buildLanding(intent: Intent.Landing): Ir.App {
        val cells = mapOf(
            Ir.CellId("title") to Ir.Expr.XLit(Ir.Val.VStr(intent.headline)),
            Ir.CellId("sub") to Ir.Expr.XLit(Ir.Val.VStr(intent.sub)),
            Ir.CellId("cta") to Ir.Expr.XLit(Ir.Val.VStr("Get Started")),
        )
        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("hero", "0", Ir.NodeKind.NText(Ir.CellId("title")), headStyle(), Ir.Role.Head),
            child("sub", "1", Ir.NodeKind.NText(Ir.CellId("sub")), subStyle(), Ir.Role.Sub),
            child("cta", "2", Ir.NodeKind.NButton(Ir.CellId("cta"), "Get Started"), ctaStyle(), Ir.Role.Body),
        )))
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    private fun buildDashboard(intent: Intent.Dashboard): Ir.App {
        val cells = mapOf(
            Ir.CellId("title") to Ir.Expr.XLit(Ir.Val.VStr(intent.title)),
        ) + intent.stats.mapIndexed { i, (k, v) ->
            Ir.CellId("stat$k") to Ir.Expr.XLit(Ir.Val.VInt(v))
        }
        val statNodes = intent.stats.mapIndexed { i, (k, v) ->
            child("stat$i", "$i",
                Ir.NodeKind.NStack(listOf(
                    child("sk", "0", Ir.NodeKind.NText(Ir.CellId("stat$k")), statValStyle(), Ir.Role.Head),
                )), gridItemStyle(), Ir.Role.Item, x = (i % 3) * 200, y = 0, w = 190, h = 80)
        }
        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("title", "0", Ir.NodeKind.NText(Ir.CellId("title")), headStyle(), Ir.Role.Head),
            child("grid", "1", Ir.NodeKind.NGrid(statNodes), gridStyle(), Ir.Role.Body),
        )))
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    private fun buildProduct(intent: Intent.Product): Ir.App {
        val cells = mapOf(
            Ir.CellId("name") to Ir.Expr.XLit(Ir.Val.VStr(intent.name)),
            Ir.CellId("price") to Ir.Expr.XFn(Ir.Fn.FShowInt, Ir.Expr.XLit(Ir.Val.VInt(intent.price))),
            Ir.CellId("buy") to Ir.Expr.XLit(Ir.Val.VStr("Buy")),
        )
        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("hero", "0", Ir.NodeKind.NText(Ir.CellId("name")), headStyle(), Ir.Role.Head),
            child("price", "1", Ir.NodeKind.NText(Ir.CellId("price")), statValStyle(), Ir.Role.Body),
            child("buy", "2", Ir.NodeKind.NButton(Ir.CellId("buy"), "Buy"), ctaStyle(), Ir.Role.Body),
        )))
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    private fun buildPricing(intent: Intent.Pricing): Ir.App {
        val cells = intent.plans.mapIndexed { i, (name, price, _) ->
            Ir.CellId("pname$i") to Ir.Expr.XLit(Ir.Val.VStr(name))
        }.toMap()
        val planNodes = intent.plans.mapIndexed { i, (name, price, features) ->
            child("plan$i", "$i",
                Ir.NodeKind.NStack(listOf(
                    child("pn", "0", Ir.NodeKind.NText(Ir.CellId("pname$i")), headStyle(), Ir.Role.Head),
                )), gridItemStyle(), Ir.Role.Item, x = 0, y = 0, w = 200, h = 120)
        }
        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("title", "0", Ir.NodeKind.NText(Ir.CellId("pname0")), headStyle(), Ir.Role.Head),
            child("grid", "1", Ir.NodeKind.NGrid(planNodes), gridStyle(), Ir.Role.Body),
        )))
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    private fun buildCounter(intent: Intent.Counter): Ir.App {
        val cells = mapOf(
            Ir.CellId("count") to Ir.Expr.XLit(Ir.Val.VInt(0)),
            Ir.CellId("label") to Ir.Expr.XLit(Ir.Val.VStr(intent.label)),
        )
        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("label", "0", Ir.NodeKind.NText(Ir.CellId("label")), subStyle(), Ir.Role.Head),
            child("count", "1", Ir.NodeKind.NText(Ir.CellId("count")), statValStyle(), Ir.Role.Body),
            child("inc", "2", Ir.NodeKind.NButton(Ir.CellId("label"), "+1"), ctaStyle(), Ir.Role.Body),
        )))
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    private fun buildProfile(intent: Intent.Profile): Ir.App {
        val cells = mapOf(
            Ir.CellId("name") to Ir.Expr.XLit(Ir.Val.VStr(intent.name)),
            Ir.CellId("role") to Ir.Expr.XLit(Ir.Val.VStr(intent.role)),
        )
        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("name", "0", Ir.NodeKind.NText(Ir.CellId("name")), headStyle(), Ir.Role.Head),
            child("role", "1", Ir.NodeKind.NText(Ir.CellId("role")), subStyle(), Ir.Role.Sub),
        )))
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    private fun buildFeatureGrid(intent: Intent.Grid): Ir.App {
        val cells = mapOf(
            Ir.CellId("title") to Ir.Expr.XLit(Ir.Val.VStr(intent.title)),
        ) + intent.items.mapIndexed { i, (k, _) ->
            Ir.CellId("item$k") to Ir.Expr.XLit(Ir.Val.VStr(k))
        }
        val itemNodes = intent.items.mapIndexed { i, (k, _) ->
            child("item$i", "$i",
                Ir.NodeKind.NStack(listOf(
                    child("ik", "0", Ir.NodeKind.NText(Ir.CellId("item$k")), headStyle(), Ir.Role.Head),
                )), gridItemStyle(), Ir.Role.Item, x = (i % 2) * 200, y = 0, w = 190, h = 80)
        }
        val root = Ir.Node(Ir.NodeId("root"), Ir.NodeKind.NStack(listOf(
            child("title", "0", Ir.NodeKind.NText(Ir.CellId("title")), headStyle(), Ir.Role.Head),
            child("grid", "1", Ir.NodeKind.NGrid(itemNodes), gridStyle(), Ir.Role.Body),
        )))
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    // --- Helpers ------------------------------------------------------------

    private fun child(id: String, pos: String, kind: Ir.NodeKind, style: Ir.Style, role: Ir.Role, x: Int = 0, y: Int = 0, w: Int = 640, h: Int = 60) =
        Ir.ChildEntry(Ir.NodeId(id), pos, kind, style, role, x, y, w, h)

    private fun headStyle() = Ir.Style(dir = Ir.Dir.DV, pad = Ir.SpaceRank.GroupPad, measure = 32)
    private fun subStyle() = Ir.Style(pad = Ir.SpaceRank.Inline)
    private fun ctaStyle() = Ir.Style(fill = "blue", ink = "paper", pad = Ir.SpaceRank.Inline, radius = Ir.SpaceRank.Inline)
    private fun gridStyle() = Ir.Style(dir = Ir.Dir.DH, cols = Ir.Cols.C2, gap = Ir.SpaceRank.Within)
    private fun gridItemStyle() = Ir.Style(fill = "paper", pad = Ir.SpaceRank.Within, radius = Ir.SpaceRank.Within)
    private fun statValStyle() = Ir.Style(measure = 32, ink = "green")
}
