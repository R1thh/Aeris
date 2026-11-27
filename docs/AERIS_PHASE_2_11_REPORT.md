# Aeris — Phase 2.11 Report: Scaffold & System UI Integration

Status: **complete (static verification only — no physical device available)**
HEAD before and after: `bc6c185094e921e54c21e970fa01b964e3c1eb0b` (unchanged)

---

## 1. Visual audit

Everything below was read from source. Findings are split into three groups, as required: already
Aeris, still Metrolist, and deliberately retained internals.

### 1.1 Already Aeris (verified)

| Surface | Evidence |
|---|---|
| Root theme wrapper | `MetrolistApp.kt:462` — `AerisTheme { ... }` wraps the whole app tree |
| Material colour scheme | `AerisTheme` supplies `MaterialExpressiveTheme(colorScheme = aerisColorScheme(), typography = aerisTypography(...), shapes = AerisShapes)` |
| Status/navigation bar icon appearance | `AerisTheme.kt:63–70` — `isAppearanceLightStatusBars = false`, `isAppearanceLightNavigationBars = false` (light icons on the always-dark canvas) |
| Window background | `AerisTheme.kt:83–87` — `window.setBackgroundDrawable(ColorDrawable(AerisColors.background.toArgb()))`, so no light flash during transitions or activity recreation |
| Bottom navigation | `AerisBottomNav`, 4 fixed tabs (`AerisNavigationItems = [Home, Search, Library, Profile]`), 64dp, rendered at `MetrolistApp.kt:1778` |
| Mini player | `AerisMiniPlayer`, 64dp, rendered in the Aeris branch of `collapsedContent` |
| Profile tab screen | `AerisProfileScreen` via `entry<Screen.Profile>` |
| Snackbar | `SnackbarHost` (`MetrolistApp.kt:1973`) with M3 defaults, which resolve through the Aeris `colorScheme` |
| Top bar | `TopAppBar`/`FloatingTopAppBar` with `TopAppBarDefaults.topAppBarColors(...)` reading Aeris tokens |
| Dialogs | M3 `AlertDialog` and friends with unset `containerColor`, resolving through the Aeris `colorScheme` |
| SideSystemBar fill | `MetrolistApp.kt:1006–1011` paints the horizontal inset gutters with `appBackground = MaterialTheme.colorScheme.surface` (Aeris `surface`) |

### 1.2 Still Metrolist on the Aeris path — **three real leaks found**

The `isPureBlackTheme` preference is a Metrolist appearance setting. It was still being consulted
inside the Aeris tree and overrode the fixed Aeris palette:

| Location | Previous code | Effect |
|---|---|---|
| `MetrolistApp.kt:1387` → now `:1391` | `containerColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface` | Repainted the navigation-slot container pure black |
| `MetrolistApp.kt:1563–1573` → now `:1568` | `containerColor = if (pureBlack) Color.Black else surfaceContainer` | Repainted the top bar pure black |
| `MetrolistApp.kt:1574–1579` → now `:1570` | `scrolledContainerColor = if (pureBlack) Color.Black else surfaceContainer` | Repainted the collapsed/scrolled top bar pure black |

