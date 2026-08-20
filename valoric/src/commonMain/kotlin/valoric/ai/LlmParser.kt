package valoric.ai

import valoric.kernel.ir.Ir
import valoric.tea.PromptCompiler

/**
 * Parse LLM text output into an [Ir.App]. Two strategies:
 *
 * 1. **JSON path** — if the LLM output parses as structured intent JSON,
 *    map it to the existing [PromptCompiler.Intent] ADT and build IR via
 *    the existing builders. This is the reliable path.
 *
 * 2. **Fallback path** — if JSON parsing fails, use the existing natural
 *    language parser in [PromptCompiler]. This handles malformed LLM output
 *    gracefully.
 *
 * The dual path means the pipeline never fails: even a badly-formatted LLM
 * response produces *some* IR document. The user can always refine.
 */
object LlmParser {

    /** Parse LLM output → IR. Never throws — falls back to NL parser. */
    fun parse(text: String, originalPrompt: String): Ir.App {
        val json = extractJson(text) ?: return fallback(originalPrompt)
        val intent = parseIntent(json) ?: return fallback(originalPrompt)
        return PromptCompiler.buildFromIntent(intent)
    }

    // --- JSON extraction ---------------------------------------------------

    /** Extract a JSON object from text that may contain markdown fences. */
    private fun extractJson(text: String): String? {
        // Strip markdown code fences
        val stripped = text
            .replace(Regex("```json\\s*"), "")
            .replace(Regex("```\\s*"), "")
            .trim()

        // Find the first { ... } block
        val start = stripped.indexOf('{')
        if (start < 0) return null
        var depth = 0
        for (i in start until stripped.length) {
            when (stripped[i]) {
                '{' -> depth++
                '}' -> depth--
            }
            if (depth == 0) return stripped.substring(start, i + 1)
        }
        return null
    }

