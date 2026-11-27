# Aeris — Phase 2.12: Scroll Performance Audit (Home & Search)

Status: **read-only audit complete. No source file was created, modified, deleted or moved.**
HEAD before and after: `bc6c185094e921e54c21e970fa01b964e3c1eb0b` (unchanged)
Device under test: Infinix X6873 (`143352555V108326`), Android 16, 1224×2720 @ 480 dpi

> **No FPS number and no frame time is claimed anywhere in this document.**
> Nothing in this report was measured at runtime. Every statement below is either read directly
> from source code (marked **PROVEN (static)**) or explicitly flagged as an unverified hypothesis
> (**CANDIDATE**, **NOT PROVEN**). The user reported "Home patah-patah cukup terasa, Search lebih
> ringan" on a physical device; that symptom is real but was not quantified, and this audit does
> not attempt to quantify it.

---

## 0. Method and limits

### 0.1 What a static audit can and cannot prove

| Question | Can a static audit answer it? |
|---|---|
| Which code runs per frame while scrolling? | **Yes** — by reading the lazy-layout item builders and the modifier chains applied per item. |
| Whether a given cost is *large enough* to drop a frame on this device | **No.** That requires per-frame measurement. |
| Whether `animateItem` on N items exceeds a frame budget | **No** — count is knowable, cost is not. |
| Whether Coil is decoding on the main thread on this device | **No** — needs a trace (`Choreographer`, `ImageDecoder`, `BitmapFactory` slices). |
| Whether the difference Home-vs-Search is caused by structure or by content volume | **Partly** — structure is proven; the *weight* of each structural difference is not. |

So this report can name **exact causes with exact locations**, but it cannot rank them by measured
milliseconds. The P0/P1/P2 ordering below is therefore derived from *structural* reasoning
(how many times per frame the work runs) plus *known* Compose cost characteristics — not from
measured frame times. This is stated again in §7.

### 0.2 The known-good baseline

`MetrolistApp.kt:2494–2525` builds the Home nav entry; `MetrolistApp.kt:2596–2601` builds the
Search nav entry. Both are inside `entryProvider<NavKey> { … }`, so both screens are nav entries and
both are recomposed by the same navigation machinery. This matters: **Home and Search are not
differentiated by the navigation layer.** Any difference in scroll smoothness must come from what
each screen composes.

---

## 1. Home — call graph, route to leaf

```
entry<Screen.Home>                                   MetrolistApp.kt:2503
└─ HomeScreen(...)                                   androidApp/.../screens/HomeScreen.kt:126
   ├─ collectAsStateWithLifecycle(uiState)           HomeScreen.kt:146
   ├─ SideEffect { homeCacheReady = ... }            HomeScreen.kt:148   (plain Boolean, not state)
   ├─ collectAsStateWithLifecycle(currentSong)       HomeScreen.kt:150
   ├─ collectAsStateWithLifecycle(isPlaying)         HomeScreen.kt:151
   ├─ collectAsStateWithLifecycle(networkState)      HomeScreen.kt:154
   ├─ database.dao().cachedAudioIds() -> Set<String> HomeScreen.kt:155-161
   ├─ rememberLazyListState()                        HomeScreen.kt:167
   ├─ PullToRefreshBox / RefreshIndicator            HomeScreen.kt:353-373
   └─ HomeContent(...)                              shared/.../ui/screens/HomeContent.kt:186
      └─ BoxWithConstraints                          HomeContent.kt:222
         ├─ effectiveShelves =
         │    (shelfCache ?: localShelfCache).build(uiState, text, maxWidth)   ← HomeContent.kt:224-225
         │    └─ HomeShelfCache.build -> HomeShelfBuilder.build               ← HomeShelfBuilder.kt:451
         └─ DragScrollableColumn (= LazyColumn)      HomeContent.kt:227
            └─ renderHomeShelves(...)                HomeContent.kt:387
               every shelf -> item(...) { .animateItem(...) { DefaultHomeShelf } }
               DefaultHomeShelf                      HomeContent.kt:544
               ├─ HomeShelfHeader -> SectionTitle     HomeComponents.kt:72
               ├─ HomeCarouselShelf -> HorizontalMultiBrowseCarousel   HomeContent.kt:732
               │    └─ CarouselItem -> YTGridItem     YTItemCards.kt:452
               ├─ HomeGridShelf -> HomeGallery -> HorizontalPager      HomeContent.kt:829 / 1004
               ├─ HomeSpeedDialShelf -> SpeedDialGrid -> HorizontalPager  SpeedDialGrid.kt:132
               ├─ HomeMoodsShelf -> HomeGallery -> HorizontalPager
               └─ HomeListShelf -> HomeListItem -> YTListItem          YTItemCards.kt:752
```

Search, for contrast:

```
entry<Screen.Search>                                 MetrolistApp.kt:2597
└─ SearchScreen(...)                                 androidApp/.../screens/SearchScreen.kt:166
   └─ shared SearchContent(...)                      shared/.../ui/screens/SearchContent.kt:224
      └─ AnimatedContent(SUGGESTIONS/IDLE/RESULTS)   SearchContent.kt:262
         └─ SearchResultsList -> DragScrollableColumn (LazyColumn)     SearchContent.kt:1001
            ├─ item("search_filter_chips") -> ChipShelf
            ├─ itemsIndexed(filteredItems) .. (only when a filter is active)  SearchContent.kt:1080
            └─ summaries.forEachIndexed { item("section_…") { SearchResultGroup } }   SearchContent.kt:1136
               SearchResultGroup -> Column { items.forEach { SearchResultItem } }     SearchContent.kt:1870
```

**Immediate structural difference (PROVEN, static):** Home's outer `LazyColumn` holds *one item per
shelf*, and each shelf is a full horizontally-scrolling container (a Pager-backed carousel or a
Pager-backed grid). Search's outer `LazyColumn` holds *one item per result section*, and each
section is a plain vertical `Column` of list rows. Home's outer list items are therefore far more
expensive to compose and lay out individually.

---

## 2. Home — findings

### H-1 — `HomeShelfBuilder.build()` runs inside composition, and the guard is defeated on every scroll tick *(PROVEN, static)*

`HomeContent.kt:224–225`:

```kotlin
val effectiveShelves =
    shelves ?: (shelfCache ?: localShelfCache).build(uiState, text, maxWidth)
```

This is a direct, non-`remember`ed call in the composable body. The cache guard is
`HomeShelfCache.build` (`HomeShelfBuilder.kt:433–457`), which compares `state`, `text` and
`Settings.shared.homeSectionVisibility`:

```kotlin
val content = state.copy(isLoading = false, isRefreshing = false, isRevalidating = false, …)
if (this.state != content || this.text != text || this.visibility != visibility) {
    shelves = HomeShelfBuilder.build(content, text, pageWidth)
    …
}
```

Two independent reasons this guard cannot protect a scroll frame:

1. **`text` is a fresh object every composition.** `HomeScreen.kt:231` calls `homeContentText()`
   *inside* the `homeContent` composable lambda:
   ```kotlin
   val homeContent: @Composable () -> Unit = {
       val sharedText = homeContentText()
       HomeContent(… text = sharedText …)
   ```
   `homeContentText()` (`ScreenContentText.kt:134–154`) constructs a brand-new `HomeContentText`
   data class on every invocation. `HomeContentText` is a `data class` of 17 `String`s, so `==`
   compares all 17 fields — but that comparison only ever *succeeds*, meaning the cache does not
   rebuild. However:
