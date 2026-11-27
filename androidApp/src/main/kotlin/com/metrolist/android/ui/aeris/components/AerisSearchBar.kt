/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Search input for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: the recovered Stitch renders and their markup, cross-checked against
 * `docs/stitch-handoff/DESIGN_SYSTEM.md` §9.6 (Input Fields), §4 (typography), §5 (spacing),
 * §6 (radius) and §7 (elevation).
 *
 * - `docs/stitch-handoff/screenshots/aeris_search_1.png`
 * - `docs/stitch-handoff/screenshots/aeris_search_2.png`
 * - `docs/stitch-handoff/stitch_aeris_premium_music_player/aeris_search_1/code.html`
 *
 * ## The reference recipe
 *
 * Verbatim from `aeris_search_1/code.html`:
 *
 * ```html
 * <div class="flex items-center w-full h-14 bg-surface-container rounded-full px-space-md
 *             shadow-sm transition-all focus-within:bg-surface-container-high ...">
 *   <span class="material-symbols-outlined text-primary text-[24px] shrink-0 mr-space-sm">search</span>
 *   <input class="w-full bg-transparent border-0 outline-none text-on-surface
 *                 placeholder:text-on-surface-variant font-body-md text-body-md"
 *          placeholder="Artists, songs, albums, or podcasts..." type="text"/>
 *   <button aria-label="Clear query" class="w-8 h-8 rounded-full ... opacity-0 pointer-events-none">
 *     <span class="material-symbols-outlined text-[18px]">close</span>
 *   </button>
 *   <button aria-label="Voice Search" class="w-9 h-9 rounded-full ...">
 *     <span class="material-symbols-outlined text-[20px]">mic</span>
 *   </button>
 * </div>
 * ```
 *
 * The `opacity-0 pointer-events-none` on the clear button is the reference's own statement that
 * it only appears while the field is non-empty, which is exactly requirement 5.
 *
 * ## Conflicts found, and how each was resolved
 *
 * §9.6 says: "Search bar: bg `surface_container` `#1b2026`, border `1px outline_variant`, radius
 * **16px** (`md` ≈ 24px token — use the token), padding `12px 16px` … leading icon
 * `on_surface_variant`". The render disagrees with it on four of those five points:
 *
 * | Property | §9.6 | markup + render | resolved |
 * |---|---|---|---|
 * | Fill | `surface_container` | `surface-container`, measured `#1B2026` | **agree** → `surfaceContainer` |
 * | Border | 1px `outline_variant` | none | **none** |
 * | Radius | 16px, or 24px "use the token" | `rounded-full`; measured ≈ height/2 | **pill** (`AerisRadius.full`) |
 * | Leading icon colour | `on_surface_variant` | `text-primary`; measured **`#AECBDA`** | **`primary`** |
 * | Padding | `12px 16px` | `px-space-md`, height `h-14` | 16dp horizontal, 56dp min height |
 * | Text | `on_surface` | `text-on-surface` | **agree** → `onSurface` |
 * | Placeholder | `on_surface_variant` | `placeholder:text-on-surface-variant` | **agree** → `onSurfaceVariant` |
 *
 * The measurements behind those calls, all from `aeris_search_1.png`:
 *
 * - **Fill**: a flat `#1B2026` across the bar interior — `surfaceContainer`. §9.6 agrees.
 * - **Border**: sweeping the whole bar rectangle for `#42484B` (`outline_variant`) returns
 *   nothing; the edge profile runs `#171C22` → `#1B2026` directly. No hairline is drawn.
 * - **Radius**: the bar is 61px tall in a 487px-wide render (scale 1.249). Walking down the left
 *   corner, the horizontal inset decays 11 → 0 over dy 0–20 and is flat thereafter. On a bar of
 *   that height a pill bottoms out at dy ≈ 30, and the observed curve is consistent with that
 *   rather than with a 16px (dy ≈ 20) or 24px (dy ≈ 30) fixed radius applied to the *rounded*
 *   ends. `rounded-full` is the right reading, and §9.6 even contradicts itself by offering both
 *   16px and 24px in one sentence.
 * - **Leading icon**: sampling the magnifier glyph gives **`#AECBDA`**, which is `primary`, not
 *   `onSurfaceVariant`. The markup says `text-primary` too, so this is 2-vs-1 against §9.6.
 * - **Height**: markup says `h-14` = 56px; the render measures ≈ 49 css px. The discrepancy is
 *   that the Stitch export is a scaled preview, so I keep the markup's 56px as the intended
 *   design value and expose it as a minimum height rather than a fixed one.
 *
 * ## Shadow
 *
 * The markup carries `shadow-sm` and a `focus-within:shadow-[0_4px_20px_...]` glow; the render
 * does show a soft edge below the bar. **Neither is reproduced.** DESIGN_SYSTEM.md §7 states that
 * depth comes from tonal stepping and hairline borders, not drop shadows, and every Aeris
 * component so far (`AerisCard`, `AerisLibraryRow`, `AerisChip`, `AerisButton`) refuses them.
 * The `surfaceContainer` fill against the `#0F1419` canvas already separates the bar.
 *
 * ## Omitted on purpose
 *
 * - **Voice-search mic button.** The reference has one, but it needs a speech client, a
 *   permission flow and a results contract — none of which belong to a presentation-only search
 *   bar, and the brief never asks for it. Adding a button that cannot do anything would be a
 *   dummy control.
 * - **`focus-within` fill change to `surface-container-high`.** Focus styling belongs to a
 *   focused-state pass; the brief asks for value/onValueChange/enabled/ImeAction only.
 *
 * ## State ownership
 *
 * The field is fully controlled: [value] comes in, [onValueChange] goes out, and the component
 * keeps no text of its own. The clear button calls [onValueChange] with an empty string rather
 * than exposing a second callback — one way to change the text means the caller cannot end up
 * with a clear button that fires a different code path from typing.
 *
 * ## Semantics
 *
 * The text field uses the platform text-input semantics supplied by `BasicTextField`. The clear
 * button is a separate `IconButton` node with the `clear_search` content description, and is only
 * composed while the field is non-empty, so it is never announced as an inert target.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisRadius
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.clear_search
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Minimum height of the bar. Stitch `h-14` = 3.5rem = 56px.
 *
 * Exposed as a minimum rather than a fixed height so the field grows with the system font scale
 * instead of clipping its text at large accessibility sizes.
 */
