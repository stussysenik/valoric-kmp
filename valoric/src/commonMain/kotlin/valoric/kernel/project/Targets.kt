package valoric.kernel.project

/**
 * Every projection target the engine can emit from a canonical [valoric.kernel.ir.Ir.App].
 * Each target is a pure function IR → source string, so the same document can be projected
 * to any combination of targets deterministically. These are the "combos" the export
 * surface lets the user pick: js+css+lit+nanostore for the web seam, webgpu+metal for the
 * visual-compute seam, wasm for the portable core.
 */
enum class Target(
    val id: String,
    val label: String,
    val ext: String,
    val mime: String,
    val seam: String,
) {
    LIT("lit", "Lit component", ".js", "text/javascript", "web"),
    NANOSTORE("nanostore", "Nanostore", ".js", "text/javascript", "web"),
    JS("js", "Vanilla WC", ".js", "text/javascript", "web"),
    CSS("css", "Design tokens", ".css", "text/css", "web"),
    JSON("json", "IR canonical", ".json", "application/json", "core"),
    WASM("wasm", "WASM loader", ".js", "text/javascript", "core"),
    WEBGPU("webgpu", "WebGPU pipeline", ".js", "text/javascript", "gpu"),
    METAL("metal", "Metal shader", ".metal", "text/plain", "gpu");

    companion object {
        /** Preset bundles the user can pick with one click. */
        val COMBOS = mapOf(
            "web" to setOf(LIT, NANOSTORE, CSS),
            "web-lite" to setOf(JS, CSS),
            "shader" to setOf(WEBGPU, METAL),
            "core" to setOf(JSON, WASM),
            "all" to entries.toSet(),
        )
    }
}

/** A generated file — [path] is the filename, [content] the emitted source. */
data class GeneratedFile(val path: String, val content: String, val target: Target)
