/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Bottom navigation bar for the Aeris design system.
 *
 * ## What this is modelled on
 *
 * The bar started as a direct reconstruction of the supplied navigation reference video (355
 * frames, 60fps, 1280x720), and the glyphs, the pill geometry and the slide spring below are still
 * measured from it. Its *surface* is not: the reference is a full-bleed black slab, and the dock is
 * now a floating glass panel, on request. Where the two disagree the panel wins, and the reference
 * value is recorded so the original can be recovered.
 *
 * ### Composition
 *
 * - Four equal tabs, no labels, no captions. Rows below the glyphs are pure black in every
 *   frame of the reference, so there is no text to place.
 * - A **floating panel**, inset from the screen edges and lifted clear of the gesture bar, rather
 *   than the reference's full-bleed slab. Corners are [AerisRadius.cardArtwork] (16 dp): a rounded
 *   rectangle, not a stadium, so the container is not the same shape as the pill inside it.
 * - The panel is liquid glass when the shell provides a backdrop, and an opaque black fill when it
 *   does not (desktop, iOS, previews). A 10 % white rim keeps it from dissolving into a dark page
 *   once the blur has nothing bright to refract.
 * - The glass is *clear*, not smoked: the shell's scrim behind the dock is not a Haze source, so it
 *   darkens the gutters around the panel without darkening what the panel refracts. A dense tint
 *   here would hide the blur, which is the whole point of the panel.
 * - No top hairline.
 * - The only chrome inside the panel is the selection pill.
 *
 * ### Press feedback
 *
 * A tap is acknowledged by the glyph dipping to 0.92x, **not** by a ripple. `Modifier.selectable`'s
 * default indication draws a state layer the size of the tab's bounds, which on this bar is a hard-
 * edged dark rectangle behind the glyph — measured on device as the whole 94x65 dp cell darkening by
 * about 8 % for as long as the finger is held. That is a container, and the bar's rule is that a tab
 * is a bare glyph, so the indication is suppressed and the press is spent on the glyph instead.
 *
 * ### The bar and the pill, as fractions of the tab pitch
 *
 * The reference video is a zoomed crop, so its absolute px/dp cannot be recovered and its pixel
 * counts are not directly portable. What *is* portable are ratios internal to the bar, measured
 * across the whole clip (the pill is 265x153 px in every rest frame, on a 320 px tab pitch, and
 * the bar spans rows 491-713):
 *
 * | quantity              | reference              | at our 102 dp pitch |
 * |-----------------------|------------------------|---------------------|
 * | tab pitch             | 320 px                 | 102 dp              |
 * | bar height            | 223 px = 0.697 pitch   | 71 dp               |
 * | pill width            | 265 px = 0.828 pitch   | 84.5 dp             |
 * | pill height           | 153 px = 0.478 pitch   | 48.8 dp             |
 * | unselected glyph ink  | 75 px  = 0.234 pitch   | 24.1 dp             |
 * | selected glyph ink    | 90 px  = 0.281 pitch   | 28.9 dp             |
 *
 * The pill's corner radius is **h/2**, i.e. it is a stadium, not a superellipse: a superellipse
 * fit scored worse (n=2.90, rmse 4.69 px) than a plain stadium (rmse 0.82 px), and the widths
 * predicted by a stadium at the measured heights match the measured widths to within 1 px at
 * every depth sampled.
 *
 * The width does **not** animate. It is 265 px at a glyph-free row throughout every transition,
 * so the pill is a single fixed-size shape that slides; it does not stretch or cross-fade.
 *
 * ### The motion
 *
 * The slide is a **spring**, fitted per transition with a free start frame:
 * omega = 8.71 rad/s (sd 0.55) and zeta = 1.01 (sd 0.06), which in Compose is
 * `spring(stiffness = 76f, dampingRatio = 1f)`. Per-transition rmse is 0.013-0.063 of the travel.
 * It settles to within 1 % of the target in 0.74 s, matching the reference's ~0.75 s.
 *
 * An earlier pass fitted a visibly overshooting curve (zeta 0.88); that came from pooling
 * transitions with the wrong start frames, which smeared the take-off. Per-transition fits are
 * critically damped to slightly overdamped and show no overshoot beyond one frame of noise, so
 * the bar is built with a critically damped spring and no bounce.
 *
 * ### The glyphs
 *
 * Glyph brightness crossfades white (`#FFFFFF`) to grey (`#8F8F8F`) over the same window. Modal
 * ink luminance in the reference is 255 for the selected tab and 140-147 for the other three, so
 * both ends are taken from the measurement rather than from the theme's `onSurface` (`#EDEDED`)
 * and `onSurfaceVariant` (`#A6A6A6`), which are both noticeably too bright.
 *
 * The selected glyph is drawn **1.20x** larger than an unselected one: the selected glyph is
 * 90/153 = 0.588 of the pill's height and the unselected one 75/153 = 0.490, and the per-glyph
 * bbox heights agree (home 90/75 = 1.200, search 91/74 = 1.230). Scale and colour are driven by
 * the same animated index as the pill, so the tab that is growing is always the tab the pill is
 * arriving at.
 *
 * The four glyphs are [AerisNavIcons], traced from the supplied reference art; see that file for
 * how they were produced and verified.
 *
 * ## What this component does not do
 *
 * It owns no navigation state and no navigation system. The selected destination comes in
 * through [selected], and a tap is reported out through [onSelect]. Back-stack handling,
 * `Navigator`, `NavigationState`, deep links and `visibleNavigationItems()` are all untouched.
 *
 * ## The Profile destination — reported, not invented
 *
 * **There is no `Screen.Profile`.** The `Screen` sealed class
 * (`shared/.../ui/navigation/Screen.kt`) contains `Home`, `Library` and `Search` but no Profile
 * entry. Because no Profile route exists, this component models a destination as
 * [AerisBottomNavDestination], a plain enum of the four slots the design asks for, rather than
 * pretending a route exists.
 */

