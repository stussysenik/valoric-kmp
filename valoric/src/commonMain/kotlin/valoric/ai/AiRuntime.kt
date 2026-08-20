package valoric.ai

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import valoric.kernel.ir.Ir
import valoric.kernel.project.GeneratedFile
import valoric.kernel.project.Projector
import valoric.kernel.project.Target
import valoric.tea.PromptCompiler

/**
 * The AI runtime — orchestrates the generation pipeline. This is the "effect
 * interpreter" in the effect.ts pattern: it turns declarative AI operations
 * into a stream of observable [AiEvent]s the UI can render.
 *
 * Pipeline:
 *   1. Stream chat completion from the LLM (token by token)
 *   2. Parse the full response → Intent → IR
 *   3. Project IR to all selected targets
 *   4. Emit Done with the final document + files
 *
 * The runtime has two modes:
 *   - **LLM mode** (has credentials): real streaming from Cerebras
 *   - **Fallback mode** (no credentials): deterministic PromptCompiler
 *     with streaming-style events (tokens appear with delays for visual feel)
 *
 * Both modes emit the same [AiEvent] shape — the UI doesn't care which
 * mode produced the events.
 */
class AiRuntime(private val client: AiClient) {

    /**
     * Generate a document from a prompt. Emits events as the pipeline
     * progresses. The flow completes when the document is ready.
     */
    fun generate(
        prompt: String,
        targets: Set<Target> = Target.COMBOS.getValue("web"),
        name: String = "valoric",
    ): Flow<AiEvent> = flow {
        if (client.hasCredentials()) {
            generateFromLlm(prompt, targets, name)
                .let { emitAll(it) }
        } else {
            generateFallback(prompt, targets, name)
                .let { emitAll(it) }
        }
    }.catch { e ->
        emit(AiEvent.Error(e.message ?: "Generation failed"))
    }

    // --- LLM mode ----------------------------------------------------------

    private fun generateFromLlm(
        prompt: String,
        targets: Set<Target>,
        name: String,
    ): Flow<AiEvent> = flow {
        emit(AiEvent.Stage("parse", "Reading intent…"))
        delay(150)

        val acc = StringBuilder()

        // Stream from LLM
        client.streamChat(listOf(
            LlmMessage.system(SystemPrompt.PROMPT),
            LlmMessage.user(prompt),
        )).collect { chunk ->
            acc.append(chunk)
            emit(AiEvent.Token(chunk))
        }

        val fullText = acc.toString()

        // If the LLM emitted an error message (starts with ⚠), show it and fall back
        if (fullText.startsWith("⚠")) {
            emit(AiEvent.Token("\n\n$fullText"))
            emitAll(generateFallbackInternal(prompt, targets, name))
            return@flow
        }

        emit(AiEvent.LlmComplete(fullText))
        emit(AiEvent.Stage("compile", "Compiling IR…"))

        // Parse LLM output → IR
        val app = LlmParser.parse(fullText, prompt)
        emit(AiEvent.IrComplete(app))
        emit(AiEvent.Stage("project", "Projecting ${targets.size} targets…"))

        // Project to targets
        val files = ProjectDocument(app, targets, name).let { flowFiles(it) }

        val summary = "${app.cells.size} cells, ${countNodes(app.root)} nodes, " +
            "${files.size} files across ${targets.size} targets."
        emit(AiEvent.Done(app, files, summary))
    }

    // --- Fallback mode -----------------------------------------------------

    private fun generateFallback(
        prompt: String,
        targets: Set<Target>,
        name: String,
    ): Flow<AiEvent> = flow {
        emit(AiEvent.Token("⚡ Using built-in compiler (no Cerebras key).\n\n"))
        generateFallbackInternal(prompt, targets, name).let { emitAll(it) }
    }

    private fun generateFallbackInternal(
        prompt: String,
        targets: Set<Target>,
        name: String,
    ): Flow<AiEvent> = flow {
        emit(AiEvent.Stage("parse", "Reading intent…"))
        delay(200)

        // Stream the NL parse result
        val intent = PromptCompiler.parseIntent(prompt.lowercase(), prompt)
        emit(AiEvent.Token("✓ Intent: ${describeIntent(intent)}\n"))
        delay(100)

        emit(AiEvent.Stage("compile", "Compiling IR…"))
        delay(200)

        val result = PromptCompiler.compile(prompt)
        emit(AiEvent.Token("✓ ${result.summary}\n"))
        delay(100)

        val app = result.app
        emit(AiEvent.IrComplete(app))
        emit(AiEvent.Stage("project", "Projecting ${targets.size} targets…"))

        val files = ProjectDocument(app, targets, name).let { flowFiles(it) }

        emit(AiEvent.Done(app, files, result.summary))
    }

    // --- Target projection (shared) ----------------------------------------

    private data class ProjectDocument(
        val app: Ir.App,
        val targets: Set<Target>,
        val name: String,
    )

    private fun flowFiles(doc: ProjectDocument): List<GeneratedFile> {
        val files = Projector.project(doc.app, doc.targets, doc.name)
        return files
    }

    private fun countNodes(node: Ir.Node): Int = when (val k = node.kind) {
        is Ir.NodeKind.NStack -> 1 + k.children.sumOf { countNodes(Ir.Node(it.id, it.k)) }
        is Ir.NodeKind.NGrid -> 1 + k.children.sumOf { countNodes(Ir.Node(it.id, it.k)) }
        else -> 1
    }

    private fun describeIntent(intent: PromptCompiler.Intent): String = when (intent) {
        is PromptCompiler.Intent.Landing -> "Landing page"
        is PromptCompiler.Intent.Dashboard -> "Dashboard"
        is PromptCompiler.Intent.Product -> "Product page"
        is PromptCompiler.Intent.Pricing -> "Pricing page"
        is PromptCompiler.Intent.Counter -> "Counter app"
        is PromptCompiler.Intent.Profile -> "Profile card"
        is PromptCompiler.Intent.Grid -> "Feature grid"
    }
}
