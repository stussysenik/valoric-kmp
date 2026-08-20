package valoric.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import valoric.tea.ChatMessage
import valoric.tea.ChatRole
import valoric.tea.Msg
import valoric.tea.Section
import valoric.tea.ValoricModel
import valoric.ui.components.ButtonLevel
import valoric.ui.components.LabelRole
import valoric.ui.components.VButton
import valoric.ui.components.VChip
import valoric.ui.components.VLabel
import valoric.ui.theme.LocalPalette
import valoric.kernel.project.Target

/** The studio control room: conversation in the middle, compiler intent on the right. */
@Composable
fun ChatPanel(model: ValoricModel, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    val listState = rememberLazyListState()

    LaunchedEffect(model.chat.messages.size, model.chat.streamingText) {
        if (model.chat.messages.isNotEmpty()) listState.animateScrollToItem(model.chat.messages.size - 1)
    }

    Column(Modifier.fillMaxSize().background(p.colors.bg)) {
        StudioHeader(model)
        Row(Modifier.fillMaxSize().padding(horizontal = p.spacing.s24, vertical = p.spacing.s16), horizontalArrangement = Arrangement.spacedBy(p.spacing.s24)) {
            Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(p.spacing.s12)) {
                IntroLine(model)
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(p.spacing.s16),
                ) {
                    items(model.chat.messages, key = { it.id }) { MessageRow(it, dispatch) }
                    if (model.chat.isGenerating && model.chat.streamingText.isNotEmpty()) item { StreamingRow(model.chat.streamingText, model.chat.pipelineStage, model.chat.pipelineDetail) }
                    if (model.chat.isGenerating && model.chat.generatedFiles.isNotEmpty()) item { GeneratedFilesRow(model.chat.generatedFiles, dispatch) }
                }
                ComposerRow(model.chat.input, model.chat.isGenerating, dispatch)
            }
            TargetRail(model)
        }
    }
}

@Composable
private fun StudioHeader(model: ValoricModel) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().height(64.dp).background(p.colors.surface).padding(horizontal = p.spacing.s24),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s2)) {
            VLabel("Studio", role = LabelRole.Title)
            Text("One intent · every surface", color = p.colors.textDim, style = p.type.caption)
        }
        Spacer(Modifier.weight(1f))
        VChip("LIVE KERNEL", active = model.chat.isGenerating)
        Spacer(Modifier.width(p.spacing.s8))
        Text("⌘ K", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
    }
}

@Composable
private fun IntroLine(model: ValoricModel) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(p.spacing.s4)) {
            VLabel(if (model.chat.messages.size > 1) "Keep shaping the system" else "What are we making?", role = LabelRole.Heading)
            Text("Describe the behavior, structure, and feel. Valoric turns it into a typed, portable document.", color = p.colors.textDim, style = p.type.body)
        }
        Text("draft / 01", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
    }
}

@Composable
private fun TargetRail(model: ValoricModel) {
    val p = LocalPalette.current
    Column(
        Modifier.width(240.dp).fillMaxSize().clip(RoundedCornerShape(p.radii.panel)).background(p.colors.surface).border(Dp.Hairline, p.colors.border, RoundedCornerShape(p.radii.panel)).padding(p.spacing.s16),
        verticalArrangement = Arrangement.spacedBy(p.spacing.s12),
    ) {
        VLabel("COMPILE TO", role = LabelRole.Caption, color = p.colors.textDim)
        TargetRow("JS", "web runtime", "ready", true)
        TargetRow("CSS", "design tokens", "ready", true)
        TargetRow("WASM", "portable core", "next", false)
        TargetRow("WebGPU", "visual compute", "next", false)
        TargetRow("Flutter", "mobile + desktop", "next", false)
        TargetRow("SwiftUI", "Apple surfaces", "next", false)
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.card)).background(p.colors.surface2).padding(p.spacing.s12)) {
            Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
                Text("Compiler graph", color = p.colors.text, style = p.type.label)
                Text("prompt → IR → target", color = p.colors.textDim, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                Text("The document stays canonical. Targets are projections.", color = p.colors.textFaint, style = p.type.caption)
            }
        }
    }
}

@Composable
private fun TargetRow(name: String, detail: String, status: String, active: Boolean) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(p.radii.control)).background(if (active) p.colors.accent else p.colors.borderStrong))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(p.spacing.s2)) {
            Text(name, color = if (active) p.colors.text else p.colors.textDim, style = p.type.label)
            Text(detail, color = p.colors.textFaint, style = p.type.caption)
        }
        Text(status, color = if (active) p.colors.accent else p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
    }
}

