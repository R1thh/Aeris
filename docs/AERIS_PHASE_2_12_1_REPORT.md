# Aeris — Phase 2.12.1: P0 Performance Optimization

Status: **implementation complete, validation in progress (see §5).**
Follows `docs/AERIS_PERFORMANCE_AUDIT.md` (Phase 2.12).

> **No FPS or frame time is claimed in this document.**
> Nothing here was measured at runtime. Every claimed improvement is a *reduction in work per
> recomposition*, proven by reading the code — not a measured frame-time win. The audit's §8
> measurement protocol (`dumpsys gfxinfo` / Perfetto) has **not** been executed, so this phase
> cannot state how many milliseconds (if any) were recovered. §8 of this report says exactly
> what remains unproven.

---

## 1. Scope discipline

Implemented: **P0-1, P0-2, P0-4** fully; **P0-3** partially (see §3.3 for why the remainder was
deliberately not done).

Not touched, per the hard constraints:

| Forbidden area | Status |
|---|---|
| `animateItem` | untouched |
| `AnimatedContent` / `HomeShelfTransition.contentKey` | untouched |
| Search lazy layout (`SearchContent` section `Column`) | untouched |
| Placeholder animation (`ImageLoadingPlaceholder`) | untouched |
| Artwork pipeline (`AsyncImage`, `ArtworkSizingInterceptor`, `ArtworkUrl`) | untouched |
| Image loader configuration (`AppImageLoader`) | untouched |
| Playback engine / queue / database / API / DI | untouched |
| Design, UI dimensions, Stitch visual implementation | untouched |
| Dependencies / Gradle config | untouched |
| P1 and P2 recommendations | not implemented |

---

## 2. Changes made

### 2.1 P0-1 — Hoist `homeContentText()` out of the content lambda

**File:** `androidApp/src/main/kotlin/com/metrolist/android/ui/screens/HomeScreen.kt`
**Location:** before `val homeContent` (now `:252–255`), consumed at `:262`, `:284`, `:285`

**Before:**
```kotlin
val homeContent: @Composable () -> Unit = {
    val sharedText = homeContentText()
    HomeContent(
        ...
        text = sharedText,
        onShuffleSongs = { songs -> playerConnection?.shuffleQueue(songs, queueTitle = sharedText.shuffle) },
        onPlaySongs = { songs -> playerConnection?.playQueue(songs, queueTitle = sharedText.quickPicks) },
```

**After:**
```kotlin
// Hoisted out of the content lambda so the same HomeContentText instance is reused across
// recompositions instead of being rebuilt per invocation. stringResource reads still live in
// this composable's scope, so locale/resource changes invalidate and rebuild it as before.
val homeText = homeContentText()

val homeContent: @Composable () -> Unit = {
    HomeContent(
        ...
        text = homeText,
        onShuffleSongs = { songs -> playerConnection?.shuffleQueue(songs, queueTitle = homeText.shuffle) },
        onPlaySongs = { songs -> playerConnection?.playQueue(songs, queueTitle = homeText.quickPicks) },
```

**Technical reason.** `homeContentText()` (`ScreenContentText.kt:134–154`) constructs a new
17-field `HomeContentText` data class (17 `stringResource` reads). Called inside the `homeContent`
lambda, it was re-constructed on **every invocation of that lambda**, which is every
`HomeScreen` recomposition. Hoisting to the enclosing `HomeScreen` body means it is built once per
`HomeScreen` composition instead.

**Correction to the audit.** The audit's H-1 stated this defeated the `HomeShelfCache` guard and
forced a shelf rebuild. On closer reading that is **overstated and I am correcting it here**:
`HomeShelfCache.build` (`HomeShelfBuilder.kt:450`) compares `this.text != text`, and
`HomeContentText` is a `data class` of `String`s — so `==` compares **content, not identity**, and a
fresh-but-equal instance does *not* trigger a rebuild. The real, still-valid benefit is:

- one fewer 17-field object allocation + 17 `stringResource` lookups per `HomeScreen` recomposition;
- a stable `text` reference reaching `renderHomeShelves`/`HomeShelfHeader`.

The genuine rebuild trigger in the audit (`uiState` mutation during pagination) still stands and is
untouched by this fix — see §3.3.

