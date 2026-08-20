package valoric.tea

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * The Elm Architecture (TEA) for Valoric. The whole shell is one cyclic graph:
 *
 *   dispatch(msg) ──▶ update(model, msg) ──▶ new model ──▶ view(model, dispatch)
 *
 * [Model] is the single source of truth — an immutable snapshot of everything the
 * shell knows. [Msg] is every intent a user or the system can raise. [update] is
 * the only place state changes happen, and it is a pure function. [view] is a
 * pure function of (model, dispatch). No component mutates anything directly;
 * everything flows through dispatch → update → model → view.
 *
 * This is the same shape as Elm, TEA, and MVI — the names differ, the discipline
 * does not. The kernel already works this way (fold over an event log); the UI
 * now does too.
 */
interface TeaApp<Model, Msg> {
    val initial: Model
    fun update(model: Model, msg: Msg): Model
}

/**
 * Hosts a [TeaApp] in Compose. Owns the stateful loop: holds the current [Model],
 * threads [dispatch] through [view], applies [update] on every message. Because
 * the model is immutable and the update is pure, the rendering is deterministic —
 * a given model always renders the same pixels. That is the TEA contract made
 * mechanical.
 */
@Composable
fun <Model, Msg> TeaRender(
    app: TeaApp<Model, Msg>,
    view: @Composable (Model, (Msg) -> Unit) -> Unit,
    initialModel: Model? = null,
    afterUpdate: ((Model) -> Unit)? = null,
) {
    var model by remember { mutableStateOf(initialModel ?: app.initial) }
    val dispatch: (Msg) -> Unit = { msg ->
        val newModel = app.update(model, msg)
        model = newModel
        afterUpdate?.invoke(newModel)
    }
    view(model, dispatch)
}
