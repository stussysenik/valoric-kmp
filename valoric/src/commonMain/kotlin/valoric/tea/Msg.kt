package valoric.tea

import valoric.kernel.project.Target

/**
 * Every intent a user or the system can raise. A [Msg] is a fact, not a
 * command — "the user sent this message", not "go send this message". The
 * reducer decides what happens. This separation means the same intent can
 * be triggered by a click, a keyboard shortcut, or a test, and the system
 * reacts identically.
 */
sealed class Msg {
    data class Navigate(val section: Section) : Msg()
    data class ChatInput(val text: String) : Msg()
    data object ChatSend : Msg()
    data class ChatStream(val text: String) : Msg()
    data class ChatDone(val doc: valoric.kernel.ir.Ir.App?, val summary: String) : Msg()
    data class SelectDoc(val id: String) : Msg()
    data class DeleteDoc(val id: String) : Msg()
    data class AcceptGeneration(val doc: valoric.kernel.ir.Ir.App, val name: String) : Msg()
    data class SetZoom(val zoom: String) : Msg()
    data object ToggleLayers : Msg()
    data object ToggleInspector : Msg()
    data class SetMode(val mode: WorkspaceMode) : Msg()
    data class SetToolsTab(val tab: ToolsTab) : Msg()
    data object StartDiff : Msg()
    data object ClearDiff : Msg()
    data class SetCombo(val combo: String) : Msg()
    data class ToggleTarget(val target: Target) : Msg()
    data object RunExport : Msg()
    data class PreviewFile(val path: String) : Msg()

    // --- AI pipeline events ------------------------------------------------

    /** A streaming text token from the AI generation pipeline. */
    data class AiStream(val text: String) : Msg()

    /** A pipeline stage transition (parse → compile → project). */
    data class AiStage(val name: String, val detail: String) : Msg()

    /** The full AI pipeline produced a document + projected files. */
    data class AiComplete(
        val app: valoric.kernel.ir.Ir.App,
        val files: List<valoric.kernel.project.GeneratedFile>,
        val summary: String,
    ) : Msg()

    /** The AI pipeline failed. */
    data class AiError(val message: String) : Msg()

    /** Clear the streaming buffer (before a new generation starts). */
    data object AiStreamClear : Msg()

    /** Open the API key settings dialog. */
    data object OpenKeySettings : Msg()
}
