# Aeris Music 2.0 — Phase 0 Audit

Tanggal audit: 2026-11-25  
Basis yang diperiksa: checkout `D:\AERIS` (`MetrolistGroup/Metrolist`), branch `main`  
Status: **READ-ONLY audit selesai; implementasi Aeris 2.0 belum dimulai.**

## Ringkasan proyek

Basis saat ini bukan checkout ViMusic murni, melainkan fork/lanjutan Metrolist yang telah berkembang menjadi klien YouTube Music multiplatform: Android, desktop, dan iOS. Target platform yang terdokumentasi: Android 7+, iOS 17+, Windows 10+, macOS 15+, Linux.

Repository memiliki perubahan lokal besar yang harus dianggap sebagai pekerjaan pengguna: `git status` melaporkan sekitar 146 file modified dan 40 untracked. Tidak ada perubahan yang dilakukan pada project lama.

Build konfigurasi berhasil dievaluasi dengan `./gradlew projects --no-daemon` menggunakan Gradle 9.8.2. Project terdeteksi:

- `:androidApp`
- `:desktopApp`
- `:shared`
- `:listenTogetherProto`
- `:opusDecoder`

## Struktur arsitektur

### Modul

| Modul | Peran |
|---|---|
| `shared` | Logika lintas platform, UI Compose Multiplatform, state/viewmodel, API, database, persistence, playback abstraction. |
| `androidApp` | Host Android, UI Android, lifecycle, Media3/ExoPlayer, MediaSession, service, widget, Android-specific DI. |
| `desktopApp` | Host desktop JVM/Compose Desktop, windowing, native integration, FFmpeg, packaging. |
| `iosApp` | Host Swift/Xcode; implementasi shared iOS berada di source set `shared/src/iosMain`. |
| `listenTogetherProto` | Protobuf JVM untuk fitur Listen Together. |
| `opusDecoder` | Vendored Media3/libopus JNI decoder. |
| `metroproto` | Submodule protokol upstream; dokumentasi menyatakan tidak dimodifikasi di checkout ini. |

### Source-set strategy

Kode reusable berada terutama di `shared/src/commonMain`. Integrasi JVM/Android/iOS dipisah melalui `commonMain`, `jvmSharedMain`, `androidMain`, `desktopMain`, `iosMain`, serta test source set terkait. Pola ini cocok untuk tujuan multiplatform, tetapi meningkatkan biaya build, debugging, dan koordinasi API platform.

### Dependency injection

Koin digunakan pada shared, Android, dan desktop. Registrasi berada di modul DI platform serta `shared/.../youtube/di/SharedModule.kt`.

## Sistem UI

UI menggunakan Kotlin Compose Multiplatform dan Material 3/Material 3 Adaptive, dengan Compose compiler. Android dan desktop memiliki host UI masing-masing; banyak komponen reusable ada di `shared/src/commonMain/kotlin/com/metrolist/shared/ui`.

Checkout mengandung lapisan UI Aeris yang belum terpisah sebagai project baru, antara lain:

- `androidApp/src/main/kotlin/com/metrolist/android/ui/aeris/`
- `androidApp/src/main/kotlin/com/metrolist/android/ui/theme/aeris/`

Artinya, branding/UI Aeris saat ini sudah bercampur dengan basis Metrolist pada working tree. Ini harus diperlakukan sebagai input analisis, bukan fondasi bersih untuk refactor langsung.

## Navigation

Navigation memakai AndroidX Navigation 3 (`navigation3-runtime`, `navigation3-ui`) dan Navigation Event. Shared `Screen`/navigator menyimpan route dan back stack; Android memakai `NavDisplay`, entry provider, retained root navigation, predictive back, serta adaptive layouts. Desktop memakai navigator/page host yang sama secara konsep tetapi tidak memakai `toEntries`; iOS memiliki host Swift dengan shared Compose entry point.

Kekuatan: state/back-stack retention dan adaptive navigation sudah matang. Risiko: coupling navigation dengan player, ViewModel scope, insets, dan banyak mode layout membuat penggantian UI besar berisiko.

## Playback engine

Android memakai AndroidX Media3/ExoPlayer (`media3-common`, `media3-exoplayer`, HLS, datasource, UI, inspector, session). Abstraksi shared berada pada playback controller/session; Android memiliki `PlayerConnection` dan platform service; desktop menggunakan state playback serta FFmpeg/native integrations; iOS menggunakan AVPlayer melalui `iosMain`.

`opusDecoder` membawa decoder libopus JNI in-process. Playback mencakup queue, caching/download, audio/video mode, seek, crossfade, sleep timer, casting/device connect, dan media controls. Cakupan ini layak dipertahankan; jangan mengganti engine sebelum benchmark menunjukkan kebutuhan.

## Audio service dan MediaSession