package com.metrolist.android.ui.aeris.components

import android.content.res.Configuration
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.android.ui.theme.aeris.AerisColors
import com.metrolist.android.ui.theme.aeris.AerisComponentShapes
import com.metrolist.android.ui.theme.aeris.AerisRadius
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.filter_library
import com.metrolist.shared.generated.resources.home
import com.metrolist.shared.generated.resources.profile
import com.metrolist.shared.generated.resources.search
import com.metrolist.shared.ui.components.glass.AerisGlass
import com.metrolist.shared.ui.components.glass.AerisHazeState
import com.metrolist.shared.ui.components.glass.aerisLiquidGlass
import com.metrolist.shared.ui.icons.AerisNavGlyphSize
import com.metrolist.shared.ui.icons.AerisNavIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Size of the selection pill, measured from the reference video.
 *
 * The reference pill is 265x153 px on a 320 px tab pitch, i.e. **0.828 x 0.478 of the pitch**.
 * Those fractions are the scale-free measurements, and they are what this constant is built from:
 * on this device the pitch is 1224px/4 = 306px = 102dp, so 0.828*102 = 84.5dp and
 * 0.478*102 = 48.8dp.
 *
 * These are fixed dp, not a fraction of the live tab width. That is deliberate for now: the bar
 * is specified for the phone layout, and a width that tracked the live pitch would silently
 * change the pill's shape on tablets and in landscape, where no reference exists. If the bar is
 * ever given a tablet spec, these two constants are what should become pitch-derived.
 *
 * The radius is half the height ([AerisComponentShapes.Pill]), so the pill is a stadium, which is
 * what the reference's corner fit showed.
 */
private val AerisBottomNavIndicatorWidth: Dp = 84.5.dp

/** Height of the selection pill. Radius is half of this, so it is a stadium. */
private val AerisBottomNavIndicatorHeight: Dp = 48.8.dp

