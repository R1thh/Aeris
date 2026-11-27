# Metrolist Source Audit — Foundation for AERIS

> Technical read-only audit of the Metrolist repository as the engineering foundation for an
> Android music app named **AERIS**, whose visual identity and UI come from Google Stitch
> (`docs/stitch-handoff/`).
>
> **This document is analysis only.** No source file was modified to produce it.

| Field | Value |
|---|---|
| Repository | `MetrolistGroup/Metrolist` (`origin` → `https://github.com/MetrolistGroup/Metrolist.git`) |
| Branch | `main` |
| Commit | `bc6c185094e921e54c21e970fa01b964e3c1eb0b` |
| Commit author / date | `nyxiereal` — Mon Nov 16 16:18:06 2026 +0100 |
| Commit subject | `fix(history): match remote plays when feedback tokens change` |
| License | **GNU GPL v3** (`LICENSE`, 35,823 bytes) |
| Primary language | Kotlin (2,424 `.kt` files excluding `build/`) |
| Audit date | 2026-11-17 |
| Working tree at audit | Clean except untracked `docs/stitch-handoff/` |

### How to read this document

Every claim is tagged:

- **[FACT]** — read directly from source code, Gradle files, manifest or docs in this commit.
- **[INFERENCE]** — a reasoned conclusion drawn from the facts, not stated by the code.
- **[UNKNOWN]** — not determinable from the repository alone (needs a decision, a device or a live service).

---

## 1. Executive summary

### 1.1 What Metrolist is

**[FACT]** Metrolist is a Kotlin Multiplatform YouTube Music client targeting **Android, iOS and desktop** (README: "A Material Design YouTube Music client for Android, iOS and desktop"). It is licensed **GPL-3.0**. The repo is a Gradle multi-module KMP project at `appVersion=14.0.0`, `versionCode=154`.

### 1.2 Is it a viable foundation for AERIS?

**Yes, for the audio/streaming/data stack — with one structural caveat.**

**[FACT]** The playback, streaming, queue, database and repository layers are already separated from the UI by real interfaces, not just convention. The decisive seams are:

| Seam | File | Why it matters for AERIS |
|---|---|---|
| `Screen` sealed class (`NavKey`) | `shared/.../ui/navigation/Screen.kt` | Navigation is a shared, serializable model; routes are data, not layouts |
| `AndroidPlaybackPlayer` interface | `androidApp/.../playback/AndroidPlaybackPlayer.kt` | Playback is an interface over Media3 `Player`; UI reads StateFlows |
| `StreamResolver` interface | `shared/.../youtube/playback/StreamResolver.kt` | Stream acquisition is pluggable behind one suspend interface |
| `MusicDatabase` (Room 3, schema 66) | `shared/.../db/MusicDatabase.kt` | Persistence is schema-versioned and migration-tested |
| `PlayerConnection` singleton (Koin) | `androidApp/.../playback/PlayerConnection.kt` | One object mediates UI ↔ service; exposing StateFlows |

**[FACT]** The Android UI layer is genuinely thin relative to the engine. `MainActivity.kt` is 19,460 bytes while `MusicService.kt` is 168,287 bytes and `ExoPlaybackPlayer.kt` is 183,950 bytes. **[INFERENCE]** Replacing UI therefore has a favourable size ratio: the large, risky surface is the engine you keep, not the UI you replace.

### 1.3 The caveat: the UI is *not* purely native Android Compose

**[FACT]** This is the single most important finding for an Aeris migration. UI is implemented **twice**, in two layers:

1. **Shared Compose UI in `shared/src/commonMain`** — the real cross-platform screens: `HomeContent.kt` (47 KB), `SearchContent.kt` (104 KB), `LibraryContent.kt` (55 KB), `PlaylistContent.kt` (49 KB), `ArtistScreen.kt` (89 KB), plus `ui/mobile/MobileApp.kt` (**126 KB**) and 90 files under `ui/components`.
2. **Android-only Compose in `androidApp/src/main`** — shell, activity, service wiring, widgets, and a 152 KB `ui/MetrolistApp.kt`.

**[FACT]** `androidApp/build.gradle.kts` depends on `project(":shared")`, and the shared module declares Compose Multiplatform (`org.jetbrains.compose` 1.13.0-beta02) with `plugins { ... compose-multiplatform ... }`.

**[INFERENCE]** Therefore "replace the Metrolist UI with Aeris UI" is **not** a single-module exercise. The AERIS screens must either (a) be written in `shared/src/commonMain` Compose (risking desktop/iOS breakage if the shared screens are gutted), or (b) be written in `androidApp` while `shared`'s UI is left intact but unused by the Android host. Option (b) is lower-risk for a fork focused on Android. It is also the reason the recommended order in §10 starts with the Android host before touching `shared` UI.

### 1.4 Top risks

| # | Risk | Severity | Basis |
|---|---|---|---|
| R1 | Streaming depends on an **external, separately-versioned extraction library** (`InnerTubeX v0.11.7`), so catalog/stream acquisition is not owned by this repo | **High** | [FACT] `shared/build.gradle.kts:443` |
| R2 | Stream extraction is inherently fragile (PoToken, SABR, attestation, client rotation, cooldowns) | **High** | [FACT] `StreamResolver` API + `PageBoundPoTokenMinter.kt`, `ExtractionCooldown.kt`, `TokenFailureCooldown.kt`, `WebPoTokenHealth.kt` |
| R3 | **Legal/ToS**: README explicitly warns use "may violate YouTube's Terms of Service" | **High** | [FACT] README warning block |
| R4 | **GPL-3.0 copyleft** obliges Aeris to be GPL-3.0 and publish source on distribution | **High** | [FACT] `LICENSE` |
| R5 | Shared UI is cross-platform; aggressive replacement can break desktop/iOS builds | Medium | [FACT] `shared/src/commonMain` Compose + `include(":desktopApp")` |
| R6 | Extremely large single files (`MusicService` 168 KB, `ExoPlaybackPlayer` 184 KB) raise refactor risk | Medium | [FACT] file sizes |
| R7 | Alpha/beta dependency versions across the board (AGP 9.5.1, Kotlin 2.4.21, media3 `1.12.0-alpha02`, nav3 `1.3.0-alpha04`, room `3.0.3`, Compose `1.13.0-beta02`) | Medium | [FACT] `gradle/libs.versions.toml` |
| R8 | Localised string catalog is Weblate-managed across ~65 locales; every new Aeris string must go through `values/strings.xml` | Medium | [FACT] `shared/src/commonMain/composeResources/values-*`, `docs/strings.md` |

### 1.5 Bottom line

**[INFERENCE]** Metrolist is a sound *engine*. AERIS should be built as a **new presentation layer over the existing engine**, not as a rewrite. The migration is realistic if it is scoped to: token layer → global components → 4 core screens → account/settings, while the `shared` cross-platform UI is left untouched until the Android fork is proven.

**[UNKNOWN]** Whether the team wants Aeris to remain a **multi-platform** project (Android + desktop + iOS) or become **Android-only**. This decision changes the entire migration strategy and is not answerable from the code.

---

## 2. Repository structure

### 2.1 Top-level layout

**[FACT]** Root entries:

```
.git  .githooks  .github  androidApp  assets  aur  desktopApp  docs  fastlane
flatpak  gradle  iosApp  listenTogetherProto  metro-wv2-helper  metroproto
opusDecoder  packaging  scripts  shared  skills
.editorconfig  .gitignore  .gitmodules  AGENTS.md  build.gradle.kts  CLAUDE.md
flake.lock  flake.nix  gradle.properties  gradlew  gradlew.bat  LICENSE
Makefile  README.md  SECURITY.md  settings.gradle.kts
```

### 2.2 Modules

**[FACT]** `settings.gradle.kts` declares:

```kotlin
rootProject.name = "Metrolist"
include(":shared")
include(":listenTogetherProto")
include(":opusDecoder")
include(":androidApp")
include(":desktopApp")
```

There is **no `include(":iosApp")`** — iOS is a Swift/Xcode host consuming the shared Kotlin framework (`docs/development.md`). A conditional `includeBuild("../innertubex")` exists for local InnerTubeX development.

| Module | Role | Aeris relevance |
|---|---|---|
| `shared` | KMP: API, repository, DB, playback core, **and shared Compose UI** | **Keep engine; UI is the replacement target** |
| `androidApp` | Android host: activity, service, widgets, Android Compose UI | **Primary Aeris target** |
| `desktopApp` | Desktop Compose host | Keep unless Aeris drops desktop |
| `iosApp` | Swift/Xcode host | Keep unless Aeris drops iOS |
| `opusDecoder` | Vendored Media3/libopus JNI decoder (ARM ABIs) | Keep — playback dependency |
| `listenTogetherProto` | JVM protobuf generation | Keep — shared models depend on it |
| `metroproto` | Upstream protobuf schema submodule | **Do not modify** (AGENTS.md) |
| `metro-wv2-helper`, `packaging`, `aur`, `flatpak`, `fastlane`, `scripts`, `assets`, `skills` | Tooling/support | Unrelated to Aeris UI |

### 2.3 Scale

**[FACT]** Measured in this commit:

| Metric | Count |
|---|---|
| Kotlin files (excl. `build/`) | **2,424** |
| Files under `shared/src` | dominant majority |
| `androidApp` Kotlin files | ~230 |
| Test files in `shared/src` (`*Test.kt`) | **602** |
| Test files in `androidApp/src/test` | **175** |
| Test files in `desktopApp/src` | **104** |
| Locales under `composeResources/values-*` | ~65 |

### 2.4 `shared` package map (by file count)

**[FACT]** Largest packages under `shared/src`:

| Package | Files | Purpose |
|---|---|---|
| `commonMain/.../ui/components` | 90 | Shared reusable composables |
| `commonMain/.../playback` | 44 | Portable queue/timer/recovery models |
| `commonMain/.../db/entities` | 34 | Room entities |
| `commonMain/.../api` | 33 | YouTube parsers & operations |
| `commonMain/.../ui/settings` | 32 | Settings UI |
| `commonMain/.../ui/menu` | 29 | Context menus |
| `commonMain/.../youtube/playback` | 27 | Stream resolving |
| `commonMain/.../db` | 21 | Database, migrations, history |
| `commonMain/.../ui/screens` | 22 | **Shared screen contents** |
| `commonMain/.../ui/mobile` | 21 | **Shared mobile UI (MobileApp 126 KB)** |
| `commonMain/.../ui/player` | 21 | Player UI |
| `commonMain/.../ui/navigation` | 16 | Navigation model & scaffolds |

### 2.5 Documentation surface

**[FACT]** `docs/` contains 28 reference files totalling ~500 KB. Most relevant to Aeris:

| Doc | Size | Relevance |
|---|---|---|
| `development.md` | 64 KB | Setup, build commands, code map, **Navigation/Player/Queue/Persistence** sections |
| `checks.md` | 64 KB | Exact verification commands |
| `strings.md` | 3.6 KB | **Mandatory** for any Aeris UI text |
| `playback.md` | 3.7 KB | Playback error policy, seek diagnostics, timers |
| `audio-cache.md` | 8.2 KB | Cache/download safety |
| `android-startup.md` | 11.7 KB | Service binding and startup order |
| `rendering.md` | 16 KB | Artwork and theme colour extraction |
| `README.md` | 2.6 KB | Index |

`docs/README.md` also points to `AGENTS.md` as the contributor rules file.

---

## 3. Architecture map

### 3.1 Entry points

**[FACT]** Application class is `com.metrolist.android.App` (declared in `AndroidManifest.xml`: `android:name="com.metrolist.android.App"`). It implements `SingletonImageLoader.Factory` and does the following in `onCreate()`:

- Determines the **process name** (`Application.getProcessName()` on API 28+), because the app runs **three processes**: main, `:potoken` (PoToken service), `:crash` (crash reporting).
- Wraps base context with `AppLocale`.
- Sets `AndroidContextProvider.applicationContext`.
- Runs `recovery.run { initializeMainProcess() }` for the main process only.
- Initialises: `checkAndroidDatabaseVersion`, `LastFM`, `playbackNetworkMonitor.start()`, `OnboardingManager`, `LegacyInstallMigration`, `EqualizerProfiles`, `SentryManager` (only if onboarding complete).
- **Starts Koin**: `startKoin { androidContext(this@App); modules(coreModule, sharedModule, appModule) }`.
- Registers notification channels (`updates_channel_name`, downloads, completed downloads).
- Service enablement is gated by onboarding: `setPlaybackServicesEnabled(onboardingManager.isComplete)` toggles `MusicService`/`DownloadService` component state.

**[INFERENCE]** The onboarding gate on `MusicService` is important for Aeris: a replacement onboarding flow must call `App.completeOnboarding()` or playback services stay disabled. This is an easy regression to introduce.

### 3.2 Primary activity

**[FACT]** `com.metrolist.android.MainActivity : ComponentActivity`.

- Declared `android:exported="true"`, `launchMode="singleTask"`, `supportsPictureInPicture="true"`, `configChanges="screenSize|smallestScreenSize|screenLayout|orientation"`, `windowSoftInputMode="adjustResize"`.
- Exposes dozens of `ACTION_*` constants (`ACTION_SEARCH`, `ACTION_LIBRARY`, `ACTION_DOWNLOADS`, `ACTION_LOGIN`, `ACTION_RECOGNITION`, `ACTION_BACKUP_RESTORE`, …).
- **Launcher is an activity-alias**, not the activity: `.MainActivityOriginal` is `enabled="true"`; ~11 more aliases (`MainActivityArcticHaze`, `…LavenderLeap`, `…Metromallow`, `…PrideSpecial`, `…ZenithBlack`, `…ZenithWhite`, `…Gradient`, `…Default`, `…Dynamic`, `…DynamicBg`, `…KayeStatic`) are pre-declared `enabled="false"` for icon switching.
- Deep links: `metrolist.cc` (`/listen`, `/party`, `/watch`, `/playlist`, `/channel/`, `/browse/`, `/album/`, `/artist/`), `youtube.com`/`youtu.be`/`music.youtube.com`, `metrolist` scheme, `vnd.youtube`, `metrolist-auth` (Discord callback).
- Also registers `MUSIC_PLAYER`, `MEDIA_PLAY_FROM_SEARCH`, `APPLICATION_PREFERENCES`, `SEND text/plain` intent filters.

**[INFERENCE]** A rebrand to Aeris must decide whether to keep the `metrolist`/`metrolist.cc` deep-link authorities and `com.metrolist.music` applicationId, or introduce `aeris` equivalents. Changing `applicationId` breaks in-place upgrades and any existing backups.

### 3.3 Navigation

**[FACT]** Navigation uses **AndroidX Navigation 3** (`androidx-navigation3:navigation3-runtime` and `-ui`, version `1.3.0-alpha04`) with a `@Serializable sealed class Screen : NavKey`.

**[FACT]** Routes defined in `shared/.../ui/navigation/Screen.kt` (a subset):

`Home`, `Library`, `Search`, `EasterEgg`, `Settings`, `SettingsPage(page)`, `Statistics`, `StatisticsDetail`, `Recognition`, `RecognitionHistory`, `Login`, `TokenLogin`, `SwitchChannel`, `Album(id, gallery, artworkSource)`, `Artist(id)`, `AboutArtist(id, name, artist)`, `Playlist(id, galleryEnabled, thumbnailHint)`, `Podcast(id)`, `HomeSection(key, title, section)`, `Browse(browseId, …)`, `Integrations`, `Discord`, `LastFm`, `ListenBrainz`, `ListenTogether`, `ListenTogetherSettings`, `ListenTogetherServer`, `ListenTogetherBlockedUsers`, `ListenTogetherLogs`, `History`, `AndroidAuto`, `Storage`, `Downloads`, `BackupRestore`, `PlaylistImport`, `Updates`, `UpdateDetails`, `About`, `Devtools`, `PlaybackBenchmark`, `AutoPlaylist(type)`.

**[FACT]** Android host navigation is `androidApp/.../ui/Navigation.kt` → `MetrolistNavigationScaffold(...)`, built on `AdaptiveNavigationScaffold` from `shared/.../ui/navigation/AdaptiveNavigationScaffold.kt` (37 KB), which adapts between navigation bar and rail via `NavigationSuiteType`.

**[FACT]** Bottom navigation items are **configurable at runtime**, not hardcoded:

```kotlin
private fun visibleNavigationItems(): List<Screen> =
    buildList {
        if (Settings.shared.showBottomNavHome) add(Screen.Home)
        if (Settings.shared.showBottomNavSearch) add(Screen.Search)
        if (Settings.shared.showBottomNavLibrary) add(Screen.Library)
        if (isEmpty()) add(Screen.EasterEgg)   // never empty
    }
```

**[FACT]** Documented behaviour (`docs/development.md` §Navigation): Android requires a **second Back within two seconds** to exit from the start destination; `Playlist`/`Album`/`Artist`/`Browse`/`AboutArtist` ViewModels are scoped to nav entries; launch destinations are selectable (Home, Search, Library, Tracks, Favorites, Artists, Albums, Playlists).

**Aeris implication [INFERENCE]:** the Aeris spec requires exactly 4 destinations (Home, Search, Library, Profile) and **no Queue/Settings tabs**. The current model offers Home/Search/Library plus a configurable set including `Settings`, `History`, `Statistics`, `ListenTogether`. Aeris therefore needs either a fixed 4-item list or a new `Profile` route. There is **no `Profile` screen** in `Screen` — [FACT] — so this is a genuine gap to add.

### 3.4 Jetpack Compose

**[FACT]** Compose is used everywhere on Android and shared:

| Item | Version |
|---|---|
| Compose Multiplatform (`org.jetbrains.compose`) | `1.13.0-beta02` |
| `composeMaterial3` | `1.13.0-beta02` |
| `composeMaterial3Adaptive` | `1.4.0-alpha01` |
| Kotlin Compose compiler plugin | via Kotlin `2.4.21` |
| `androidx.activity:activity-compose` | `1.14.0-alpha03` |
| Coil (images) | `3.6.3` |

**[FACT]** `androidApp/build.gradle.kts` sets `buildFeatures { compose = true; buildConfig = true }`.

**[FACT]** Theme entry: `MetrolistTheme` in `androidApp/.../ui/theme/Theme.kt` wraps **`MaterialExpressiveTheme`** (Material 3 Expressive) with `MotionScheme.expressive()`, colour from `themeColorScheme(...)` (material-kolor `5.0.1`) or system dynamic colour, plus `animateColorScheme`, `MetrolistShapes`, `getAppTypography()`, `MetrolistHapticsProvider`, `FocusOutlineProvider`.

**[INFERENCE]** Because the theme is already funnelled through one `MetrolistTheme` composable plus `shared/.../ui/theme/{CommonTheme,Shapes,Typography,MdSpacing}.kt`, swapping in Aeris tokens is tractable — this is the primary seam for the `DESIGN_SYSTEM.md` namedColors.

### 3.5 Dependency injection

**[FACT]** **Koin** (`4.3.0-Beta1`), started in `App.onCreate` with three modules:

```kotlin
modules(coreModule, sharedModule, appModule)
```

| Module | Location | Contents (read) |
|---|---|---|
| `coreModule` | `shared/.../state/` | Core state singletons |
| `sharedModule` | `shared/.../youtube/di/SharedModule.kt` | YouTube/InnerTube wiring |
| `appModule` | `androidApp/.../di/AppModule.kt` | `CoroutineScope`, `MusicDatabase`, `DatabaseDao`, `AudioCacheManager`, `LocalAudioSource`, `SongDownloadManager`, `ImageLoader`, `PlayerConnection`, widget managers, `PlaybackBenchmarkRunner`, `includes(viewModelsModule)` |
| `viewModelsModule` | `androidApp/.../di/ViewModelsModule.kt` | Android ViewModels |

**[FACT]** Example wiring — the database and playback connection are plain Koin singletons:

```kotlin
single<MusicDatabase> { getDatabaseBuilder(androidContext()).build() }
single<DatabaseDao>   { get<MusicDatabase>().dao() }
single<PlayerConnection> {
    PlayerConnection(
        context = androidContext(),
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    )
}
single<LocalAudioSource> {
    LocalAudioSource { id, song ->
        val storedSong = song ?: get<MusicDatabase>().dao().getSongById(id)?.toSongItem()
        storedSong?.let { get<AudioCacheManager>().getCachedPlaybackResource(it) }
    }
}
```

Also present: `single<StreamResolver>` via `DefaultStreamResolver(extractor, innerTube, tokenProvider, clientHealthTracker, …)` in the benchmark environment, confirming `StreamResolver` is interface-bound.

**[INFERENCE]** Because `PlayerConnection`, `MusicDatabase` and `StreamResolver` are Koin singletons resolved by interface/type, Aeris screens can `get()` the same instances without touching engine wiring. This is the cleanest injection point for the new UI.

### 3.6 Gradle and SDK

**[FACT]** Build configuration:

| Setting | Value |
|---|---|
| Gradle wrapper | **9.8.2** (`gradle-9.8.2-bin.zip`, sha256 pinned) |
| Android Gradle Plugin | **9.5.1** |
| Kotlin | **2.4.21** |
| JDK toolchain (androidApp) | **Java 25**, vendor **ADOPTIUM** (Temurin) |
| `sourceCompatibility`/`targetCompatibility` | **Java 21** |
| `compileSdk` | **37**, `minorApiLevel = 1` |
| `minSdk` | **24** (Android 7.0) |
| `targetSdk` | **37** |
| `applicationId` | `com.metrolist.music` |
| `namespace` | `com.metrolist.android` |
| `versionCode` / `versionName` | 154 / `14.0.0` |
| NDK | `30.0.16248370` |
| Build types | `release` (minify + shrink + proguard), `benchmark`, `debug` (`applicationIdSuffix=".debug"`) |
| `appLabel` placeholder | `Metrolist` (release) / `Metrolist KMP Debug` (debug) |
| KSP | `2.3.13` |
| Room | `3.0.3` (`androidx.room3`) |

**[FACT]** `gradle.properties` notable settings: `org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g`, `org.gradle.workers.max=4`, `kotlin.compiler.execution.strategy=in-process`, `org.gradle.unsafe.configuration-cache=true`, `org.gradle.parallel=true`, `org.gradle.caching=true`, `android.useAndroidX=true`, `android.nonTransitiveRClass=true`, `appVersion=14.0.0`, `innerTubeXVersion=v0.11.7`.

**[FACT]** `java.toolchain.languageVersion = 25` with `vendor = ADOPTIUM` — the build **requires** a Temurin 25 Gradle JVM (`docs/development.md`: "Use Eclipse Temurin 25… The build requires the `ADOPTIUM` vendor").

**[FACT]** Repositories include Aliyun mirrors plus JitPack restricted to `com.github.MetrolistGroup.innertubex` and `…quackjs`.

---

## 4. Playback architecture

### 4.1 Audio playback engine

**[FACT]** Engine is **AndroidX Media3 / ExoPlayer** version `1.12.0-alpha02`, with `media3-exoplayer`, `media3-exoplayer-hls`, `media3-session`, `media3-common`, `media3-datasource`, `media3-ui`, `media3-inspector`, `media3-decoder`.

**[FACT]** Two implementations of the `AndroidPlaybackPlayer` interface exist:

| File | Size | Role |
|---|---|---|
| `ExoPlaybackPlayer.kt` | **183,950 B** | The real Media3 `ExoPlayer` implementation |
| `MediaSessionPlayer.kt` | 57,231 B | Player wrapper bridging to `MediaSession` |
| `AndroidPlaybackPlayer.kt` | 8,473 B | The **interface** |
| `AndroidPlaybackController.kt` | 4,734 B | Controller layer |
| `ExoPlaybackBenchmarkPlayer` | — | Benchmark-only variant |

**[FACT]** Element construction in `ExoPlaybackPlayer.kt` (lines ~398–403):

```kotlin
.setRenderersFactory(silence.renderersFactory)
.setLoadControl(createPlaybackLoadControl(bufferForPlaybackMs))
.setAudioAttributes(playbackAudioAttributes, role.handlesAudioFocus)
```

and

```kotlin
.setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
.setUsage(C.USAGE_MEDIA)
```

**[FACT]** `DefaultMediaSourceFactory` is used (import at line 40, construction at ~3722).

**[FACT]** Audio processing chain exists as Media3 `AudioProcessor`s: `EqualizerAudioProcessor.kt`, `NormalizationAudioProcessor.kt`, `SilenceSkippingSupport.kt` (13.5 KB), wired in `MusicAudioProcessorChainTest.kt`.

**[UNKNOWN]** Exact Android audio offload and AudioTrack PCM fallback behaviour on real devices. [FACT] code exists (`AudioOffloadEligibility.kt`, `AudioOutputRecovery.kt`, and `docs/playback.md`: "an offload AudioTrack that stops advancing its playback head after entering offload sleep is switched to PCM after two seconds. The 12-second playback watchdog remains the fallback"), but it cannot be verified without hardware.

### 4.2 Background playback

**[FACT]** Background playback is a **foreground service**: `com.metrolist.android.playback.MusicService : MediaLibraryService()` with `android:foregroundServiceType="mediaPlayback"`, declared `exported="true"` with intent filters for `androidx.media3.session.MediaLibraryService` and `android.media.browse.MediaBrowserService`.