@Composable
private fun MessageRow(msg: ChatMessage, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    val isUser = msg.role == ChatRole.User
    Column(Modifier.fillMaxWidth().padding(end = if (isUser) 0.dp else p.spacing.s32), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        Text(if (isUser) "you" else "valoric", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        Spacer(Modifier.height(p.spacing.s4))
        Box(Modifier.fillMaxWidth(if (isUser) 0.8f else 1f).clip(RoundedCornerShape(p.radii.card)).background(if (isUser) p.colors.accent.copy(alpha = 0.12f) else p.colors.surface).padding(p.spacing.s12)) {
            Text(msg.content, color = p.colors.text, style = p.type.body)
        }
        if (msg.generatedDoc != null) {
            Spacer(Modifier.height(p.spacing.s8))
            VButton("Open in workspace", onClick = { dispatch(Msg.AcceptGeneration(msg.generatedDoc, msg.docName ?: "Generated")) })
        }
    }
}

@Composable
private fun StreamingRow(text: String, stage: String, detail: String) {
    val p = LocalPalette.current
    Column {
        Text("valoric", color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
        Spacer(Modifier.height(p.spacing.s4))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.card)).background(p.colors.surface).padding(p.spacing.s12)) {
            if (stage.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
                    Box(Modifier.size(6.dp).clip(RoundedCornerShape(p.radii.pill)).background(p.colors.accent))
                    Text(stageIcon(stage) + " " + detail, color = p.colors.accent, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                }
                Spacer(Modifier.height(p.spacing.s8))
            }
            Text(text, color = p.colors.text, style = p.type.body)
        }
    }
}

private fun stageIcon(stage: String): String = when (stage) {
    "parse" -> "◎"
    "compile" -> "◉"
    "project" -> "◆"
    else -> "●"
}

@Composable
private fun GeneratedFilesRow(files: List<valoric.kernel.project.GeneratedFile>, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    if (files.isEmpty()) return
    Column {
        Spacer(Modifier.height(p.spacing.s8))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            Text("▣", color = p.colors.accent, style = p.type.body)
            Text("${files.size} files generated", color = p.colors.text, style = p.type.label)
        }
        Spacer(Modifier.height(p.spacing.s4))
        files.groupBy { it.target.seam }.forEach { (seam, seamFiles) ->
            Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s4), verticalAlignment = Alignment.CenterVertically) {
                Text(seam, color = p.colors.textFaint, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                seamFiles.forEach { file ->
                    Box(Modifier.clip(RoundedCornerShape(p.radii.control)).background(p.colors.surface2).padding(horizontal = p.spacing.s4, vertical = p.spacing.s2)) {
                        Text(file.target.ext, color = p.colors.textDim, style = p.type.caption.copy(fontFamily = FontFamily.Monospace))
                    }
                }
            }
        }
        Spacer(Modifier.height(p.spacing.s8))
        VButton("Open in workspace", onClick = { dispatch(Msg.Navigate(Section.Export)) })
    }
}

@Composable
private fun ComposerRow(input: String, isGenerating: Boolean, dispatch: (Msg) -> Unit) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            listOf("design a landing page", "build a dashboard", "create a pricing page").forEach { suggestion ->
                VChip(suggestion, active = false, onClick = { dispatch(Msg.ChatInput(suggestion)) })
            }
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.panel)).background(p.colors.surface).border(Dp.Hairline, p.colors.borderStrong, RoundedCornerShape(p.radii.panel)).padding(p.spacing.s12)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
                BasicTextField(value = input, onValueChange = { dispatch(Msg.ChatInput(it)) }, modifier = Modifier.weight(1f), textStyle = p.type.body.copy(color = p.colors.text), cursorBrush = SolidColor(p.colors.accent), enabled = !isGenerating, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { dispatch(Msg.ChatSend) }), decorationBox = { inner -> Box { if (input.isEmpty()) Text("Describe an app — the AI compiles it to a typed document.", color = p.colors.textFaint, style = p.type.body); inner() } })
                VButton(if (isGenerating) "···" else "Compile", onClick = { dispatch(Msg.ChatSend) }, enabled = !isGenerating && input.isNotBlank(), level = ButtonLevel.Primary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s8)) {
            VChip("API Key", active = false, onClick = { dispatch(Msg.OpenKeySettings) })
            Text("Cerebras powers real-time LLM generation. Without a key, Valoric uses its built-in compiler.", color = p.colors.textFaint, style = p.type.caption)
        }
    }
}