/**
 * Shape of the floating dock panel: a rounded rectangle, **not** a stadium.
 *
 * Measured off the supplied shape reference (a 1882x330 mock-up whose 5.7:1 aspect matches this
 * panel's 5.78:1): the corner curve spans roughly a fifth of the panel's height, so at 65 dp that
 * is about 13-16 dp. `cardArtwork` (16 dp) is the design token inside that range.
 *
 * A stadium (`AerisRadius.full`) is what this deliberately is not: at 65 dp it would make the panel
 * a lozenge, which is the shape of the *pill inside it* — the container and the selected-tab pill
 * would then read as the same object at two scales.
 */
private val AerisBottomNavShape = RoundedCornerShape(AerisRadius.cardArtwork)

/** Side inset of the floating panel from the screen edge. */
private val AerisBottomNavHorizontalInset: Dp = 16.dp

/**
 * Widest the panel is allowed to get while the window is landscape.
 *
 * The panel is a floating object, and on a landscape window a `fillMaxWidth` panel stretches into
 * an 875 dp slab whose pill then slides across half a metre of glass — nothing like the portrait
 * dock. Capping the width keeps the panel's proportions (and therefore the 102 dp tab pitch the
 * pill geometry is derived from) recognisably the same object in both orientations.
 *
 * The cap is applied only in landscape. Portrait is the approved design and must not move, and a
 * portrait phone wider than this value (a 432 dp Pixel, say) would otherwise lose its full-width
 * panel.
 */
private val AerisBottomNavMaxWidth: Dp = 408.dp

/**
 * Height of the floating panel itself.
 *
 * The pill is 48.8 dp, and the panel needs to be visibly taller than it so the pill reads as
 * sitting *inside* the panel with material around it: 8 dp of panel above and below gives 64.8 dp.
 *
 * This and [AerisBottomNavBottomGap] must add up to [AerisDock.bottomNavHeight] (65 + 6 = 71).
 * That token is what the shell reserves for the dock and what every screen's bottom content inset
 * is computed from, so if the panel grows, the token has to grow with it or content will start
 * hiding behind the dock.
 */
private val AerisBottomNavPanelHeight: Dp = 65.dp

/**
 * Gap between the panel and the system gesture area.
 *
 * The panel floats, so it must not sit flush on the gesture bar; this is the same 6 dp the mini
 * player uses above the dock, so the two floating surfaces share one gap.
 */
private val AerisBottomNavBottomGap: Dp = 6.dp

/**
 * How much larger the selected glyph is drawn than an unselected one.
 *
 * Two independent measurements agree on 1.20:
 * - Pill-relative: the selected glyph is 90/153 = 0.588 of the pill's height and the unselected
 *   one 75/153 = 0.490, so the ratio is 0.588/0.490 = 1.200.
 * - Per-glyph bbox heights: home 90/75 = 1.200 and search 91/74 = 1.230.
 *
 * The library and profile glyphs measure higher (1.28 and 1.30). Those are the two solid glyphs,
 * and a solid shape carries more optical weight at the same size, so a designer will often draw
 * the inactive state of a solid icon smaller. This component draws all four at one shared ink
 * height with one scale factor, so it uses the value the outline glyphs and the pill-relative
 * check agree on rather than splitting the difference with two glyphs whose inking differs.
 */
private const val AERIS_NAV_SELECTED_GLYPH_SCALE = 1.20f

/**
 * How far the glyph dips while its tab is held down.
 *
 * This is the bar's entire press feedback, because the ripple was removed: a ripple paints a
 * rectangle the size of the tab, and the bar's design rule is that a tab is a bare glyph with no
 * container. A dip scales the glyph in place, so it cannot add chrome.
 *
 * 0.92 is deliberately slight. The selected glyph is already drawn at 1.20x, so a deeper dip would
 * make a held tab visibly *smaller* than its unselected neighbours for the duration of the press,
 * which reads as a glitch rather than as a push. At 0.92 the selected glyph lands at 1.10x, still
 * larger than the 1.0x baseline, so the ordering between tabs never inverts.
 */
private const val AERIS_NAV_PRESSED_GLYPH_SCALE = 0.92f

