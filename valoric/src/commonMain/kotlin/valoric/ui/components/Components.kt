package valoric.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import valoric.ui.theme.LocalPalette
import androidx.compose.material3.Text

/**
 * Stateless, intent-dispatching building blocks. Every color / space / radius comes from
 * [LocalPalette]; there are no literals here. Each component is a pure function of its
 * props + the active palette, so the whole set re-skins when the palette swaps. That is
 * what keeps the shell target-agnostic: these run identically on JS / iOS / desktop.
 */

// ---------------------------------------------------------------------------
// Button — primary action. States: idle | hover | pressed | disabled (modeled via props).
// ---------------------------------------------------------------------------

enum class ButtonLevel { Primary, Ghost, Danger }

@Composable
fun VButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    level: ButtonLevel = ButtonLevel.Primary,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    val (bg, fg) = when {
        !enabled -> p.colors.textFaint to p.colors.surface2
        level == ButtonLevel.Danger -> p.colors.danger to Color.White
        level == ButtonLevel.Ghost -> Color.Transparent to p.colors.accent
        else -> p.colors.accent to Color.White
    }
    val shape = RoundedCornerShape(p.radii.control)
    Box(
        modifier
            .clip(shape)
            .background(bg, shape)
            .border(
                width = if (level == ButtonLevel.Ghost && enabled) Dp.Hairline else Dp.Unspecified,
                color = p.colors.border, shape = shape,
            )
            .clickable(enabled = enabled, indication = null, interactionSource = remember { MutableInteractionSource() }) { onClick() }
            .padding(horizontal = p.spacing.s16, vertical = p.spacing.s12),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, style = p.type.label, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------------------
// Chip / tag — small toggleable pill. active drives the accent fill.
// ---------------------------------------------------------------------------

@Composable
fun VChip(
    label: String,
    active: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val bg = if (active) p.colors.accent else p.colors.surface2
    val fg = if (active) Color.White else p.colors.textDim
    Box(
        modifier
            .clip(RoundedCornerShape(p.radii.pill))
            .background(bg)
            .then(
                if (onClick != null) Modifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onClick,
                ) else Modifier,
            )
            .padding(horizontal = p.spacing.s12, vertical = p.spacing.s4),
    ) {
        Text(label, color = fg, style = p.type.caption)
    }
}

// ---------------------------------------------------------------------------
// Input — single-line text field on a surface-2 ground. Stateless: reports changes,
// parent owns the value (Doorway 2 pattern — no local mutated state).
// ---------------------------------------------------------------------------

@Composable
fun VInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(p.radii.control)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.colors.surface2, shape)
            .border(Dp.Hairline, p.colors.border, shape)
            .padding(horizontal = p.spacing.s12, vertical = p.spacing.s8),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = p.type.body.copy(color = p.colors.text),
            cursorBrush = SolidColor(p.colors.accent),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(placeholder, color = p.colors.textFaint, style = p.type.body)
                    inner()
                }
            },
        )
    }
}

// ---------------------------------------------------------------------------
// Label — typography helper that resolves a token role to a style + color.
// ---------------------------------------------------------------------------

enum class LabelRole { Title, Heading, Body, Label, Caption, Mono }

@Composable
fun VLabel(
    text: String,
    role: LabelRole,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    val p = LocalPalette.current
    val style = when (role) {
        LabelRole.Title -> p.type.title
        LabelRole.Heading -> p.type.heading
        LabelRole.Body -> p.type.body
        LabelRole.Label -> p.type.label
        LabelRole.Caption -> p.type.caption
        LabelRole.Mono -> p.type.caption.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
    }
    val c = color ?: when (role) {
        LabelRole.Caption, LabelRole.Mono -> p.colors.textDim
        else -> p.colors.text
    }
    Text(text, color = c, style = style, modifier = modifier)
}

// ---------------------------------------------------------------------------
// Panel — a surface container with a title rail. Used for Layers / Inspector / Docks.
// ---------------------------------------------------------------------------

@Composable
fun VPanel(
    title: String,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    titleRole: LabelRole = LabelRole.Label,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(p.radii.panel)
    val base = modifier
        .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
        .clip(shape)
        .background(p.colors.surface, shape)
        .border(Dp.Hairline, p.colors.border, shape)
    Column(base.padding(p.spacing.s12)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            VLabel(title.uppercase(), role = titleRole, color = p.colors.textDim)
            Row(horizontalArrangement = Arrangement.spacedBy(p.spacing.s4), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        Column(Modifier.fillMaxWidth().padding(top = p.spacing.s8), verticalArrangement = Arrangement.spacedBy(p.spacing.s4), content = content)
    }
}

// ---------------------------------------------------------------------------
// StatusBar — slim readback rail (kernel/doorway state).
// ---------------------------------------------------------------------------

@Composable
fun StatusBar(left: String, right: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .height(p.spacing.s32)
            .background(p.colors.surface2)
            .padding(horizontal = p.spacing.s16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(left, color = p.colors.textDim, style = p.type.caption.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace))
        Text(right, color = p.colors.textDim, style = p.type.caption.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace))
    }
}
