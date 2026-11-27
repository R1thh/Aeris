package com.metrolist.shared.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.chip_content_description
import com.metrolist.shared.ui.components.glass.AerisGlass
import com.metrolist.shared.ui.components.glass.AerisHazeState
import com.metrolist.shared.ui.components.glass.aerisLiquidGlass
import com.metrolist.shared.ui.tv.tvFocusHighlight
import com.metrolist.shared.ui.utils.carouselScroll
import org.jetbrains.compose.resources.stringResource

private val ChipShelfHeight = 48.dp

/** Fully rounded chip outline; the glass material has to be clipped to the same shape. */
private val ChipShape = RoundedCornerShape(percent = 50)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ChipShelf(
    options: List<T>,
    selectedOption: T?,
    onSelectionChange: (T?) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    allLabel: String? = null,
    pinnedLabel: String? = null,
    onPinnedClick: () -> Unit = {},
    selectionRequired: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp),
    leadingContent: (@Composable () -> Unit)? = null,
    scrollState: ScrollState = rememberScrollState(),
    glass: AerisHazeState? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(ChipShelfHeight)
                .clipToBounds()
                .focusGroup()
                .selectableGroup()
                .carouselScroll(scrollState)
                .horizontalScroll(scrollState)
                .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.invoke()
        pinnedLabel?.let { text ->
            ShelfChip(
                text = text,
                selected = true,
                onClick = onPinnedClick,
                glass = glass,
            )
        }
        allLabel?.let { text ->
            ShelfChip(
                text = text,
                selected = selectedOption == null,
                onClick = { onSelectionChange(null) },
                glass = glass,
            )
        }
        options.forEach { option ->
            val selected = selectedOption == option
            ShelfChip(
                text = label(option),
                selected = selected,
                onClick = {
                    onSelectionChange(
                        if (selected && !selectionRequired) null else option,
                    )
                },
                glass = glass,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShelfChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    glass: AerisHazeState? = null,
) {
    val containerHeight = ButtonDefaults.ExtraSmallContainerHeight
    val chipDescription = stringResource(Res.string.chip_content_description, text)
    ExpressiveFilterChip(
        selected = selected,
        onClick = onClick,
        glass = glass,
        modifier =
            Modifier.height(containerHeight).clearAndSetSemantics {
                contentDescription = chipDescription
                role = Role.Button
                this.selected = selected
                onClick {
                    onClick()
                    true
                }
            },
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        },
    )
}

/**
 * An expressive filter chip that can carry a liquid glass container.
 *
 * @param glass Backdrop to refract. `null` keeps the plain Material container, which is what every
 *   call site outside the Android shell gets.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    glass: AerisHazeState? = null,
) {
    val containerHeight = ButtonDefaults.ExtraSmallContainerHeight
    // The reference's chip row is the one bright accent in the header: unselected chips are a
    // smoked container pane, the selected one is filled with the pale `primary` token and its label
    // flips to `on-primary`. A white film here would wash all five chips into the same grey.
    val glassModifier =
        if (glass == null) {
            Modifier
        } else {
            Modifier
                .clip(ChipShape)
                .aerisLiquidGlass(
                    state = glass,
                    glassShape = ChipShape,
                    blurRadius = AerisGlass.Blur,
                    surfaceColor =
                        if (selected) {
                            // A selected chip is the one solid accent in the header: a fully
                            // opaque `primary` fill, so its label can flip to `on-primary`.
                            MaterialTheme.colorScheme.primary
                        } else {
                            AerisGlass.SmokedTint
                        },
                    qualityFraction = 0.45f,
                )
        }
    // A transparent container lets the glass modifier below paint the material; the plain chip
    // keeps its Material colours when there is no backdrop to sample.
    val containerColor = if (glass == null) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent
    val checkedContainerColor =
        if (glass == null) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
    // The glass material is a pill in every state, so the button has to be one too or the two
    // outlines disagree. Without glass the expressive shape morph is left untouched.
    val shapes =
        if (glass == null) {
            ToggleButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight)
        } else {
            ToggleButtonShapes(shape = ChipShape, pressedShape = ChipShape, checkedShape = ChipShape)
        }
    ToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        enabled = enabled,
        shapes = shapes,
        colors =
            ToggleButtonDefaults.colors(
                containerColor = containerColor,
                contentColor = MaterialTheme.colorScheme.onSurface,
                checkedContainerColor = checkedContainerColor,
                // The selected chip's glass is the pale primary fill, so its label has to be the
                // dark on-primary value to stay legible.
                checkedContentColor =
                    if (glass == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
            ),
        contentPadding = ButtonDefaults.ExtraSmallContentPadding,
        modifier =
            modifier
                .height(containerHeight)
                .then(glassModifier)
                .tvFocusHighlight(ToggleButtonDefaults.shape)
                .semantics { this.selected = selected },
    ) {
        label()
    }
}
