# Aeris — Phase 2.10 Report: AerisMiniPlayer Integration

Status: **complete (static verification only — no device available)**
HEAD before and after: `bc6c185094e921e54c21e970fa01b964e3c1eb0b` (unchanged)

---

## 1. Inspection findings

All findings below were read from source. Nothing here is inferred from a variable name alone.

### 1.1 The `BottomSheet` call site

`AerisMiniPlayer` is placed inside the `collapsedContent` lambda of the `BottomSheet`
(`androidApp/.../ui/MetrolistApp.kt`, previously line 1853). The sheet is declared with:

| Parameter | Value | Consequence |
|---|---|---|
| `isCollapsedContentClickable` | `false` | The sheet does **not** install its own click handler on the collapsed area, so the mini player must own its own tap target. |
| `isExpandable` | `true` | `state.expandSoft()` is the supported way to open Now Playing. |
| `preserveContentWhenCollapsed` | `true` | Collapsed content keeps its state. |
| `morphCollapsedContainer` | `true` | Container morphs; alpha is driven by `motion::collapsedAlpha`. |
| `collapsedHeaderHeight` | `miniPlayerHeight` | The header box height equals the resolved mini player height. |

### 1.2 How `collapsedContent` is laid out

In `shared/.../ui/components/BottomSheet.kt`:

- `collapsedContent: @Composable BoxScope.() -> Unit` (line 140)
- Rendered at line 392 inside `Box(modifier = collapsedModifier)`, and `collapsedModifier`
  includes `.fillMaxWidth().height(collapsedHeaderHeight)` (lines 382–383).

So the collapsed slot is a fixed-height `Box`, and the child is responsible for its own
visuals. A child taller than `collapsedHeaderHeight` would be clipped or misaligned — this is why
the header height and the Aeris bar height had to be reconciled (see §5).

### 1.3 `AerisMiniPlayer` implementation (`aeris/components/AerisMiniPlayer.kt`, 320 lines)

- Signature: `fun AerisMiniPlayer(modifier: Modifier = Modifier, onExpand: () -> Unit = {})`.
  It **already** exposes `onExpand` — no modification required.
- State: reads `LocalPlayerConnection` only (line 133) and early-returns when the connection is
  absent or no song is queued, so it is always safe to place in a layout.
- Actions: `playerConnection::togglePlayPause` (line 202) and `playerConnection::skipToNext`
  (line 213). Next is only shown when `canSkipNext` is true.
- Progress: `rememberMiniPlayerProgress` uses `produceState` + `withFrameNanos` and
  `interpolatePlaybackPosition` while advancing; plain `collect` otherwise. Matches the legacy
  interpolation technique.
- Artwork: `AerisArtwork(url = song.artworkUrl(), ...)`, sized 48dp.
- Height: local `private val AerisMiniPlayerHeight: Dp = 64.dp`, deliberately **not**
  `AerisDock.miniPlayerHeight` (72dp) — the conflict was documented in Phase 2.5 and is left as-is.
- No colour extraction: grep for `getGradientColors`, `rememberArtworkSeedColor`, `artworkBlur`,
  `BlurredArtworkBackground`, `Brush`, `scrim` returns documentation comments only. Background is
  `surfaceContainer`, progress track `surfaceVariant`, progress bar `primary`.

### 1.4 `LocalMiniPlayerBottomInset` and `navigationBottomInset`

- `navigationBottomInset` is consumed in three places: `calculateMiniPlayerInsets`
  (line 850), `floatingActionsMinInset` (lines 882–883), and the `BottomSheet` clip
  (`drawWithContent`, line 1793).
- `calculateMiniPlayerInsets` (`ui/components/MiniPlayerInsets.kt:18`) computes
  `bottomOffset = maxOf(systemBottomInset, navigationBottomInset) + playerBottomSpacing`
  — a **max**, not a sum. So `navigationBottomInset` is expected to already include the system
  inset (matching the legacy `navigationBarContentInset`, which is `maxHeight - scaffoldHeight`
  and therefore measures the full occupied bar space).
- `LocalMiniPlayerBottomInset` is provided from `miniPlayerContentInset()` and consumed by screens
  for their own bottom padding; it is not written to by this phase.