/**
 * The spring that drives the pill slide, the glyph scale and the glyph brightness.
 *
 * Fitted to all four transitions of the reference video: omega = 8.71 rad/s and zeta = 1.01,
 * i.e. `stiffness = omega^2 = 76` and `dampingRatio = 1`. It settles to within 1% of the target
 * in 0.74 s, matching the reference's ~0.75 s.
 *
 * All three properties read this one animation, so they cannot drift apart.
 */
private fun <T> aerisNavSpring() =
    spring<T>(
        stiffness = 76f,
        dampingRatio = Spring.DampingRatioNoBouncy,
    )

/**
 * Minimum touch target of a navigation item.
 *
 * The bar is 71dp tall ([AerisDock.bottomNavHeight]), so each item already exceeds this
 * vertically; the floor is stated explicitly so a future layout change cannot silently shrink the
 * target below 48dp.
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
     * Glyph of this destination, traced from the supplied navigation reference art.
     *
     * The reference has one glyph per tab, not an outlined/filled pair: the selected state is
     * the same shape, larger and white, sitting inside the pill. See [AerisNavIcons].
     */
    val icon: ImageVector
        get() =
            when (this) {
                Home -> AerisNavIcons.Home
                Search -> AerisNavIcons.Search
                Library -> AerisNavIcons.Library
                Profile -> AerisNavIcons.Profile
            }

    /**
     * Label string for this destination, reusing existing resources.
     *
     * Not drawn — the reference bar has no visible captions — but still used as the
     * accessibility label for each tab, so screen readers announce the same names the rest of
     * the app uses.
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
 * Renders [AerisBottomNavDestination.entries] as four equal-width tabs. Selection is decided
 * entirely by the [selected] parameter; tapping a tab reports through [onSelect] and changes
 * nothing itself.
 *
 * The bar paints an opaque black surface and the selection pill, nothing else: no top border, no
 * labels. See the file header for the measurements behind that.
 *
 * ### Accessibility
 *
 * The row is a [selectableGroup] and each tab is [selectable] with [Role.Tab], so assistive
 * technology announces the group and the selected/not-selected state of each tab. The glyph is
 * decorative (`contentDescription = null`) and the destination name is supplied as the tab's
 * `onClickLabel`-equivalent text via the merged semantics of the label-free layout, so each tab
 * is still named even though nothing is drawn.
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
    glass: AerisHazeState? = null,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    // A floating panel, not a full-bleed slab: the horizontal inset is what makes
                    // it read as an object hovering over the page rather than the page's own edge.
                    .then(if (isLandscape) Modifier.widthIn(max = AerisBottomNavMaxWidth) else Modifier)
                    .fillMaxWidth()
                    .padding(horizontal = AerisBottomNavHorizontalInset)
                    .height(AerisBottomNavPanelHeight)
                    .clip(AerisBottomNavShape)
                    .then(
                        if (glass != null) {
                            Modifier.aerisLiquidGlass(
                                state = glass,
                                glassShape = AerisBottomNavShape,
                                blurRadius = AerisGlass.Blur,
                                surfaceColor = AerisColors.navGlassTint,
                                qualityFraction = 0.6f,
                            )
                        } else {
                            // No backdrop (desktop, iOS, previews): keep an opaque fill so the
                            // glyphs never lose their contrast against whatever is behind.
                            Modifier.background(AerisColors.dock)
                        },
                    )
                    // The rim is what stops a dark panel from dissolving into a dark page once the
                    // blur has nothing bright to refract.
                    .border(1.dp, Color.White.copy(alpha = 0.10f), AerisBottomNavShape),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val totalTabs = AerisBottomNavDestination.entries.size
                val tabWidth = maxWidth / totalTabs
                val selectedIndex = selected.ordinal

                // A single spring drives position, so the pill, the glyph scale and the brightness
                // all move together and the arriving tab is always the one the pill is heading to.
                val animatedIndex by animateFloatAsState(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = aerisNavSpring(),
                    label = "AerisBottomNavPillOffset",
                )
                val pillOffset = tabWidth * (animatedIndex + 0.5f) - (AerisBottomNavIndicatorWidth / 2)

                // Sliding pill behind the active tab. Fixed size: the reference width does not
                // animate, so this never resizes.
                Box(
                    modifier =
                        Modifier
                            .offset(x = pillOffset)
                            .align(Alignment.CenterStart)
                            .size(width = AerisBottomNavIndicatorWidth, height = AerisBottomNavIndicatorHeight)
                            .clip(AerisComponentShapes.Pill)
                            .background(AerisColors.dockPill),
                )

                Row(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .selectableGroup(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AerisBottomNavDestination.entries.forEachIndexed { index, destination ->
                        val isSelected = destination == selected
                        // Fraction of the way this tab is "active", 1 when selected and 0 when not.
                        // Derived from the same animated index so the scale and colour track the
                        // pill exactly instead of running their own independent tweens.
                        val activation = (1f - kotlin.math.abs(animatedIndex - index)).coerceIn(0f, 1f)
                        AerisBottomNavItem(
                            destination = destination,
                            isSelected = isSelected,
                            activation = activation,
                            onClick = { onSelect(destination) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        // Air between the floating panel and the system gesture area, so the panel reads as
        // hovering rather than docked to the screen edge.
        Spacer(Modifier.height(AerisBottomNavBottomGap))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

/**
 * One navigation tab: a glyph that grows and brightens as it becomes selected.
 *
 * Extracted so the selected and unselected presentations are produced by the same code path,
 * rather than two parallel branches that could drift apart.
 *
 * @param activation 0 when fully unselected, 1 when fully selected, interpolated by the shared
 *   spring during a transition.
 */
