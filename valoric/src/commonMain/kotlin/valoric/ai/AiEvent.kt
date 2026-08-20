package valoric.ai

import valoric.kernel.ir.Ir
import valoric.kernel.project.GeneratedFile

/**
 * Events emitted during the AI generation pipeline. The UI collects these
 * and renders them as they arrive — this is what makes streaming feel real:
 * each event is a discrete, renderable fact the TEA loop can fold into state.
 *
 * This is the "effect output" in the effect.ts pattern: the pipeline declares
 * what it wants to do (stream from LLM, compile IR, project targets), and
 * these events are the observable trace the UI reads.
 */
sealed class AiEvent {
    /** A streaming text token from the LLM. */
    data class Token(val text: String) : AiEvent()

    /** A pipeline stage transition (parse → compile → project). */
    data class Stage(val name: String, val detail: String) : AiEvent()

    /** The LLM's full response has been received. */
    data class LlmComplete(val fullText: String) : AiEvent()

    /** IR compilation produced a document. */
    data class IrComplete(val app: Ir.App) : AiEvent()

    /** Target projection produced files. */
    data class ProjectionComplete(val files: List<GeneratedFile>) : AiEvent()

    /** The full pipeline is complete — the document is ready to accept. */
    data class Done(
        val app: Ir.App,
        val files: List<GeneratedFile>,
        val summary: String,
    ) : AiEvent()

    /** Something went wrong — the error message is user-facing. */
    data class Error(val message: String) : AiEvent()
}