2. **`uiState` changes on every scroll-driven pagination tick.** `HomeScreen.kt:146` collects
   `viewModel.shared.uiState`; `HomeViewModel` updates it during pagination (`loadMoreSections`,
   `loadNextChipFeed`, `loadMoreSection` — `HomeViewModel.kt:803–930`), and `HomeScreen`'s own
   `isRefreshing`/`showFloatingActions` (`HomeScreen.kt:182, 185`) mutate state that is read by the
   same composable that calls `homeContent()`. Each `uiState` change produces a new `HomeUiState`
   whose `==` fails against the cached copy, so `HomeShelfBuilder.build` runs again.

`HomeShelfBuilder.build` is *not* cheap. Per call it:

- iterates every `state.sections` entry twice (`sourceFor` at `:32–49` and the sort at `:381–394`),
  and `sourceFor` itself does `section.items.containsAll(shelf.items)` (`:37`) — an O(n·m) list scan
  **per shelf**, then falls back to building a `mutableSetOf` of every item id and scanning every
  section's items (`:39–43`);
- runs ~14 `distinctBy(::canonicalHomeItemId)` passes plus a `seenItemKeys` set accumulation across
  `speedDialItems`, `keepListening`, `quickPicks`, `forgottenFavorites`, `newReleases`, `trending`,
  `albumCharts`, every `similarRecommendations` entry, `communityPlaylist`, `recapPlaylists`,
  `podcasts`, every `sections` entry and every `chipFeeds` section (`:55–355`);
- allocates a `HomeShelf` data class per shelf and then `.map { … }`, `.sortedBy { … }`,
  `.filterRenderable(...)`, `.filter { … }`, plus a `flatMapIndexed` over `chipFeeds`
  (`:356–418`) — four more full list passes;
- calls `state.userPlaylists.mapTo(mutableSetOf())` **inside** the `chipFeeds` `mapIndexed`
  (`:405`), i.e. once per chip-feed section.

**Effect:** on a scroll frame where pagination fires, the main thread does this whole rebuild before
any item is drawn. On frames where pagination does not fire, the `==` check still runs (cheap), so
the cost is intermittent — which matches the reported "patah-patah" (stuttering, not uniformly slow)
character rather than a constant low frame rate.

**Evidence that this is Home-specific:** Search has no equivalent. `SearchViewModel` produces
`SearchUiState` and `SearchContent` consumes it directly (`SearchContent.kt:224–331`); there is no
derive/build pass in the Search composable body.

### H-2 — every Home shelf item is wrapped in `animateItem`, three of them on the hot path *(PROVEN, static; cost per item NOT measured)*

`HomeContent.kt` applies `Modifier.animateItem(...)` at four places:

| Line | Applied to |
|---|---|
| `:415–419` | the per-shelf chip header item |
| `:443–447` | the `SONG_LIST` shelf header item |
| `:473–477` | **every row of every `SONG_LIST` shelf** (inside `itemsIndexed`) |
| `:502–506` | **every shelf container item** |

Each call site constructs three motion specs inline:

```kotlin
.animateItem(
    fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
)
```

Search applies `animateItem` **zero** times (verified by count: `HomeContent.kt` = 4,
`SearchContent.kt` = 0).

`animateItem` installs a placement/fade animation node on each lazy item. That is deliberate and
visible design work — a shelf that changes content cross-fades and slides — and it must **not** be
removed without proof that it is the cause. What is proven is: Home pays this per-item animation
bookkeeping on every visible outer-list item, Search pays none. Whether the cost is material is a
**CANDIDATE** (see §7, requires a Compose trace).

### H-3 — `HomeShelfTransition` runs a speculative `AnimatedContent` per shelf keyed on the entire item list *(PROVEN, static; cost NOT measured)*

`HomeContent.kt:365–385`:

```kotlin
AnimatedContent(
    targetState = shelf,
    contentKey = { current -> current.items.map(YTItem::id) },
    …
) { current -> content(current) }
```

`contentKey` **allocates a `List<String>` of every item id** in the shelf, on every evaluation of the
content key. Combined with H-1 (shelf objects are rebuilt whenever `HomeShelfBuilder` re-runs), this
means: after each rebuild, if any item id changed, every affected shelf starts an `AnimatedContent`
transition with a fade + `scaleIn(initialScale = 0.96f)` + `SizeTransform(clip = false)`. A
`SizeTransform` with `clip = false` measures the *incoming and outgoing* content during the
animation — for a carousel or a 12-tile grid, that is double layout work while the transition runs.

Note also that `HomeGridShelf` (`:843–857`) can delegate to `HomeCarouselShelf`, meaning a
`SONG_GRID` shelf whose items include any `AlbumItem`/`PlaylistItem`/`ArtistItem` is silently
rendered as a *carousel* — a rendering-style decision made during composition, per recomposition.

### H-4 — Home holds 5 live state subscriptions that Search does not have *(PROVEN, static)*

`HomeScreen.kt:146–165`:

| Line | Subscription | Notes |
|---|---|---|
| `:146` | `viewModel.shared.uiState` | Large `HomeUiState` (39 fields, 20+ lists) — see H-5 |
| `:150` | `playerConnection.currentSong` | Fires on every track change / position-driven song identity change |
| `:151` | `playerConnection.isPlaying` | Fires on every play/pause |
| `:154` | `PlaybackNetworkStateStore.state` | Fires on connectivity change |
| `:155–161` | `database.dao().cachedAudioIds()` → `.map { it.toSet() }` | **A Room Flow, mapped to a `Set<String>`** |

`cachedAudioIds()` (`CacheDao.kt:315`) is `Flow<List<String>>`. The `map { it.toSet() }` at
`HomeScreen.kt:159` allocates a full `HashSet` of every cached audio id on the collecting dispatcher
each time the Room table notifies. That is off-main if Room's own flow runs on the query executor,
but the resulting `Set` then flows into `isHomeItemEnabled` (`HomeScreen.kt:163–165`), which is a
**plain lambda, not `remember`ed**:

```kotlin
val isHomeItemEnabled: (YTItem) -> Boolean = { item ->
    !isOffline || item.isAvailableOffline(cachedSongIds)
}
```

A new lambda instance per composition, passed down through `HomeContent` → `renderHomeShelves` →
`DefaultHomeShelf` → `SpeedDialGrid`/`GridShelfItem`/`CarouselItem` → `enabled = … isItemEnabled(item)`.
Because the lambda is a fresh, non-stable object every composition, it defeats skipping on every
child that takes it as a parameter — **including `SpeedDialGrid`, which is not `@Composable`-skipped
internally either** (it declares `enabledItems = items.filter(isItemEnabled)` at `SpeedDialGrid.kt:153`,
i.e. a full `filter` allocating a new list on every composition of the speed dial).

`SpeedDialGrid` additionally re-reads `Settings.shared.gridItemSize` (`:157`) and
`LocalRootContentActive` (`:159`) directly, both of which are observable-read during composition.

### H-5 — `uiState` is read as a whole at the top of the Home tree *(PROVEN, static)*

`HomeScreen.kt:146` destructures the entire `HomeUiState` into the `HomeScreen` composition scope.
Every read of any field (`uiState.isRefreshing` `:183`, `uiState.selectedChip` `:204`,
`uiState.showLoadingPlaceholder` `:306`, `uiState.chips` `:335`, `uiState.error` `:318`) invalidates
the whole `HomeScreen` body. Because `homeContent` is defined *inside* that body (`:230`), every
`uiState` field change re-creates the lambda, re-invokes `homeContentText()`, and re-runs
`HomeContent(...)` including the H-1 shelf build.

`HomeUiState` is a `data class` holding roughly 20 `List` fields plus `Chip`/`HomeSection` graphs
(`HomeViewModel.kt:1449–1487`). Its `==` is a deep structural comparison across all of them — which
is exactly what `HomeShelfCache.build` performs at `HomeShelfBuilder.kt:450` on **every
recomposition**, on the main thread.