Android mengintegrasikan Media3 Session dan service/lifecycle pada `androidApp`. Media controls dan notification/control surface terhubung ke player connection. Detail implementasi wajib ditelusuri per perubahan playback, tetapi arsitektur platform boundary sudah benar: Media3/MediaSession tetap Android-specific, sedangkan queue dan state playback dibagi lewat shared abstraction.

Risiko utama: service, persistent player state, queue restoration, audio/video counterpart, notification controls, dan lifecycle saling terkait. Refactor lintas batas dapat menyebabkan playback interruption atau state loss.

## Database dan persistence

Database utama berada di `shared/src/commonMain/kotlin/com/metrolist/shared/db`, mulai dari `MusicDatabase.kt`, menggunakan Room 3 runtime/compiler dan SQLite bundled/JDBC sesuai target. Schema tersimpan di `shared/schemas/com.metrolist.shared.db.MusicDatabase`.

DataStore Preferences dan Multiplatform Settings dipakai untuk preference/settings. Database menyimpan library, playlist, history, queue-related state, downloads/cache metadata, dan data terkait fitur lain.

Rekomendasi: pertahankan schema dan migrasi; jangan menghapus tabel/kolom atau mengubah identitas database pada Phase 0/awal Aeris 2.0.

## Search dan music provider

Provider utama adalah YouTube Music melalui InnerTube/InnerTubeX. Dokumentasi menunjuk ke `shared/src/commonMain/kotlin/com/metrolist/shared/api/YouTubeRepository.kt` dan operasi API di sekitarnya; stream extraction berada di `shared/.../youtube/`. Kode juga memuat import/provider integrations (Spotify, Apple Music, Deezer, Tidal, Amazon) yang bukan berarti semuanya menjadi backend playback.

Tidak terlihat kebutuhan API key berbayar untuk provider utama. Namun akses YouTube/YouTube Music memiliki risiko Terms of Service, region restriction, perubahan endpoint, throttling, dan signed-out/auth behavior.

## Dependency dan ukuran

Versi penting dari version catalog:

- Kotlin `2.4.21`
- Compose Multiplatform `1.13.0-beta02`
- Material 3 `1.13.0-beta02`
- AndroidX Navigation 3 `1.3.0-alpha04`
- Media3 `1.12.0-alpha02`
- Room `3.0.3`
- Ktor `3.6.1`
- Coil `3.6.3`
- Koin `4.3.0-Beta1`
- OkHttp `5.5.1`
- Sentry `8.63.0`

Dependency surface besar: Compose/UI, Media3, Room/SQLite, Ktor, Coil, Koin, protobuf, native/JNI, desktop window/native libraries, WebView, FFmpeg/JavaCV, casting, importers, scrobbling, analytics/crash reporting. Banyak dependency berarti startup/memory/package-size risk, tetapi tidak boleh dipangkas tanpa dependency graph dan feature ownership analysis.

Checkout source/build tree berukuran besar dan mengandung artefak build; pengukuran kasar PowerShell terhadap modul utama menghitung sekitar 57 ribu file dan 1.1 GB karena build outputs/vendor data ikut terambil. Angka ini bukan APK/runtime size. Ukuran release APK, desktop bundle, native libraries, RAM, startup, dan CPU belum diukur pada audit ini.

## Komponen layak dipertahankan

1. `shared` sebagai boundary logika dan state lintas platform.
2. Media3/ExoPlayer + MediaSession Android.
3. AVPlayer iOS dan FFmpeg/native desktop sesuai platform.
4. Room/SQLite schema dan migration discipline.
5. Ktor + InnerTubeX boundary untuk provider access.
6. Navigation 3/adaptive navigation, setelah route/state contract dipetakan.
7. Koin bila dependency graph tetap sederhana.
8. Existing queue, persistence, cache/download, media controls, dan test suites.
9. License, attribution, translation catalogs, Material Symbols license, libopus notices, dan upstream provenance.

## Komponen yang perlu dimodifikasi

1. **UI/branding boundary:** keluarkan Aeris UI dari perubahan ad-hoc di Metrolist; buat surface Aeris tersendiri pada project baru.
2. **Design system:** definisikan token, typography, spacing, color roles, component states, accessibility contract sebelum screen-by-screen implementation.
3. **Navigation contract:** sederhanakan route/state ownership sebelum mengganti visual shell.
4. **Playback boundary:** pertahankan engine; rapikan API antara shared queue/session dan platform adapters hanya bila contract tests tersedia.
5. **Provider boundary:** isolasikan InnerTube/YouTube-specific code dari domain model agar provider failure tidak menyebar ke UI.
6. **Performance instrumentation:** ukur cold start, first frame, playback start, search latency, scrolling jank, memory, database query latency, cache hit rate, dan APK/bundle size.
7. **Build hygiene:** pisahkan source audit dari build artifacts; gunakan clean build/release artifacts untuk size measurement.

## Risiko teknis

### Tinggi