**[FACT]** Permissions declared: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_DATA_SYNC`, `FOREGROUND_SERVICE_MICROPHONE`, `WAKE_LOCK`, `POST_NOTIFICATIONS`, `POST_PROMOTED_NOTIFICATIONS`, `BLUETOOTH_CONNECT`.

**[FACT]** `MusicService` is 168,287 bytes and holds: `playbackPersistenceWriter`, `binder`, `serviceScope`, `playbackBenchmark`, `streamResolver`, `tokenProvider`, `audioCacheManager`, `musicVideoResolver`, `database`, `widgetManager`, `mediaSession`, `_repeatMode`, `_shuffleModeEnabled`, `queueCoordinator`, `listeningHistory`, cast manager, Device Connect manager, Discord RPC, Listen Together manager.

**[FACT]** Service enablement is **gated by onboarding** (`App.setPlaybackServicesEnabled`), and `PlayerConnection.ensureConnected()` binds with `putExtra("internal_bind", true)`.

**[FACT]** Documented in `docs/android-startup.md` (11.7 KB) — service binding and startup order are a documented, non-obvious area.

### 4.3 MediaSession

**[FACT]** `mediaSession` is a **`MediaLibrarySession`** (Media3), created in `setupMediaSession()` (line ~884):

```kotlin
override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession
mediaSession = ... .setSessionCommand(MediaSessionConstants.CommandAddToQueue) ...
```

**[FACT]** Custom session commands are registered for: `CommandAddToQueue`, `CommandToggleLike` (line 2088), `CommandToggleShuffle` (2099), `CommandToggleRepeat` (2128), `CommandToggleAddToTargetPlaylist` (2139), `CommandToggleStartRadio` (2148).

**[FACT]** External controller authorisation is explicit: `isAuthorizedExternalMediaController(controller)`, `isAssistantController(controller)`, and legacy-controller handling in `onConnect` (line ~2953).

**[FACT]** `MediaSessionPlayer.kt` (57 KB) provides `setTerminalError(...)`, `synchronizeMediaSessionQueue(replacesQueue)`.

**[FACT]** `MediaButtonReceiver` from `androidx.media3.session` is declared for `android.intent.action.MEDIA_BUTTON`.

### 4.4 Notification and lock-screen controls

**[FACT]** Uses Media3 `DefaultMediaNotificationProvider` (imported in `MusicService.kt`) plus a custom **`PromotedMediaNotificationProvider.kt`** (5,567 B) for promoted notifications (`POST_PROMOTED_NOTIFICATIONS` permission).

**[FACT]** A full set of notification icons ships in `androidApp/src/main/res/drawable/`: `ic_notification_play`, `_pause`, `_skip_next`, `_skip_previous`, `_repeat`, `_repeat_one`, `_repeat_off`, `_shuffle_on`, `_heart`, `_heart_outline`, `_queue_add`, `_playlist_add`, `_radio`, `_close`.

**[FACT]** `mediaSession?.setMediaButtonPreferences(...)` is invoked (≈line 927), giving explicit ordered media-button layout. `docs/development.md` §Android Auto: "System media controls place Like beside Previous and Repeat beside Next. Repeat cycles off, all and one."

**[FACT]** `MediaArtworkProvider` (8,498 B) is an **exported** ContentProvider (`${applicationId}.media-artwork`) so media clients and widgets can load artwork; the manifest comments that it "checks callers and serves only approved artwork".

### 4.5 Audio focus

**[FACT]** Audio focus is delegated to ExoPlayer: `.setAudioAttributes(playbackAudioAttributes, role.handlesAudioFocus)` and `candidate.setAudioAttributes(playbackAudioAttributes, true)` (lines 403, 2213, 2735). `playbackAudioAttributes` is built with `contentType = C.AUDIO_CONTENT_TYPE_MUSIC`, `usage = C.USAGE_MEDIA`.

**[FACT]** Additional policy modules exist: `AudioOutputDiagnostics.kt`, `AudioOutputRecovery.kt`, `TimestampAudioOutput.kt`, `AudioPlayoutTracker.kt`, `SystemAudioEffects.kt`, `BluetoothA2dpMonitor.kt`, `PauseOnMuteController` (in `shared/playback`).

**[FACT]** `docs/playback.md`: "**Pause when media is muted** (Android and iOS) responds only to an unmuted-to-muted media-volume transition during playback."

**[INFERENCE]** Audio focus is not a custom implementation; it is ExoPlayer's built-in handleAudioFocus. A replacement UI must **not** re-implement focus handling, and must preserve the `AudioAttributes` used.

### 4.6 Queue management

**[FACT]** Queue logic is split between a portable shared model and an Android coordinator:

| Layer | File | Size |
|---|---|---|
| Portable queue model | `shared/.../playback/MusicQueue.kt` | 20,609 B |
| Queue persistence/checkpoint | `shared/.../playback/QueueCheckpointPersistence.kt` | 3,389 B |
| Queue snapshot | `shared/.../playback/StoredQueueSnapshot.kt` | 2,885 B |
| Android coordinator | `androidApp/.../playback/AndroidQueueCoordinator.kt` | **48,124 B** |
| Android transitions | `androidApp/.../playback/AndroidQueueTransitions.kt` | 33,457 B |
| Enqueue helper | `androidApp/.../playback/QueueEnqueue.kt` | 1,783 B |
| Pre-cache scheduler | `androidApp/.../playback/QueuePreCacheScheduler.kt` | 1,091 B |
| Radio bootstrap | `androidApp/.../playback/RadioQueueBootstrap.kt` | 894 B |

**[FACT]** `AndroidQueueCoordinator` methods include: `saveShuffleMode`, `restoreShuffleMode`, `buildPersistPlayerState`, `restorePersistedQueue`, `resetQueueSession`, `synchronizeMediaSessionQueue`, `replaceQueueSession`, `playQueue`, `playQueueFromRemote`, `extendPlaylistBeforeSkip`, `schedulePlaylistPage`, `playMix`, `bootstrapRecommendations`, `selectQueueChip`, `observeAutoLoadMore`, `tryStartPreloadedNextAtEof`, `advanceQueueAfterCurrent`, `extendRadioQueue`, `withQueueLoading`.

**[FACT]** Queue state is a `StateFlow<MusicQueueSnapshot>` on `PlayerConnection` (`val queueSnapshot: StateFlow<MusicQueueSnapshot>`).

**[FACT]** `docs/development.md` §Queue documents rich, opinionated semantics: Legacy shuffle default-on behaviour, "Prevent duplicate tracks in queue", reorder via drag, `Queue Undo` scoped to its queue session, "Add to queue"/"Play next", Start radio replacing the queue, shuffle persistence.

**[FACT]** Extensive queue tests exist: `QueueEnqueueTest`, `QueueEntryIdentityTest`, `QueuePlaybackRequestFlowTest`, `QueueUndoTest`, `RadioQueueBootstrapTest`, `PausedQueueSelectionRegressionTest`, `ShufflePersistencePolicyTest`, `StartupShufflePersistenceTest`, `AndroidRadioRepeatTest`.

**[INFERENCE]** Queue is the most behaviour-dense subsystem in the app. The Aeris "Queue screen is a new screen in the next design phase" decision (`DESIGN_GAPS.md`) is well aligned: the **engine already has a complete queue**; only presentation is missing. Aeris should present `queueSnapshot` and call existing coordinator methods, never re-implement ordering.

### 4.7 Playback state

**[FACT]** UI-facing state is exposed as StateFlows on `PlayerConnection`:

```kotlin
val queueSnapshot: StateFlow<MusicQueueSnapshot>
val playbackState: StateFlow<PlaybackState>
val canSkipPrevious: StateFlow<Boolean>
val canSkipNext: StateFlow<Boolean>
val loadError: StateFlow<String?>
val playbackPitchFlow: StateFlow<Float>
val listenTogetherPlaybackRequests: SharedFlow<ListenTogetherPlaybackRequest>
val videoPlayer: Player?
val audioSessionId: Int
```

and on the `AndroidPlaybackPlayer` interface:

```kotlin
val currentSong: StateFlow<SongItem?>
val isPlaying: StateFlow<Boolean>
val currentPosition: StateFlow<Long>
val bufferedPosition: StateFlow<Long>
val duration: StateFlow<Long>
val playbackStateFlow: StateFlow<Int>
val songQueue: StateFlow<List<SongItem>>
val queueState: StateFlow<MusicQueueState>
val currentMediaItemIndex: StateFlow<Int>
val shuffleEnabled: StateFlow<Boolean>
val playbackInstanceId: StateFlow<Long>
val currentPlaybackResource: StateFlow<PlaybackResource?>
val streamFailure: SharedFlow<AndroidPlaybackRecoveryRequest>
```

**[FACT]** `PlayerConnection` also exposes `LocalPlayerConnection` as a `staticCompositionLocalOf<PlayerConnection?>`, i.e. **Compose-level access already exists**.

**[INFERENCE]** This is the ideal Aeris integration contract: Aeris composables consume `currentSong`, `isPlaying`, `currentPosition`, `duration`, `queueSnapshot` and call `playSong`/`playQueue`/`togglePlayPause`. No engine change required.

### 4.8 Playback persistence

**[FACT]** `PersistPlayerState.kt` (6,092 B), `PlaybackPersistenceWriter`, `playbackPersistenceJson`, `decodePersistPlayerState`, `PlaybackPersistenceLifecycle`, `PlaybackPersistencePolicy.kt`, `shufflePersistencePolicy`.

**[FACT]** `docs/development.md` §Persistence: "Resume checkpoints run every 30 seconds during playback and immediately on pause, seek, queue or track change, completion and backgrounding or exit. An abrupt kill can lose one interval."

---

## 5. Streaming architecture

### 5.1 Catalog source architecture

**[FACT]** Catalog is **YouTube Music via InnerTube**, reached through an **external library**: `com.github.MetrolistGroup.innertubex:innertubex:v0.11.7` declared as `api(...)` in `shared/build.gradle.kts:443`. AGENTS.md states: "InnerTubeX is an external dependency maintained in a separate repository."

**[FACT]** The repository layer that talks to it is `shared/.../api/YouTubeRepository.kt` — **122,191 bytes**, the single largest non-UI file — plus a large parser family:

| File | Size | Role |
|---|---|---|
| `YouTubeRepository.kt` | 122 KB | Catalog operations facade |
| `YouTubeResponseParser.kt` | 42 KB | Generic response parsing |
| `YouTubeItemParser.kt` | 33 KB | Item extraction |
| `YouTubeSearchOperations.kt` | 29.6 KB | Search + continuation |
| `YouTubePlaylistEdits.kt` | 22.4 KB | Playlist mutations |
| `YouTubeBrowseOperations.kt` | 16.9 KB | Browse/explore |
| `YouTubeAlbumParser.kt` / `YouTubeArtistParser.kt` / `YouTubePodcastParser.kt` | 11–12 KB each | Typed parsers |
| `YouTubeAccountParser.kt`, `YouTubeHistoryParser.kt`, `YouTubeRadioParser.kt`, `YouTubePlaylistParser.kt`, `YouTubeSearchParser.kt` | 4–7 KB | Specialised parsers |

**[FACT]** InnerTube plumbing lives under `shared/.../youtube/{extraction, strategy, di, logging, benchmark, lyrics}` and `shared/.../api/{artwork, lastfm, listenbrainz, lyrics, musicvideo}`.

### 5.2 How metadata is obtained

**[FACT]** Flow is `YouTubeRepository` (InnerTube JSON) → typed parsers → `SongItem` / `AlbumItem` / `ArtistItem` / `PlaylistItem` in `shared/.../model` (24 files) → persisted to Room via `shared/.../db/entities/{SongEntity,AlbumEntity,ArtistEntity,PlaylistEntity,SongItemMapping}`.

**[FACT]** `SongItem` is the shared domain model imported everywhere (`com.metrolist.shared.model.SongItem`) and passed to playback (`PlayerConnection.playSong(song: SongItem, queue: List<SongItem>, startIndex, queueTitle, shuffleModeEnabled)`).

**[FACT]** Metadata caching: `CachedPlaybackMetadata.kt` (1,300 B) and `SongMetadataState.kt` (8,475 B).

**[FACT]** Auth: `shared/.../auth/{AuthManager.kt (11,845 B), YouTubeSession.kt, AccountSelection.kt, YouTubeSyncState.kt}`. `AuthManager().restorePersistedSession()` is called at startup.

### 5.3 Metadata → audio playback linkage

**[FACT]** The linkage is `StreamResolver`:

```kotlin
interface StreamResolver {
    suspend fun resolve(videoId: String, hints: ContentHints = ContentHints(),
                        audioQuality: AudioQuality = AudioQuality.AUTO,
                        sourceSong: SongItem? = null): PlaybackResource
    suspend fun refresh(...): PlaybackResource
    suspend fun prewarm()
    suspend fun clearPlaybackFailures(videoId: String)
    suspend fun invalidateNetworkScope(state: PlaybackNetworkState)
    suspend fun resetExtractionBackoff()
    suspend fun invalidateAttestation()
    suspend fun refreshPlayerConfigAfterStreamRejection(): Boolean
    suspend fun reportPlaybackFailure(videoId, clientName, responseCode, profileId, hints, category)
    suspend fun reportPlaybackSuccess(profileId, hints)
}
```

**[FACT]** `DefaultStreamResolver.kt` is **64,315 bytes** and is bound in Koin as

```kotlin
DefaultStreamResolver(
    extractor = InnerTubeExtractor(...),
    innerTube = innerTube,
    tokenProvider = tokenProvider,
    clientHealthTracker = benchmarkHealthTracker,
    playerConfigRefresh = { cipherService.refreshAfterStreamRejection() },
    musicVideoResolver = musicVideoResolver,
)
```

**[FACT]** The result type `PlaybackResource` carries everything playback needs:

```kotlin
data class PlaybackResource(
    val videoId: String, val url: String, val headers: Map<String, String>,
    val loudnessDb: Double?, val expiresAt: Instant?, ...
    val itag: Int?, val mimeType: String?, val codecs: String?, val bitrate: Int?,
    val sampleRate: Int?, val durationSeconds: Long?,
    val clientName: String, val profileId: String,
    val requireBoundedRange: Boolean, val useRangeChunks: Boolean, ...
    val sabrBootstrap: SabrBootstrap?, val sabrVideoBootstrap: SabrBootstrap?,
    val musicVideoId: String?, val musicVideoPositionMap: CounterpartPositionMap?,
    val isLive: Boolean,
)
```

with capability helpers `isSabr`, `hasDirectVideo`, `isDirectFile`, `hasVideo`, `networkUrl`, and `hasSameSabrAudio`.

**[FACT]** Local/offline path bypasses the network: `LocalAudioSource` is a Koin fun-interface supplied from `AudioCacheManager.getCachedPlaybackResource(song)`.

**[INFERENCE]** The engine boundary is clean: **metadata → `videoId` → `StreamResolver.resolve()` → `PlaybackResource` → ExoPlayer**. Aeris UI never needs to know how a stream is obtained. This is why the instruction "do not provide bypass or stream-extraction techniques" is satisfied architecturally: everything already goes through a maintained resolver.

### 5.4 Technical constraints and external dependencies

**[FACT]** Stream acquisition involves several fragile moving parts, each with its own module:

| Concern | Files | Observable design intent |
|---|---|---|
| PoToken / attestation | `PageBoundPoTokenMinter.kt` (9.7 KB), `PageBoundPoTokenJavaScriptRuntime.kt`, `WebPoTokenHealth.kt`, `TokenFailureCooldown.kt`, `PoTokenService` (own `:potoken` process) | Tokens can expire or fail; health tracked |
| SABR streaming | `SabrPlaybackStreams.kt`, `SabrStreamingToken.kt`, `SabrCachePolicy.kt`, `SabrPlaybackCache.kt`, `SabrDownloadRenewal.kt`, `SabrAudioFetch.kt` | Newer protocol needs custom handling |
| Client rotation / health | `ClientHealthTracker.kt`, `ContentAwareFallbackStrategy` | Multiple client profiles tried |
| Cooldowns/backoff | `ExtractionCooldown.kt` (7.3 KB), `TokenFailureCooldown.kt`, `resetExtractionBackoff()` | Failures deliberately throttled |
| Diagnostics | `PlaybackDiagnosticDetails.kt` (14 KB), `PlaybackEventLog.kt`, `PlaybackEventBuffer.kt` | Heavy instrumentation implies real-world instability |
| Player config refresh | `MetrolistPlayerConfigRepository.kt`, `cipherService.refreshAfterStreamRejection()` | Server-side config can change |
| Video counterpart mapping | `MusicVideoResolver`, `CounterpartPositionMap`, `musicVideoPositionMap` | Audio/video sync is non-trivial |

**[FACT]** `contentLengthBytes`, `requireBoundedRange`, `useRangeChunks`, `rangeChunkSizeBytes` default `1_048_576L` — chunked range requests are first-class.

**[INFERENCE]** These controls are symptoms of an upstream service that changes without notice. Aeris inherits **all** of this instability and none of the control.

### 5.5 Stability and compatibility risks

| ID | Risk | Evidence | Impact on Aeris |
|---|---|---|---|
| S1 | InnerTubeX is an **external** repo pinned to `v0.11.7`; fixes require upstream releases or `-PuseLocalInnerTubeX` | [FACT] `shared/build.gradle.kts:443`, `settings.gradle.kts` includeBuild branch | Aeris cannot patch extraction locally without vendoring |
| S2 | PoToken/attestation failure modes | [FACT] `PoTokenService` in separate process; `invalidateAttestation()` | Playback can fail intermittently, device-dependent |
| S3 | Client-side A/B and config drift | [FACT] `MetrolistPlayerConfigRepository`, `refreshAfterStreamRejection()` | Behaviour changes without app release |
| S4 | SABR protocol handling must track upstream | [FACT] 6 SABR-specific modules | Future upstream changes break playback |
| S5 | RSS/bandwidth and range handling | [FACT] `PlaybackBandwidthMeter.kt`, `requireBoundedRange` | Offline/cache interactions |
| S6 | Region restrictions | [FACT] README: "YouTube Music is region-restricted" | Aeris inherits availability limits |
| S7 | ToS exposure | [FACT] README warning | Legal risk passes to Aeris |
| S8 | Heavy play-reporting logic (`YouTubePlaybackReporter.kt` 32.8 KB) | [FACT] | Account-safety and history behaviour must not be broken by UI work |

---

## 6. Database and data layer

### 6.1 Database

**[FACT]** **Room 3** (`androidx.room3:room3-runtime` `3.0.3`, KSP compiler), shared across platforms with `expect fun getDatabaseBuilder(context: Any? = null)` and `@ConstructedBy(MusicDatabaseConstructor::class)`. Android uses system SQLite; desktop JDBC; iOS bundled driver (`docs/development.md` §Persistence).

**[FACT]** `MusicDatabase.kt` declares `const val DATABASE_VERSION = 66`, `exportSchema = true`, and 25 entities:

```
SongEntity, ArtistEntity, AlbumEntity, PlaylistEntity, SongArtistMap, SongAlbumMap,
AlbumArtistMap, PlaylistSongMap, ImportTrackMatch, SearchHistory, FormatEntity,
LyricsEntity, Event, HistorySnapshot, HistoryStatExclusion, HistoryProvenance,
HistoryImportPolicy, RelatedSongMap, SetVideoIdEntity, PlayCountEntity,
RecognitionHistory, SpeedDialItem, PodcastEntity, CachedAudioEntity, PendingScrobble
```

plus 3 views: `SortedSongArtistMap`, `SortedSongAlbumMap`, `PlaylistSongMapPreview`.

**[FACT]** DAOs: `dao(): DatabaseDao`, `pendingScrobbleDao()`, `importTrackMatchDao()`, `speedDialDao()`; specialised DAOs in `db/daos/` (`CacheDao`, `DatabaseDao`, `HistoryDao`, `PlaylistDao`, `SongDao`, `SpeedDialDao`, `PendingScrobbleDao`, `ImportTrackMatchDao`).

**[FACT]** Migration infrastructure: `DatabaseMigrations.kt` (8 KB), `BooleanDefaultsMigration.kt` (12.2 KB), `DatabaseDowngradeException.kt`, `DATABASE_VERSION = 66`, and a dedicated test `AndroidDatabaseVersionTest.kt` plus `docs/development.md`: "Schema 62 and the historical Room 2 exports keep their identities, and migration tests build fixtures from those exports on every platform. Do not replace old exports."

### 6.2 Repository layer

**[FACT]** `shared/.../repository/` contains only lyrics code:

```
LyricsRepository.kt (74,939 B)
LyricsProviderSearch.kt
LyricsEditorAutosave.kt
```

**[INFERENCE]** There is **no general-purpose "MusicRepository"** abstraction. Data access is split between `YouTubeRepository` (remote) and direct DAO usage, with state holders in `shared/.../state/` (`SongLikeState.kt` **41.6 KB**, `AlbumLikeState.kt`, `ArtistSubscribeState.kt`, `PodcastLibrary.kt`, `SongMetadataState.kt`, `EpisodeListeningState.kt`, `GlobalYouTube.kt`).

**Aeris implication:** Aeris screens must read the **same repositories/state holders**, not invent new ones, or likes/subscriptions/offline state will desync.

### 6.3 ViewModels

**[FACT]** Two ViewModel locations:

- `androidApp/.../viewmodels/` — 19 files: `HomeViewModel`, `SearchViewModel`, `LibraryViewModel`, `PlaylistViewModel` (**49.5 KB**), `HistoryViewModel` (10.7 KB), `AlbumViewModel`, `ArtistViewModel`, `AccountViewModel`, `StatsViewModel`, `PlaybackViewModel`, `PlaybackBenchmarkViewModel`, `PlaylistSongOperations`, `AutoPlaylistPresentation`, `BrowseViewModel`, `FriendsViewModel`, `HomeSectionViewModel`, `AboutArtistViewModel`.
- `shared/src/commonMain/.../viewmodels/` — 24 files (cross-platform ViewModels used by desktop/iOS).

**[FACT]** ViewModel wiring is Koin (`viewModelsModule`), with Navigation-3 entry-scoped ViewModels (`DetailViewModelNavEntryDecorator.kt`) documented in `docs/development.md` §Navigation.

**[INFERENCE]** Several Android ViewModels are small (e.g. `HomeViewModel.kt` 448 B, `SearchViewModel.kt` 451 B) because the real work is in shared state/Content composables. Aeris can reuse those thin ViewModels or bypass them.

### 6.4 Cache

**[FACT]** `AudioCacheManager.kt` — **79,601 bytes** — is the cache/download core, with `androidApp/.../playback/{AudioCacheManager, LegacyAudioCache (13.6 KB), SabrPlaybackCache, SabrCachePolicy, CacheRetryPolicy, AudioStorageLock, DownloadedArtwork}`.

**[FACT]** `AudioCacheManager` is a Koin singleton constructed with context + database, and reconciles storage on startup (`reconcileStorage()`, `needsLegacyAudioImport()`, `repairDownloadedArtwork()`).

**[FACT]** Docs: `docs/audio-cache.md` (8.2 KB) covers safety; `docs/development.md` covers backup/restore staging and limits (512 MiB DB, 600 MiB archive).

### 6.5 History

**[FACT]** Extensive history subsystem in `shared/.../db/`: `HistoryStore.kt` (22.8 KB), `HistoryStats.kt` (34.8 KB), `HistorySong.kt` (10.6 KB), `HistoryPlaylists.kt`, `HistoryDeletion.kt`, entities `Event`, `HistorySnapshot`, `HistoryStatExclusion`, `HistoryProvenance`, `HistoryImportPolicy`. Also `androidApp/.../playback/AndroidListeningHistory.kt` and `App/data/PlayHistoryRepository`.

**[FACT]** 48 test files under `shared/src/desktopTest/.../db` and `HistoryViewModelTest.kt` (19 KB) — history is well covered.

### 6.6 Favourites

**[FACT]** No dedicated "Favorites" entity. Likes are derived from `SongLikeState` (`shared/.../state/SongLikeState.kt`, 41.6 KB) and `PlayCountEntity`; albums via `AlbumLikeState`. Liked songs surface as a filter/collection in Library. `SongLikeState.recoverDatabaseLikes(get<MusicDatabase>())` runs at startup.

### 6.7 Playlists

**[FACT]** Entities `PlaylistEntity`, `PlaylistSongMap`, `PlaylistSongMapPreview` (view), plus `shared/.../db/{PlaylistSync.kt (9.6 KB), RemoteLibrarySync.kt, UploadedLibrarySync.kt, PlaylistSelection.kt, SpeedDialArtwork.kt}`. Android: `PlaylistViewModel.kt` (49.5 KB), `PlaylistSongOperations.kt`. Tests: `PlaylistReorderTest`, `PlaylistRemovalTest`, `PlaylistMutationLifecycleTest`, `PlaylistAutoDownloadTest`, `SavedPlaylistPaginationTest`, `PlaylistPlaybackTest`, `PlaylistAddOperationsTest`.

**[FACT]** `docs/development.md` §Queue: "Playlist database and YouTube edits commit the final order at drag end."

### 6.8 Download / offline

**[FACT]** Fully implemented:

| Component | File / size |
|---|---|
| Download manager | `SongDownloadManager.kt` (**34,280 B**), Koin singleton |
| Foreground download service | `DownloadService.kt` (4,883 B), `foregroundServiceType="dataSync"` |
| Queue persistence | `DownloadQueuePersistence.kt` |
| Notifications | `DownloadNotificationReceiver.kt`, channels `downloads`, `completed_downloads` |
| Offline availability | `shared/db/OfflineMedia.kt` (5.1 KB), `OfflineAlbum.kt`, `OfflineSongAvailability.kt` |
| Exported formats | `AacM4aExporter.kt`, `WebmOpusExporter.kt` |
| UI | `DownloadsScreen.kt` (15.5 KB), `StorageSettingsScreen.kt` (50 KB) |

**[FACT]** Tests: `SongDownloadManagerTest` (19 KB), `DownloadQueueStateTest` (23.9 KB), `DownloadServiceRestartRegressionTest`, `LegacyDownloadImportTest` (23.5 KB), `DownloadSpaceBudgetTest`, `OfflinePlaybackPolicyTest`.

**[INFERENCE]** Offline/download is a **complete**, heavily tested feature that Aeris should keep wholesale and merely re-skin. Note it is a gap in the Stitch design (`DESIGN_GAPS.md` G7), so the existing Metrolist download UI is the only available reference.

### 6.9 Settings persistence

**[FACT]** `shared/.../settings/Settings.kt` is **73,677 bytes**, accessed via `Settings.shared.<name>` (AGENTS.md mandates `PreferenceKeys.kt` for new keys). Backed by multiplatform-settings + DataStore. ~24 supporting files including `SettingEnums.kt`, `SecureSettingsKeys.kt`, `LegacySettingsMigration.kt` (25.3 KB), `PlatformSettings.kt`, `NavigationTabPreferences.kt`.

---

## 7. Aeris migration strategy

### 7.1 Constraints that shape the strategy

| Constraint | Source | Consequence |
|---|---|---|
| UI exists in **both** `shared` and `androidApp` | [FACT] Compose Multiplatform in `shared`; 126 KB `MobileApp.kt` | Must choose shared-vs-Android UI boundary explicitly |
| Core singletons injected by **Koin** | [FACT] `appModule`, `sharedModule` | New UI can consume engine without rewiring |
| Navigation is a **shared serializable model** | [FACT] `Screen.kt` | Adding an Aeris `Profile` route is a shared-code change |
| All user-facing text must be **resource-based** | [FACT] AGENTS.md; ~65 locales | Every Aeris string is a translation-catalogue entry |
| `MusicService` must stay **exact** | [FACT] `docs/android-startup.md`, `docs/development.md` | No refactor of service while doing UI |
| Design tokens are **dark-only, namedColors** | [FACT] `DESIGN_SYSTEM.md` | Override `MetrolistTheme`; disable dynamic colour for Aeris |

### 7.2 Recommended boundary

**[INFERENCE]** Recommended: **Android-presentation-first, shared-engine-stable.**

```
KEEP UNTOUCHED (engine)                          REPLACE (presentation)
─────────────────────────────────────────        ────────────────────────────────────
shared: api/  (YouTubeRepository, parsers)        androidApp: ui/*
shared: db/   (Room 66, DAOs, migrations)         androidApp: ui/screens/*
shared: playback/ (MusicQueue, timer, recovery)   androidApp: ui/theme/* → AerisTheme
shared: youtube/playback (StreamResolver)         androidApp: ui/component*, components/*
shared: model/, settings/, state/, auth/          androidApp: ui/menu/* (re-skin)
androidApp: playback/* (MusicService, Exo…)       (optionally) shared: ui/** later
androidApp: di/*                                  ← untouched
androidApp: widget/*  (optional keep)
```

**[FACT]** Supporting evidence that this boundary is safe: `PlayerConnection` is a Koin singleton exposing StateFlows; `LocalPlayerConnection` CompositionLocal already exists; `Screen` is independent of any composable; the theme is a single composable wrapper.

### 7.3 Components to preserve (do not rewrite)

| Component | Path | Reason |
|---|---|---|
| `MusicService` + `MediaLibrarySession` | `androidApp/.../playback/MusicService.kt` | Foreground playback, media notification, Android Auto, widgets, cast |
| `ExoPlaybackPlayer` / `MediaSessionPlayer` | `androidApp/.../playback/` | ExoPlayer + audio focus + offload + recovery |
| `AndroidQueueCoordinator` / `AndroidQueueTransitions` | `androidApp/.../playback/` | 80 KB of queue semantics with 9+ test suites |
| `PlayerConnection` | `androidApp/.../playback/` | UI↔service bridge, StateFlows |
| `StreamResolver` / `DefaultStreamResolver` | `shared/.../youtube/playback/` | Stream acquisition; never reimplement |
| `YouTubeRepository` + parsers | `shared/.../api/` | Catalog + metadata |
| `MusicDatabase` (66) + migrations + DAOs | `shared/.../db/` | User library integrity |
| `AudioCacheManager`, `SongDownloadManager`, `DownloadService` | `androidApp/.../playback/` | Offline feature |
| `SongLikeState`, `AlbumLikeState`, `ArtistSubscribeState` | `shared/.../state/` | Likes/subscriptions consistency |
| `Settings` | `shared/.../settings/` | ~74 KB of user prefs |
| Koin modules | `androidApp/.../di/` | Wiring |
| `AppLocale` | `androidApp/.../locale/` | Locale handling per AGENTS.md |
| Resource catalogues | `shared/src/commonMain/composeResources/values*/` | Translations |

### 7.4 Components to replace (Aeris presentation)

| Layer | Current | Aeris replacement |
|---|---|---|
| Theme | `MetrolistTheme` → `MaterialExpressiveTheme` + dynamic colour | `AerisTheme` from `DESIGN_SYSTEM.md`: dark-only `darkColorScheme` with `namedColors`, Plus Jakarta Sans + Inter typography, Aeris shapes/spacing |
| App shell | `ui/MetrolistApp.kt` (152 KB) | `AerisApp` scaffold + `AerisBottomNav` (4 items) + `AerisMiniPlayer` + insets |
| Navigation chrome | `MetrolistNavigationScaffold` (`ui/Navigation.kt`) | Aeris shell; keep Navigation 3 host |
| Screens | `ui/screens/*` (Home, Search, Library, Playlist, Album, Artist, Settings…) | 11 Aeris screens from `IMPLEMENTATION_HANDOFF.md` §2 |
| Player UI | `ui/components/MiniPlayer.kt` (60.9 KB), shared `ui/player/*` | `AerisMiniPlayer`, `AerisScrubber`, Aeris Now Playing |

**[FACT]** Note `MiniPlayer.kt` is 60,883 bytes and the shared player is a persistent `BottomSheet` (`docs/development.md` §Player: "Android and the shared iOS host keep the mini player and full player in one persistent `BottomSheet`"). **[INFERENCE]** Replacing it is the highest-effort single UI item; a pragmatic first step is to restyle the existing sheet rather than replace the gesture architecture.

### 7.5 How to swap UI without breaking the engine

Ordered, verifiable steps (each independently reviewable per AGENTS.md "one task per PR"):

1. **Add `AerisTheme` alongside `MetrolistTheme`.** Do not delete the old theme. Switch the root call site only.
2. **Add Aeris components in a new package** (e.g. `androidApp/.../ui/aeris/`). Do not modify `shared/ui/components` yet.
3. **Add a `Profile` route** to `Screen.kt` — [FACT] it does not exist. Minimal shared change, required by the Aeris nav spec.
4. **Replace screens one at a time**, each still consuming `PlayerConnection` / state holders via Koin. Old screen files stay until the replacement is verified.
5. **Replace the shell last for a given screen**, so the mini player and bottom nav can be validated against a working screen first.
6. **Never touch** `playback/`, `di/`, `db/`, `api/`, `youtube/playback/` during presentation work.
7. **Each step must build**: `:androidApp:assembleDebug` + `:androidApp:testDebugUnitTest` + ktlint.

### 7.6 Risks specific to the migration

| Risk | Mitigation |
|---|---|
| Aeris strings break translation rules | English only in `shared/src/commonMain/composeResources/values/strings.xml`; never touch `values-*` (AGENTS.md, `docs/strings.md`) |
| Shared UI edits break desktop/iOS | Keep replacement inside `androidApp` for phase 1; treat `shared/ui` as frozen |
| Dark-only token set conflicts with existing light/dynamic theme | Provide `AerisTheme` that forces dark scheme; keep the setting path intact but ignored by Aeris |
| Mini player replacement breaks player sheet/insets | Reuse `MiniPlayerInsets.kt` logic and insets contract; verify PiP and expanded player |
| Navigation-3 route removal breaks deep links | Keep all existing `Screen` entries; only add `Profile` |
| Onboarding gate disables playback services | Aeris onboarding must call `App.completeOnboarding(...)` |
| Removing widget/media-notification icons | They are engine-facing; keep or replace 1:1 |
| GPL violation on distribution | Publish Aeris source under GPL-3.0; retain copyright headers and attribution |

---

## 8. Risks and limitations

### 8.1 Licence — GPL-3.0

**[FACT]** `LICENSE` is GNU GPL v3. **[INFERENCE]** If Aeris is distributed (store, sideload, internal build to third parties), it must be licensed GPL-3.0, ship the licence text, and offer corresponding source. Aeris branding cannot be used to hide GPL provenance; existing copyright headers (e.g. `Metrolist Project (C) 2026 — Licensed under GPL-3.0`) must be preserved per AGENTS.md ("Preserve attribution, provenance, license notices").

### 8.2 Terms of service

**[FACT]** README carries an explicit warning: "The use of Metrolist to access YouTube Music may violate YouTube's Terms of Service. You use Metrolist at your own risk." **[INFERENCE]** Aeris inherits this exposure entirely; it is a product/legal decision outside the codebase.

### 8.3 Streaming fragility (highest technical risk)

Covered in §5.5. Summary: extraction is external (InnerTubeX), protocol evolves (SABR), attestation is device- and time-sensitive (PoToken), and the codebase extensively instruments failures because they happen.

### 8.4 Dependency currency

**[FACT]** Most core dependencies are pre-release: AGP `9.5.1`, Kotlin `2.4.21`, media3 `1.12.0-alpha02`, nav3 `1.3.0-alpha04`, `navigationevent` `1.2.0`, Compose `1.13.0-beta02`, activity `1.14.0-alpha03`, lifecycle-process `2.12.0-alpha05`, room `3.0.3`, koin `4.3.0-Beta1`, protobuf-java `4.37.0-RC1`, sqlite-bundled `2.8.0-alpha03`, androidxTest `1.8.0-alpha03`. **[INFERENCE]** Aeris must accept frequent upstream churn; a fork that diverges heavily becomes expensive to rebase.

### 8.5 Code-size concentration

**[FACT]** A few files dominate: `ExoPlaybackPlayer.kt` (184 KB), `MusicService.kt` (168 KB), `MetrolistApp.kt` (152 KB), `YouTubeRepository.kt` (122 KB), `SearchContent.kt` (104 KB), `MobileApp.kt` (126 KB), `BackupRestoreScreen.kt` (99 KB), `ArtistScreen.kt` (89 KB), `AudioCacheManager.kt` (80 KB), `LyricsRepository.kt` (75 KB), `Settings.kt` (74 KB). **[INFERENCE]** Editing near these is error-prone; UI work should avoid them.

### 8.6 Multi-platform surface

**[FACT]** `desktopApp` and `iosApp` exist and share `shared`. **[UNKNOWN]** Whether Aeris ships desktop/iOS. If not, the shared UI can be deleted — a large, separate project. If yes, all Aeris UI must be Compose Multiplatform, not Android-only.

### 8.7 Untested areas / verification limits

| Area | Status |
|---|---|
| Live stream resolution | [FACT] opt-in tests only: `RUN_LIVE_INNERTUBE_CLIENT_TESTS`, `RUN_LIVE_INNERTUBE_PLAYBACK_MATRIX`, `RUN_LIVE_INNERTUBE_CLIENT_BENCHMARKS`; "Live YouTube tests are opt-in and never run in CI" |
| Audio offload / PCM fallback on hardware | [UNKNOWN] needs device |
| Android Auto / Automotive | [UNKNOWN] needs head unit or DHU |
| Cast (Google Cast, F-Cast, SONOS, DLNA) | [UNKNOWN] needs devices |
| iOS playback | [UNKNOWN] needs macOS + Xcode |
| Widgets rendering | [UNKNOWN] needs device |
| Visual parity with Stitch screenshots | [UNKNOWN] no automated pixel comparison |

**[FACT]** AGENTS.md forbids coded UI tests ("Do not add or maintain coded UI tests"), so Aeris visual verification is manual against `docs/stitch-handoff/` screenshots.

### 8.8 Rejected-feature policy

**[FACT]** AGENTS.md lists rejected features including "Liquid Glass UI", "Audio visualizers", "Custom app icons", "Multiple queues", "Other streaming services as music-playback backends", "A web/browser client".

**Aeris implications [INFERENCE]:**
- A single-queue design is already mandated — matches `DESIGN_GAPS.md` A1/A7 (Queue is a sheet, not a second queue).
- No audio visualizers may be added to the Aeris player.
- "Custom app icons" are rejected; the many `MainActivity*` icon aliases already exist, but Aeris should not add more.
- Aeris must remain a YouTube Music client; adding a second backend is out of policy.

---

## 9. Build and testing instructions

### 9.1 Prerequisites

**[FACT]** From `docs/development.md` and Gradle config:

| Requirement | Value / note |
|---|---|
| JDK | **Eclipse Temurin 25**, vendor **ADOPTIUM** required (`java.toolchain.vendor = JVMVendorSpec.ADOPTIUM`); bytecode target 21 |
| Gradle | wrapper 9.8.2 (use `./gradlew`) |
| Android SDK | `compileSdk 37` (minor 1), `targetSdk 37`, `minSdk 24`; set `sdk.dir` in untracked `local.properties` |
| NDK | `30.0.16248370` (auto-installed by `buildOpusJni` if missing) |
| CMake | needed for `opusDecoder` JNI |
| Provisioning | `./scripts/deps.sh` works on **Linux/macOS only**; **on Windows install JDK + SDK manually** (`docs/development.md` states the script rejects Windows) |
| Protobuf | `metroproto` submodule must be initialised (`.gitmodules`); errors → `./gradlew :shared:desktopTest` regenerates codecs |

### 9.2 Build the APK

**[FACT]** `docs/development.md` §Android:

```bash
./gradlew :androidApp:assembleDebug
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

Notes [FACT]:
- Universal APK only; **ABI splits unsupported**.
- Release APK requires `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` env vars or signing config is `null`.
- `assemble{Debug,Release,Benchmark}` are `finalizedBy` a `Verify*ComposeResources` task that asserts Compose string resources are in the APK.
- A custom `GenerateAndroidStringsTask` builds a **generated Android string subset** from `shared/src/commonMain/composeResources/values*/strings.xml` and fails the build if a referenced key is missing English.
- Debug builds use `applicationIdSuffix=".debug"` → package `com.metrolist.music.debug`.

### 9.3 Run unit tests

**[FACT]** `docs/checks.md` canonical Android command:

```bash
./gradlew :androidApp:assembleDebug :androidApp:lintDebug :androidApp:testDebugUnitTest \
          :shared:testAndroidHostTest :androidApp:ktlintCheck