### 1.5 Legacy mini player behaviour (unchanged)

`MiniPlayer` receives `shouldRenderMiniPlayer` (`hasMedia && !(isLandscape && imeVisible)`).
It handles no-song/loading/paused/playing itself and remains the component used on every
non-Aeris path, including desktop layout and iOS.

---

## 2. How the integration was done

All changes are in one file: `androidApp/src/main/kotlin/com/metrolist/android/ui/MetrolistApp.kt`.

1. **Import** added: `com.metrolist.android.ui.aeris.components.AerisMiniPlayer`.
2. **Branch in `collapsedContent`**: when `aerisBottomNavigation` is true, render `AerisMiniPlayer`;
   otherwise render the legacy `MiniPlayer` exactly as before (byte-for-byte identical call).
3. **`onExpand` wiring**: identical to the legacy handler —
   `focusManager.clearFocus(force = true)`, `keyboardController?.hide()`,
   `focusPlayPauseOnPlayerExpand = false`, `playerBottomSheetState.expandSoft()`.
4. **Modifier parity**: the Aeris bar receives the same
   `windowInsetsPadding(horizontalSystemBars.only(Horizontal))` plus the same
   `miniPlayerRailPadding()` layout offset used by the legacy player, so horizontal insets and rail
   offsets behave identically.
5. **Geometry forced for the Aeris path**:
   - `miniPlayerHeight` → `AerisDock.bottomNavHeight` (64dp)
   - `miniPlayerBottomSpacing` → `0.dp`
   - `isExpressiveMiniPlayer` / `isModernMiniPlayer` → additionally gated on `!aerisBottomNavigation`

   Without this, a user with the MODERN style selected would reserve 66dp + 6dp of spacing while
   the Aeris bar renders 64dp — a visible gap and a wrong `collapsedHeaderHeight`.

Not changed: `AerisMiniPlayer.kt`, `MiniPlayer.kt`, `MiniPlayerInsets.kt`, `Dimensions.kt`,
`AerisSpacing.kt`, any shared file, playback engine, queue, database, API, DI.

---

## 3. Now Playing expansion flow

```
tap on AerisMiniPlayer bar
  -> Row has clickable(role = Role.Button, onClick = onExpand)     [AerisMiniPlayer.kt:168]
  -> onExpand lambda in MetrolistApp.kt
       focusManager.clearFocus(force = true)
       keyboardController?.hide()
       focusPlayPauseOnPlayerExpand = false
       playerBottomSheetState.expandSoft()                          [same sheet as legacy]
  -> BottomSheet animates to expanded; PlayerScreen becomes visible [PlayerScreen.kt, untouched]
```

Play/pause and skip are handled **inside** the bar (`togglePlayPause`, `skipToNext`) and are not
routed through MetrolistApp. `isCollapsedContentClickable = false` guarantees the sheet does not
double-handle the tap, so the bar's own click target is the only one.

---

## 4. Aeris vs non-Aeris comparison

| Aspect | Aeris path (`aerisBottomNavigation == true`) | Non-Aeris path |
|---|---|---|
| Component | `AerisMiniPlayer` | `MiniPlayer` (legacy) |
| Height | 64dp (forced) | `MiniPlayerHeight` 64dp / MODERN ~66dp / EXPRESSIVE 64dp / desktop |
| Bottom spacing | 0dp (forced) | `ModernMiniPlayerBottomSpacing` for MODERN/EXPRESSIVE, else 0dp |
| Background | fixed `surfaceContainer` | style-driven, may use artwork |
| Artwork colour | never | legacy behaviour retained |
| Expand handler | `expandSoft()` | `expandSoft()` (identical) |
| D-pad expand | not provided (bar has no `onDpadExpand` param) | `onDpadExpand` provided |
| Stop-playback a11y action | not provided (component has no such param) | provided via `customActions` |
| Platform reach | Android bottom-nav mode only | Android rails/slim/floating, TV, desktop, iOS |

The two rows that differ in capability (D-pad expand, stop-playback accessibility action) are
properties of the existing component's parameter list. Extending `AerisMiniPlayer` was out of
scope for this phase and is listed as a follow-up risk in §8.

---

## 5. Inset and position analysis