@Composable
private fun AerisBottomNavItem(
    destination: AerisBottomNavDestination,
    isSelected: Boolean,
    activation: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Colour and scale are both read straight off the shared animated index rather than through
    // separate animations, so growth, brightening and travel cannot desynchronise.
    val iconColor =
        lerp(AerisColors.navUnselected, AerisColors.navSelected, activation)
    val scale = 1f + (AERIS_NAV_SELECTED_GLYPH_SCALE - 1f) * activation
    // The bar draws no captions, so the name has to come from semantics or the tab is anonymous.
    val label = stringResource(destination.labelRes)

    // Press feedback is a *glyph* dip, not a ripple.
    //
    // `Modifier.selectable`'s default indication is a Material ripple: a state layer shaped like
    // the tab's own bounds. On this bar that means a hard-edged dark rectangle appears behind the
    // glyph for as long as the finger is down — measured on device as the whole 94x65 dp cell
    // darkening by ~9 %, with a visible square edge that reads as a stray box rather than as the
    // tab being touched. It also contradicts the one rule the bar is built on: the only chrome is
    // the selection pill, and a tab is otherwise a bare glyph.
    //
    // So the indication is suppressed and the pressed state is spent on the glyph instead, which
    // cannot introduce a container no matter how it is tuned. Suppressing the indication means
    // owning the interaction source, hence the explicit `indication = null`.
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale = if (pressed) AERIS_NAV_PRESSED_GLYPH_SCALE else 1f

    Column(
        modifier =
            modifier
                // Fills the tab row's height rather than pinning one, so the touch target tracks
                // AerisDock.bottomNavHeight instead of duplicating it. Width comes from the
                // caller's weight, so only the height is filled here.
                .fillMaxHeight()
                .sizeIn(minWidth = AerisBottomNavMinTouchTarget, minHeight = AerisBottomNavMinTouchTarget)
                .selectable(
                    selected = isSelected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ).semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = destination.icon,
            // The tab is named through its semantics, not through a visible caption.
            contentDescription = null,
            tint = iconColor,
            modifier =
                Modifier
                    .size(AerisNavGlyphSize)
                    .graphicsLayer {
                        scaleX = scale * pressScale
                        scaleY = scale * pressScale
                    },
        )
    }
}
