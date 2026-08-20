package valoric.tea

import valoric.kernel.ir.Ir
import valoric.kernel.project.Target

/**
 * Root model — the entire shell state, immutable. Every pixel resolves from
 * this through [TeaRender]. Sections are the top-level navigation; the chat,
 * workspace, documents, generation, and diff subsystems each own a slice.
 */
data class ValoricModel(
    val section: Section = Section.Generate,
    val chat: ChatModel = ChatModel(),
    val documents: List<DocEntry> = emptyList(),
    val activeDocId: String? = null,
    val workspace: WorkspaceModel = WorkspaceModel(),
    val generation: GenerationModel = GenerationModel(),
    val diff: DiffModel = DiffModel(),
    val tools: ToolsModel = ToolsModel(),
    val export: ExportModel = ExportModel(),
) {
    val activeDoc: DocEntry? get() = documents.firstOrNull { it.id == activeDocId }
}

/** Top-level navigation sections. Each is a first-class surface, not a sub-tab. */
enum class Section(val label: String, val glyph: String) {
    Generate("Studio", "✦"),
    Documents("Documents", "▤"),
    Workspace("Design", "▣"),
    Diff("Versions", "⇄"),
    Tools("Motion", "⌁"),
    Ledger("Content", "◈"),
    Export("Export", "⤓"),
}

// ---------------------------------------------------------------------------
// Chat subsystem — the AI conversation surface.
// ---------------------------------------------------------------------------

data class ChatModel(
    val messages: List<ChatMessage> = listOf(ChatMessage.welcome()),
    val input: String = "",
    val isGenerating: Boolean = false,
    val streamingText: String = "",
    val pipelineStage: String = "",
    val pipelineDetail: String = "",
    val generatedFiles: List<valoric.kernel.project.GeneratedFile> = emptyList(),
)

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val content: String,
    val timestamp: Long,
    val generatedDoc: Ir.App? = null,
    val docName: String? = null,
) {
    companion object {
        fun welcome() = ChatMessage(
            id = "welcome",
            role = ChatRole.Assistant,
            content = "I turn intent into a portable interface system. Describe a surface, " +
                "a content model, or a motion rule and I’ll compile it to a typed document " +
                "you can inspect, refine, and project to every target.\n\n" +
                "Try: *a landing page with a calm hero, proof section, and scroll reveal*",
            timestamp = 0L,
        )
    }
}

enum class ChatRole { User, Assistant, System }

// ---------------------------------------------------------------------------
// Document registry — every generated or loaded document lives here.
// ---------------------------------------------------------------------------

data class DocEntry(
    val id: String,
    val name: String,
    val app: Ir.App,
    val createdAt: Long,
    val rev: Int = 1,
    val source: DocSource = DocSource.Generated,
)

enum class DocSource { Generated, Edited, Imported }

// ---------------------------------------------------------------------------
// Workspace — canvas state (zoom, mode, selection).
// ---------------------------------------------------------------------------

data class WorkspaceModel(
    val mode: WorkspaceMode = WorkspaceMode.Canvas,
    val zoom: String = "100%",
    val layersOpen: Boolean = true,
    val inspectorOpen: Boolean = true,
)

enum class WorkspaceMode { Canvas, Split, Diff }

// ---------------------------------------------------------------------------
// Generation — the pipeline state for prompt → IR.
// ---------------------------------------------------------------------------

data class GenerationModel(
    val stage: GenerationStage = GenerationStage.Idle,
    val lastPrompt: String = "",
)

enum class GenerationStage(val label: String) {
    Idle("idle"),
    Parsing("parsing intent"),
    Compiling("compiling IR"),
    Validating("validating"),
    Done("complete"),
}

// ---------------------------------------------------------------------------
// Diff — before/after between two document revisions.
// ---------------------------------------------------------------------------

data class DiffModel(
    val beforeId: String? = null,
    val afterId: String? = null,
    val diffs: List<DiffEntry> = emptyList(),
)

data class DiffEntry(
    val path: String,
    val before: String,
    val after: String,
)

// ---------------------------------------------------------------------------
// Tools — dev/utility surface context panel.
// ---------------------------------------------------------------------------

data class ToolsModel(
    val activeTab: ToolsTab = ToolsTab.Pipeline,
)

enum class ToolsTab(val label: String) {
    Pipeline("Pipeline"),
    Tokens("Tokens"),
    Kernel("Kernel"),
    Stats("Stats"),
}

// ---------------------------------------------------------------------------
// Export — target projection: pick combos, generate files for the active doc.
// ---------------------------------------------------------------------------

data class ExportModel(
    val combo: String = "web",
    val targets: Set<Target> = Target.COMBOS.getValue("web"),
    val files: List<valoric.kernel.project.GeneratedFile> = emptyList(),
    val activePath: String? = null,
    val generated: Boolean = false,
) {
    val activeFile: valoric.kernel.project.GeneratedFile?
        get() = files.firstOrNull { it.path == activePath } ?: files.firstOrNull()
}
