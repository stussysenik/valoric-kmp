package valoric.tea

import valoric.kernel.ir.Ir
import valoric.kernel.project.GeneratedFile
import valoric.kernel.project.Projector
import valoric.kernel.project.Target

/**
 * The single pure reducer. Every intent in the shell routes through here:
 * chat input, navigation, document CRUD, generation, diff, tools. The
 * function never mutates — it returns a fresh [ValoricModel]. That makes
 * every state transition replayable and every render deterministic.
 */
object AppUpdate {

    fun update(model: ValoricModel, msg: Msg): ValoricModel = when (msg) {
        is Msg.Navigate -> model.copy(section = msg.section)
        is Msg.ChatInput -> {
            val newChat = model.chat.copy(input = msg.text)
            model.copy(chat = newChat)
        }
        is Msg.ChatSend -> onChatSend(model)
        is Msg.ChatStream -> onChatStream(model, msg.text)
        is Msg.ChatDone -> onChatDone(model, msg.doc, msg.summary)
        is Msg.SelectDoc -> model.copy(activeDocId = msg.id, section = Section.Workspace)
        is Msg.DeleteDoc -> model.copy(
            documents = model.documents.filterNot { it.id == msg.id },
            activeDocId = if (model.activeDocId == msg.id) null else model.activeDocId,
        )
        is Msg.AcceptGeneration -> onAcceptGeneration(model, msg.doc, msg.name)
        is Msg.SetZoom -> {
            val newWs = model.workspace.copy(zoom = msg.zoom)
            model.copy(workspace = newWs)
        }
        is Msg.ToggleLayers -> model.copy(workspace = model.workspace.copy(layersOpen = !model.workspace.layersOpen))
        is Msg.ToggleInspector -> model.copy(workspace = model.workspace.copy(inspectorOpen = !model.workspace.inspectorOpen))
        is Msg.SetMode -> model.copy(workspace = model.workspace.copy(mode = msg.mode))
        is Msg.SetToolsTab -> model.copy(tools = model.tools.copy(activeTab = msg.tab))
        is Msg.StartDiff -> onStartDiff(model)
        is Msg.ClearDiff -> model.copy(diff = DiffModel())
        is Msg.SetCombo -> onSetCombo(model, msg.combo)
        is Msg.ToggleTarget -> onToggleTarget(model, msg.target)
        is Msg.RunExport -> onRunExport(model)
        is Msg.PreviewFile -> model.copy(export = model.export.copy(activePath = msg.path))
        is Msg.AiStream -> onAiStream(model, msg.text)
        is Msg.AiStage -> onAiStage(model, msg.name, msg.detail)
        is Msg.AiComplete -> onAiComplete(model, msg.app, msg.files, msg.summary)
        is Msg.AiError -> onAiError(model, msg.message)
        is Msg.AiStreamClear -> model.copy(chat = model.chat.copy(streamingText = ""))
        is Msg.OpenKeySettings -> onOpenKeySettings(model)
    }

    // --- Chat ---------------------------------------------------------------

    private fun onChatSend(model: ValoricModel): ValoricModel {
        val text = model.chat.input.trim()
        if (text.isEmpty() || model.chat.isGenerating) return model
        val userMsg = ChatMessage(
            id = "u${model.chat.messages.size}",
            role = ChatRole.User,
            content = text,
            timestamp = model.documents.size.toLong() * 1000L + model.chat.messages.size,
        )
        return model.copy(
            chat = model.chat.copy(
                messages = model.chat.messages + userMsg,
                input = "",
                isGenerating = true,
                streamingText = "",
                pipelineStage = "",
                pipelineDetail = "",
                generatedFiles = emptyList(),
            ),
            generation = model.generation.copy(
                stage = GenerationStage.Parsing,
                lastPrompt = text,
            ),
        )
    }

    private fun onChatStream(model: ValoricModel, chunk: String): ValoricModel =
        model.copy(chat = model.chat.copy(streamingText = model.chat.streamingText + chunk))

    private fun onChatDone(model: ValoricModel, doc: Ir.App?, summary: String): ValoricModel {
        val assistMsg = ChatMessage(
            id = "a${model.chat.messages.size}",
            role = ChatRole.Assistant,
            content = summary,
            timestamp = model.documents.size.toLong() * 1000L + model.chat.messages.size,
            generatedDoc = doc,
        )
        return model.copy(
            chat = model.chat.copy(
                messages = model.chat.messages + assistMsg,
                isGenerating = false,
                streamingText = "",
            ),
            generation = model.generation.copy(stage = if (doc != null) GenerationStage.Done else GenerationStage.Idle),
        )
    }