**Staleness safety.** `homeContentText()` is `@Composable` and every `stringResource` read remains
inside a composable scope (`HomeScreen`'s body is itself a composable). `stringResource` subscribes
to the `LocalConfiguration`/resource state, so a locale or resource change still invalidates and
recomposes `HomeScreen`, rebuilding `homeText` with the new strings. **No stale text is possible.**
This is a pure hoist from one composable scope to its immediate parent — the read scope moves up one
level but is *not* removed from composition.

### 2.2 P0-2 — Stabilise `isHomeItemEnabled`

**File:** `androidApp/src/main/kotlin/com/metrolist/android/ui/screens/HomeScreen.kt`
**Location:** `:162–168`

**Before:**
```kotlin
val isOffline = !networkState.connected
val isHomeItemEnabled: (YTItem) -> Boolean = { item ->
    !isOffline || item.isAvailableOffline(cachedSongIds)
}
```

**After:**
```kotlin
val isOffline = !networkState.connected
// Keyed on exactly the two inputs the predicate reads so the instance is stable across
// unrelated recompositions (letting children skip) without ever capturing stale state.
val isHomeItemEnabled: (YTItem) -> Boolean =
    remember(isOffline, cachedSongIds) {
        { item -> !isOffline || item.isAvailableOffline(cachedSongIds) }
    }
```

**Technical reason.** The literal previously produced a **new lambda instance on every
recomposition**. A fresh non-stable object passed down the tree defeats Compose's skipping for every
child that receives it. It flows into `HomeContent` → `renderHomeShelves` → `SpeedDialGrid`/
`GridShelfItem`/`CarouselItem` as `isItemEnabled`.

**Reactivity safety (the critical part).** The `remember` keys are *exactly* the two values the
predicate body reads — `isOffline` and `cachedSongIds` — so the lambda is recreated the instant
either input that could change the answer changes. Nothing else can alter the outcome, so there is no
stale-state window.

Additionally `cachedSongIds` comes from a `MutableStateFlow`-backed Room flow with
`.map { it.toSet() }` + `.distinctUntilChanged()` (`:155–161`); a `Set<String>` compares by
structural equality, so a re-emitted but equal set does not even invalidate. This makes the stable
instance effective in practice rather than only in theory.

**Behaviour equivalence:** identical predicate, identical inputs, identical outputs. Only object
identity and allocation frequency change.

#### 2.2b — `SpeedDialGrid`: make the filter skippable

**File:** `shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/SpeedDialGrid.kt`
**Location:** `:152–155`

**Before:**
```kotlin
val haptics = rememberMetrolistHaptics()
val enabledItems = items.filter(isItemEnabled)
```

**After:**
```kotlin
val haptics = rememberMetrolistHaptics()
// Recomputed only when the list or the enable predicate actually changes; with a stable
// predicate (see HomeScreen) this avoids re-filtering the whole list per recomposition.
val enabledItems = remember(items, isItemEnabled) { items.filter(isItemEnabled) }
```

**Technical reason.** `items.filter(isItemEnabled)` allocated a full new `List<YTItem>` on every
composition of the speed dial. Keyed on `items` and `isItemEnabled`.

**Safety:** `enabledItems` is consumed only by `enabledItems.isNotEmpty()` (`:154–155`) for the
surprise-tile decision. Both possible inputs to that result are `remember` keys, so the boolean can
never be stale. This became effective only because P0-2 made `isItemEnabled` stable — the two changes
are complementary.

### 2.3 P0-4 — Hoist the `focusOutline` contrast-ratio computation

**File:** `shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/FocusOutline.kt`
**Location:** `:69–79`

**Before:**
```kotlin
val colors = MaterialTheme.colorScheme
val contrastColor =
    if (contrastRatio(color, colors.primary) > contrastRatio(color, colors.onPrimary)) {
        colors.primary
    } else {
        colors.onPrimary
    }
```

**After:**
```kotlin
val colors = MaterialTheme.colorScheme
// contrastRatio() converts both colours to luminance; keying the remember on the two inputs
// keeps the result identical while avoiding the pair of conversions per tile per recomposition.
// Keyed (not constant) so animated/artwork-derived palettes on other targets still update.
val contrastColor =
    remember(color, colors.primary, colors.onPrimary) {
        if (contrastRatio(color, colors.primary) > contrastRatio(color, colors.onPrimary)) {
            colors.primary
        } else {
            colors.onPrimary
        }
    }
```

**Technical reason.** `focusOutline` is applied per grid cell (`YTItemCards.kt:505`) and per list row
(`:784`), so on Home's shelves this ran twice per visible tile per recomposition.
`contrastRatio` (`ColorSchemeLegibility.kt:46–53`) calls `Color.luminance()` twice — a linearised
per-channel conversion each time — so each call site paid **4 luminance conversions** per
recomposition. Now 0 on subsequent recompositions with unchanged colours.

**Why the `remember` is keyed, not constant.** `focusOutline` has **20 call sites** across shared
code, including Desktop, iOS, and the non-Aeris Android theme, where `colorScheme.primary`/
`onPrimary` **can animate** (the existing comment at `FocusOutline.kt:48` — "Retain focus
interactions while artwork theme colors animate" — documents that this is real upstream). A
`remember {}` with no keys, or a top-level constant, would have frozen the contrast colour and
broken those targets. The three keys are `color` (the explicit parameter), `colors.primary` and
`colors.onPrimary` — every value the expression reads. `Color` is a `@Immutable` value class, so it
compares correctly as a `remember` key.

**Keyboard/TV behaviour preserved.** The draw is still gated on
`inputModeManager.inputMode == InputMode.Keyboard` (`:81`, unchanged). `TvFocus.kt:60` passes an
explicit `color`, which is a `remember` key, so the TV focus ring still recolours correctly. Nothing
about focus interaction, accessibility semantics or visuals was removed — only the redundant
recomputation of an unchanged, deterministic value.

**Aeris-specific note.** `AerisTheme.kt:74` does `remember { aerisColorScheme() }`, i.e. the Aeris
palette is a constant allocated once, so on the Aeris Android path the `remember` hits every time
after the first composition. On other targets the keys keep it correct.

### 2.4 P0-3 (partial) — Stabilise `HomeContent`'s `contentPadding` and `modifier`

**File:** `androidApp/src/main/kotlin/com/metrolist/android/ui/screens/HomeScreen.kt`
**Location:** new `:217–234`; consumed at `:299–300`

**Before (inside the `HomeContent(` argument list):**
```kotlin
contentPadding =
    PaddingValues(
        top = topPadding,
        bottom = miniPlayerInset + 16.dp,
    ),
modifier =
    Modifier
        .fillMaxSize()
        .onGloballyPositioned {
            startupPresentation?.homeLaidOut = true
        }.focusGroup()
        .focusRestorer(),
```

**After (hoisted above `homeContent`, passed by reference):**
```kotlin
// Stable arguments for HomeContent: a fresh PaddingValues/Modifier on every recomposition
// prevents it from skipping when unrelated state changes.
val contentPadding =
    remember(topPadding, miniPlayerInset) {
        PaddingValues(
            top = topPadding,
            bottom = miniPlayerInset + 16.dp,
        )
    }
val contentModifier =
    remember(startupPresentation) {
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                startupPresentation?.homeLaidOut = true
            }.focusGroup()
            .focusRestorer()
    }
```
```kotlin
contentPadding = contentPadding,
modifier = contentModifier,
```

**Technical reason.** `PaddingValues(...)` and the `Modifier` chain are freshly allocated objects on
every `HomeScreen` recomposition. Because both are `HomeContent` parameters, a new instance each time
guarantees `HomeContent` can never skip — the exact mechanism the audit flagged for `contentPadding`.

**Safety:** `contentPadding` keys are its only two inputs (`topPadding`, `miniPlayerInset`).
`contentModifier` is keyed on `startupPresentation`; its `onGloballyPositioned` callback reads
`startupPresentation.homeLaidOut`, a plain `Boolean` field (`StartupPresentation.kt:12–13`), not a
`MutableState`, so capturing it once is correct and cannot capture stale *state*.

**Not `remember`ed:** `header` lambda — see §3.3.

---

## 3. What was deliberately NOT changed

### 3.1 `animateItem` (audit H-2 / P1-1)
Untouched. It is a **visible design animation**; the Phase 2.12 rules require proof before removal and
no trace exists. Not implemented.

### 3.2 `HomeShelfTransition.contentKey` / `AnimatedContent` (audit H-3 / P1-2)
Untouched — P1.

### 3.3 P0-3 remainder — narrower `uiState` reads
**Deliberately not completed, and I will not claim it was.** Rationale:

The audit's P0-3 proposed passing narrow slices of `uiState` into `HomeContent` instead of the whole
object. That requires changing **`HomeContent`'s public signature in `shared/commonMain`**, which:

1. is shared by Desktop/iOS (a hard constraint says no unproven shared changes);
2. touches the data contract between the Android presentation layer and the shared UI;
3. was rated **medium risk** by the audit itself.

A correct implementation is a multi-file refactor of a 1,180-line composable used by multiple
targets, and it cannot be validated as behaviour-preserving without the runtime measurement this
phase does not have. Doing it half-way would risk exactly the stale-UI failure the brief forbids.

The subset that *is* safe and in-bounds was implemented (§2.4): eliminating the two
guaranteed-fresh parameters that independently defeat skipping. The `header` lambda was also left
alone because it genuinely reads `uiState.chips`, `selectedChip`, `error` and
`showLoadingPlaceholder`; stabilising it without a state-holder refactor would risk stale header
content.

**Consequence, stated plainly:** the dominant cost the audit identified — `HomeShelfCache.build`
deep-comparing ~9 large lists on every `uiState` change — **is still present**. Home is improved but
not fixed. §8 lists the next step.

### 3.4 P2 items touched by adjacency
`topPadding` itself (`tabContentTopPadding()`) is still recomputed per composition. Only the
`PaddingValues` wrapper was memoised, which is P0-3 work, **not** the audit's P2-1 (memoising
`topPadding` itself).

---

## 4. Files changed

| File | Change | Modified lines (git) |
|---|---|---|
| `androidApp/.../ui/screens/HomeScreen.kt` | P0-1 hoist, P0-2 remember, P0-3 partial (stable `contentPadding`/`modifier`) | 54 (`+++--`) |
| `shared/.../ui/components/SpeedDialGrid.kt` | P0-2b `remember` the filtered list | 4 |
| `shared/.../ui/components/FocusOutline.kt` | P0-4 `remember` the contrast pair | 13 |

Whole-tree `git diff --stat` (includes the three files from earlier phases, `MetrolistApp.kt`,
`Navigation.kt`, `Screen.kt`): **6 files changed, 263 insertions(+), 101 deletions(-)**.
Net new code from this phase is ~30 lines; the rest of the `HomeScreen.kt` count is the moved
`contentPadding`/`modifier` block (deleted in place, re-added above).

No file created, deleted or moved. No new dependency. No Gradle change.

> **Note on `git status`:** `HomeScreen.kt`, `FocusOutline.kt` and `SpeedDialGrid.kt` already appeared
> as modified *before* any edit in this phase. That was verified to be a **line-ending artifact only**
> — all three were content-identical to `HEAD` (LF on disk, CRLF in index), with empty `git diff`
> output. This was checked *before* editing so the baseline was known-good.

---

## 5. Validation results

Executed sequentially, never in parallel (RAM constraint), with
`-Dorg.gradle.jvmargs="-Xmx3g -XX:MaxMetaspaceSize=768m" --max-workers=2` and
`JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot`.

| # | Gate | Command | Result |
|---|---|---|---|
| 1 | Lint (Android) | `:androidApp:ktlintCheck --rerun-tasks` | **BUILD SUCCESSFUL** — 15 tasks *executed* (forced, not `UP-TO-DATE`) |
| 1b | Lint (shared/commonMain) | `:shared:ktlintCommonMainSourceSetCheck --rerun-tasks` | **BUILD SUCCESSFUL** — 11 tasks *executed* |
| 2 | Compile | `:androidApp:compileDebugKotlin` | **BUILD SUCCESSFUL** |
| 3 | Assemble | `:androidApp:assembleDebug` | **BUILD SUCCESSFUL** |
| 4 | Unit test (Home shelf path) | `:shared:desktopTest --tests "*HomeShelfBuilderTest"` | **BUILD SUCCESSFUL** — `:shared:desktopTest` executed; **19 tests, 0 failures, 0 errors, 0 skipped** (0.712 s) |

Logs: `.verify/ktlint_2_12_1.log`, `.verify/ktlint_shared_2_12_1.log`, `.verify/compile_2_12_1.log`,
`.verify/assemble_2_12_1.log`, `.verify/test_homeshelf_2_12_1.log`.

### 5.1 Notes on the lint gate

- `:androidApp:ktlintCheck` alone does **not** cover my two `shared/` edits, so
  `:shared:ktlintCommonMainSourceSetCheck` was run additionally. Both files are in `commonMain`.
- The first attempt at the shared lint used `:shared:ktlintMainSourceSetCheck`, which **failed with
  "Ambiguous matches"** — a *task-name* error on my part (KMP exposes per-source-set lint tasks), not
  a code error. Re-run with the correct task name and it passed.

### 5.2 Unit test

`HomeShelfBuilderTest` (456 lines, `shared/src/commonTest/.../HomeShelfBuilderTest.kt`) is the only
test covering the Home shelf-build path that these changes feed.

Result: **BUILD SUCCESSFUL in 12m 2s**; `:shared:desktopTest` executed.
From `shared/build/test-results/desktopTest/TEST-com.metrolist.shared.ui.screens.HomeShelfBuilderTest.xml`
(written 2026-11-17 09:19): **tests=19, failures=0, errors=0, skipped=0, time=0.712 s**.

No test requires cache cleaning; no cache was cleaned. The two
"Unnecessary non-null assertion" / "Unnecessary safe call" warnings emitted while compiling test
sources are in `LyricsEditorTest.kt`, `ListenTogetherManagerLifecycleTest.kt` and
`MdnsDiscoverySession.kt` — **pre-existing and unrelated** to this phase.

### 5.3 Compile warnings

Two warnings appeared during `compileDebugKotlin`, both **pre-existing and in unrelated files**:
- `DesktopHorizontalScrollControls.kt:88:31` — suppression of error `INVISIBLE_REFERENCE`.
- `AiTranslationSetup.kt:213:37` — unused expression.

Neither is caused by this phase; no new warning was introduced.

### 5.4 Device verification

- APK installed: `adb install -r` → `Success`; package `com.metrolist.music.debug`.
- Launch: `am start` → process alive, **crash buffer empty**, **no `FATAL EXCEPTION`**.
- Screenshot captured *after* waking the device and confirming
  `mCurrentFocus=...com.metrolist.music.debug/com.metrolist.android.MainActivity`, and visually
  confirmed: Speed dial grid with surprise tile, "Pilihan cepat" list, mini player ("Tak Dianggap —
  Lyodra"), 4 Aeris tabs (Beranda/Cari/Koleksi/Profil), correct Aeris dark canvas and typography.
  **No visual regression** from the `contentPadding`/`contentModifier` refactor.

> An earlier screenshot in this phase captured the **lock screen**, not the app: the device was
> `Dozing` with `isKeyguardShowing=true`, so `am start` delivered to a process behind the keyguard.
> That image was discarded; the capture above is the valid one. Recorded so the mistake is not
> mistaken for app state.

**What device verification does NOT prove:** it does not prove improved scrolling. It only proves the
build runs and renders identically. See §8.

---

## 6. APK size

| | Bytes | MB | Built |
|---|---|---|---|
| Before (Phase 2.12 baseline) | 48,631,409 | 46.38 | 2026-11-17 04:06 |
| After (Phase 2.12.1) | 50,974,145 | 48.61 | 2026-11-17 09:06 |
| Delta | **+2,342,736** | **+2.23** | — |

**The +2.23 MB is not code volume.** This phase added ~30 lines net. Investigation showed the APK now
contains **36 `classes*.dex` files** and a new dex file appeared at the top level of the dex split:
the debug build's method count crossed a per-dex boundary and D8 re-partitioned the output. Debug
builds are not minified, so dex partitioning is not stable build-to-build and a single added method
can shift megabytes between dex files.

Verification of the cause:
- `classes.dex` entries in the APK: 36; total dex bytes 110,720,620.
- The largest entries are `classes.dex` 18.5 MB, `classes34.dex` 14.4 MB, `classes32.dex` 13.1 MB —
  i.e. the payload is the same code, re-partitioned.

This is a **debug-build packaging artifact, not a release-size regression**, and it has no runtime
effect. A release build (R8 + resource shrinking) would not exhibit it. Flagged rather than omitted
because the number moved by more than the change justifies.

---

## 7. Remaining risks

| # | Risk | Severity | Mitigation / status |
|---|---|---|---|
| R-1 | P0-3 dominant cost (`HomeShelfCache.build` deep `==` over ~9 large lists per `uiState` change) is **still present** | **High (unaddressed)** | Not fixable without touching shared `HomeShelfCache` guard semantics or `HomeContent`'s signature. Needs a trace first (§8). |
| R-2 | `isHomeItemEnabled` becomes stale if `isAvailableOffline` ever reads state *beyond* its `Set` argument | Low | Verified signature: `YTItem.isAvailableOffline(cachedSongIds: Set<String>)` — pure function of its argument plus the item. |
| R-3 | `SpeedDialGrid.enabledItems` `remember` misses an input if `filter` semantics change later | Low | Keys are `items` + `isItemEnabled`; result used only for `isNotEmpty()`. A future change to how entries are filtered must revisit this. |
| R-4 | `FocusOutline` `remember` freezes contrast colour on a target where palette mutates *without* changing the two colour objects | Very low | `Color` is immutable; any colour change produces a new value and breaks the `remember`. |
| R-5 | `homeText` hoist changes read scope from lambda to body — a future edit that makes `homeContentText()` read non-resource state could make it less responsive | Very low | Currently pure `stringResource`; documented in code comment. |
| R-6 | P0-3 partial leaves `header` lambda unstabilised | Medium | Intentional; header genuinely depends on `uiState`. Needs a state-holder refactor, not a `remember`. |
| R-7 | No measured proof any change helped | **High (epistemic)** | §8. |

---

## 8. What is still unproven, and how to prove it

**This phase cannot claim a performance win.** It reduced provable redundant work per recomposition;
it did **not** measure frame times. Specifically unproven:

1. Whether Home still janks after these changes.
2. Whether the removed work was ever on a dropped-frame path.
3. Whether R-1 (the deep-compare / rebuild) is the dominant cause.

**Required next measurements (audit §8.3, unchanged):**

```bash
# baseline, no repo change, no cache cleaning
adb shell dumpsys gfxinfo com.metrolist.music.debug reset
# open Home, perform ~6 identical upward flings (~10 s), let settle
adb shell dumpsys gfxinfo com.metrolist.music.debug
```
Read `Total frames rendered`, `Janky frames`, `90th/95th/99th percentile`. Repeat for Search.

Then a Perfetto trace (`android.surfaceflinger.frametimeline` + Compose categories) to see whether
`HomeShelfCache.build` / `HomeShelfBuilderKt.build` appears inside actual janky frames.

**Tooling verdict (unchanged from the audit):** `dumpsys gfxinfo` first — cheapest ground truth.
**Perfetto is required** to correlate Compose slices against dropped frames. Android Studio Profiler
alone is insufficient for that correlation.

**To attribute this phase's changes specifically:** compare `gfxinfo` for the previous APK vs this one
under an identical fling protocol. That comparison has **not** been done.

---

## 9. Repository verification

| Check | Value |
|---|---|
| HEAD before (start of Phase 2.12.1) | `bc6c185094e921e54c21e970fa01b964e3c1eb0b` |
| HEAD after | `bc6c185094e921e54c21e970fa01b964e3c1eb0b` (unchanged) |
| Branch | `main` |
| Commits ahead of `origin/main` | 0 |
| Stash entries | 0 |
| Commit / push / stash / reset / clean performed | **None** |
| Files deleted or moved | **None** |
| Caches cleaned | **None** |
| `docs/AERIS_PERFORMANCE_AUDIT.md` | intact |
| Prior phase reports (`2_10`, `2_11`) | intact |
| `docs/stitch-handoff/`, `docs/licenses/`, `docs/METROLIST_SOURCE_AUDIT.md` | intact |
| `.verify/` | intact, extended with this phase's logs + screenshot |
| `git status --short` | 6 modified (3 pre-existing from Phase 2.7–2.11 + 3 touched here), 9 untracked as before |
| `git diff --name-only` | `MetrolistApp.kt`, `Navigation.kt`, `Screen.kt`, `HomeScreen.kt`, `SpeedDialGrid.kt`, `FocusOutline.kt` |

---

## 10. Recommendations for the next step

Ordered, all requiring approval first:

1. **Measure before optimising further.** Run §8 `dumpsys gfxinfo` on this build for Home and Search.
   Without a number, any further change is guesswork, and R-1 is the largest remaining suspect.
2. **Then, and only then, decide on R-1** (`HomeShelfCache.build` deep compare). A trace showing
   `HomeShelfBuilderKt.build` inside janky frames justifies a targeted fix; absent that, leave it.
3. **P0-3 completion** (narrow `uiState` slices into `HomeContent`) is a genuine refactor and should
   be scoped as its own phase with a before/after measurement, not folded into a P0 batch.
4. **P1 items remain untouched by design** — `animateItem`, `HomeShelfTransition.contentKey`, Search
   lazy layout, placeholder animation — and must not be changed without trace evidence.

**Stopping here.** No P1 or P2 work will begin without explicit approval.
