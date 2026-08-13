package valoric.ui.checkpoint

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import valoric.ui.components.VButton
import valoric.ui.components.VChip
import valoric.ui.components.VInput
import valoric.ui.components.VLabel
import valoric.ui.components.LabelRole
import valoric.ui.theme.LocalPalette

/**
 * System B — Launch Checkpoint. A minimalist, theme-adaptive launchpad for rapid brief
 * entry. "one user completes prompt -> edit -> agent -> history -> publish, on one
 * document." Centered flow: previous prompt pills, a single active input, a primary dark
 * run button. Doorway 1 surface (the prompt is the document seed).
 */
@Composable
fun Checkpoint(onRun: (String) -> Unit = {}) {
    val p = LocalPalette.current
    val history = remember {
        listOf(
            "a counter with one button that adds one",
            "a product page with price computed from cells",
            "an inventory list from a list cell",
            "a 2x2 feature grid with live readback",
        )
    }
    var prompt by remember { mutableStateOf("") }

    Box(
        Modifier
            .fillMaxSize()
            .background(p.colors.bg)
            .padding(p.spacing.s32),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.width(600.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(p.spacing.s16),
        ) {
            // Title + subtitle — pure typography tokens.
            VLabel("Valoric", role = LabelRole.Title)
            VLabel(
                "one user completes prompt → edit → agent → history → publish, on one document",
                role = LabelRole.Caption,
            )
            Spacer(Modifier.height(p.spacing.s8))

            // Previous prompt pills — history doorway.
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(p.radii.card)).background(p.colors.surface).padding(p.spacing.s12),
                horizontalArrangement = Arrangement.spacedBy(p.spacing.s8),
            ) {
                history.takeLast(3).forEach { h ->
                    VChip(h, active = false, onClick = { prompt = h })
                }
            }

            // Active prompt input — the single control.
            VInput(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = "Describe the document you want to generate…",
            )

            // Primary run action.
            VButton(
                label = "Run",
                onClick = { if (prompt.isNotBlank()) onRun(prompt) },
                modifier = Modifier.fillMaxWidth(),
            )

            // Footer readback.
            VLabel("doorway 1 / system b", role = LabelRole.Mono)
        }
    }
}