This is precisely the class of leak `AerisTheme` was created to prevent (Phase 1 rationale: "a
Metrolist user's appearance settings cannot leak into the Aeris presentation layer"). The palette
was fixed, but these three call sites still bypassed it by reading the preference directly.

### 1.3 Deliberately retained (playback / navigation internals — **not changed**)

| Location | Code | Why retained |
|---|---|---|
| `MetrolistApp.kt:1848` | `drawRect(Color.Black.copy(alpha = 0.5f))` | Player-sheet scrim. `rgba(10,12,14,0.45)`/`rgba(20,24,28,0.72)` are the two sanctioned §7 scrim values; this is the existing player dim and belongs to playback presentation. Out of scope, and changing it risks the Now Playing surface. |
| `MetrolistApp.kt:2036` | `.background(Color.Black)` | PiP letterbox behind the video surface. Video surface must be black. |
| `PlayerScreen.kt` | whole file | Frozen by earlier phases; playback UI. |
| `MiniPlayer.kt` | whole file | Legacy mini player, still used on every non-Aeris path. |
| `AndroidPlayerPlatform.kt` | `insetsController.hide/show(systemBars)` | Immersive player system-bar control. It only hides/shows bars and never sets icon appearance on the window, so it does not fight `AerisTheme`. |

### 1.4 Onboarding

`MainActivity.kt:327` — `MetrolistTheme { OnboardingScreen(...) }`. **Untouched.** The onboarding
branch is a separate arm of the same `if (onboardingComplete)`; the Aeris arm (`MetrolistApp`) is
untouched by the template choice.

### 1.5 System bar ordering (checked, no change needed)

`MainActivity.kt:196–200` sets `isAppearanceLightStatusBars = lightSystemBars` once inside
`initializeActivity()`, where `lightSystemBars` is true when the **system** is in light mode. On a
light-mode device that would paint dark icons — invisible on Aeris's dark canvas.

`AerisTheme`'s `SideEffect` (`:63–70`) runs after every successful composition and reasserts light
icons, so Aeris wins in steady state. The startup ordering is therefore already correct and does
**not** need a fix; it is recorded here as a verified non-issue rather than silently ignored. The
brief pre-composition window is covered by the window background set in the same theme.

---

## 2. Changes made

One file: `androidApp/src/main/kotlin/com/metrolist/android/ui/MetrolistApp.kt`.

1. **Nav-slot container** → `MaterialTheme.colorScheme.surface` unconditional (Aeris token).
2. **Top bar `containerColor`** → `MaterialTheme.colorScheme.surfaceContainer` unconditional.
3. **Top bar `scrolledContainerColor`** → `MaterialTheme.colorScheme.surfaceContainer` unconditional.
4. **Removed the now-unused `val pureBlack = Settings.shared.isPureBlackTheme(darkTheme)`** and
   replaced it with a comment recording why the preference is deliberately not read.

### Why each file was changed

| File | Reason |
|---|---|
| `MetrolistApp.kt` | The only file containing the three `pureBlack` overrides. All four edits are inside the `AerisTheme` subtree, so they affect the Aeris path only. |

**No other file was touched.** In particular `MainActivity.kt` was inspected but not modified
(§1.5), and `AerisTheme.kt`, `AerisMiniPlayer.kt`, `AerisBottomNav.kt`, `MiniPlayer.kt`,
`PlayerScreen.kt`, `AdaptiveNavigationScaffold.kt`, `NavigationState.kt`, `Screen.kt` were not
modified in this phase.

---

## 3. Status bar / navigation bar

| Aspect | State |
|---|---|
| Edge-to-edge | `WindowCompat.enableEdgeToEdge(window)` at `MainActivity.kt:195`, unchanged |
| Status bar background | Transparent (edge-to-edge); window background is `AerisColors.background`, so bar area shows the Aeris canvas |
| Status bar icons | Light (`isAppearanceLightStatusBars = false`), asserted by `AerisTheme` on every composition |
| Navigation bar background | Transparent (edge-to-edge), same Aeris canvas behind it |
| Navigation bar icons | Light (`isAppearanceLightNavigationBars = false`) |
| Double-padding | Bar pads with `navigationBars ∪ ime`; `union` is a per-side **max** (verified earlier in `foundation-layout-1.12.0-sources.jar`, `WindowInsets.kt:429–430`), never a sum |
| White/default-Android area | Window background is set to the Aeris canvas before content draws, so no white or default theme colour can flash |

---

## 4. Insets and keyboard

- **Bottom navigation:** 64dp content + system navigation inset (`navigationBottomInset =
  AerisDock.bottomNavHeight + navigationBars`), established in Phase 2.9.1 and unchanged.
- **Mini player:** sits exactly on the bar — `bottomOffset = maxOf(safeBottom, navigationBottomInset)`
  = 64 + inset, which equals the bar's top edge. No gap, no overlap, inset counted once
  (`maxOf`, not addition).
- **Keyboard on Search:** `MainActivity` uses `adjustResize` (`AndroidManifest.xml:108`) under
  edge-to-edge, so the IME arrives as `WindowInsets.ime`, not by shrinking the window.
  `SearchScreen.kt:253–255` computes `bottomOverlayInset = maxOf(imeBottomInset, miniPlayerInset)`
  — again a `max`, so the keyboard and the dock never stack. `miniPlayerInset` comes from
  `LocalMiniPlayerBottomInset`, which flows from `miniPlayerContentInset()` and therefore already
  includes the 64dp Aeris bar. The search input is not covered in theory.
- **Scroll content clearance:** screens consume `LocalMiniPlayerBottomInset` for their bottom
  padding, which now includes the Aeris bar; content is not scrolled under the bar.
- **No formula was changed in this phase.**

---

## 5. BottomSheet, MiniPlayer, BottomNav

| Component | State after Phase 2.11 |
|---|---|
| `BottomSheet` | Untouched; still drives Now Playing expansion, drag-to-dismiss, and collapsed-content morphing. `collapsedHeaderHeight = miniPlayerHeight` (64dp on the Aeris path). |
| `AerisMiniPlayer` | Integrated in Phase 2.10; 64dp; fixed palette; `onExpand` → `playerBottomSheetState.expandSoft()`. **Not modified in this phase.** |
| `AerisBottomNav` | 4 fixed tabs, 64dp, always visible when Aeris owns the bar (including during search results, per Phase 2.9.1). **Not modified in this phase.** |
| Legacy `MiniPlayer` | Still used on every non-Aeris path; **not modified**. |
| Simultaneous bars | The shared suite bar is suppressed via `navigationVisible = navigationVisible && !aerisNavigation` (`Navigation.kt:217`), so the Metrolist bar and `AerisBottomNav` never render together. |

---

## 6. Nested routes

`AerisBottomNav` derives its selection from `navigationState.topLevelRoute`, not `currentRoute`.
Pushing Settings, Statistics, History or Login on top of Profile therefore keeps the Profile tab
selected. `Screen.EasterEgg` remains a registered compatibility route and maps to the Home tab as
a safe fallback. Unchanged by this phase; re-verified statically.

---

## 7. Build results

Run sequentially, never in parallel.

| Step | Command | Result |
|---|---|---|
| 1 | `:androidApp:ktlintCheck` | **BUILD SUCCESSFUL** (13s; `runKtlintCheckOverMainSourceSet` executed) |
| 2 | `:androidApp:compileDebugKotlin` | **BUILD SUCCESSFUL** (8s) |
| 3 | `:androidApp:assembleDebug` | **BUILD SUCCESSFUL** (6s) |

Logs: `.verify/ktlint_2_11.log`, `.verify/compile_2_11.log`, `.verify/assemble_2_11.log`.

APK content check (real APK, not the build directory):

| Symbol | Present |
|---|---|
| `AerisTheme` | yes |
| `AerisBottomNav` | yes |
| `AerisMiniPlayer` | yes |
| `AerisProfileScreen` | yes |
| `AerisArtwork` | yes |
| `MetrolistTheme` | yes (onboarding) |
| `OnboardingScreen` | yes |
| `MiniPlayerKt` (legacy) | yes |

Additional static checks:

- Both themes coexist: Aeris for the app tree, Metrolist for onboarding.
- No old navigation component renders alongside `AerisBottomNav` (suite bar suppressed).
- No playback, queue, database, API, DI or `MusicService` file changed (`git diff --name-only`).
- No Desktop/iOS file changed.

---

## 8. APK

**46.38 MB** (48,631,409 bytes) — `11/17/2026 4:06:21 AM`

---

## 9. Repository verification

`git status --short`

```
 M androidApp/src/main/kotlin/com/metrolist/android/ui/MetrolistApp.kt
 M androidApp/src/main/kotlin/com/metrolist/android/ui/Navigation.kt
 M shared/src/commonMain/kotlin/com/metrolist/shared/ui/navigation/Screen.kt
?? .verify/
?? androidApp/src/main/kotlin/com/metrolist/android/ui/aeris/
?? androidApp/src/main/kotlin/com/metrolist/android/ui/theme/aeris/
?? docs/AERIS_PHASE_2_10_REPORT.md
?? docs/AERIS_PHASE_2_11_REPORT.md
?? docs/METROLIST_SOURCE_AUDIT.md
?? docs/licenses/
?? docs/stitch-handoff/
?? shared/src/commonMain/composeResources/font/
```

`git diff --stat`

```
 .../com/metrolist/android/ui/MetrolistApp.kt       | 267 +++++++++++++++------
 .../kotlin/com/metrolist/android/ui/Navigation.kt  |  23 +-
 .../com/metrolist/shared/ui/navigation/Screen.kt   |   3 +
 3 files changed, 216 insertions(+), 77 deletions(-)
```

`git diff --name-only`

```
androidApp/src/main/kotlin/com/metrolist/android/ui/MetrolistApp.kt
androidApp/src/main/kotlin/com/metrolist/android/ui/Navigation.kt
shared/src/commonMain/kotlin/com/metrolist/shared/ui/navigation/Screen.kt
```

Only **MetrolistApp.kt** was touched in Phase 2.11. `Navigation.kt` and `Screen.kt` carry earlier
phases (2.7–2.9) and were not modified here.

| Check | Value |
|---|---|
| HEAD before | `bc6c185094e921e54c21e970fa01b964e3c1eb0b` |
| HEAD after | `bc6c185094e921e54c21e970fa01b964e3c1eb0b` |
| Commits ahead | 0 |
| Stashes | 0 |
| Commit / push / stash / reset / clean | none performed |
| File deletions | none |
| Cache cleaning | none |

Protected-file integrity:

| File | Lines |
|---|---|
| `AdaptiveNavigationScaffold.kt` | 815 |
| `NavigationState.kt` | 268 |
| `Dimensions.kt` | 126 |
| `PlayerScreen.kt` | 2502 |
| `MiniPlayer.kt` | 1413 |
| `AerisMiniPlayer.kt` | 320 |
| `AerisTheme.kt` | 113 |
| `shared/` diff | `Screen.kt` only (+3) |

Artifacts intact: `.verify` holds **42** files (39 + 3 logs). All **29** files directly in `docs/`
remain, including `AERIS_PHASE_2_10_REPORT.md`, `METROLIST_SOURCE_AUDIT.md`, and the 5-file
`docs/stitch-handoff/` set.

---

## 10. Risks requiring physical testing

1. **No runtime verification.** No device or emulator was attached. No claim is made that any of
   the following looks correct on screen.
2. **Status bar icon contrast in light system mode** is reasoned from ordering (`AerisTheme`
   `SideEffect` reasserts after `MainActivity`'s one-shot). A device in light system mode should be
   checked for icons that are legible on the dark canvas, including the first frame.
3. **Pure-black removal changes visible colour** for any user who had the Metrolist pure-black
   setting enabled: the top bar and nav slot now use `surfaceContainer`/`surface` instead of
   `#000000`. This is intended (fixed Aeris palette), but it is a user-visible change that has not
   been seen.
4. **Gesture navigation bar contrast.** Aeris asserts light icons. On gesture-nav devices the
   navigation bar is transparent over the Aeris canvas — contrast should be confirmed, especially
   over a bright album artwork area if one ever reaches the bottom edge.
5. **Keyboard on Search** is reasoned statically (`maxOf` of IME and mini-player insets). Not
   observed. A device check should confirm the bar rises above the keyboard and the search input is
   never covered.
6. **Landscape / rail / slim / floating modes still use Metrolist navigation** by design from
   Phase 2.9. A landscape device will therefore show a Metrolist rail, not an Aeris one. This is a
   known, approved gap — not a defect introduced here.
7. **TV / automotive** use directional navigation and keep Metrolist navigation; the Aeris bar does
   not appear there.
8. **`showBottomNav*` toggles remain visible and non-functional** for the Aeris bar (approved
   deferral from Phase 2.9).
9. **`miniPlayerType` (MODERN/EXPRESSIVE) is ignored** on the Aeris path since Phase 2.10 forced
   64dp/0dp geometry. Visible behaviour difference, not yet decided.
10. **Snackbar and dialog styling** are inherited from M3 defaults through the Aeris colour scheme;
    no explicit Aeris override exists. They should look consistent, but were not compared against
    the design system on a screen.