### H-6 — per-item modifier chains in `YTGridItem` include a `drawWithContent` and a blur-adjacent path *(PROVEN, static; draw cost NOT measured)*

Each `YTGridItem` (`YTItemCards.kt:500–519`) applies, per item:

```kotlin
.alpha(if (itemEnabled) 1f else 0.38f)     // alpha layer
.clip(gridCellShape())
.focusOutline(gridCellShape())             // drawWithContent + onFocusChanged + contrastRatio()
.artworkMenuActions(onMenuClick, …)        // onPreviewKeyEvent + semantics customActions + pointerInput
.then(if (pageArtwork != null) Modifier.navigationPageSource(pageArtwork.token) else Modifier)
.combinedClickable(…)
.padding(inset).padding(contentPadding)
```

`focusOutline` (`FocusOutline.kt:63–85`) is itself a `@Composable` that, per item, computes
`contrastRatio(color, colors.primary)` and `contrastRatio(color, colors.onPrimary)` (`:70–75`) —
two colour-space conversions — and installs `onFocusChanged` + `drawWithContent`. All of that work
happens even though the `drawFocusOutline` call is gated behind `inputMode == Keyboard` (`:81`), a
condition that is **always false on a touch device**. So on the phone, every grid cell pays for a
focus ring it can never draw.

`alpha()` also forces a separate layer per item, which matters for GPU fill rate when many tiles are
on screen simultaneously.

`YTListItem` (`:776–797`) adds more per row: `animateCurrentSongColors(currentSong)`
(`CurrentSongRow.kt:28–46`) which runs `animateFloatAsState` + four `lerp()` calls **per row**, and
`rememberCurrentSongArtworkRotation(isCurrent, isPlaying)` (`ThumbnailOverlays.kt:156–165`) which
reads `rememberCoroutineScope().coroutineContext[MotionDurationScale]` — a coroutine-scope lookup
per row — plus a `graphicsLayer { rotationZ = … }` and a *second* nested `graphicsLayer` with the
negated rotation (`:812` and `:821`).

### H-7 — nested scroll containers: Home hosts a Pager inside a LazyColumn item, repeatedly *(PROVEN, static)*

| Shelf style | Inner container | Location |
|---|---|---|
| `CAROUSEL` / `ALBUM_CAROUSEL` / `SIMILAR_TO` | `HorizontalMultiBrowseCarousel` = `HorizontalPager` | `HomeContent.kt:749` |
| `SONG_GRID` (non-card) | `HorizontalPager` via `HomeGallery` | `HomeContent.kt:1048` |
| `SPEED_DIAL` | `HorizontalPager` (portrait) or `LazyHorizontalGrid` (landscape) | `SpeedDialGrid.kt:303` / `:270` |
| video shelf | `HorizontalMultiBrowseCarousel` via `VideoShelf` | `HomeContent.kt:583–597` |

I verified from the resolved artifact that this is genuinely Pager-backed and therefore *lazy*:
`androidx.compose.material3:material3-android:1.5.0-beta02` → `CarouselKt` invokes
`androidx/compose/foundation/pager/PagerKt.HorizontalPager--8jOkeI` and
`VerticalPager--8jOkeI`, and `CarouselPagerState extends androidx.compose.foundation.pager.PagerState`
(checked via `javap`). **So the carousels are not "render everything" — that hypothesis is
disproven.** What remains true is that each visible Home shelf instantiates a `PagerState`, a
`PagerDefaults.flingBehavior`, and (for carousels) `CarouselDefaults.multiBrowseFlingBehavior(state)`
(`HomeContent.kt:748`) plus a `rememberCarouselState { shelf.items.size }` (`:745`) — i.e. a live
nested scroll/gesture machinery per shelf, several of which are on screen at once.

`Modifier.carouselScroll(...)` (`CarouselScroll.kt:48–100`) is applied to every one of these. It
builds a `CarouselScrollSettler` with a `rememberCoroutineScope()`, a `mouseWheelScroll` node, a
`focusGroup()`, a `mouseDragScroll(...)` node and a `desktopArrowScroll(...)` node — on Android,
`isDesktop` is false so the wheel and drag branches are inert, but the modifier nodes are still
allocated per carousel.

### H-8 — `HorizontalPager` inside a `LazyColumn` item that is itself height-constrained *(PROVEN, static)*

