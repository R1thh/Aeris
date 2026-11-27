/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Bottom navigation bar for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §9.7 (Bottom Navigation), §4
 * (typography) and §3 (colour roles).
 *
 * ## Visual contract (§9.7, quoted precisely)
 *
 * - Container: fills to the bottom of the screen, `background`, with a `1px outline_variant`
 *   top border.
 * - Inactive item: icon and label in `on_surface_variant`.
 * - Active item: an elliptical pill indicator in `surface_container_highest` framing a `primary`
 *   icon, with the label in `on_surface`.
 *
 * Every one of those colours is read from [MaterialTheme.colorScheme], which [AerisTheme]
 * populates from the fixed Aeris tokens. Nothing here consults dynamic colour, the artwork, or
 * any user preference.
 *
 * ## The Profile destination — reported, not invented
 *
 * **There is no `Screen.Profile`.** The `Screen` sealed class
 * (`shared/.../ui/navigation/Screen.kt:20`) contains `Home`, `Library` and `Search` but no
 * Profile entry; the fourth navigation slot today is `Screen.EasterEgg`
 * (`Screen.kt:31`, labelled "The mysterious fourth tab").
 *
 * Because no Profile route exists, this component does **not** model a destination as a `Screen`.
 * It models it as [AerisBottomNavDestination], a plain enum of the four slots the design asks
 * for. That keeps the bar honest: it can render and report "Profile was selected" without
 * pretending a route exists, and it cannot accidentally route Profile to `Settings`. Wiring a
 * real Profile destination is a navigation decision for a later phase and is explicitly out of
 * scope here.
 *
 * ## What this component does not do
 *
 * It owns no navigation state and no navigation system. The selected destination comes in
 * through [selected], and a tap is reported out through [onSelect]. Back-stack handling,
 * `Navigator`, `NavigationState`, deep links and `visibleNavigationItems()` are all untouched and
 * unrelated to this file.
 */

package com.metrolist.android.ui.aeris.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisColors
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisDock
import com.metrolist.android.ui.theme.aeris.AerisRadius
import com.metrolist.android.ui.theme.aeris.AerisSpacing
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.filter_library
import com.metrolist.shared.generated.resources.home
import com.metrolist.shared.generated.resources.profile
import com.metrolist.shared.generated.resources.search
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Glyph size of a navigation icon, per the 24px icon size used across the design system. */
private val AerisBottomNavIconSize: Dp = 24.dp

/** Height of the pill indicator that frames the active icon (§9.7). */
private val AerisBottomNavIndicatorHeight: Dp = 32.dp

/** Horizontal span of the pill indicator around the active icon (§9.7). */
private val AerisBottomNavIndicatorWidth: Dp = 56.dp

/** Hairline between the dock and the content behind it. */
private val AerisBottomNavBorderThickness: Dp = 1.dp

/** Rounded only at the top: the dock is attached to the bottom edge. */
private val AerisBottomNavShape =
    RoundedCornerShape(topStart = AerisRadius.md, topEnd = AerisRadius.md)

/**
 * Minimum touch target of a navigation item.
 *
 * The bar is 64dp tall, so each item already exceeds this vertically; the floor is stated
 * explicitly so a future layout change cannot silently shrink the target below 48dp.
 */
private val AerisBottomNavMinTouchTarget: Dp = 48.dp

/**
 * The four Aeris navigation destinations.
 *
 * Deliberately an enum of the *design* slots rather than a `Screen`. See the file header: no
 * `Screen.Profile` exists, so binding this to `Screen` would force a route decision that has not
 * been made.
 */
enum class AerisBottomNavDestination {
    Home,
    Search,
    Library,
    Profile,
    ;

    /**
     * Icon of this destination, using the existing Metrolist icon set.
     *
     * Outlined variants for the unselected state and filled variants for the selected state, which
     * is the same outlined/filled pairing Metrolist's own navigation uses
     * (`Navigation.kt:82` and `Navigation.kt:95`). No new icons are introduced.
     */
    val outlinedIcon: ImageVector
        get() =
            when (this) {
                Home -> MetrolistIcons.Outlined.Home
                Search -> MetrolistIcons.Outlined.Search
                Library -> MetrolistIcons.Outlined.LibraryMusic
                Profile -> MetrolistIcons.Outlined.Person
            }

    /** Filled variant of [outlinedIcon], used while this destination is selected. */
    val filledIcon: ImageVector
        get() =
            when (this) {
                Home -> MetrolistIcons.Filled.Home
                Search -> MetrolistIcons.Filled.Search
                Library -> MetrolistIcons.Filled.LibraryMusic
                Profile -> MetrolistIcons.Filled.Person
            }

