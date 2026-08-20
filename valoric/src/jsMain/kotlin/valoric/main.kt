package valoric

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import valoric.tea.createProjectStorage
import valoric.tea.modelFromJs
import valoric.tea.toJs

/**
 * JS entry point — DOM mode. Renders the Valoric TEA shell into the real DOM
 * tree (not a canvas). This is the single highest-leverage change: it unlocks
 * SEO, accessibility, crawlable content, and web standards — with zero changes
 * to the existing Compose composables.
 *
 * Compose Multiplatform 1.9.3 API:
 *   ComposeViewport  → DOM rendering API (A11Y + HTML interop)
 *   CanvasBasedWindow → Old canvas API (no A11Y, no HTML interop)
 *
 * Wires localStorage persistence so projects survive reload. The TEA loop's
 * state is saved on every dispatch and loaded on startup — the mom-test
 * feature that turns a demo into a product.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val storage = createProjectStorage()
    val loaded = storage.load()?.let { json ->
        try {
            modelFromJs(globalJSON.parse(json))
        } catch (_: Throwable) {
            null
        }
    }
    ComposeViewport {
        ValoricTEA(
            initialModel = loaded,
            afterUpdate = { model ->
                storage.save(globalJSON.stringify(model.toJs()))
            }
        )
    }
}