**Requirements check: bar = 64dp + system navigation inset; mini player sits exactly on top; no
double counting; no content padding regression.**

With `aerisBottomNavigation` active and an assumed system navigation inset of 24dp:

```
miniPlayerHeight        = 64dp                     (forced)
miniPlayerBottomSpacing = 0dp                      (forced)
navigationBottomInset   = 64 + 24              = 88dp   (Phase 2.9.1 formula, unchanged)
safeBottomPadding       = 24dp

bottomOffset            = maxOf(24, 88) + 0    = 88dp
contentBottomInset      = (64 + 88) − 88       = 64dp
miniPlayerCollapsedBound= 64 + 88             = 152dp

bar top edge            = 64 + 24             = 88dp from screen bottom
mini player bottom edge = 88dp from screen bottom
                        => EXACT contact: no gap, no overlap
```

**System inset counted once:** `calculateMiniPlayerInsets` uses `maxOf`, and
`navigationBottomInset` already contains the inset, so the inset enters exactly once. The Aeris bar
itself pads with `navigationBars ∪ ime`, and `union` is a per-side **max** (verified in
`foundation-layout-1.12.0-sources.jar`, `WindowInsets.kt:429–430`), not a sum — so the bar also
counts the inset once.

**`collapsedHeaderHeight` matches:** it is set to `miniPlayerHeight`, which is now 64dp for the
Aeris path, equal to `AerisMiniPlayer`'s own fixed height. No clipping, no gap inside the slot.

**No inset formula was changed in this phase.** The only Phase 2.10 changes to the inset inputs are
the forced 64dp / 0dp geometry, which is what makes the existing (Phase 2.9.1) formula correct for
the Aeris bar.

**Keyboard behaviour (static analysis only).** `MainActivity` uses `enableEdgeToEdge`
(`MainActivity.kt:195`) with `adjustResize` (`AndroidManifest.xml:108`). Under edge-to-edge,
`adjustResize` does not shrink the window; the IME surfaces as `WindowInsets.ime`. The Aeris bar
therefore pads with `navigationBars ∪ ime`, so it is pushed above the keyboard. The mini player's
own offset is unaffected by the IME and continues to use `navigationBottomInset`. In landscape the
legacy path hides the mini player entirely (`shouldHideMiniPlayerForIme`); that rule is shared and
unchanged. **This has not been observed on a device.**

---

## 6. Validation results

Run sequentially, never in parallel.

| Step | Command | Result |
|---|---|---|
| 1 | `:androidApp:ktlintCheck` | **BUILD SUCCESSFUL** (`ktlintMainSourceSetCheck` executed, not up-to-date) |
| 2 | `:androidApp:compileDebugKotlin` | **BUILD SUCCESSFUL** (10s) |
| 3 | `:androidApp:assembleDebug` | **BUILD SUCCESSFUL** (6s) |

Logs: `.verify/ktlint_2_10.log`, `.verify/compile_2_10.log`, `.verify/assemble_2_10.log`.

APK content check (real APK, not build dir):

| Class | Present |
|---|---|
| `AerisMiniPlayer` | yes |
| `AerisArtwork` | yes |
| `AerisIconButton` | yes |
| `AerisBottomNav` | yes |
| `MiniPlayerKt` (legacy) | yes |

Both mini players coexist in the artifact, confirming the two paths compile and ship together.

Additional static checks:

- Aeris path uses `AerisMiniPlayer` — confirmed at the `if (aerisBottomNavigation)` branch.
- Non-Aeris path still uses legacy `MiniPlayer` — confirmed, call unchanged.
- `onExpand` reaches `playerBottomSheetState.expandSoft()`.
- No `MusicService`/database/queue/API access from the Aeris component (only `LocalPlayerConnection`).
- No playback engine change (`git diff --name-only` lists no playback file).
- APK timestamp `11/17/2026 4:00:04 AM`, size **46.38 MB** (48,631,409 bytes).

---

## 7. Files changed

`git status --short`