    /**
     * Label string for this destination, reusing existing resources.
     *
     * `filter_library` is the resource Metrolist already shows as the Library tab label
     * (`Navigation.kt:72`), so the visible text stays consistent with the current app.
     */
    val labelRes: StringResource
        get() =
            when (this) {
                Home -> Res.string.home
                Search -> Res.string.search
                Library -> Res.string.filter_library
                Profile -> Res.string.profile
            }
}

/**
 * The Aeris bottom navigation bar.
 *
 * Renders [AerisBottomNavDestination.entries] as four equal-width items inside a 64dp bar with a
 * `1px outline_variant` top border. Selection is decided entirely by the [selected] parameter;
 * tapping an item reports through [onSelect] and changes nothing itself.
 *
 * ### Accessibility
 *
 * The row is a [selectableGroup], and each item is [selectable] with [Role.Tab], so assistive
 * technology announces the group and the selected/not-selected state of each item rather than
 * four unrelated buttons. The icon is decorative (`contentDescription = null`) because the
 * visible label already names the destination; announcing both would double-speak every item.
 * Labels are single-line with ellipsis so a long translation cannot break the bar's rhythm.
 *
 * @param selected The currently active destination. The caller owns this state.
 * @param onSelect Invoked with the tapped destination. Also invoked when the already-selected
 *   destination is tapped, so the caller can decide to scroll-to-top; the component applies no
 *   "ignore reselection" rule of its own.
 * @param modifier Layout modifier applied to the bar.
 */
@Composable
fun AerisBottomNav(
    selected: AerisBottomNavDestination,
    onSelect: (AerisBottomNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(AerisBottomNavShape)
                // Solid, not glass: the dock must not shift colour with the playing song.
                .background(AerisColors.dock)
                .drawBehind {
                    // Hairline keeps the dock readable when artwork scrolls right up to it.
                    drawLine(
                        color = outlineVariantColor,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = AerisBottomNavBorderThickness.toPx(),
                    )
                },
    ) {
        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(AerisDock.bottomNavHeight),
        ) {
            val totalTabs = AerisBottomNavDestination.entries.size
            val tabWidth = maxWidth / totalTabs
            val selectedIndex = selected.ordinal
            val animatedIndex by animateFloatAsState(
                targetValue = selectedIndex.toFloat(),
                animationSpec =
                    spring(
                        dampingRatio = 0.85f,
                        stiffness = 600f,
                    ),
                label = "AerisBottomNavPillOffset",
            )
            val pillOffset = tabWidth * (animatedIndex + 0.5f) - (AerisBottomNavIndicatorWidth / 2)

            // Sliding pill indicator behind the active tab
            Box(
                modifier =
                    Modifier
                        .offset(x = pillOffset, y = 8.dp)
                        .size(width = AerisBottomNavIndicatorWidth, height = AerisBottomNavIndicatorHeight)
                        .clip(AerisComponentShapes.Pill)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )

            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AerisBottomNavDestination.entries.forEach { destination ->
                    val isSelected = destination == selected
                    AerisBottomNavItem(
                        destination = destination,
                        isSelected = isSelected,
                        onClick = { onSelect(destination) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        // Extends the dock surface behind the system gesture bar so the bar reads as attached
        // to the bottom edge instead of floating above it.
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

/**
 * One navigation item: an icon inside an optional pill indicator, with a label underneath.
 *
 * Extracted so the active and inactive presentations are produced by the same code path with a
 * single boolean, rather than two parallel branches that could drift apart.
 */
@Composable
private fun AerisBottomNavItem(
    destination: AerisBottomNavDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = tween(durationMillis = 150),
        label = "NavIconColor",
    )
    val labelColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = tween(durationMillis = 150),
        label = "NavLabelColor",
    )

    Column(
        modifier =
            modifier
                .height(AerisDock.bottomNavHeight)
                .sizeIn(minWidth = AerisBottomNavMinTouchTarget, minHeight = AerisBottomNavMinTouchTarget)
                .selectable(
                    selected = isSelected,
                    role = Role.Tab,
                    onClick = onClick,
                ).padding(vertical = AerisSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = AerisBottomNavIndicatorWidth, height = AerisBottomNavIndicatorHeight),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isSelected) destination.filledIcon else destination.outlinedIcon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(AerisBottomNavIconSize),
            )
        }

        Text(
            text = stringResource(destination.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = AerisBottomNavIndicatorWidth),
        )
    }
}