`HomeGallery` (`:1014–1016`) fixes the pager height with
`Modifier.fillMaxWidth().height(rowHeight * rows + rowSpacing * (rows - 1)).clipToBounds()`.
That is good practice (it keeps the outer LazyColumn's item height stable). However
`HomeSpeedDialShelf` → `SpeedDialGrid` in portrait computes its height from a `BoxWithConstraints`
(`SpeedDialGrid.kt:294–300`) whose `tileSize` depends on `maxWidth`:

```kotlin
val layout = speedDialLayout(maxWidth, gridItemSize)
val tileSize = (maxWidth - itemGap * (layout.columns - 1)) / layout.columns
val pageHeight = tileSize * layout.rows + itemGap * (layout.rows - 1)
```

`maxWidth` is a constraint-read, so this recomposes whenever the parent's constraints change — and
because the speed dial is the *first* shelf (`HomeShelfBuilder.kt:381–383` sorts `speed_dial` to
`-1`), it is always at the top of the list, i.e. it is measured on every scroll frame where the
LazyColumn re-measures it.

### H-9 — `ImageLoadingPlaceholder` runs a per-placeholder infinite animation *(PROVEN, static; concurrency NOT measured)*

`ImageLoadingPlaceholder.kt:35–40`:

```kotlin
val progress = remember { Animatable(-1f) }
LaunchedEffect(lifecycleState) {
    if (lifecycleState == Lifecycle.State.RESUMED && progress.value < 2f) {
        progress.animateTo(2f, repeatable(3, tween(1_100), RepeatMode.Restart))
    }
}
```

Every artwork that is not yet cached gets its own `Animatable` driving a `drawWithCache` /
`onDrawBehind` gradient translate (`:46–58`). On a fresh Home screen — before `ArtworkSizingInterceptor`
has warm caches — dozens of these can be alive simultaneously. Each is a separate animation frame
callback invalidating its own draw layer.

This is bounded (`repeatable(3, …)` stops after ~3.3 s) and it is gated on `RESUMED`, so it is not a
permanent leak. It is a **candidate** for the *cold-start* scroll stutter specifically, not for
steady-state scrolling.

Note it is also reachable from `AsyncImage` (`AsyncImage.kt:68–77`) with `animated = state !is Error`,
so it fires on every not-yet-loaded artwork across all of Home's carousels at once.

### H-10 — `AsyncImage` allocates a request + a painter-state subscription per artwork *(PROVEN, static)*

`AsyncImage.kt:44–57`:

```kotlin
val request = remember(url, context, sizeResolver, decodeScale, preview) { ImageRequest.Builder(context)…crossfade(true).build() }
val painter = rememberAsyncImagePainter(model = request, contentScale = contentScale)
val state by painter.state.collectAsState()
ShareMiniPlayerArtwork(url, (state as? AsyncImagePainter.State.Success)?.result)
```

Per visible artwork: one `ImageRequest` (remembered, fine), one `AsyncImagePainter`, and **one
`collectAsState()` on the painter's state flow**. That last one means every state transition
(`Empty → Loading → Success`) triggers a recomposition of that `AsyncImage` subtree. With
`crossfade(true)` (`:53`) each success also animates in.

`ArtworkSizingInterceptor` (`ArtworkSizingInterceptor.kt:29–52`) then performs, per request,
`for (candidate in artworkCacheCandidates(url, resolvedSize))` with a **disk-cache probe per
candidate** wrapped in `withContext(Dispatchers.IO)` (`:36–39`) — 4 candidates per artwork in the
miss path (`:73–87` scans again). These are IO-dispatched so they do not block the main thread, but
they do mean a cold scroll issues a burst of disk snapshots.

**This is identical for Home and Search** — both call the same `AsyncImage`. So it cannot explain the
Home-vs-Search *difference*, only contribute to a shared floor. This is important for §4.

### H-11 — `HomeScreen` computes `LocalConfiguration` / inset reads in the same scope as the list *(PROVEN, static)*

`HomeScreen.kt:206–209`:

```kotlin
val miniPlayerInset = LocalMiniPlayerBottomInset.current
val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
val enablePullToRefresh = !isTv
val topPadding = tabContentTopPadding()
```

`LocalConfiguration.current` is read on every recomposition of `HomeScreen`. `topPadding` is
recomputed per composition (`TabContentInsets.kt:17–21` reads `TopAppBarDefaults.windowInsets`,
`exclude`, `asPaddingValues`, `calculateTopPadding` — a chain that allocates `PaddingValues`).
`contentPadding` is then constructed fresh at `:273–277`, so `HomeContent`'s `contentPadding`
parameter is a **new `PaddingValues` instance every composition** → `HomeContent` cannot skip.

`SearchScreen` reads the same `LocalWindowInfo`/`WindowInsets` family (`SearchScreen.kt:243–255`)
and also builds `PaddingValues(bottom = bottomOverlayInset + 24.dp)` (`:546`), so this pattern is
shared, not Home-specific — but on Home it additionally sits above the shelf-build path of H-1.

### H-12 — `refresh` path: `isRefreshing` is local state that re-enters the same composable *(PROVEN, static)*

`HomeScreen.kt:182–183` and `:355–358` — `isRefreshing` is `remember { mutableStateOf(false) }` in
`HomeScreen`, and it is read at `:183` (`val showTopRefreshIndicator = isRefreshing || uiState.isRefreshing`)
and at `:354`/`:183`. Toggling it recomposes the whole `HomeScreen` body, including `homeContent`,
including the H-1 shelf build.

---

## 3. Search — findings

### S-1 — query updates are debounced for suggestions but the state object is replaced on every keystroke *(PROVEN, static)*

`SearchViewModel.onQueryChange` (`SearchViewModel.kt:101–124`):

```kotlin
fun onQueryChange(newQuery: String) {
    suggestionsJob?.cancel(); searchJob?.cancel(); filterJob?.cancel(); cancelLoadMore()
    _uiState.update { queryChangeState(it, newQuery) }
    if (newQuery.length >= 2) {
        suggestionsJob = scope.launch {
            delay(300L.milliseconds)      // ← the debounce
            …
        }
    }
}
```

The **network** call is debounced by 300 ms. The **state update** is not: `_uiState.update` runs
synchronously on every character. `queryChangeState` (`:653–664`) does a `state.copy(...)` — a new
`SearchUiState` with all 17 fields — which is then re-read by `SearchContent` (`:252–257`) and by
`androidApp/SearchScreen.kt:180–186`.

`androidApp/SearchScreen.kt:180` uses plain `collectAsState()`, not
`collectAsStateWithLifecycle()` — unlike Home (`HomeScreen.kt:146`). That means Search keeps
collecting while the screen is stopped.

Typing is a *pre-scroll* interaction, so this is not a scroll-jank cause, but it is the reason
Search feels heavy while typing. It is listed for completeness because the user asked about both.

### S-2 — `SearchContent` wraps its three presentations in `AnimatedContent` *(PROVEN, static; cost NOT measured)*

`SearchContent.kt:262–267`:

```kotlin
AnimatedContent(
    targetState = contentState,
    transitionSpec = { motion.transition() },
    label = "Search content transition",
) { state -> … }
```

Plus `SearchEnterMotion` (`:334–347`), an `AnimatedVisibility(visible = true, …)` wrapper with spring
enter/exit, applied to *each* filtered result item (`:1093`) and to *each* section (`:1142`). During
a transition, an extra composition + layout pass is live.

### S-3 — filtered results go through a one-item `SearchResultGroup` per row *(PROVEN, static)*

`SearchContent.kt:1091–1114` — when a filter chip is selected, each lazy item composes

```kotlin
SearchResultGroup(items = listOf(item), …)
```

i.e. a `Column(fillMaxWidth, spacedBy(8.dp))` (`:1889–1892`) wrapping a single row, itself wrapped in
`Box(center) → Box(widthIn(max=1400.dp)) → SearchEnterMotion { … }`. Four nested containers per
single result row, plus an `AnimatedVisibility` node. That is measurably more structure than Home's
`YTListItem` path per row — but note this path is **only active when a filter chip is selected**;
the unfiltered results view (§S-4) is different.

### S-4 — the default (unfiltered) results view is one lazy item per section, each a non-lazy `Column` *(PROVEN, static)*

`SearchContent.kt:1136–1168`:

```kotlin
summaries.forEachIndexed { index, summary ->
    if (summary.items.isNotEmpty()) {
        item(key = "section_${index}_${summary.title}") {
            … SearchResultGroup(items = summary.items, …) …
        }
        item(key = "section_gap_$index") { Spacer(Modifier.height(24.dp)) }
    }
}
```

and `SearchResultGroup` (`:1950–1968`) does `items.forEach { … SearchResultItem … }` inside a plain
`Column`. **This is the single biggest structural weakness in Search:** a section with 20 songs is
composed as one lazy item containing 20 fully-composed rows. All 20 are composed and measured even if
only 3 are on screen. The `Column` is not lazy.

Why Search still feels lighter than Home despite this: the per-section content is *only* list rows
(cheap rows: `YTListItem`-class content at 48dp min height), whereas Home's per-shelf content is a
live Pager/Paging-grid with its own fling behaviour and its own item composables. Also, in practice
`summaries` contains a small number of sections (typically a handful), so the number of
fully-composed rows per scroll frame is bounded by the section sizes, not by the shelf count times
the tile count.

### S-5 — `TopResultCard` uses a real 56dp blur on the main path *(PROVEN, static; render cost NOT measured)*

`SearchContent.kt:1216–1233`:

```kotlin
if (!supportsNativeBlur()) {
    BlurredArtworkBackground(url = mainItem.thumbnail, … blurRadiusPx = with(LocalDensity.current) { 56.dp.toPx() }, crossfade = true)
} else {
    AsyncImage(url = mainItem.thumbnail, modifier = Modifier.matchParentSize().blur(56.dp).graphicsLayer(alpha = 0.38f), …)
}
```

A 56dp `Modifier.blur` (RenderEffect) or a shader-based blurred background, applied to the top-result
card. This is a **known-expensive** Compose operation. It is confined to one card per search, so it
is a candidate for a one-off hitch when the results list first appears — **not** for sustained
scrolling.

### S-6 — `SearchResultsShimmer` is bounded and gated *(PROVEN, not a problem)*

`SearchContent.kt:1973–1999` uses `Modifier.shimmer()` only when
`lifecycleState == RESUMED` (`:1975–1976, 1985`). `LoadingShimmer.kt:29–33` additionally gates on
`LocalRootContentActive` and `!LocalContentObscured`. Correctly gated — **recorded here as NOT a
problem** so it is not "fixed" later.

### S-7 — `hasVisibleItems` derived state is correctly scoped *(PROVEN, not a problem)*

`SearchContent.kt:977`:

```kotlin
val hasVisibleItems by remember(listState) { derivedStateOf { listState.layoutInfo.visibleItemsInfo.isNotEmpty() } }
```

This is a boolean, remembered against `listState`, and read only by `RequestTvFocus`
(`:978–981`), which is disabled on non-TV. This is the *correct* pattern and does not recompose the
list per scroll. **Not a problem.**

---

## 4. Home vs Search — why Home is heavier (evidence, not assumption)

| # | Structural difference | Home | Search | Provenance |
|---|---|---|---|---|
| 1 | Outer-list item complexity | one item **per shelf**, each a Pager/Paging-grid with fling behaviour | one item **per section**, a plain `Column` of rows | PROVEN (static) |
| 2 | `animateItem` on outer-list items | **4 call sites**, incl. every `SONG_LIST` row and every shelf | **0** | PROVEN (count) |
| 3 | Speculative `AnimatedContent` per shelf, keyed on `items.map { it.id }` | `HomeShelfTransition` `:365–385` | only one `AnimatedContent` for the 3 presentations total | PROVEN (static) |
| 4 | Main-thread list-derivation in composition | `HomeShelfBuilder.build` — O(sections × items), 14+ `distinctBy`, 4 extra list passes, re-entrant on `uiState` change | none — state consumed as-is | PROVEN (static) |
| 5 | Deep `data class` equality on the hot path | `HomeUiState` (39 fields / ~20 lists) compared in `HomeShelfCache.build` every recomposition | n/a | PROVEN (static) |
| 6 | Live state subscriptions driving the whole screen | **5** (`uiState`, `currentSong`, `isPlaying`, `networkState`, Room `cachedAudioIds`) | 3 (`uiState`, `currentSong`, `isPlaying`) | PROVEN (static) |
| 7 | Fresh unstable lambda per composition crossing the whole tree | `isHomeItemEnabled` (`:163`) consumed by `SpeedDialGrid` as `items.filter(isItemEnabled)` | none equivalent | PROVEN (static) |
| 8 | Real blur | none on Home | `TopResultCard` 56dp | PROVEN (static) |
| 9 | Per-row animation bookkeeping | `animateCurrentSongColors` (animateFloatAsState ×1 + 4 lerp) **per row**, plus 2 `graphicsLayer` for rotation | same `YTListItem` path | PROVEN (static) |
| 10 | Artwork pipeline | identical `AsyncImage` | identical `AsyncImage` | PROVEN (static) → **explains nothing** |

Reading rows 1–7 together: Home does per-frame work that Search structurally cannot do, and the
dominant items (1, 2, 4) are all on the **vertical scroll** path while Search's biggest weakness
(S-4, non-lazy section `Column`) is bypassed in practice because Search sections are small.

**Rows 8–10 are important negatives:** they are the things people usually blame and that this audit
*removes* from suspicion. Artwork decoding/caching (row 10) is byte-for-byte the same code for both
screens, so it cannot be the differentiator.

---

## 5. Three-way classification (required)

### 5.1 PROVEN problems (source-code verified)

| ID | Problem | Location |
|---|---|---|
| **H-1** | `HomeShelfBuilder.build` runs inside composition; its cache guard is defeated by a fresh `HomeContentText` and by `uiState` mutation, so a full multi-pass shelf rebuild can happen on a scroll frame | `HomeContent.kt:224–225`, `HomeShelfBuilder.kt:433–457`, `HomeScreen.kt:231` |
| **H-2** | `animateItem` applied to every Home shelf item and every `SONG_LIST` row (Search: zero) | `HomeContent.kt:415, 443, 473, 502` |
| **H-3** | `AnimatedContent(targetState = shelf, contentKey = { it.items.map(YTItem::id) })` per shelf; allocates an id list and can double-measure via `SizeTransform(clip = false)` | `HomeContent.kt:365–385` |
| **H-4a** | `isHomeItemEnabled` is a fresh non-stable lambda per composition, flowing into `SpeedDialGrid` which then does `items.filter(isItemEnabled)` every composition | `HomeScreen.kt:163–165`, `SpeedDialGrid.kt:153` |
| **H-5** | Whole `HomeUiState` read at `HomeScreen` scope; every field change re-runs the body and the shelf build | `HomeScreen.kt:146`, `HomeUiState` at `HomeViewModel.kt:1449–1487` |
| **H-6a** | `focusOutline` runs `contrastRatio()` ×2 and installs `onFocusChanged` + `drawWithContent` per grid cell, but its draw is gated on `inputMode == Keyboard` — dead on touch devices | `FocusOutline.kt:63–85`, called at `YTItemCards.kt:505` |
| **S-4** | Unfiltered search results compose one lazy item per section, each a **non-lazy** `Column` of all rows | `SearchContent.kt:1136–1168`, `:1950–1968` |
| **S-6** | `shimmer` / `loadingShimmer` **is** correctly gated (recorded so it is not wrongly "fixed") | `SearchContent.kt:1975–1985`, `LoadingShimmer.kt:29–33` |
| **S-7** | `hasVisibleItems` derived state **is** correctly scoped (same) | `SearchContent.kt:977` |
| **H-7** | Multipane carousels are Pager-backed and therefore **lazy** — the "renders everything" hypothesis is **disproven** | `CarouselKt` → `HorizontalPager`, verified via `javap` on `material3-android:1.5.0-beta02` |

### 5.2 CANDIDATES requiring runtime profiling

| ID | Candidate | Why static analysis cannot settle it |
|---|---|---|
| **C-1** | `animateItem` bookkeeping (H-2) actually drops frames | The count is known; the per-item cost is not. A Compose trace would show whether placement animations appear during a pure scroll. |
| **C-2** | `AnimatedContent`/`SizeTransform` double-measure (H-3) on rebuild | Needs a layout-phase trace to confirm the double measure actually occurs. |
| **C-3** | `HomeShelfBuilder.build` (H-1) lands *inside* a scroll frame | Static analysis proves it *can*; only a trace proves it *does* at the moment the user scrolls. |
| **C-4** | `ImageLoadingPlaceholder` concurrency (H-9) — many `Animatable`s alive at once | Count depends on cache warmth on the device; needs a frame-timeline trace on a cold Home. |
| **C-5** | `AsyncImage` `collectAsState` churn (H-10) + `crossfade(true)` | Both screens share this, so it is a *floor*, not the differentiator; magnitude unknown. |
| **C-6** | `alpha()` layer per grid tile (H-6) causing GPU fill-rate pressure | Requires GPU rendering profiling (`GPU Rendering Profile` / Perfetto GPU counters). |
| **C-7** | `TopResultCard` 56dp blur (S-5) | One-off; needs a trace of the results-appear transition. |
| **C-8** | `nestedScroll` / `Pager` gesture nodes per shelf (H-7) | Node counts are knowable; their per-frame event cost is not. |

### 5.3 NOT proven to be a problem (explicitly cleared)

| Hypothesis | Verdict | Evidence |
|---|---|---|
| Artwork is decoded at full resolution | **Cleared.** Coil decodes at the constrained size: `rememberConstraintsSizeResolver()` + `.size(sizeResolver)` + `.scale(decodeScale)` | `AsyncImage.kt:41–55` |
| Artwork cache is unbounded / wrong size | **Cleared.** Memory cache = 25 % of `Runtime.maxMemory()`, disk cache = user setting, both policies ENABLED | `AppImageLoader.kt:35–73` |
| Artwork URLs are fetched at full resolution | **Cleared.** URLs are **bucketed** to 256 / 544 / 1200 / 2400 px by resolved size | `ArtworkUrl.kt:79–91`, `ArtworkSizingInterceptor.kt:27–28` |
| Carousels render all items eagerly | **Cleared.** `HorizontalMultiBrowseCarousel` = `HorizontalPager` | `javap` on `material3-android:1.5.0-beta02` → `PagerKt.HorizontalPager--8jOkeI`; `CarouselPagerState extends PagerState` |
| Search shimmer drains battery / frames | **Cleared.** Gated on `RESUMED` + `LocalRootContentActive` + `!LocalContentObscured` | `LoadingShimmer.kt:29–33` |
| A `SideEffect` in `HomeScreen` causes a recomposition loop | **Cleared.** `homeCacheReady`/`homeLaidOut` are plain `Boolean` fields, not `MutableState` | `StartupPresentation.kt:12–13`, `HomeScreen.kt:148, 282` |
| `LazyColumn` has no keys | **Cleared.** Home items are keyed (`HomeContent.kt:413, 441, 467, 498`), Search items are keyed (`SearchContent.kt:1012, 1016, 1047, 1060, 1071, 1080, 1139, 1166`) | — |
| `contentType` missing | **Cleared.** Present on Home list rows (`HomeContent.kt:468`) and on Search filtered items (`SearchContent.kt:1085–1089`) | — |
| `rememberItemPlayback` recomposes every row on every frame | **Cleared.** `derivedStateOf(structuralEqualityPolicy())` on `(isCurrent, isPlaying)` | `ItemPlayback.kt:25–29` |
| `PaginationTrigger` loop storms `loadMore` | **Cleared.** Guarded by `repeatOnLifecycle(STARTED)` + `trigger.shouldLoad(state, nearEnd, revision)` | `HomeContent.kt:319–334` |
| `AnimatedVisibility` FABs animate during scroll | **Possible, not proven.** They toggle on `showFloatingActions` via a nested-scroll connection reading `available.y` | `HomeScreen.kt:186–202, 379–417` |
| Duplicate/overlapping bottom bars cause re-layout | **Cleared.** Only one bar renders (`navigationVisible && !aerisNavigation`) | Phase 2.9.1 |

---

## 6. Recommendations

> Every item below is **not yet applied**. No file has been changed. Each has a regression risk that
> must be weighed against Aeris's visible design.

### P0 — high impact, low risk

#### P0-1 — Hoist `homeContentText()` out of the per-composition lambda

- **File / location:** `androidApp/.../ui/screens/HomeScreen.kt:230–231`
- **Cause:** `homeContentText()` constructs a new 17-field `HomeContentText` on every invocation of
  the `homeContent` lambda, which is itself re-created on every `HomeScreen` recomposition. This
  feeds `HomeShelfCache.build`'s `text` comparison (`HomeShelfBuilder.kt:450`) and both
  `renderHomeShelves` and `HomeShelfHeader`.
- **Evidence:** `HomeScreen.kt:231`; `ScreenContentText.kt:134–154`; `HomeShelfBuilder.kt:450`.
- **Suggested change:** compute it once *before* the lambda:
  `val sharedText = homeContentText()` at `HomeScreen` body scope, then reference it inside
  `homeContent`. Optional further step: `remember` it.
- **Expected impact:** removes one allocation + one 17-field `==` per Home recomposition; makes the
  shelf-cache guard's `text` term actually stable so it stops being a source of churn.
- **Regression risk:** **very low.** No visual change; identical values. Only risk is if a locale
  change mid-composition were expected to refresh strings without a recomposition — which does not
  happen, because `stringResource` already invalidates on configuration change.

#### P0-2 — `remember` the `isHomeItemEnabled` lambda

- **File / location:** `androidApp/.../ui/screens/HomeScreen.kt:163–165`
- **Cause:** a new lambda instance per composition is passed into `HomeContent` →
  `SpeedDialGrid` (`items.filter(isItemEnabled)` at `SpeedDialGrid.kt:153`) and into every tile as
  `enabled = isItemEnabled(item)`. As a fresh, non-stable object it defeats skipping for every child
  that receives it.
- **Evidence:** `HomeScreen.kt:163–165`; `SpeedDialGrid.kt:150, 153, 162, 242`.
- **Suggested change:** `val isHomeItemEnabled: (YTItem) -> Boolean = remember(isOffline, cachedSongIds) { { item -> … } }`.
- **Expected impact:** children that take only this lambda (plus stable params) can now be skipped;
  removes a full `filter` allocation per `SpeedDialGrid` composition.
- **Regression risk:** **very low**, but note the lambda must be re-created when `isOffline` or
  `cachedSongIds` changes — the `remember` keys handle that. A missed key means stale
  enabled/disabled state, so the keys must be exactly those two.

#### P0-3 — Read `uiState` per-field instead of destructuring it at the top

- **File / location:** `androidApp/.../ui/screens/HomeScreen.kt:146` and every `uiState.*` read
  (`:183, 204, 219, 306, 312, 318, 332, 335, 432`)
- **Cause:** one `collectAsStateWithLifecycle()` on the whole 39-field state object; any field change
  invalidates the entire `HomeScreen` body, which contains the `homeContent` lambda and hence the
  H-1 shelf build.
- **Evidence:** `HomeScreen.kt:146`; `HomeViewModel.kt:1449–1487`.
- **Suggested change:** the minimal, lowest-risk form is to **move the header content into a
  `derivedStateOf` / separate composable** so that `uiState` reads for the header do not invalidate
  the list. A larger form is to pass narrow slices (`uiState.chips`, `uiState.selectedChip`,
  `uiState.error`, `uiState.showLoadingPlaceholder`) into `HomeContent` instead of `uiState`.
- **Expected impact:** reduces how often the shelf-build path is re-entered during scroll.
- **Regression risk:** **medium.** `HomeContent` legitimately needs most of `uiState` to build
  shelves; splitting it requires care and touches the `HomeContent` signature. This is the item that
  most needs a runtime check before/after.

#### P0-4 — Hoist `remember` around the per-item `focusOutline` contrast computation

- **File / location:** `shared/.../ui/components/FocusOutline.kt:69–78`
- **Cause:** per grid cell / list row, per composition: `MaterialTheme.colorScheme` read, two
  `contrastRatio()` colour conversions, a `remember { mutableStateOf(false) }`, an
  `onFocusChanged` node, and a `drawWithContent` node — while the outline itself only ever draws
  when `inputMode == Keyboard` (`:81`), which is never true on the touch build.
- **Evidence:** `FocusOutline.kt:63–85`; call site `YTItemCards.kt:505`.
- **Suggested change:** hoist the contrast pair behind `remember(colors.primary, color)` (they are
  theme constants and never change at runtime in Aeris, which is a fixed palette), and/or short-
  circuit the whole modifier when `LocalInputModeManager.current.inputMode != Keyboard`. Keep the
  keyboard behaviour intact — this must **not** remove the TV/keyboard focus ring.
- **Expected impact:** removes 2 colour-space conversions + 2 modifier nodes per visible tile.
- **Risk to the design:** the Aeris palette is fixed (`AerisTheme` is dark-only, no dynamic colour),
  so `contrastRatio` inputs are constant — the result cannot change. **Functional regression risk:**
  low, **provided** the keyboard path still draws. Must be verified on TV/keyboard mode.

### P1 — high impact but needs profiling to confirm and verify

#### P1-1 — Reduce `animateItem` scope on Home's outer list

- **File / location:** `HomeContent.kt:415–419, 443–447, 473–477, 502–506`
- **Cause:** every Home outer-list item, and every `SONG_LIST` row, carries a 3-spec placement/fade
  animation node. Search carries none.
- **Evidence:** the four call sites; `SearchContent.kt` has 0 `animateItem`.
- **Suggested change (must be justified by a trace first):** the *least* visually invasive option is
  to drop `animateItem` **only** from the `SONG_LIST` per-row loop (`:473–477`) — those rows do not
  get reordered by the app, so the placement animation is largely unused. Keeping it on shelf
  containers (`:502`) preserves the shelf cross-fade the design relies on.
- **Expected impact:** fewer animation nodes per visible row (potentially 3–6 per screenful).
- **Regression risk to design:** **medium** — this is a visible animation. Per Phase 2.12 rules it
  must **not** be removed without proof. Recommended sequence: measure with Perfetto first (see §8),
  and if it is not the cause, leave it alone.

#### P1-2 — Reconsider `HomeShelfTransition`'s `contentKey`

- **File / location:** `HomeContent.kt:365–385`, specifically `contentKey = { current -> current.items.map(YTItem::id) }`
- **Cause:** allocates a `List<String>` of all item ids per evaluation; drives a fade + `scaleIn` +
  `SizeTransform(clip = false)` (double measure) whenever the id list changes.
- **Suggested change:** if a trace shows this transition firing during pagination, replace the
  `contentKey` with a stable per-shelf key (e.g. `current.key`) so that appended items do not
  restart a size-morph transition, and/or set `SizeTransform(clip = true)`.
- **Expected impact:** fewer double-measure passes after a pagination append.
- **Regression risk to design:** **medium** — changes when the shelf cross-fade plays. Needs the
  trace to justify, and a visual check afterwards.

#### P1-3 — `SpeedDialGrid`: keep `enabledItems`/`gridItemSize` out of composition, or accept and document

- **File / location:** `shared/.../ui/components/SpeedDialGrid.kt:153, 157, 159`
- **Cause:** `items.filter(isItemEnabled)` allocates a list, and `Settings.shared.gridItemSize` /
  `LocalRootContentActive` are observable reads, all inside the composable.
- **Suggested change:** `remember(items, isItemEnabled) { items.filter(isItemEnabled) }`. (Fixing
  P0-2 already makes `isItemEnabled` stable, which makes this `remember` effective.)
- **Expected impact:** one fewer list allocation per speed-dial composition.
- **Regression risk:** **low**, but `showSurprise` depends on `enabledItems.isNotEmpty()` (`:154–155`),
  so the remembered value must be recomputed whenever `items` or the enable predicate changes —
  which the `remember` keys cover.

#### P1-4 — Gate `ImageLoadingPlaceholder` animation count

- **File / location:** `shared/.../ui/components/images/ImageLoadingPlaceholder.kt:35–40`
- **Cause:** one `Animatable` + `drawWithCache` per not-yet-cached artwork; dozens can be alive at
  once on a cold Home.
- **Suggested change:** only animate when the placeholder is actually on screen (e.g. pass an
  on-screen/lifecycle hint), or replace the translate-based shimmer with a static
  `surfaceContainerHigh` fill when more than N placeholders are active. `animated = false` already
  renders a plain fill (`:30–33`), so the fallback path exists.
- **Expected impact:** fewer concurrent animation frame callbacks during cold scroll.
- **Regression risk to design:** **medium** — the shimmer is a visible design element. Must be
  justified by a cold-start trace, and the static fill is a visible change.

#### P1-5 — Make Search's unfiltered results list actually lazy

- **File / location:** `shared/.../ui/screens/SearchContent.kt:1136–1168` and
  `SearchResultGroup` `:1950–1968`
- **Cause:** one lazy item per section, each a non-lazy `Column` of *all* its rows.
- **Suggested change:** emit rows directly into the `LazyColumn` via `itemsIndexed` (a section header
  item followed by its row items), instead of one `item { Column { items.forEach … } }`.
- **Expected impact:** only on-screen rows compose. Biggest win for large result sets / long
  filtered pages.
- **Regression risk to design:** **low** visually, but **medium** structurally: the section
  `Spacer(24.dp)` gap items and `SearchEnterMotion` wrappers would need re-placement, and lazy row
  keys must be globally unique across sections. This is the change most likely to introduce a
  subtle regression, so it should come after P0s and with a visual check.

#### P1-6 — `collectAsStateWithLifecycle` in the Android `SearchScreen`

- **File / location:** `androidApp/.../ui/screens/SearchScreen.kt:180, 193, 194`
- **Cause:** plain `collectAsState()` keeps collecting while the screen is stopped; Home uses
  `collectAsStateWithLifecycle`.
- **Suggested change:** switch to `collectAsStateWithLifecycle()` for consistency with Home.
- **Expected impact:** no effect on scroll; stops background collection while Search is not visible.
- **Regression risk:** **low**, but it changes when state resumes — a stale-state window is possible
  if any Search state is written while stopped and expected to be replayed. Needs a behaviour check.

### P2 — additional

| ID | Item | Location | Note |
|---|---|---|---|
| P2-1 | Hoist `tabContentTopPadding()` / `contentPadding` behind `remember` | `HomeScreen.kt:209, 273–277` | Avoids a fresh `PaddingValues` per composition so `HomeContent` can skip. Low risk. |
| P2-2 | Remove the dead wheel/drag modifier nodes on Android in `carouselScroll` | `CarouselScroll.kt:74–99` | `isDesktop` is false on Android; only the `focusGroup()` matters. Small allocation win per carousel. Low risk but touches a shared util used by Desktop. |
| P2-3 | `TopResultCard` blur: keep, but consider `graphicsLayer` caching | `SearchContent.kt:1216–1233` | Only if a trace shows the results transition hitching. Do **not** remove — it is visible design. |
| P2-4 | `YTListItem`'s double `graphicsLayer` rotation | `YTItemCards.kt:812, 821` | Two nested layers per row. Only relevant when a row is the current song. |
| P2-5 | Search keystroke state churn | `SearchViewModel.kt:101–124` | Debounce the *state* update, not only the network call. Affects typing feel, not scrolling. |

---

## 7. Can the cause be proven from a static audit?

**Partly — and the split matters.**

**Proven statically (no runtime needed):**

- Home performs a multiple-pass list rebuild (`HomeShelfBuilder.build`) inside composition, and its
  cache guard is defeated → **H-1**. This is a code-path fact.
- Home applies `animateItem` to every outer-list item and every list row; Search applies none →
  **H-2**. This is a call-site count.
- Home wraps each shelf in an `AnimatedContent` keyed on a freshly-allocated item-id list →
  **H-3**.
- `focusOutline`'s keyboard gate is always false on touch while its setup cost is always paid →
  **H-6a**.
- Search's unfiltered results list is structurally non-lazy per section → **S-4**.
- The artwork pipeline is identical between the two screens, so it **cannot** explain the
  difference → §4 row 10, §5.3.

**Not provable statically (runtime required):**

- **How many milliseconds** each of H-1/H-2/H-3 costs on this device.
- **Which** of them dominates. Static analysis tells us all three run; it cannot rank them.
- Whether `animateItem`/`AnimatedContent` actually have live animations during a *pure scroll*
  (they should only matter on content change — but Compose still maintains the nodes).
- Whether Coil work, `ImageLoadingPlaceholder` animation, or GPU fill rate is the actual limiter
  during a scroll.
- Whether the user's "cukup terasa" corresponds to a few dropped frames per fling or to sustained
  sub-60 fps. No number exists for this yet.

**Therefore:** the P0 list is ordered by *number of times per frame the work runs* and by *how
strongly the code proves it runs*, not by measured cost. That ordering is a hypothesis until §8 is
executed.

---

## 8. Runtime measurements still required, and how to take them

### 8.1 What must be measured

| # | Measurement | Answers |
|---|---|---|
| M-1 | Frame timeline for a Home fling, 10 s, **warm** cache | Is Home actually dropping frames? How many? |
| M-2 | Frame timeline for a Home fling, 10 s, **cold** cache (fresh process, cache cleared *by the OS*, not by us) | Is the placeholder/Coil burst (H-9/H-10) a factor? |
| M-3 | Frame timeline for a Search results fling, same protocol | Confirms the Home-vs-Search gap is real and quantifies it |
| M-4 | Compose **recomposition** trace during a Home fling | Directly confirms/refutes **H-1** (does `HomeShelfBuilder.build` appear?) and **H-5** |
| M-5 | Compose **layout** trace during a Home fling | Confirms/refutes **H-3**'s double measure and **H-8** |
| M-6 | Frame timeline **with `animateItem` temporarily disabled** (a throwaway local experiment, not committed) | Confirms/refutes **H-2** / **C-1** |
| M-7 | GPU rendering profile (janky frames counter, frame-time histogram) | Distinguishes main-thread jank from GPU/fill-rate jank (**C-6**) |

### 8.2 Recommended tooling — and whether Studio Profiler or Perfetto is needed

**Short answer: use Perfetto as the primary tool. Android Studio Profiler alone is not sufficient.**

| Tool | Use it for | Verdict |
|---|---|---|
| **`adb shell dumpsys gfxinfo <pkg> framestats`** | Fast, zero-setup ground truth: count of janky frames, 50th/90th/95th/99th percentiles, per-frame `IntendedVsync → FrameCompleted` slices. Reset → fling 10 s → dump. | **Yes, do this first.** It is the cheapest way to turn "cukup terasa" into a number. No Studio needed. |
| **Perfetto (`record_android_trace` / `adb shell perfetto`) with the `android.surfaceflinger.frametimeline` + Compose trace categories** | The only tool that gives you *both* the frame timeline **and** the Compose recomposition/layout/measure slices on one shared timeline, so you can point at a janky frame and see whether `HomeShelfBuilder.build` or a double measure is inside it. | **Yes — required for H-1/H-3 confession.** |
| **Android Studio Profiler (CPU / Compose "Recomposition" view)** | Convenient interactive inspection of recomposition counts and hot functions. Works, but its Compose view samples and does not correlate against the actual dropped-frame timeline as precisely as Perfetto. | **Useful, not sufficient alone.** Good for a quick look at H-5. |
| **Android Studio Layout Inspector (recomposition highlights)** | Visualising which composables recompose during scroll. Good for confirming H-4/H-5 qualitatively. | Optional, helpful. |
| **`GPU Rendering Profile` (developer options → Profile HWUI rendering)** | On-device bar chart; distinguishes "main thread is slow" from "GPU is slow". Useful for **C-6** (fill rate). | Optional, quick sanity check. |
| **Macrobenchmark / Compose `UiBenchmark`** | Reproducible, comparable before/after numbers. | **Required later**, to prove a fix actually helped — but out of scope while this phase is read-only and no benchmark module exists. |

### 8.3 Concrete measurement protocol (no repo change required)

All of the below uses only `adb` and on-device developer options. It does **not** modify the repo,
does **not** add a dependency, and does **not** clear any app cache.

**Step 1 — get a baseline number (no tooling beyond adb):**

```
adb shell dumpsys gfxinfo com.metrolist.music.debug reset
# then: open Home, perform 6 identical upward flings (~10 s total), let it settle
adb shell dumpsys gfxinfo com.metrolist.music.debug
```

Read `Total frames rendered`, `Janky frames`, and the `90th/95th/99th percentile` lines.
Repeat identically for Home and for Search results. This alone answers M-1/M-3.

**Step 2 — capture a Perfetto trace around the same gesture:**

```
adb shell perfetto -o /data/misc/perfetto-traces/aeris_home.perfetto-trace -t 15s \
  sched freq idle am wm gfx view binder_driver hal dalvik camera input res memory
adb pull /data/misc/perfetto-traces/aeris_home.perfetto-trace
```

Then open it in <https://ui.perfetto.dev>. Enable the **Frame Timeline** track and the **Compose**
tracks. For each red/janky frame in the timeline, expand the main-thread slice group and look for:

- `HomeShelfBuilderKt.build` / `HomeShelfCache.build` inside the frame → **H-1 confirmed**;
- `measure` appearing twice for the same shelf node → **H-3 confirmed**;
- long `ImageDecoder`/`BitmapFactory` slices → **H-10 confirmed**;
- long `draw`/GPU slices with an idle main thread → **C-6 (GPU fill rate) confirmed**.

**Step 3 — isolate `animateItem` (M-6).** Temporarily comment out the four `animateItem` calls in
`HomeContent.kt` **locally, without committing**, rebuild, re-run Step 1's `gfxinfo` procedure, and
compare `Janky frames`. Revert immediately. If the numbers do not move, H-2 is **not** the cause and
**the animation must stay**.

**Step 4 — isolate the shelf rebuild (C-3).** In a local experiment only, hoist
`homeContentText()` (P0-1) and `remember` the shelf list, rebuild, and re-run Step 1.

### 8.4 Which numbers to expect to move

Only after Steps 1–2 exist may this report be extended with a claim like "X % of Home frames were
janky and jank falls to Y % after P0-1". **No such claim is made now.**

---

## 9. Read-only compliance

| Constraint | Status |
|---|---|
| Source files changed / created / deleted / moved | **None** |
| UI or design changed | **None** |
| Artwork quality reduced | **None** |
| Animations removed | **None** |
| Playback engine / DB / API / queue / DI changed | **None** |
| Dependencies added | **None** |
| Gradle config changed | **None** |
| Cache cleaned | **None** |
| Commit / stash / push / reset / clean | **None** |
| HEAD | `bc6c185094e921e54c21e970fa01b964e3c1eb0b` (unchanged) |
| Working tree | identical to end of Phase 2.11 (3 modified / 9 untracked entries, as before) |

Only artifact produced by this phase: this document.

---

## 10. Summary in one page

- **Home is heavier than Search for a structural reason, and it is visible in the source:** Home
  derives its entire shelf list with a multi-pass `HomeShelfBuilder.build` **inside composition**
  (H-1), wraps every outer-list item in an `animateItem` (H-2) and every shelf in a
  spec-allocating `AnimatedContent` (H-3), and reads the whole 39-field `HomeUiState` at screen
  scope (H-5) with a fresh non-stable `isHomeItemEnabled` lambda crossing the whole tree (H-4a).
  Search does **none** of these.
- **Search's own weakness is different:** its unfiltered results are one lazy item per section
  containing a non-lazy `Column` of all rows (S-4) — bad in theory, but bounded in practice by
  small section sizes, which is consistent with "Search lebih ringan".
- **Two popular suspects are cleared:** artwork is decoded at constrained size with a bucketed URL
  and a 25 %-of-heap memory cache, identical on both screens; and the carousels are Pager-backed,
  hence genuinely lazy. Neither can explain the difference.
- **Four P0 fixes are safe, mechanical and don't touch the design:** hoist `homeContentText`
  (P0-1), `remember` the enable-lambda (P0-2), narrow the `uiState` reads (P0-3), and stop paying
  `focusOutline`'s contrast computation per tile on touch (P0-4).
- **Two P1 items must be justified by a trace before touching them** because they change visible
  animation: `animateItem` scope (P1-1) and `HomeShelfTransition.contentKey` (P1-2).
- **No FPS or frame time was measured.** The next action is Step 1 of §8.3
  (`dumpsys gfxinfo` reset → fling → dump, for Home and Search) — it takes two minutes and turns
  this report's structural ordering into numbers.

**Stopping here. No optimisation will be implemented until you approve.**