private val AERIS_SEARCH_BAR_HEIGHT: Dp = 56.dp

/** Horizontal inset. Stitch `px-space-md` = 1rem = 16px. */
private val AERIS_SEARCH_BAR_HORIZONTAL_PADDING = AerisSpacing.md

/** Gap between the leading magnifier and the text. Stitch `mr-space-sm` = 0.5rem = 8px. */
private val AERIS_SEARCH_BAR_ICON_GAP = AerisSpacing.sm

/** Leading magnifier glyph size. Stitch `text-[24px]`. */
private val AERIS_SEARCH_BAR_ICON_SIZE: Dp = 24.dp

/** Trailing clear glyph size. Stitch `text-[18px]`. */
private val AERIS_SEARCH_BAR_CLEAR_ICON_SIZE: Dp = 18.dp

/** Clear action touch target. Stitch `w-8 h-8` = 32px. */
private val AERIS_SEARCH_BAR_CLEAR_TARGET_SIZE: Dp = 32.dp

/**
 * A controlled Aeris search field.
 *
 * A pill-shaped `surfaceContainer` bar with a `primary` magnifier, a single-line text field and a
 * clear button that appears only while there is text to clear.
 *
 * ```kotlin
 * AerisSearchBar(
 *     value = query,
 *     onValueChange = { query = it },
 *     placeholder = "Artists, songs, albums, or podcasts…",
 *     onSearch = { viewModel.submit(query) },
 * )
 * ```
 *
 * @param value Current text. The field renders exactly this and holds no copy of it.
 * @param onValueChange Invoked with the new text on every edit, and with `""` when the clear
 *   button is pressed.
 * @param modifier Layout modifier applied to the bar.
 * @param placeholder Text shown while [value] is empty, in `onSurfaceVariant`.
 * @param enabled When `false` the field stops accepting input and its clear button disappears.
 * @param onSearch Invoked when the keyboard's Search action fires (IME Search). `null` leaves the
 *   Search key inert. The component never searches by itself.
 */
@Composable
fun AerisSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    onSearch: (() -> Unit)? = null,
) {
    val textStyle =
        MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AerisRadius.full))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .defaultMinSize(minHeight = AERIS_SEARCH_BAR_HEIGHT)
                .padding(horizontal = AERIS_SEARCH_BAR_HORIZONTAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AERIS_SEARCH_BAR_ICON_GAP),
    ) {
        Icon(
            // The magnifier restates the field's purpose, which the field's own label already
            // announces, so it is decorative to a screen reader.
            imageVector = MetrolistIcons.Outlined.Search,
            contentDescription = null,
            modifier = Modifier.size(AERIS_SEARCH_BAR_ICON_SIZE),
            tint = MaterialTheme.colorScheme.primary,
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier =
                Modifier
                    .weight(1f),
            enabled = enabled,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
            decorationBox = { innerTextField ->
                // The placeholder is drawn behind the field rather than passed to a Material
                // TextField, so no Material container, indicator or padding is introduced.
                if (value.isEmpty() && placeholder != null) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                innerTextField()
            },
        )

        // Composed only when there is something to clear, so the row reserves no trailing space
        // for an inert control and accessibility services never see a no-op button.
        if (enabled && value.isNotEmpty()) {
            Spacer(Modifier.width(AerisSpacing.xs))
            IconButton(
                onClick = { onValueChange("") },
                modifier = Modifier.size(AERIS_SEARCH_BAR_CLEAR_TARGET_SIZE),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Close,
                    contentDescription = stringResource(Res.string.clear_search),
                    modifier = Modifier.size(AERIS_SEARCH_BAR_CLEAR_ICON_SIZE),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