    // --- AI pipeline events ------------------------------------------------

    private fun onAiStream(model: ValoricModel, chunk: String): ValoricModel =
        model.copy(chat = model.chat.copy(streamingText = model.chat.streamingText + chunk))

    private fun onAiStage(model: ValoricModel, name: String, detail: String): ValoricModel =
        model.copy(chat = model.chat.copy(pipelineStage = name, pipelineDetail = detail))

    private fun onAiComplete(model: ValoricModel, app: Ir.App, files: List<GeneratedFile>, summary: String): ValoricModel {
        val assistMsg = ChatMessage(
            id = "a${model.chat.messages.size}",
            role = ChatRole.Assistant,
            content = summary,
            timestamp = model.documents.size.toLong() * 1000L + model.chat.messages.size,
            generatedDoc = app,
        )
        return model.copy(
            chat = model.chat.copy(
                messages = model.chat.messages + assistMsg,
                isGenerating = false,
                streamingText = "",
                pipelineStage = "",
                pipelineDetail = "",
                generatedFiles = files,
            ),
            generation = model.generation.copy(stage = GenerationStage.Done),
        )
    }

    private fun onAiError(model: ValoricModel, message: String): ValoricModel {
        val errorMsg = ChatMessage(
            id = "e${model.chat.messages.size}",
            role = ChatRole.Assistant,
            content = "⚠ $message",
            timestamp = model.documents.size.toLong() * 1000L + model.chat.messages.size,
        )
        return model.copy(
            chat = model.chat.copy(
                messages = model.chat.messages + errorMsg,
                isGenerating = false,
                streamingText = "",
                pipelineStage = "",
                pipelineDetail = "",
            ),
        )
    }

    private fun onOpenKeySettings(model: ValoricModel): ValoricModel {
        val infoMsg = ChatMessage(
            id = "k${model.chat.messages.size}",
            role = ChatRole.Assistant,
            content = "Set your Cerebras API key in DevTools: localStorage.cerebras_api_key = \"...\"\n" +
                "Get a key at cloud.cerebras.ai. Without one, Valoric uses its built-in compiler.",
            timestamp = model.documents.size.toLong() * 1000L + model.chat.messages.size,
        )
        return model.copy(
            chat = model.chat.copy(messages = model.chat.messages + infoMsg),
        )
    }

    // --- Documents ----------------------------------------------------------

    private fun onAcceptGeneration(model: ValoricModel, doc: Ir.App, name: String): ValoricModel {
        val entry = DocEntry(
            id = "doc-${model.documents.size}",
            name = name,
            app = doc,
            createdAt = model.documents.size.toLong() + 1,
            source = DocSource.Generated,
        )
        return model.copy(
            documents = model.documents + entry,
            activeDocId = entry.id,
            section = Section.Workspace,
        )
    }

    // --- Diff ---------------------------------------------------------------

    private fun onStartDiff(model: ValoricModel): ValoricModel {
        if (model.documents.size < 2) return model.copy(section = Section.Diff)
        val before = model.documents[model.documents.size - 2]
        val after = model.documents.last()
        val diffs = DiffEngine.compute(before.app, after.app)
        return model.copy(
            section = Section.Diff,
            diff = DiffModel(beforeId = before.id, afterId = after.id, diffs = diffs),
        )
    }

    // --- Export --------------------------------------------------------------

    private fun onSetCombo(model: ValoricModel, combo: String): ValoricModel {
        val targets = Target.COMBOS[combo] ?: model.export.targets
        return model.copy(
            export = model.export.copy(
                combo = combo,
                targets = targets,
                generated = false,
                files = emptyList(),
                activePath = null,
            ),
        )
    }

    private fun onToggleTarget(model: ValoricModel, target: Target): ValoricModel {
        val current = model.export.targets
        val next = if (current.contains(target)) current - target else current + target
        return model.copy(
            export = model.export.copy(targets = next, generated = false, files = emptyList(), activePath = null),
        )
    }

    private fun onRunExport(model: ValoricModel): ValoricModel {
        val doc = model.activeDoc ?: return model.copy(
            export = model.export.copy(files = emptyList(), generated = true),
        )
        val files: List<GeneratedFile> = Projector.project(doc.app, model.export.targets, doc.name)
        return model.copy(
            export = model.export.copy(files = files, generated = true, activePath = files.firstOrNull()?.path),
        )
    }
}