```
 M androidApp/src/main/kotlin/com/metrolist/android/ui/MetrolistApp.kt
 M androidApp/src/main/kotlin/com/metrolist/android/ui/Navigation.kt
 M shared/src/commonMain/kotlin/com/metrolist/shared/ui/navigation/Screen.kt
?? .verify/
?? androidApp/src/main/kotlin/com/metrolist/android/ui/aeris/
?? androidApp/src/main/kotlin/com/metrolist/android/ui/theme/aeris/
?? docs/METROLIST_SOURCE_AUDIT.md
?? docs/licenses/
?? docs/stitch-handoff/
?? shared/src/commonMain/composeResources/font/
```

`git diff --stat`

```
 .../com/metrolist/android/ui/MetrolistApp.kt       | 245 +++++++++++++++------
 .../kotlin/com/metrolist/android/ui/Navigation.kt  |  23 +-
 .../com/metrolist/shared/ui/navigation/Screen.kt   |   3 +
 3 files changed, 206 insertions(+), 65 deletions(-)
```

`git diff --name-only`

```
androidApp/src/main/kotlin/com/metrolist/android/ui/MetrolistApp.kt
androidApp/src/main/kotlin/com/metrolist/android/ui/Navigation.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/navigation/Screen.kt
```

Only **MetrolistApp.kt** was touched in Phase 2.10. `Navigation.kt` and `Screen.kt` carry the
earlier Phase 2.7–2.9 changes and were not modified in this phase.

Protected-file line counts (all unchanged):

| File | Lines | Expected |
|---|---|---|
| `AdaptiveNavigationScaffold.kt` | 815 | 815 |
| `NavigationState.kt` | 268 | 268 |
| `Dimensions.kt` | 126 | 126 |
| `PlayerScreen.kt` | 2502 | 2502 |
| `MiniPlayer.kt` | 1413 | 1413 |
| `AerisMiniPlayer.kt` | 320 | 320 (unmodified) |
| `AerisBottomNav.kt` | 294 | 294 |

Repository state: HEAD `bc6c185094e921e54c21e970fa01b964e3c1eb0b` before and after; 0 commits
ahead; 0 stashes; no commit, push, stash, reset, clean, file deletion or cache cleaning performed.
`.verify` now holds 39 files (36 + 3 logs). `docs/stitch-handoff` still 5 files;
`docs/METROLIST_SOURCE_AUDIT.md` present. `shared/` diff remains `Screen.kt` only (+3).

---

## 8. Risks not yet tested

1. **No runtime verification.** No device or emulator was attached. Nothing below about pixels,
   animation or touch behaviour has been observed; only compilation, APK content and arithmetic.
2. **Visual contact between bar and mini player** is proven algebraically (88dp = 88dp) but not
   seen. A device with a different system inset (0dp gesture nav, 48dp three-button) changes both
   sides by the same amount, so the contact should hold — unverified.
3. **Keyboard-open layout** on Search is reasoned from `enableEdgeToEdge` + `adjustResize` + the
   `navigationBars ∪ ime` union. Not observed. If a device reports different inset timing, the bar
   could briefly lag the keyboard.
4. **No D-pad expansion on the Aeris bar.** `AerisMiniPlayer` has no `onDpadExpand`. The Aeris bar
   only renders in `navigationSuiteType.isNavigationBar` and is already excluded for TV/automotive
   (`usesDirectionalNavigation`), so this should not be reachable today — but it is a capability gap
   if the Aeris bar is ever extended to directional modes.
5. **No stop-playback accessibility action** on the Aeris bar (the legacy player exposes one via
   `semantics { customActions }`). `AerisMiniPlayer` takes no such parameter; adding it would mean
   modifying the component, which this phase forbids.
6. **MODERN/EXPRESSIVE user settings are now ignored** while the Aeris bar is active (height and
   spacing forced to 64dp / 0dp). This is intentional per the 64dp requirement, but it means the
   `miniPlayerType` setting has no visible effect on the Aeris path. Not yet decided whether the
   setting should be hidden for Aeris.
7. **`AerisDock.miniPlayerHeight` (72dp) vs the 64dp runtime height** remains an unreconciled
   token conflict, deliberately untouched.
8. **Sheet dismissal behaviour** (swipe-down on the Aeris bar) is inherited from `BottomSheet` and
   unchanged, but the Aeris bar's `clickable` sits inside the drag area — gesture conflict between
   tap-to-expand and drag-to-dismiss has not been tested on hardware.
