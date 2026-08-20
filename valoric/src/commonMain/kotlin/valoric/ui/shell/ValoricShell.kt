package valoric.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import valoric.ai.AiEvent
import valoric.ai.AiRuntime
import valoric.ai.createAiClient
import valoric.kernel.project.Target
import valoric.tea.DiffModel
import valoric.tea.GenerationStage
import valoric.tea.Msg
import valoric.tea.PromptCompiler
import valoric.tea.Section
import valoric.tea.ToolsTab
import valoric.tea.ValoricModel
import valoric.ui.components.VLabel
import valoric.ui.components.LabelRole
import valoric.ui.theme.LocalPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The main TEA shell — the OS frame. Layout:
 *
 *   ┌──────────┬────────────────────────────────────────────┐
 *   │ Sidebar  │ Main content area                          │
 *   │ (240dp)  │ (switches by section)                      │
 *   │          │                                            │
 *   │ Nav      │  Generate → ChatPanel                      │
 *   │ Docs     │  Documents → DocumentWorkspace              │
 *   │ Status   │  Workspace → DocumentWorkspace (canvas)     │
 *   │          │  Diff → DiffViewer                         │
 *   │          │  Tools → ToolsPanel                        │
 *   │          │  Ledger → LedgerPanel                      │
 *   └──────────┴────────────────────────────────────────────┘
 *
 * The shell also hosts the generation lifecycle. When the model enters the
 * generating state, a [LaunchedEffect] runs the [PromptCompiler] and streams
 * the result back through dispatch. This keeps the update function pure while
 * still allowing the v0 to showcase async generation.
 */
@Composable
fun ValoricShell(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current

    Row(Modifier.fillMaxSize().background(p.colors.bg)) {
        // ---- Sidebar ----
        Sidebar(model, dispatch)

        // ---- Main content ----
        Box(Modifier.fillMaxHeight().weight(1f).background(p.colors.bg)) {
            when (model.section) {
                Section.Generate -> ChatPanel(model, dispatch)
                Section.Documents -> DocumentWorkspace(model, dispatch)
                Section.Workspace -> DocumentWorkspace(model, dispatch)
                Section.Diff -> DiffViewer(model, dispatch)
                Section.Tools -> ToolsPanel(model, dispatch)
                Section.Ledger -> LedgerPanel(model, dispatch)
                Section.Export -> ExportPanel(model, dispatch)
            }
        }
    }

    // ---- Generation lifecycle ----
    // When the user sends a prompt (isGenerating=true), run the AI generation
    // pipeline and stream the events. This is the only "side effect" in the
    // shell — everything else is pure TEA. The pipeline uses the Cerebras API
    // when a key is available, falling back to the deterministic compiler.
    LaunchedEffect(model.chat.isGenerating, model.generation.lastPrompt) {
        if (model.chat.isGenerating && model.generation.lastPrompt.isNotEmpty()) {
            val prompt = model.generation.lastPrompt
            val runtime = AiRuntime(createAiClient())
            runtime.generate(
                prompt = prompt,
                targets = model.export.targets.ifEmpty { Target.COMBOS.getValue("web") },
                name = "valoric",
            ).collect { event ->
                when (event) {
                    is AiEvent.Token -> dispatch(Msg.AiStream(event.text))
                    is AiEvent.Stage -> dispatch(Msg.AiStage(event.name, event.detail))
                    is AiEvent.LlmComplete -> Unit // LLM done — parser takes over
                    is AiEvent.IrComplete -> Unit // IR done — projector takes over
                    is AiEvent.ProjectionComplete -> Unit // files ready
                    is AiEvent.Done -> dispatch(Msg.AiComplete(event.app, event.files, event.summary))
                    is AiEvent.Error -> dispatch(Msg.AiError(event.message))
                }
            }
        }
    }
}

/**
 * Document workspace — shows the active document in a canvas. Reuses the
 * existing [valoric.ui.workspace.Workspace] renderer.
 */
@Composable
fun DocumentWorkspace(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    val doc = model.activeDoc
    if (doc == null) {
        Box(Modifier.fillMaxSize().background(p.colors.bg), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VLabel("No document selected", role = LabelRole.Heading)
                Spacer(Modifier.height(p.spacing.s8))
                VLabel(
                    "Generate one from the chat, or open an existing document",
                    role = LabelRole.Caption,
                )
            }
        }
    } else {
        val app = doc.app
        val eval = remember(app) { valoric.kernel.eval.Eval(app) }
        var selected by remember { mutableStateOf<valoric.kernel.ir.Ir.NodeId?>(null) }

        Column(Modifier.fillMaxSize().background(p.colors.bg)) {
            // Toolbar.
            Row(
                Modifier.fillMaxWidth().height(48.dp).background(p.colors.surface)
                    .padding(horizontal = p.spacing.s16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VLabel(doc.name, role = LabelRole.Heading)
                Spacer(Modifier.width(p.spacing.s12))
                Text("·", color = p.colors.textFaint, style = p.type.body)
                Spacer(Modifier.width(p.spacing.s12))
                Text(
                    "${app.cells.size} cells · rev ${doc.rev}",
                    color = p.colors.textFaint,
                    style = p.type.caption.copy(fontFamily = FontFamily.Monospace),
                )
            }
            // Canvas.
            Box(
                Modifier.fillMaxSize().padding(p.spacing.s24),
                contentAlignment = Alignment.TopCenter,
            ) {
                val shape = androidx.compose.foundation.shape.RoundedCornerShape(p.radii.panel)
                Box(
                    Modifier
                        .width(680.dp)
                        .background(p.colors.surface, shape)
                        .padding(p.spacing.s24),
                ) {
                    valoric.ui.workspace.NodeView(app.root, eval, selected = false, onSelect = { selected = it })
                }
            }
        }
    }
}
