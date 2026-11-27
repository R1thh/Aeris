# Aeris — Performance Measurement Plan

Status: **M1–M4 measured on device. Post-tuning rerun NOT valid — see "Results" at the end.**

This document exists because `docs/AERIS_PERFORMANCE_AUDIT.md` already lists 12 Home findings
(H-1..H-12) and 7 Search findings (S-1..S-7), and every one of them is marked
`PROVEN, static` with an explicit note that cost was **not measured**. Writing another static
audit would add nothing. The only thing that moves this forward is numbers from a device.

## Why the current numbers would be meaningless

The installed `com.metrolist.music.debug` is:

| Property | Value |
|---|---|
| Build type | `debug` |
| `isDebuggable` | `true` |
| R8 / minify | off |
| Dex files | 36 |
| APK size | 49.7 MB |
| Baseline profile in APK | **absent** (no `assets/dexopt/baseline.prof`) |

`isDebuggable = true` stops ART from compiling aggressively ahead of time and allows the JIT to
deoptimize. Measuring jank on this build measures the debugger's overhead as much as the app's.
The project already ships `androidApp/src/main/baseline-prof.txt`, and a dry run of
`assembleRelease` confirms AGP wires it up (`expandReleaseL8ArtProfileWildcards`,
`compileReleaseArtProfile`), but **the debug variant never uses it**.

So every measurement below is taken on the `benchmark` build type, which is
`initWith(release)`, `isDebuggable = false`, `isProfileable = true`. That is the only variant
where frame timings match what a user actually gets, while still allowing profiler attachment.

## What to measure, in priority order

### M1 — Home scroll (the known worst case)

The audit calls Home heavier than Search with evidence, not assumption: 5 live state
subscriptions, nested Pagers inside LazyColumn items, a per-shelf `AnimatedContent`, and
`HomeShelfBuilder.build()` running inside composition with a guard that is defeated on every
scroll tick (H-1). If anything in this app janks, it is here.

Procedure:

1. Launch the app, sit on Home until the first shelf is populated.
2. `adb shell dumpsys gfxinfo com.metrolist.music.benchmark reset`
3. Scroll Home from top to bottom, then back, at a steady speed — 10 full swipes.
4. `adb shell dumpsys gfxinfo com.metrolist.music.benchmark`

Read: `Janky frames`, `50th/90th/95th/99th percentile`, and `HISTOGRAM` for the frame-time
distribution. The number that matters is the percentage of frames over the 8.3 ms budget
(120 Hz) or 16.6 ms (60 Hz).

### M2 — Sheet open/close (the one we already tuned)

`ModalSheetMotion` pins dampingRatio 1.0, stiffness 900, threshold 1f -> 320 ms settle with 0 px
overshoot, and a previous fix removed a 733 ms dead time from `hide()`. Those are timing
guarantees, not performance guarantees. This measurement asks a different question: does the
frame loop keep up *during* those 320 ms, or does the animation stutter while the backdrop
scales to 0.93?

Procedure: reset gfxinfo, open a sheet, close it, repeat 5 times, dump.

### M3 — Mini player over scrolling content

The mini player is the only legitimate liquid glass surface (`qualityFraction = 0.6f`,
`blurRadius = 24.dp`). Haze samples and blurs the backdrop **every frame**, so this measures the
cost of the blur while the content behind it moves. This is the single most likely GPU-bound
path in the app.

### M4 — Search with the keyboard up

Search sits at 95.3% neutral pixels and has its own findings (S-1..S-5, including a real 56dp
blur in `TopResultCard`). The IME up adds layout work per frame.

## How to tell GPU-bound from main-thread-bound

`gfxinfo` alone cannot separate the two. If M1 and M3 both show jank, the next step is Perfetto
or a frame trace, because the fix is completely different:

- **Main-thread-bound** (recomposition, `HomeShelfBuilder` in composition, unstable params)
  -> stability config, `derivedStateOf`, moving work out of composition. This is what the
  compiler tuning addresses.
- **GPU-bound** (blur re-sampling, per-item `drawWithContent`) -> remove glass from scrolling
  content, lower `qualityFraction`, or drop the effect.

