/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Liquid glass primitives for the Aeris shell.
 *
 * ## Why a wrapper instead of exposing Haze
 *
 * Haze is an `implementation` dependency of this module: it is an internal detail of how the
 * shell paints its glass, not part of the UI contract the Android, desktop and iOS shells compose
 * against. [AerisHazeState] is the only type the shells pass around, so nothing outside this file
 * imports `dev.chrisbanes.haze`.
 *
 * ## Source and effect
 *
 * Haze samples content that has *already been drawn* into a source node, and it refuses to sample
 * a source that is an ancestor of the effect. Every glass surface therefore needs a source that
 * is drawn before it and is not above it in the tree:
 *
 * - The shell registers the artwork ambience as the `zIndex = 0` source, and the scrolling content
 *   as the `zIndex = 1` source.
 * - Chrome that floats *over* the content (the mini player) has no ancestor source, so it samples
 *   both layers and refracts the cards scrolling underneath it.
 * - Chrome that lives *inside* the content (chips, the `Jump Back In` tiles) has the content source
 *   as an ancestor. Haze then keeps only the sources below that ancestor, so those surfaces
 *   refract the ambience behind them instead of trying to sample themselves.
 *
 * ## Degrading gracefully
 *
 * [LocalAerisHaze] is `null` outside the Android shell (desktop, iOS, previews, tests). Components
 * that read it fall back to their plain surface in that case, so every call site keeps the
 * previous look rather than losing its background.
 */

package com.metrolist.shared.ui.components.glass

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource

/**
 * Handle for one Haze source/effect pairing.
 *
 * A surface needs one state per backdrop it refracts: the ambience behind the app and the content
 * behind the dock are different layers, but they are registered on the same state with different
 * `zIndex` values so one effect can composite both. Effects sample every source registered on the
 * state they are given, so unrelated backdrops must not share one state.
 */
@Stable
class AerisHazeState internal constructor(
    internal val state: HazeState = HazeState(),
)

/** Creates a state for one backdrop; pair it with [aerisHazeSource] and [aerisLiquidGlass]. */
@Composable
fun rememberAerisHazeState(): AerisHazeState = remember { AerisHazeState() }

/**
 * The backdrop floating chrome refracts when it sits inside the app shell.
 *
 * Provided by the Android shell around its content. `null` elsewhere, which is the signal for a
 * component to paint its plain (non-glass) surface.
 */
val LocalAerisHaze = compositionLocalOf<AerisHazeState?> { null }

/**
 * The glass recipe, taken verbatim from the "Midnight Slate" handoff.
 *
 * Every translucent pane in the reference is `bg-surface-container/<alpha> backdrop-blur-xl`, and
 * the selected filter chip is a solid `primary` fill with an `on-primary` label. Those are fixed
 * design tokens, so they are pinned here instead of being derived from the Material colour scheme:
 * the Aeris scheme deliberately maps `surfaceContainer` to a *5% white film* (so plain Material
 * surfaces float over artwork), and calling `.copy(alpha = 0.6f)` on that value would turn it into
 * a 60% **white** pane — a pale, washed-out header instead of the reference's smoked one.
 *
 * ## How a pane becomes see-through
 *
 * Haze assembles its output as `premultiply(tintedColor, refractedCenter.a)`, so the material's
 * alpha is the *backdrop's* alpha. The shell's ambience is opaque, which means the finished pane is
 * always composited opaque — but that is not a problem, because the backdrop is already *inside*
 * the material: `tintedColor` is `mix(gradedColor, tint, tint.a)`, where `gradedColor` is the
 * refracted and blurred backdrop.
 *
 * The tint's alpha is therefore the knob that decides how much of the blurred backdrop survives the
 * mix, and it is exactly what CSS `bg-surface-container/60` means. A low tint alpha reads as
 * see-through while the output stays opaque.
 *
 * `GlassStyleScope.alpha()` is *not* that knob. It is a group alpha applied when compositing the
 * finished material, so it fades the refraction, the edge rim and the specular highlight along with
 * the fill — the pane stops looking like glass and turns into a flat translucent rectangle. It stays
 * at its default `1f` here on purpose.
 */
object AerisGlass {
    /**
     * The hue every smoked pane is made of.
     *
     * Was `surface-container` `#1B2026`, the slate of the "Midnight Slate" handoff. The app now
     * uses the collection screen's neutral ramp everywhere, so the pane is a pure grey: with the
     * shell painted black there is no artwork hue left for a slate tint to blend into.
     */
    private val Container = Color(0xFF1B1B1B)