    /** Parse JSON string into an Intent. Returns null on any failure. */
    private fun parseIntent(json: String): PromptCompiler.Intent? {
        return try {
            val intent = field(json, "intent") ?: return null
            when (intent) {
                "landing" -> PromptCompiler.Intent.Landing(
                    headline = field(json, "headline") ?: "Welcome",
                    sub = field(json, "sub") ?: "Build something remarkable.",
                )
                "dashboard" -> PromptCompiler.Intent.Dashboard(
                    title = field(json, "title") ?: "Dashboard",
                    stats = parseStats(json),
                )
                "product" -> PromptCompiler.Intent.Product(
                    name = field(json, "name") ?: "Product",
                    price = field(json, "price")?.toLongOrNull() ?: 29L,
                    features = parseStringList(json, "features"),
                )
                "pricing" -> PromptCompiler.Intent.Pricing(
                    plans = parsePlans(json),
                )
                "counter" -> PromptCompiler.Intent.Counter(
                    label = field(json, "label") ?: "Count",
                )
                "profile" -> PromptCompiler.Intent.Profile(
                    name = field(json, "name") ?: "User",
                    role = field(json, "role") ?: "Creator",
                    stats = parseStats(json).ifEmpty { listOf("posts" to 42L, "followers" to 137L) },
                )
                "grid" -> PromptCompiler.Intent.Grid(
                    title = field(json, "title") ?: "Features",
                    items = parseItems(json),
                )
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    // --- Field extractors (manual JSON parsing — no dependency) -----------

    /** Extract a string field: "name":"value" */
    private fun field(json: String, name: String): String? {
        val regex = Regex(""""$name"\s*:\s*"((?:[^"\\]|\\.)*)"""")
        return regex.find(json)?.groupValues?.get(1)
            ?.replace("\\n", "\n")?.replace("\\\"", "\"")
    }

    /** Parse stats array: [["Users",1247],["Revenue",48200]] */
    private fun parseStats(json: String): List<Pair<String, Long>> {
        val statsBlock = extractArray(json, "stats") ?: return listOf("Users" to 1247L, "Revenue" to 48200L, "Uptime" to 99L)
        val items = extractArrayItems(statsBlock)
        val result = mutableListOf<Pair<String, Long>>()
        for (item in items) {
            val parts = item.split(",")
            if (parts.size >= 2) {
                val k = parts[0].trim().removeSurrounding("\"")
                val v = parts[1].trim().toLongOrNull() ?: continue
                result.add(k to v)
            }
        }
        return result.ifEmpty { listOf("Users" to 1247L, "Revenue" to 48200L, "Uptime" to 99L) }
    }

    /** Parse string list: ["Fast","Reliable","Secure"] */
    private fun parseStringList(json: String, name: String): List<String> {
        val block = extractArray(json, name) ?: return listOf("Fast", "Reliable", "Secure")
        val regex = Regex(""""([^"]*)"""")
        return regex.findAll(block).map { it.groupValues[1] }.toList()
            .ifEmpty { listOf("Fast", "Reliable", "Secure") }
    }

    /** Parse plans array: [["Starter",0],["Pro",29],["Enterprise",99]] */
    private fun parsePlans(json: String): List<Triple<String, Long, List<String>>> {
        val block = extractArray(json, "plans") ?: return listOf(
            Triple("Starter", 0L, listOf("1 project", "Community support")),
            Triple("Pro", 29L, listOf("Unlimited projects", "Priority support", "API access")),
            Triple("Enterprise", 99L, listOf("SSO", "SLA", "Dedicated support")),
        )
        val items = extractArrayItems(block)
        val result = mutableListOf<Triple<String, Long, List<String>>>()
        for (item in items) {
            val parts = item.split(",")
            if (parts.size >= 2) {
                val name = parts[0].trim().removeSurrounding("\"")
                val price = parts[1].trim().toLongOrNull() ?: 0L
                result.add(Triple(name, price, emptyList()))
            }
        }
        return result.ifEmpty {
            listOf(
                Triple("Starter", 0L, listOf("1 project", "Community support")),
                Triple("Pro", 29L, listOf("Unlimited projects", "Priority support", "API access")),
                Triple("Enterprise", 99L, listOf("SSO", "SLA", "Dedicated support")),
            )
        }
    }

    /** Parse items array: [["Kernel","Typed core"],["IR","Portable graph"]] */
    private fun parseItems(json: String): List<Pair<String, String>> {
        val block = extractArray(json, "items") ?: return listOf(
            "Kernel" to "Typed document core",
            "IR" to "Portable graph ADT",
            "Ledger" to "Append-only event log",
            "Eval" to "Pure expression runtime",
        )
        val items = extractArrayItems(block)
        val result = mutableListOf<Pair<String, String>>()
        for (item in items) {
            val parts = item.split(",")
            if (parts.size >= 2) {
                val k = parts[0].trim().removeSurrounding("\"")
                val v = parts[1].trim().removeSurrounding("\"")
                result.add(k to v)
            }
        }
        return result.ifEmpty {
            listOf(
                "Kernel" to "Typed document core",
                "IR" to "Portable graph ADT",
                "Ledger" to "Append-only event log",
                "Eval" to "Pure expression runtime",
            )
        }
    }

    /** Extract a top-level array block: "name":[ ... ] */
    private fun extractArray(json: String, name: String): String? {
        val keyIndex = json.indexOf(""""$name"""")
        if (keyIndex < 0) return null
        val bracketStart = json.indexOf('[', keyIndex)
        if (bracketStart < 0) return null
        var depth = 0
        for (i in bracketStart until json.length) {
            when (json[i]) {
                '[' -> depth++
                ']' -> depth--
            }
            if (depth == 0) return json.substring(bracketStart, i + 1)
        }
        return null
    }

    /** Split an array block [a,[b,c],d] into top-level items. */
    private fun extractArrayItems(block: String): List<String> {
        val inner = block.trimStart('[').trimEnd(']')
        val items = mutableListOf<String>()
        var depth = 0
        var start = 0
        for (i in inner.indices) {
            when (inner[i]) {
                '[', '{' -> depth++
                ']', '}' -> depth--
                ',' -> if (depth == 0) {
                    items.add(inner.substring(start, i))
                    start = i + 1
                }
            }
        }
        if (start < inner.length) items.add(inner.substring(start))
        return items.map { it.trim() }.filter { it.isNotEmpty() }
    }

    // --- Fallback ----------------------------------------------------------

    /** Fall back to natural-language parsing via PromptCompiler. */
    private fun fallback(prompt: String): Ir.App =
        PromptCompiler.compile(prompt).app
}