```

**[FACT]** Desktop/shared:

```bash
./gradlew :desktopApp:build :shared:desktopTest :shared:ktlintCheck :listenTogetherProto:ktlintCheck
```

**[FACT]** iOS: `./gradlew :shared:iosSimulatorArm64Test` (macOS only).

**[FACT]** Test framework: JUnit 4 (`junit4 = "4.13.2"`) + `robolectric 4.17` + `kotlinx-coroutines-test` + `ktor-client-mock` + `multiplatform-settings-test`. Android tests configure `jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")`.

**[FACT]** Formatting: ktlint `1.8.0` via plugin `14.2.0`, applied to **all subprojects**; generated dirs excluded.

**[FACT]** Live YouTube tests are **opt-in** and never run in CI (`docs/checks.md`, `shared/build.gradle.kts` env-gated).

### 9.4 Install to a physical Android device

```bash
# 1. Verify the device is visible and authorised
adb devices

# 2. Build
./gradlew :androidApp:assembleDebug

# 3. Install (debug variant, package com.metrolist.music.debug)
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk

# 4. Launch
adb shell am start -n com.metrolist.music.debug/com.metrolist.android.MainActivity
```

**[INFERENCE]** Manual checks worth running on Aeris UI changes (not automatable per AGENTS.md):
- Onboarding completes → `MusicService` becomes enabled (playback works).
- Playback continues with screen off / app backgrounded; notification and lock-screen controls function.
- Bluetooth/USB audio route change; audio focus loss/duck (another app plays).
- Mini player ↔ expanded player sheet gesture; insets with 3-button vs gesture navigation.
- Rotation and PiP.
- Locale change (Aeris strings render from resources; no hardcoded English).
- Queue reorder, shuffle modes, repeat modes.

