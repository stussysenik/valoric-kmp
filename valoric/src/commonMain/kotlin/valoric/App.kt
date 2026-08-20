package valoric

import androidx.compose.runtime.Composable
import valoric.tea.TeaRender
import valoric.tea.ValoricApp
import valoric.ui.shell.ValoricShell
import valoric.ui.theme.ValoricThemeDefault

/**
 * The Valoric TEA shell — a pure composable that can be hosted by any entry
 * point. The JS target hosts it via `renderComposable` in [main]; iOS hosts
 * it via `ComposeUIViewController`. The shell itself is a pure TEA loop:
 *
 *   dispatch(msg) ──▶ update(model, msg) ──▶ new model ──▶ view(model, dispatch)
 *
 * The only "side effect" is the generation lifecycle in [ValoricShell], which
 * runs the prompt compiler when the user sends a message. Everything else is
 * deterministic, replayable, inspectable.
 */
@Composable
fun ValoricTEA(
    initialModel: tea.ValoricModel? = null,
    afterUpdate: ((tea.ValoricModel) -> Unit)? = null,
) {
    ValoricThemeDefault {
        TeaRender(
            app = ValoricApp,
            view = { model, dispatch -> ValoricShell(model, dispatch) },
            initialModel = initialModel,
            afterUpdate = afterUpdate,
        )
    }
}
