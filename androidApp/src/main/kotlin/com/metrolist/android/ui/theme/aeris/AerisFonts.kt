/**
 * Aeris Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Font families for the Aeris design system ("Midnight Slate").
 *
 * Source of truth: `docs/stitch-handoff/DESIGN_SYSTEM.md` §2.
 * Headline font is Plus Jakarta Sans; body and label font is Inter.
 *
 * Both families are bundled as Compose Multiplatform resources under
 * `shared/commonMain/composeResources/font`, so they resolve offline, deterministically
 * and without the runtime download path that `QuickFontManager` uses for Metrolist's
 * user-selectable fonts. Keeping them in `commonMain` also means the whole Aeris token layer
 * can move from `androidApp` to `shared` later without touching how fonts load.
 *
 * Files, both variable-axis TrueType taken unmodified from the official Google Fonts
 * repository (`google/fonts`, `ofl/plusjakartasans` and `ofl/inter`), licensed under the
 * SIL Open Font License 1.1:
 *
 * - `plus_jakarta_sans_variable.ttf` — PlusJakartaSans[wght].ttf
 *   Copyright 2020 The Plus Jakarta Sans Project Authors (github.com/tokotype/PlusJakartaSans)
 * - `inter_variable.ttf` — Inter[opsz,wght].ttf
 *   Copyright 2020 The Inter Project Authors (github.com/rsms/inter)
 *
 * The licence texts ship alongside the fonts in `docs/licenses/fonts/`. They are kept out of
 * the resource tree because the Compose resources plugin only accepts files directly inside a
 * resource-type directory and fails resource generation when a subdirectory is present.
 */

package com.metrolist.android.ui.theme.aeris

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.inter_variable
import com.metrolist.shared.generated.resources.plus_jakarta_sans_variable
import org.jetbrains.compose.resources.Font

/**
 * Aeris font families.
 *
 * Both are exposed as composables because Compose Multiplatform resources are resolved inside
 * a composition. Callers should read them once in [AerisTheme] and publish the result through
 * [androidx.compose.material3.MaterialTheme].
 */
object AerisFonts {
    /**
     * Plus Jakarta Sans — display and headline.
     *
     * The bundled file is a `wght` variable font, so a single `Font` entry covers every weight
     * the design system asks for (500 medium, 600 semibold).
     */
    @Composable
    fun plusJakartaSans(): FontFamily =
        FontFamily(
            Font(Res.font.plus_jakarta_sans_variable, FontWeight.Normal),
            Font(Res.font.plus_jakarta_sans_variable, FontWeight.Medium),
            Font(Res.font.plus_jakarta_sans_variable, FontWeight.SemiBold),
        )

    /**
     * Inter — body, list, metadata and label.
     *
     * The bundled file is an `opsz,wght` variable font covering the 400 and 500 weights the
     * design system uses.
     */
    @Composable
    fun inter(): FontFamily =
        FontFamily(
            Font(Res.font.inter_variable, FontWeight.Normal),
            Font(Res.font.inter_variable, FontWeight.Medium),
        )
}