### 9.5 Existing test coverage map

**[FACT]** Most-covered domains (by file count) — these are the regression nets that protect the engine while UI changes land:

| Domain | Representative tests |
|---|---|
| Playback engine | `ExoPlaybackPlayerTest` (66 KB), `MediaSessionPlayerTest` (**99.7 KB**), `MediaButtonIconsTest`, `MediaSessionTimelineTest`, `MediaSessionReplacementRegressionTest` |
| Queue | `QueueEnqueueTest`, `QueueUndoTest`, `QueueEntryIdentityTest`, `QueuePlaybackRequestFlowTest`, `RadioQueueBootstrapTest`, `ShufflePersistencePolicyTest` |
| Cache/download | `DownloadQueueStateTest` (23.9 KB), `SongDownloadManagerTest`, `AudioCachePromotionTest`, `AudioCachePublicationTest`, `SabrCachePolicyTest` |
| Automotive | `AutomotiveBrowseTest` (**82.9 KB**), `AutomotiveQueuePolicyTest`, `AutomotiveMediaIdsTest`, `AutomotiveCommandPolicyTest` |
| API/parsing | 48 files under `commonTest/.../api` |
| DB/migrations | 48 files under `desktopTest/.../db`, `RoomDatabaseSnapshotTest`, `AndroidDatabaseVersionTest` |
| Lyrics | 28 files under `commonTest/.../api/lyrics` |
| ViewModels | 34 files under `commonTest/.../viewmodels`; Android `PlaylistReorderTest`, `HistoryViewModelTest` (19 KB) |
| Device Connect | 14 + 9 + 6 files |
| Listen Together | codec tests in `commonTest`/`jvmSharedTest` |