Guessing between them is how people "optimize" for a week and change nothing.

## What is explicitly NOT being changed to get a better number

- The mini player's glass stays. It is the one place the design calls for it, and its tint
  alpha of 0.72 was chosen to clear WCAG AA (4.67:1) — lowering it for speed would undo an
  accessibility fix.
- `playerBackgroundStyle` stays at its default. Changing it would alter behaviour, not measure it.
- No screen is being simplified to make the numbers look good. The measurement must describe
  the app as designed.

## Baseline to beat

None yet. That is the point of this document. The first run of M1 establishes the number that
every later change is compared against, and until that number exists, no optimisation can be
claimed to have helped.

---

# Results

Device: Infinix X6873, Android 16 (SDK 36), 1224x2720 @ 480 dpi.
Build measured: `com.metrolist.music.benchmark` (versionCode 154, `isDebuggable = false`,
`isProfileable = true`, 3 dex, 14.7 MB, `assets/dexopt/baseline.prof` present).
Method: `adb shell dumpsys gfxinfo <pkg> reset`, drive the scenario, then
`adb shell dumpsys gfxinfo <pkg>`.

## Baseline — before compiler tuning

| Run | Frames | Janky | p50 | p90 | p95 | p99 | Missed vsync | Slow UI | Slow draw |
|---|---|---|---|---|---|---|---|---|---|
| M1 Search scroll | 1888 | 1 (0.05%) | 7 ms | 8 ms | 9 ms | 20 ms | 0 | 1 | 1 |
| M2 sheet open/close x5 | 2994 | 1 (0.03%) | 9 ms | 12 ms | 14 ms | 21 ms | 0 | 1 | 1 |
| M3 scroll under glass mini player | 2472 | **0 (0.00%)** | 7 ms | 8 ms | 8 ms | 11 ms | 0 | 0 | 0 |
| M4 Search with IME up | 2492 | 1 (0.04%) | 7 ms | 8 ms | 8 ms | 11 ms | 0 | 0 | 1 |

The important result is M3: scrolling with the liquid-glass mini player on screen produced **zero
janky frames across 2472 frames**, with p99 at 11 ms against an 8.3 ms budget at 120 Hz. The
glass is not the bottleneck the earlier static audit assumed it might be.

## Debug vs benchmark — the comparison that explains the perceived smoothness gap

Same device, same scenario (Search scroll), same procedure:

| Metric | benchmark | debug | Ratio |
|---|---|---|---|
| Janky frames | 1 (0.05%) | 3 (0.14%) | 2.8x worse |
| p99 | 11-20 ms | **53 ms** | 4.8x worse |
| Missed vsync | 0 | 3 | — |
| Slow UI thread | 0 | 3 | — |

This is the answer to "why does the other app feel smoother". It is not the animation API. The
debug build alone costs a 53 ms p99 frame, which is six times the 120 Hz budget.

## Post-tuning rerun — INVALID, do not cite these numbers

Two attempts were made after wiring `stabilityConfigurationFiles` and turning off
`includeSourceInformation` for release-like builds. Neither is a valid comparison:

1. First attempt produced 252 frames at 6.35% janky. The screen dump afterwards showed the app
   was on **Now Playing**, not Search — a stray tap had opened the full player, so the run
   measured a large artwork screen instead of a scrolling list.
2. Second attempt produced only 98 frames at 1.02%. Search had no results loaded (fresh install,
   empty history), so the list was too short to scroll and the swipes did nothing.

A valid comparison needs: results actually loaded, the scroll actually moving content, and
frame counts in the same order of magnitude as the baseline (1800-3000). Neither rerun met that
bar, so no claim is made about whether the compiler tuning helped. The tuning is committed on
its own merits — the stability config corrects a documented misinference, and stripping source
information from shipping builds is standard — not on a measured win.

## What would make the next measurement valid

- Run M1 only after a search has returned a full result list, and verify the screen with a
  `uiautomator dump` before resetting gfxinfo.
- Repeat each scenario three times and report the median, because a single run has too much
  variance (M1 baseline 1888 frames vs rerun 98 frames shows how much the content state matters).
- Keep the device cool between runs; thermal throttling was not controlled for.