- Working tree bukan clean dan berisi perubahan Aeris/recovery; perubahan langsung dapat menimpa pekerjaan yang belum disetujui.
- YouTube/InnerTube adalah dependency eksternal yang dapat berubah tanpa kontrak stabil.
- Playback/service/session/queue state sangat stateful; refactor besar berisiko kehilangan audio, notification control, atau queue restoration.
- Native/JNI components (libopus, FFmpeg, Skiko/JNA/WebView) menambah risiko ABI, packaging, dan platform-specific failure.
- Banyak target platform menyebabkan parity dan build cost tinggi.

### Sedang

- Versi Compose, Navigation 3, Media3, Activity, Lifecycle, Koin mencakup beberapa alpha/beta/dev versions.
- Navigation dan UI mempunyai banyak mode: phone, tablet, desktop, TV/automotive, pointer, predictive back, fullscreen.
- Large library/playlist rendering berpotensi OOM/jank; repository sendiri memiliki branch/fix yang mengindikasikan area ini pernah bermasalah.
- Search/provider parsing dan image loading dapat memicu latency, allocation, atau rate-limit pressure.

### Belum terverifikasi

- APK/AAB/desktop package size release.
- Baseline RAM/CPU dan jank pada device target.
- Full clean build lint/test/assemble.
- Runtime playback pada signed-out/signed-in, offline/cache, background, headset, Android Auto/TV, desktop, dan iOS.
- Complete license inventory untuk semua transitive/native artifacts.

## Rekomendasi arsitektur Aeris 2.0

### Keputusan awal

Gunakan **modular monolith multiplatform** dengan boundary jelas, bukan microservices atau rewrite playback. Bangun Aeris 2.0 sebagai checkout/project terpisah dari Aeris lama. Jangan refactor besar pada `D:\AERIS` sebelum kontrak dan baseline disetujui.

### Layer

1. **App shell/platform:** lifecycle, window, permissions, notifications, MediaSession, AVPlayer, native integrations.
2. **UI shell/design system:** Compose Multiplatform tokens/components/screens; platform host hanya menyediakan integration.
3. **Application state:** screen state, commands, navigation, player session, queue; unidirectional state flow.
4. **Domain:** song/album/artist/playlist/queue/provider-neutral models dan use cases.
5. **Data:** repository interfaces, Room/SQLite persistence, DataStore settings, cache/download.
6. **Provider adapters:** YouTube/InnerTubeX dan import/integration providers di balik interface terisolasi.
7. **Playback adapters:** shared playback contract, Android Media3 adapter, desktop adapter, iOS AVPlayer adapter.

### Prioritas implementasi setelah persetujuan

1. Freeze audit baseline dan daftar perubahan lokal.
2. Salin/branch project ke workspace Aeris 2.0 terpisah; pertahankan license/copyright/provenance.
3. Tambahkan architecture decision records dan contract tests sebelum screen rewrite.
4. Vertical slice minimum: launch → search → result → play → background control → persistence/reopen.
5. Tambahkan performance benchmarks sebelum optimasi.
6. Migrasikan UI shell bertahap; satu flow per perubahan, tanpa mengganti playback/database sekaligus.
7. Perluas desktop/iOS setelah Android vertical slice stabil, bukan paralel tanpa contract.

### Hal yang sengaja tidak diputuskan pada Phase 0

- Penggantian Media3/ExoPlayer.
- Penggantian Room/SQLite.
- Penghapusan provider/importer/features.
- Penambahan dependency UI atau backend.
- Refactor navigation total.
- Target angka RAM/CPU tanpa perangkat dan skenario benchmark yang disepakati.

## Lisensi dan atribusi

Repository memiliki `LICENSE` GNU GPL v3. Pertahankan GPL dan seluruh copyright notices. Audit awal juga menemukan lisensi/atribusi khusus untuk:

- libopus di `opusDecoder/src/main/jni/libopus` dan `META-INF`.
- Material Symbols di `assets/material-symbols/LICENSE`.
- Terjemahan dan provenance pada `docs/translation-attribution.md`.
- `metroproto` dan InnerTubeX sebagai upstream/external dependencies.
- Dependency/native artifacts lain yang perlu diverifikasi dari Gradle license reports sebelum distribusi.

Jangan menghapus attribution, license files, notices, atau provenance saat membuat Aeris 2.0. Jangan menaruh API key/credential di source code; gunakan environment/local untracked configuration bila nantinya diperlukan.

## Status persetujuan

Laporan ini memenuhi Phase 0 audit berbasis repository yang tersedia. Implementasi Aeris 2.0 **belum dimulai**. Persetujuan maintainer diperlukan sebelum pemisahan project, perubahan arsitektur, atau implementasi fitur.

DeepSeek Harness dapat memberi kritik/rekomendasi tambahan. Semua masukan tersebut perlu dibandingkan dengan temuan repository, kontrak platform, risiko playback, dan hasil benchmark sebelum diterapkan.
