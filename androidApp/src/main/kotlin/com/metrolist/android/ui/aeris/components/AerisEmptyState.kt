/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Calm, caller-controlled empty content for the Aeris design system ("Midnight Slate").
 *
 * The composition follows the Account Welcome reference: centered content, restrained hierarchy,
 * optional visual content, and an optional primary action. It deliberately has no background,
 * animation, or internal state.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.metrolist.android.ui.theme.aeris.AerisSpacing

/**
 * A reusable empty-state block for screens with no content to show.
 *
 * The title is required. Description, illustration, and action are independent so the component
 * also works as a title-only state or as a state with artwork but no action. The action is shown
 * only when both [actionLabel] and [onActionClick] are non-null; this avoids rendering a button
 * that cannot perform an action when the API is assembled conditionally by a caller.
 *
 * @param title Main empty-state heading.
 * @param description Supporting copy, or `null` when no explanation is needed.
 * @param illustration Optional caller-owned illustration or icon slot. The slot is not tinted or
 *   modified by this component.
 * @param actionLabel Optional primary action label. Must be paired with [onActionClick] to render.
 * @param onActionClick Optional primary action callback. Must be paired with [actionLabel].
 * @param modifier Layout modifier applied to the content column.
 * @param enabled Whether the optional action accepts input. It has no effect when no action is
 *   rendered.
 */
@Composable
fun AerisEmptyState(
    title: String,
    description: String? = null,
    illustration: (@Composable () -> Unit)? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = AerisSpacing.gutter),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AerisSpacing.lg),
    ) {
        illustration?.invoke()

        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        description?.takeIf { it.isNotEmpty() }?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (actionLabel != null && onActionClick != null) {
            AerisButton(
                label = actionLabel,
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
            )
        }
    }
}