**[FACT]** Total automated test files ≈ **881** across shared/android/desktop.

---

## 10. Recommended implementation order

**[INFERENCE]** Ordered to keep the engine provably intact and to satisfy AGENTS.md's one-task-per-PR rule. Each step is separately buildable and reviewable.

### Phase 0 — Groundwork (no UI change)

1. **Decide platform scope**: Android-only vs multi-platform. *This gates everything* (§1.5, §8.6).
2. **Confirm licence and distribution posture** (GPL-3.0 compliance, branding, provenance headers). §8.1.
3. **Establish a device/emulator verification checklist** for the manual checks in §9.4.
4. **Baseline the build**: run the full `docs/checks.md` Android command on untouched `main` and record results. No changes.

### Phase 1 — Token layer (presentation only)

5. Add `AerisColors` / `AerisTypography` / `AerisSpacing` / `AerisRadius` / `AerisElevation` from `DESIGN_SYSTEM.md` §3–6.
6. Add `AerisTheme` (dark-only `darkColorScheme`, Plus Jakarta Sans + Inter resources) **alongside** `MetrolistTheme`; switch only the root call site.
7. Bundle the two font families as Compose resources; verify no hardcoded type anywhere.

*Verification:* one screen's text/surface previewed against a Stitch screenshot; existing tests still pass; ktlint clean.