    /**
     * Colour cast of the smoked controls: filter chips, header buttons, the search field.
     *
     * The alpha is what the handoff writes as `/60`, toned down because the shell's backdrop is a
     * bright artwork gradient rather than the reference's near-black canvas: at `0.60f` the pane
     * swallowed the artwork and read as an opaque dark pill.
     *
     * Lowering this value is the way to make the glass *lighter*: the optics, the edge refraction and
     * the specular rim all stay untouched, because the mix happens inside the material rather than
     * over the finished pane.
     */
    val SmokedTint: Color = Container.copy(alpha = 0.18f)

    /** Colour cast of cards and list rows, one step denser than the controls. */
    val CardTint: Color = Container.copy(alpha = 0.20f)

    /**
     * Colour cast of the frosted *pearl* controls: the round shuffle/search discs and the back
     * button over artwork.
     *
     * The reference pairs a near-white pane with a dark glyph here, because these controls sit on
     * top of the cover rather than on the dark page. A smoked tint over a bright cover reads as a
     * black disc instead of glass, so the tint is white and the content colour is dark.
     */
    val PearlTint: Color = Color.White.copy(alpha = 0.62f)

    /** Glyph colour that pairs with [PearlTint]. */
    val PearlContent: Color = Color(0xFF161616)

    /** `backdrop-blur-xl`, i.e. 24px. */
    val Blur: Dp = 24.dp
}

/**
 * Marks this node as content a glass surface may refract.
 *
 * Sources are composited in ascending [zIndex] order, and a surface inside this node's subtree
 * keeps only the sources below it. Register the background first (`0f`) and the content second
 * (`1f`) so both rules line up.
 *
 * Haze records the node only while some effect actually asks for it, so an unused source costs
 * nothing.
 */
fun Modifier.aerisHazeSource(
    state: AerisHazeState,
    zIndex: Float = 0f,
): Modifier = hazeSource(state.state, zIndex = zIndex)

/**
 * Draws a liquid glass material behind this node's own content.
 *
 * The blur is a real backdrop sample: the pixels come from whatever [state]'s sources recorded at
 * this node's position, so the material picks up the artwork ambience and any content scrolling
 * underneath instead of painting a flat fill.
 *
 * The material's colour is carried by [surfaceColor] through Haze's `tint`, not through
 * `backgroundColor`: Haze composites `backgroundColor` *behind* the captured backdrop, and that
 * capture is opaque, so a background fill is never visible.
 *
 * See-through-ness is carried by `surfaceColor`'s alpha as well. Haze outputs
 * `mix(gradedColor, tint, tint.a)`, where `gradedColor` is the refracted, blurred backdrop, so the
 * tint alpha is literally "how much of the backdrop survives" — the same thing CSS
 * `bg-surface-container/60` expresses. A low tint alpha looks like glass while the composited result
 * stays opaque.
 *
 * There is deliberately no opacity parameter. Haze's `GlassStyleScope.alpha()` is a *group* alpha
 * applied to the finished material, so lowering it also fades the edge refraction and the specular
 * highlight, and the pane degrades into a flat translucent rectangle. Tint alpha is the only knob
 * that keeps the optics intact, so it is the only one exposed.
 *
 * @param state Backdrop to refract, from [rememberAerisHazeState] or [LocalAerisHaze].
 * @param glassShape Outline of the material. Must match the shape of the content it sits behind.
 * @param blurRadius Diffusion radius of the backdrop sample.
 * @param surfaceColor Colour cast mixed into the refracted sample. Its alpha is how much of the
 *   blurred backdrop shows through: around `0.3f` reads as a smoked pane, `1f` is a solid fill (used
 *   for the selected filter chip).
 * @param qualityFraction Rendering fidelity, `0f..1f`. Leave `null` for the library default; pass a
 *   lower value for small, repeated surfaces (chips, grid pills) where full-resolution glass costs
 *   more than it shows.
 */
@Composable
fun Modifier.aerisLiquidGlass(
    state: AerisHazeState,
    glassShape: RoundedCornerShape,
    blurRadius: Dp = 18.dp,
    surfaceColor: Color = Color.White.copy(alpha = 0.10f),
    qualityFraction: Float? = null,
): Modifier {
    // Styles compare by identity, so build one per configuration instead of per composition.
    val style =
        remember(glassShape, blurRadius, surfaceColor) {
            GlassStyle.regular.then {
                shape(glassShape)
                // Kept transparent on purpose; see the note on `surfaceColor` above.
                backgroundColor(Color.Transparent)
                tint(surfaceColor)
                // Group alpha stays at its default: lowering it would flatten the refraction too.
                optics { copy(blurRadius = OpticalSizeValue.Fixed(blurRadius)) }
            }
        }
    return hazeGlass(
        input = HazeInput.Sources(state.state),
        style = style,
        performanceMode = qualityFraction?.let { HazePerformanceMode.Fixed(it) },
    )
}