### Phase 2 — Global components (no full screen yet)

8. `AerisBottomNav` — 4 fixed destinations (Home, Search, Library, Profile).
9. `AerisMiniPlayer` — docked, spec from `IMPLEMENTATION_HANDOFF.md` §6.1. Prefer restyling the existing **`BottomSheet` player architecture** first (per §8.5) rather than replacing gestures.
10. `AerisScaffold` — insets `nav bar + 64 + 72 + 8`.
11. Shared primitives: `AerisTrackRow`, `AerisCard`, `AerisSectionHeader`, `AerisChip`, `AerisButton`, `AerisScrubber`.

*Verification:* shell renders with dummy content; insets correct in both navigation modes; player sheet still expands/collapses.

### Phase 3 — Navigation enabler

12. **Add `Profile` route to `Screen.kt`** — [FACT] it does not exist; Aeris requires it. This is the only mandatory `shared` navigation change in phase 1–3.
13. Wire Aeris nav to the existing Navigation 3 host and `Navigator`; keep every existing `Screen` entry and deep link intact.

### Phase 4 — Core screens (P0, one PR each)

14. **Home** (Stitch `47df835b589e4cc1b7f8833d97a81b9e`).
15. **Library** (`caf1450fac564baca584e9b3d5effda5`).
16. **Search** (`350935ad01a243b7896030e2cef34153`) — pre-query state only; results state is a design gap.
17. **Now Playing** (`e704437cf42b40aca8e7fdd128a0cba4`) — full-screen, no shell nav; must reuse `PlayerConnection` state and not reimplement seek/repeat/shuffle.

### Phase 5 — Account & settings (P1)

18. **Profile / Account Dashboard** (`b7681881fbda4ccd94cd9a851035d1de`).
19. **Sign In** (`5c58b19abca34b5e93ffe8d8d26e9c81`) and **Create Account** (`f8bf971815c9458fbc54c7c96c68c4a8`) — must preserve `AppLocale` and existing auth providers.
20. **Audio Settings** (`54f186e9a2b8492e99c4813f24096723`) — bind to existing `EqualizerProfiles` / `EqualizerAudioProcessor` / `NormalizationAudioProcessor`; do not create a parallel EQ.
21. **Account Welcome** (`4c28c541f49043b8b95700aab0a53527`) as onboarding/empty state — must call `App.completeOnboarding(...)` so playback services enable.

### Phase 6 — Remaining designed screens (P2/P3)

22. **Device Management** (`9d115636b5324190ad39ab782281ed3c`).
23. **Listening Insights** (`e7311503f04442aba6a8c6748f2f3af4`) — pending product decision (Stitch `A9`); note Statistics already exists in Metrolist (`StatisticsScreen.kt` 48 KB).

### Phase 7 — Blocked on new design (do not start)

24. **Queue screen** — engine complete (`queueSnapshot`, `AndroidQueueCoordinator`); presentation awaits the next Stitch design phase (`DESIGN_GAPS.md` G1).
25. **Album / Artist / Playlist detail** — engine complete (`AlbumScreen` 22.9 KB, `ArtistScreenHost` 18.4 KB, `PlaylistScreen` 56.2 KB in `androidApp`; shared versions larger); presentation awaits design (`G3`–`G5`).
26. **Settings (non-audio), Lyrics, Download/Offline UI, Empty/Error states** (`G2`, `G6`–`G8`).

### Ordering rules

- Never start a screen before its global components exist (mini player and nav are used by 10 screens).
- Never modify `playback/`, `di/`, `db/`, `api/`, `youtube/playback/` in the same PR as UI work.
- Every user-facing string goes to `values/strings.xml` (English only) — no exceptions.
- Run `docs/checks.md` Android command before requesting review; report actual results.
- Do not commit, push, merge or bump `appVersion` without explicit human approval (AGENTS.md).

---

## Appendix A — Key files reference

| Concern | File | Size |
|---|---|---|
| App entry | `androidApp/.../App.kt` | — |
| Activity | `androidApp/.../MainActivity.kt` | 19,460 B |
| Android manifest | `androidApp/src/main/AndroidManifest.xml` | — |
| DI | `androidApp/.../di/AppModule.kt`, `ViewModelsModule.kt` | — |
| Navigation model | `shared/.../ui/navigation/Screen.kt` | 5,168 B |
| Navigation scaffold | `androidApp/.../ui/Navigation.kt` | 13,825 B |
| Shared navigation scaffold | `shared/.../ui/navigation/AdaptiveNavigationScaffold.kt` | 37,311 B |
| App shell UI | `androidApp/.../ui/MetrolistApp.kt` | 151,920 B |
| Theme | `androidApp/.../ui/theme/Theme.kt` | 7,163 B |
| Shared theme | `shared/.../ui/theme/CommonTheme.kt`, `Typography.kt`, `Shapes.kt` | 9,780 / 6,073 / 1,616 B |
| Playback service | `androidApp/.../playback/MusicService.kt` | 168,287 B |
| Player impl | `androidApp/.../playback/ExoPlaybackPlayer.kt` | 183,950 B |
| Player interface | `androidApp/.../playback/AndroidPlaybackPlayer.kt` | 8,473 B |
| Media session player | `androidApp/.../playback/MediaSessionPlayer.kt` | 57,231 B |
| UI↔service bridge | `androidApp/.../playback/PlayerConnection.kt` | 66,187 B |
| Queue coordinator | `androidApp/.../playback/AndroidQueueCoordinator.kt` | 48,124 B |
| Queue model | `shared/.../playback/MusicQueue.kt` | 20,609 B |
| Stream resolver interface | `shared/.../youtube/playback/StreamResolver.kt` | 2,044 B |
| Stream resolver impl | `shared/.../youtube/playback/DefaultStreamResolver.kt` | 64,315 B |
| Playback resource model | `shared/.../youtube/playback/PlaybackResource.kt` | 3,872 B |
| Catalog repository | `shared/.../api/YouTubeRepository.kt` | 122,191 B |
| Database | `shared/.../db/MusicDatabase.kt` | 12,186 B |
| Cache manager | `androidApp/.../playback/AudioCacheManager.kt` | 79,601 B |
| Download manager | `androidApp/.../playback/SongDownloadManager.kt` | 34,280 B |
| Settings | `shared/.../settings/Settings.kt` | 73,677 B |
| Likes state | `shared/.../state/SongLikeState.kt` | 41,618 B |
| Android strings task | `androidApp/build.gradle.kts` (`GenerateAndroidStringsTask`) | — |
| Version catalogue | `gradle/libs.versions.toml` | — |

## Appendix B — Fact / inference / unknown ledger

### Verified facts (selected)

- Repo `MetrolistGroup/Metrolist`, branch `main`, commit `bc6c185094e921e54c21e970fa01b964e3c1eb0b`, GPL-3.0, 2,424 Kotlin files.
- Modules: `shared`, `listenTogetherProto`, `opusDecoder`, `androidApp`, `desktopApp` (no `:iosApp` include).
- Koin started in `App.onCreate` with `coreModule, sharedModule, appModule`.
- Media3 `1.12.0-alpha02`; `MusicService : MediaLibraryService`; `MediaLibrarySession`; `DefaultMediaNotificationProvider` + `PromotedMediaNotificationProvider`.
- Navigation 3 with `@Serializable sealed class Screen : NavKey`; **no `Profile` route exists**.
- Room 3, `DATABASE_VERSION = 66`, 25 entities, 3 views, `exportSchema = true`.
- `StreamResolver` is an interface; `DefaultStreamResolver` is 64,315 B; InnerTubeX pinned at `v0.11.7`.
- Android `minSdk 24` / `targetSdk 37` / `compileSdk 37`, Java toolchain 25 (ADOPTIUM), `applicationId com.metrolist.music`.
- ~881 test files; live YouTube tests opt-in only.
- `docs/checks.md` canonical Android command and `docs/development.md` build commands as quoted.

### Inferences (reasoned, not stated by code)

- Replacing presentation is lower-risk than replacing the engine, given the size ratio and interface seams.
- The `shared` cross-platform UI makes a "replace all UI" plan structurally larger than it appears.
- Queue semantics are the densest behaviour and should not be reimplemented.
- Aeris should be Android-presentation-first to avoid desktop/iOS regression.
- Streaming instability is inherited in full and is the dominant long-term risk.

### Unknown (not determinable from source)

- Whether Aeris ships Android-only or multi-platform.
- Aeris distribution channel and whether GPL source publication is acceptable.
- Real-device audio offload, Bluetooth, PiP, widget and Android Auto behaviour.
- Current live-service success rate of stream resolution.
- Whether Aeris keeps `com.metrolist.music` applicationId and Metrolist deep-link hosts.
- Product decision on `Listening Insights` (Stitch A9) and on `Device Management` (Stitch A10).
- Target visual-parity tolerance with Stitch screenshots.

---

*Audit is read-only. No source file, Gradle configuration, dependency, MCP/Stitch setting or app code was modified to produce this report. No UI implementation was started.*
