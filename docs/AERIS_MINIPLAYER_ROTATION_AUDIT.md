# AERIS — Audit Bug Rotasi MiniPlayer

**Jenis dokumen:** audit READ-ONLY (tidak ada perbaikan)
**Tanggal:** 2026-02-19
**Status:** **Bug TIDAK berhasil direproduksi** pada perangkat uji. Penyebab yang dilaporkan tidak dapat dikonfirmasi.
**Cakupan:** jalur Aeris (`AerisMiniPlayer`, `AerisBottomNav`, `BottomSheet`, perhitungan inset di `MetrolistApp.kt`).
**Perangkat uji:** Infinix X6873 / GT 30 Pro, Android 16, 1224×2720 @480dpi.

> **Pernyataan penting di awal.** Audit ini **tidak** menyatakan bug sudah diperbaiki, dan **tidak** melakukan perubahan kode apa pun. Sebaliknya, audit ini melaporkan bahwa gejala yang dilaporkan ("posisi MiniPlayer bergeser setelah portrait → landscape → portrait dan tidak kembali") **tidak tereproduksi** dalam 6 skenario rotasi yang diuji pada perangkat fisik, termasuk skenario yang paling rawan menurut pembacaan kode. Bagian 4 memisahkan secara tegas apa yang **terverifikasi** dari apa yang masih **hipotesis**, dan menjelaskan kondisi apa yang mungkin diperlukan agar bug benar-benar muncul.

---

## 1. Ringkasan gejala

Gejala yang dilaporkan:

> Saat perangkat berubah orientasi portrait → landscape → portrait, **posisi** MiniPlayer bergeser dan tidak kembali ke posisi semula. Yang bermasalah adalah posisi, bukan ukuran.

Beberapa catatan yang membingungkan secara teknis dan perlu dijelaskan lebih dulu:

1. **Di landscape, `AerisMiniPlayer` tidak dirender sama sekali.** Landscape pada perangkat ini masuk ke `NavigationSuiteType.WideNavigationRailCollapsed` (`MetrolistApp.kt:737–751`), sehingga `aerisBottomNavigation = false` (`:755`). Akibatnya jalur Aeris (bar bawah + `AerisMiniPlayer` 64dp) digantikan oleh **rail kiri Metrolist + MiniPlayer legacy** (kartu mengambang). Ini adalah *gap* Phase 2.9 yang sudah disetujui, bukan bug baru. Jadi rotasi P→L→P sebenarnya melintasi **dua implementasi MiniPlayer yang berbeda**, bukan memindahkan satu komponen yang sama.
2. **Rotasi tidak membuat ulang Activity.** `AndroidManifest.xml:107` mendeklarasikan `configChanges="screenSize|smallestScreenSize|screenLayout|orientation"`, sehingga proses rotasi hanya memicu recomposition, bukan `onCreate` ulang. Ini relevan karena berarti state `remember` bertahan, sementara `BoxWithConstraints` melaporkan `maxHeight` baru.
3. **Kemungkinan besar yang diamati pelapor adalah penggantian komponen, bukan pergeseran posisi.** Saat masuk landscape, bar Aeris 64dp + MiniPlayer Aeris hilang dan diganti MiniPlayer legacy; saat kembali ke portrait, komponen Aeris kembali. Perubahan visual ini mudah dibaca sebagai "posisi bergeser", padahal yang terjadi adalah komponen yang berbeda dirender. **Ini hipotesis**, dibahas di §4.3.

---

## 2. File dan baris kode yang diperiksa

### 2.1 `androidApp/src/main/kotlin/com/metrolist/android/ui/MetrolistApp.kt`

| Baris | Isi | Peran dalam posisi |
|---|---|---|
| `409` | `val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE` | Dibaca ulang tiap recomposition; tidak di-`remember` |
| `737–751` | `navigationSuiteType` (`when` atas `adaptiveLayout`, `isLandscape`, `Settings.shared.forceBottomNavBar`) | Menentukan bar bawah vs rail; **berubah** saat rotasi |
| `755` | `aerisBottomNavigation = !useDesktopUi && !usesDirectionalNavigation && navigationSuiteType.isNavigationBar` | Gerbang jalur Aeris; **berubah** saat rotasi |
| `797` | `navigationBarBottomPadding` dari `navigationBarsIgnoringVisibility` | Input inset |
| `799` | `var navigationBarContentInset by remember(navigationSuiteType, useFloatingNavBar) { mutableStateOf(0.dp) }` | **Titik yang paling dicurigai stale** — dibahas §4.2 |
| `801–806` | `safeBottomPadding = maxOf(navigationBarBottomPadding, safeDrawing, mandatorySystemGestures)` | Input `systemBottomInset` |
| `815` | `hasBottomNavigation = navigationSuiteType.isNavigationBar` | Gerbang inset |
| `816–825` | `isExpressiveMiniPlayer` / `isModernMiniPlayer` — keduanya di-`&& !aerisBottomNavigation` | Memastikan geometri legacy tidak bocor ke jalur Aeris |
| `826–832` | `miniPlayerBottomSpacing` → `0.dp` bila `aerisBottomNavigation` | Spasi bawah; nol di jalur Aeris |
| `833` | `hiddenMiniPlayerBottomOffset = safeBottomPadding + miniPlayerBottomSpacing` | Hanya untuk jalur tersembunyi |
| `839–841` | `aerisNavigationInset = AerisDock.bottomNavHeight + navigationBars.asPaddingValues().calculateBottomPadding()` | **Inset utama jalur Aeris** — dibaca langsung dari `WindowInsets`, tidak di-`remember` |
| `842–848` | `navigationBottomInset` (`when`: `!hasBottomNavigation → 0.dp`, `aerisBottomNavigation → aerisNavigationInset`, `useFloatingNavBar → floatingNavBarHeight`, else `navigationBarContentInset`) | Memilih sumber inset |
| `849` | `navigationConsumesSpace = hasBottomNavigation && !useFloatingNavBar` | Argumen `calculateMiniPlayerInsets` |
| `850–863` | `miniPlayerHeight` (`aerisBottomNavigation → AerisDock.bottomNavHeight` = 64dp) | Menjadi `collapsedHeaderHeight` |
| `864–871` | `calculateMiniPlayerInsets(...)` | Menghitung `bottomOffset` |
| `872–877` | `miniPlayerCollapsedBound = miniPlayerHeight + miniPlayerInsets.bottomOffset` | Menjadi `collapsedBound` BottomSheet |
| `1052–1064` | `BoxWithConstraints` → `val maxHeight = this.maxHeight` | Menjadi `expandedBound`; **berubah drastis** saat rotasi |
| `1066–1072` | `rememberBottomSheetState(dismissedBound = 0.dp, collapsedBound = miniPlayerCollapsedBound, expandedBound = maxHeight, initialAnchor = DISMISSED_ANCHOR)` | Titik masuk state sheet |
| `1776–1805` | Blok bar Aeris: `Box` `.align(Alignment.BottomCenter)` + `.windowInsetsPadding(navigationBars ∪ ime)` | Menentukan posisi bar bawah |
| `1807–1837` | `BottomSheet(... collapsedHeaderHeight = miniPlayerHeight ...)` + `drawWithContent` clip memakai `navigationBottomInset` (`:1813–1821`) | Wadah MiniPlayer |
| `1865–1888` | `collapsedContent` → `AerisMiniPlayer(...)` bila `aerisBottomNavigation` | Titik render MiniPlayer Aeris |

### 2.2 `androidApp/src/main/kotlin/com/metrolist/android/ui/components/MiniPlayerInsets.kt`

```
11: internal fun calculateMiniPlayerInsets(
12:     systemBottomInset: Dp,
13:     navigationBottomInset: Dp,
14:     navigationConsumesSpace: Boolean,
15:     playerHeight: Dp,
16:     playerBottomSpacing: Dp,
17: ): MiniPlayerInsets {
18:     val bottomOffset = maxOf(systemBottomInset, navigationBottomInset) + playerBottomSpacing
19:     val consumedInset = if (navigationConsumesSpace) navigationBottomInset else 0.dp
20:     return MiniPlayerInsets(
21:         bottomOffset = bottomOffset,
22:         contentBottomInset = (playerHeight + bottomOffset - consumedInset).coerceAtLeast(0.dp),
23:     )
24: }
```

Fungsi ini **murni** (`pure`): seluruh input adalah parameter, tidak membaca state global, tidak menyimpan cache. Tidak ada tempat bagi nilai stale untuk hidup di sini.

### 2.3 `shared/src/commonMain/kotlin/com/metrolist/shared/ui/components/BottomSheet.kt`

| Baris | Isi | Peran |
|---|---|---|
| `134` | `collapsedHeaderHeight: Dp = state.collapsedBound` | Default |
| `190` | `translationY` dari `(state.expandedBound - state.value)` | Transformasi lapisan |
| `237–250` | `Box` latar `fillMaxSize()` | Latar sheet |
| `251–260` | `Box` konten: `translationY = (state.expandedBound - state.value).toPx().coerceAtLeast(0f)` | **Penentu posisi vertikal sebenarnya** |
| `383` | `.height(collapsedHeaderHeight)` | Tinggi kotak `collapsedContent` |
| `385–394` | `Box(collapsedModifier) { ... collapsedContent() }` | Tempat `AerisMiniPlayer` diletakkan |
| `410` | `var collapsedBound by mutableStateOf(initialCollapsedBound)` | Mirror snapshot |
| `423` | `isSettledExpanded` | Status |
| `433–492` | `updateBounds(dismissed, expanded, collapsed, targetAnchor)` | **Satu-satunya jalur koreksi setelah rotasi** |
| `449–452` | Early return bila ketiga bound sama; `snapTo(target)` bila `!isDragging && !wasAnimating && value != target` | Kasus normal |
| `454–458` | `resizedValue = target` bila `!isDragging && !wasAnimating` | Jalur yang dipakai saat rotasi |
| `481–483` | `collapsedBound = collapsed; dismissedBound = …; expandedBound = expanded` | Menulis bound baru |
| `494–501` | Mirror `dismissedBound`/`expandedBound`/`value` | Snapshot untuk layer |
| `507–517` | `isCollapsed` / `isExpanded` / `progress` (derived dari bound) | Turunan |
| `695–697` | Konstanta anchor (`COLLAPSED_ANCHOR = 1`, `DISMISSED_ANCHOR = 0`) | Anchor |
| `699–750` | `rememberBottomSheetState(...)` | Pembuat state |
| `710–712` | `var previousAnchor by rememberSaveable { mutableIntStateOf(initialAnchor) }` | **Bertahan melewati config change** |
| `713–725` | `remember(isDismissible) { Animatable(initialValue, …).apply { updateBounds(...) } }` | **Key hanya `isDismissible`** — kandidat stale state |
| `746–748` | `LaunchedEffect(state, dismissedBound, expandedBound, collapsedBound) { state.updateBounds(...) }` | **Koreksi otomatis setelah bound berubah** |

### 2.4 `androidApp/src/main/kotlin/com/metrolist/android/ui/aeris/components/AerisMiniPlayer.kt`

| Baris | Isi |
|---|---|
| `105` | `private val AerisMiniPlayerHeight: Dp = 64.dp` (konstanta lokal, sengaja tidak memakai `AerisDock.miniPlayerHeight` = 72dp) |
| `108` | `AerisMiniPlayerArtworkSize = 48.dp` |
| `111` | `AerisMiniPlayerProgressHeight = 2.dp` |
| `155–162` | `Column.fillMaxWidth().height(AerisMiniPlayerHeight).clip(...).background(surfaceContainer)` |

**Tidak ada** `offset`, `absoluteOffset`, `padding` vertikal absolut, `Alignment` absolut, atau pembacaan `WindowInsets` di dalam komponen ini. Komponen ini murni *flow layout*; posisinya 100% ditentukan induk.

### 2.5 `androidApp/src/main/kotlin/com/metrolist/android/ui/aeris/components/AerisBottomNav.kt`

| Baris | Isi |
|---|---|
| `186–191` | `Column.fillMaxWidth().background(background)` |
| `194–200` | Border atas `height(AerisBottomNavBorderThickness)` |
| `202–207` | `Row.fillMaxWidth().height(AerisDock.bottomNavHeight)` |
| `252` | `height(AerisDock.bottomNavHeight)` pada varian lain |
| `258–259` | `padding(vertical = AerisSpacing.xs)`, `Alignment.CenterHorizontally` |

**Tidak ada** `offset` absolut dan **tidak ada** pembacaan `WindowInsets` di dalam komponen. Padding inset diterapkan oleh **pemanggil** di `MetrolistApp.kt:1782–1790`.

### 2.6 State / konfigurasi orientasi

- `MetrolistApp.kt:409` — `isLandscape` dari `LocalConfiguration.current` (**bukan** `remember`) → segar tiap recomposition.
- `MetrolistApp.kt:799–800` — `navigationBarContentInset` & `floatingNavBarHeight` di-`remember(navigationSuiteType, useFloatingNavBar)`, ditulis lewat `onSizeChanged` (`:1583–1588`).
- `MetrolistApp.kt:1052–1064` — `BoxWithConstraints`; `maxHeight` dibaca di dalam scope, sehingga **selalu** nilai baru saat ukuran berubah.
- `BottomSheet.kt:710` — `rememberSaveable` untuk `previousAnchor`.
- `BottomSheet.kt:713` — `remember(isDismissible)` untuk `Animatable`.
- `BottomSheet.kt:746` — `LaunchedEffect` berkunci pada ketiga bound → `updateBounds`.
- `AndroidManifest.xml:107` — `configChanges` mencakup `screenSize|smallestScreenSize|screenLayout|orientation` (tanpa recreate).
- `AndroidManifest.xml:108` — `adjustResize`.

---

## 3. Alur perhitungan posisi MiniPlayer

### 3.1 Rantai lengkap

```
WindowInsets.navigationBars (bottom padding)         ← dari platform, segar tiap recomposition
        │
        ├──► aerisNavigationInset = AerisDock.bottomNavHeight (64dp) + navBarsBottom
        │            MetrolistApp.kt:839–841
        │
        ├──► safeBottomPadding = maxOf(navBarsIgnoringVisibility, safeDrawing, mandatorySystemGestures)
        │            MetrolistApp.kt:801–806
        │
        ▼
navigationBottomInset = aerisNavigationInset            (jalur Aeris)
        MetrolistApp.kt:842–848
        │
        ▼
calculateMiniPlayerInsets(systemBottomInset = safeBottomPadding,
                          navigationBottomInset = navigationBottomInset,
                          navigationConsumesSpace = true,
                          playerHeight = 64dp,
                          playerBottomSpacing = 0dp)
        MiniPlayerInsets.kt:11–24
        │
        └──► bottomOffset = maxOf(safeBottomPadding, aerisNavigationInset) + 0dp
             contentBottomInset = 64dp + bottomOffset − aerisNavigationInset
        │
        ▼
miniPlayerCollapsedBound = miniPlayerHeight (64dp) + bottomOffset
        MetrolistApp.kt:872–877
        │
        ▼
rememberBottomSheetState(dismissedBound = 0dp,
                         collapsedBound = miniPlayerCollapsedBound,
                         expandedBound = maxHeight,   ← dari BoxWithConstraints:1064
                         initialAnchor = DISMISSED_ANCHOR)
        MetrolistApp.kt:1066–1072
        │
        ▼
BottomSheet(..., collapsedHeaderHeight = miniPlayerHeight = 64dp)
        MetrolistApp.kt:1837
        │
        ├──► Box #1 (latar)  fillMaxSize()                        BottomSheet.kt:237–250
        │
        └──► Box #2 (konten) translationY = (expandedBound − state.value).toPx()
                 BottomSheet.kt:251–260
                 │
                 └──► Box(collapsedModifier).height(collapsedHeaderHeight)   :383
                          │
                          └──► collapsedContent()  →  AerisMiniPlayer
                                   AerisMiniPlayer.kt:155–162  (Column 64dp, tanpa offset)
```

### 3.2 Jawaban atas pertanyaan audit

#### (a) Komponen/perhitungan mana yang menentukan posisi vertikal MiniPlayer?

**`BottomSheet.kt:251–260`** — `translationY = (state.expandedBound - state.value).toPx()`. Ini satu-satunya penentu posisi absolut.

- `AerisMiniPlayer` sendiri **tidak** memposisikan dirinya (tidak ada `offset`; hanya `Column` dengan tinggi tetap 64dp).
- `AerisBottomNav` juga **tidak** memposisikan dirinya sendiri; ia ditempatkan pemanggil via `.align(Alignment.BottomCenter)` (`MetrolistApp.kt:1780`).
- Kedua bound (`expandedBound`, `state.value`) adalah **jarak `Dp` dari bawah**, bukan koordinat layar. Konsekuensinya: selama nilai `Dp` benar, posisi otomatis benar pada kerapatan layar mana pun — dan karena portrait & landscape di perangkat ini sama-sama `480dpi`, tidak ada pergeseran `px` yang bisa muncul dari konversi densitas.

#### (b) Apakah inset atau offset menjadi stale setelah rotasi?

**Pada jalur Aeris: tidak ada bukti stale.** Alasan:

1. `aerisNavigationInset` (`:839–841`) **bukan** `remember` — dihitung ulang tiap recomposition langsung dari `WindowInsets.navigationBars`.
2. `safeBottomPadding` (`:801–806`) juga dihitung ulang tiap recomposition.
3. `navigationBottomInset` (`:842–848`) adalah `when` biasa — dievaluasi ulang tiap recomposition.
4. `calculateMiniPlayerInsets` adalah fungsi murni (tanpa cache).
5. `expandedBound` berasal dari `maxHeight` di dalam scope `BoxWithConstraints` — selalu nilai terbaru.

**Satu-satunya nilai yang memang bertahan melewati rotasi** adalah `navigationBarContentInset` (`:799`), yang di-`remember(navigationSuiteType, useFloatingNavBar)` dan ditulis via `onSizeChanged` (`:1583–1588`). Namun nilai ini **hanya dipakai** pada cabang `else` dari `:842–848`, yaitu ketika `hasBottomNavigation == true` **dan** `!aerisBottomNavigation` **dan** `!useFloatingNavBar` — yaknik **bukan jalur Aeris**. Analisis detail di §4.2.

#### (c) Apakah BottomSheet mempertahankan posisi atau anchor lama?

**Anchor bertahan; posisi dikoreksi.** Ini dua hal berbeda:

- **Anchor** (`previousAnchor`, `:710`) di-`rememberSaveable`, jadi memang sengaja dipertahankan melewati config change. Itu perilaku yang diinginkan: kalau user membuka Now Playing lalu memutar perangkat, sheet harus tetap terbuka.
- **Posisi** dikoreksi lewat `LaunchedEffect(state, dismissedBound, expandedBound, collapsedBound) { state.updateBounds(...) }` (`:746–748`). Karena `expandedBound` (`maxHeight`) berubah sangat besar saat rotasi (±499dp di perangkat ini), `LaunchedEffect` **pasti** restart dan `updateBounds` **pasti** dipanggil.
- Di dalam `updateBounds`, saat rotasi kondisi normal adalah `!isDragging && !wasAnimating` (`:456`), sehingga `resizedValue = target` (`:457`), lalu `animatable.snapTo(resizedValue)` (`:485`). Dengan `targetAnchor == COLLAPSED_ANCHOR`, `target` adalah `collapsed` **baru** → posisi langsung dikoreksi ke bound baru.

**Catatan penting:** `Animatable` di `:713` memang dibuat dengan `remember(isDismissible)` yang **tidak** berkunci pada bound — jadi objek `Animatable` dan `initialValue`-nya berasal dari sebelum rotasi. Ini terlihat seperti bug, tetapi **tidak menjadi bug** karena `updateBounds` menimpa nilai tersebut segera setelahnya. Ini termasuk kategori *"terlihat berbahaya, tetapi tertutup oleh mekanisme koreksi"*.

#### (d) Apakah ada modifier yang menghitung posisi berdasarkan konfigurasi sebelum rotasi?

Ditinjau satu per satu, **tidak ditemukan**:

| Kandidat | Status |
|---|---|
| `AerisMiniPlayer.kt:155–162` | Tidak ada posisi absolut sama sekali |
| `AerisBottomNav.kt:186–220` | Tidak ada posisi absolut; inset dari pemanggil |
| `MetrolistApp.kt:1780` `.align(BottomCenter)` | Alignment konstanta, bukan turunan konfigurasi |
| `MetrolistApp.kt:1782–1790` `windowInsetsPadding(navBars ∪ ime)` | Inset live dari platform |
| `MetrolistApp.kt:1813–1821` `clipRect(bottom = size.height - navigationBottomInset.toPx())` | Memakai `navigationBottomInset` live (jalur Aeris) |
| `BottomSheet.kt:251–260` `translationY` | Turunan bound yang dikoreksi `updateBounds` |
| `BottomSheet.kt:383` `.height(collapsedHeaderHeight)` | 64dp konstan di jalur Aeris |

Satu-satunya nilai yang berasal dari konfigurasi lama adalah `Animatable` (`:713`) dan `navigationBarContentInset` (`:799`) — keduanya dianalisis di atas dan **tidak** memengaruhi jalur Aeris.

---

## 4. Root cause: terverifikasi vs hipotesis

### 4.1 Yang TERVERIFIKASI (bukti perangkat + bukti kode)

**V-1. Posisi MiniPlayer Aeris stabil sempurna melewati rotasi P→L→P.**

Diuji pada perangkat fisik, 6 skenario, semuanya menghasilkan **bounds identik byte-per-byte**:

| # | Skenario | Hasil (`Jeda`/`Putar` bounds) | Container |
|---|---|---|---|
| 1 | Baseline portrait (cold start, tanpa rotasi) | `[948,2346][1020,2418]` | `[0,2289][1224,2475]` |
| 2 | Setelah 1× P→L→P | `[948,2346][1020,2418]` | `[0,2289][1224,2475]` |
| 3 | Setelah 2× P→L→P | `[948,2346][1020,2418]` | `[0,2289][1224,2475]` |
| 4 | Rotasi saat **IME/keyboard terbuka** | `[948,2346][1020,2418]` | — |
| 5 | Rotasi saat **sheet expanded** (Now Playing) | `[948,2346][1020,2418]` | `[0,2289][1224,2475]` |
| 6 | **Rotasi cepat berturut-turut** + rotasi **saat mid-drag** | `[948,2346][1020,2418]` | `[0,2289][1224,2475]` |

Delta pergeseran vertikal: **0 px** pada semua kasus. Container height 186px = 62dp (≈64dp dikurangi pembulatan sub-pixel), konsisten di semua kondisi.

> **Koreksi penting atas observasi visual awal.** Pada pembacaan pertama dua screenshot, sempat terlihat seolah MiniPlayer "turun dan terpotong" setelah rotasi. Setelah diukur dengan `uiautomator dump` (bounds nyata, bukan estimasi piksel), ternyata **tidak ada pergeseran sama sekali**. Yang berubah antar-screenshot adalah **lagu yang berganti** (`Tak Dianggap` → `Negoro Angin`) beserta artwork yang dimuat ulang. Metode deteksi baris uniform pada gambar (**gagal membedakan** band MiniPlayer dari band nav bar) juga sempat menghasilkan angka identik yang menyesatkan. Kesimpulan berbasis `uiautomator` inilah yang dipakai, karena melaporkan koordinat layout sebenarnya.

**V-2. Di landscape, jalur Aeris tidak aktif** — terverifikasi dari dump UI landscape: yang muncul adalah `Sebelumnya/Putar/Berikutnya` di x≈2297–2627 (kartu mengambang Metrolist di kanan bawah) + rail kiri (`Riwayat/Dengar Bersama/Profil`), **tanpa** bar Aeris dan **tanpa** `AerisMiniPlayer`. Sesuai `MetrolistApp.kt:737–751` & `:755`.

**V-3. `AerisMiniPlayer` dan `AerisBottomNav` tidak memiliki posisi absolut** — terverifikasi dari pembacaan kode lengkap kedua file: tidak ada `offset`, `absoluteOffset`, atau pembacaan `WindowInsets`; keduanya murni flow layout dengan tinggi tetap.

**V-4. Mekanisme koreksi rotasi bekerja** — terverifikasi dari kode: `LaunchedEffect` (`BottomSheet.kt:746–748`) berkunci pada `expandedBound`, yang berasal dari `maxHeight` `BoxWithConstraints` (`MetrolistApp.kt:1064`); `maxHeight` berubah ±499dp saat rotasi (portrait 907dp vs landscape 408dp), sehingga `updateBounds` pasti dipanggil ulang dan `snapTo(target)` (`:485`) menempatkan ulang sheet.

### 4.2 Yang merupakan HIPOTESIS (tidak terbukti, tidak tereproduksi)

**H-1. `navigationBarContentInset` dapat stale (`MetrolistApp.kt:799`).**
`remember(navigationSuiteType, useFloatingNavBar)` tidak berkunci pada orientasi; nilainya hanya diperbarui oleh `onSizeChanged` (`:1583–1588`). Bila user berada pada konfigurasi **floating nav bar** (`useFloatingNavBar == true`) sementara `aerisBottomNavigation == false`, `navigationBottomInset` mengambil `floatingNavBarHeight` (`:846`), yang juga di-`remember` dengan key sama. Secara teori, pada frame pertama setelah rotasi nilai ini masih lama.

*Mengapa ini tidak menjelaskan gejala:* pada frame berikutnya `onSizeChanged` menulis nilai baru, dan bound sheet dikoreksi oleh `LaunchedEffect`. Efeknya paling banyak **satu frame** kedipan, bukan pergeseran permanen. Selain itu, cabang ini **tidak dipakai di jalur Aeris** (`aerisBottomNavigation` diambil lebih dulu di `:845`).

**H-2. `remember(isDismissible)` pada `Animatable` (`BottomSheet.kt:713`) menyimpan `initialValue` pra-rotasi.**
Benar secara teknis, tetapi tertutup oleh `updateBounds` yang dipanggil `LaunchedEffect` (`:746`). Tidak menghasilkan gejala; tidak tereproduksi bahkan pada uji rotasi cepat dan mid-drag (skenario 6).

**H-3. Pelapor sebenarnya mengamati pergantian komponen, bukan pergeseran.**
Ini penjelasan yang **paling masuk akal** untuk laporan "posisi bergeser": saat masuk landscape, MiniPlayer Aeris 64dp yang menempel di atas bar bawah **lenyap** dan digantikan kartu mengambang legacy di kanan bawah; saat kembali ke portrait, komponen Aeris kembali. Pergantian mendadak antara dua wujud berbeda sangat mudah dipersepsikan sebagai "posisi tidak kembali". **Namun ini belum dikonfirmasi** — perlu klarifikasi dari pelapor (lihat §7.3).

**H-4. Gejala mungkin bergantung pada perangkat/OEM lain.**
`configChanges` mencakup `screenSize` & `orientation`, jadi aplikasi menangani sendiri. Beberapa OEM mengirim urutan callback inset yang berbeda (mis. inset `navigationBars` baru dilaporkan **setelah** `onConfigurationChanged`), yang dapat memunculkan satu frame layout dengan geometri campuran. Perangkat uji ini (Infinix/Android 16) tidak menunjukkan perilaku tersebut.

**H-5. Gejala mungkin melibatkan gestur navigasi 3-tombol vs gestur.**
Pada mode 3-tombol, tinggi `navigationBars` berubah saat rotasi (nav bar pindah sisi), sehingga `aerisNavigationInset` berubah lebih besar. Pada perangkat uji, mode yang aktif tidak divariasikan. **Belum diuji.**

### 4.3 Kesimpulan §4

- **Root cause tidak dapat diverifikasi**, karena gejala tidak tereproduksi.
- Berdasarkan pembacaan kode lengkap, **tidak ditemukan cacat** pada jalur Aeris yang dapat menghasilkan pergeseran posisi permanen setelah rotasi.
- Hipotesis **paling mungkin** untuk laporan yang diterima adalah **H-3** (persepsi akibat pergantian komponen Aeris ↔ legacy di landscape), disusul **H-4/H-5** (perbedaan perilaku OEM / mode navigasi).
- **Tidak ada** bukti yang mendukung klaim bahwa inset/offset menjadi stale, bahwa BottomSheet mempertahankan posisi lama, atau bahwa ada modifier yang menghitung posisi dari konfigurasi pra-rotasi **pada jalur Aeris**.

---

## 5. Bukti kode

### E-1. Posisi vertikal ditentukan oleh satu ekspresi (`BottomSheet.kt:251–260`)

```kotlin
Box(
    modifier =
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val y =
                    (state.expandedBound - state.value)
                        .toPx()
                        .coerceAtLeast(0f)
                translationY = y
                ...
```

`state.value` dan `state.expandedBound` adalah **jarak `Dp` dari dasar layar**. Saat collapsed, `state.value == collapsedBound`.

### E-2. `collapsedBound` dihitung ulang setiap recomposition (`MetrolistApp.kt:839–877`)

```kotlin
val aerisNavigationInset =
    AerisDock.bottomNavHeight +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
val navigationBottomInset =
    when {
        !hasBottomNavigation -> 0.dp
        aerisBottomNavigation -> aerisNavigationInset      // ← jalur Aeris
        useFloatingNavBar -> floatingNavBarHeight
        else -> navigationBarContentInset                  // ← satu-satunya yang bisa stale
    }
...
val miniPlayerInsets =
    calculateMiniPlayerInsets(
        systemBottomInset = if (shouldRenderMiniPlayer) safeBottomPadding else navigationBarBottomPadding,
        navigationBottomInset = navigationBottomInset,
        navigationConsumesSpace = navigationConsumesSpace,
        playerHeight = if (shouldRenderMiniPlayer) miniPlayerHeight else 0.dp,
        playerBottomSpacing = if (shouldRenderMiniPlayer) miniPlayerBottomSpacing else 0.dp,
    )
val miniPlayerCollapsedBound =
    if (!shouldRenderMiniPlayer) {
        0.dp
    } else {
        miniPlayerHeight + miniPlayerInsets.bottomOffset
    }
```

Tidak ada `remember` yang membungkus blok ini → dievaluasi ulang penuh tiap recomposition.

### E-3. Fungsi inset murni tanpa cache (`MiniPlayerInsets.kt:18–23`)

```kotlin
val bottomOffset = maxOf(systemBottomInset, navigationBottomInset) + playerBottomSpacing
val consumedInset = if (navigationConsumesSpace) navigationBottomInset else 0.dp
return MiniPlayerInsets(
    bottomOffset = bottomOffset,
    contentBottomInset = (playerHeight + bottomOffset - consumedInset).coerceAtLeast(0.dp),
)
```

### E-4. `Animatable` lama, tetapi dikoreksi segera (`BottomSheet.kt:713–725`, `:746–748`)

```kotlin
val animatable =
    remember(isDismissible) {                       // ← key hanya isDismissible
        val initialValue =
            when (previousAnchor) {
                EXPANDED_ANCHOR -> expandedBound
                COLLAPSED_ANCHOR -> collapsedBound
                DISMISSED_ANCHOR -> dismissedBound
                else -> error("Unknown BottomSheet anchor")
            }
        Animatable(initialValue, Dp.VectorConverter).apply {
            updateBounds((if (isDismissible) dismissedBound else collapsedBound).coerceAtMost(expandedBound), expandedBound)
        }
    }
...
LaunchedEffect(state, dismissedBound, expandedBound, collapsedBound) {
    state.updateBounds(dismissedBound, expandedBound, collapsedBound, previousAnchor)
}
```

`LaunchedEffect` menyertakan ketiga bound sebagai key → rotasi (yang mengubah `expandedBound` = `maxHeight`) memaksa `updateBounds` dijalankan ulang.

### E-5. `updateBounds` menempatkan ulang pada bound baru (`BottomSheet.kt:449–485`)

```kotlin
val wasAnimating = animatable.isRunning
if (dismissedBound == lowerBound && expandedBound == expanded && collapsedBound == collapsed) {
    if (!isDragging && !wasAnimating && value != target) animatable.snapTo(target)
    return
}
val velocity = animatable.velocity
val resizedValue =
    when {
        !isDragging && !wasAnimating -> {
            target                    // ← kondisi normal saat rotasi: langsung ke anchor baru
        }
        ...
```

```kotlin
collapsedBound = collapsed
dismissedBound = lowerBound.coerceAtMost(expanded)
expandedBound = expanded
```

### E-6. `AerisMiniPlayer` tanpa posisi absolut (`AerisMiniPlayer.kt:155–162`)

```kotlin
Column(
    modifier =
        modifier
            .fillMaxWidth()
            .height(AerisMiniPlayerHeight)
            .clip(...)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ...
```

Tinggi tetap 64dp (`:105`), tanpa `offset`/`absoluteOffset`/inset.

### E-7. Bar Aeris diposisikan pemanggil, inset live (`MetrolistApp.kt:1777–1790`)

```kotlin
Box(
    modifier =
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.navigationBars
                    .only(WindowInsetsSides.Bottom)
                    .union(WindowInsets.ime.only(WindowInsetsSides.Bottom)),
            ),
) {
    AerisBottomNav(...)
}
```

`WindowInsets.ime` di-`union`-kan: ini satu-satunya input yang bersifat stateful (bisa "tertinggal"). Sudah diuji (skenario 4) → tidak menghasilkan pergeseran.

### E-8. Rotasi tanpa recreate Activity (`AndroidManifest.xml:107`)

```xml
android:configChanges="screenSize|smallestScreenSize|screenLayout|orientation"
```

Dan `expandedBound` berasal dari `BoxWithConstraints` (`MetrolistApp.kt:1052–1072`), yang melaporkan `maxHeight` baru tanpa recreate:

```kotlin
BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()...) {
    val maxHeight = this.maxHeight
    val playerBottomSheetState =
        rememberBottomSheetState(
            dismissedBound = 0.dp,
            collapsedBound = miniPlayerCollapsedBound,
            expandedBound = maxHeight,
            initialAnchor = DISMISSED_ANCHOR,
        )
```

### E-9. Bukti perangkat: bounds identik setelah 6 skenario

```
[Jeda] play=[948,2346][1020,2418] container=[0,2289][1224,2475]   ← baseline cold start
[cycle1] Putar=[948,2346][1020,2418]  Berikutnya=[1092,2346][1164,2418]
[cycle2] Putar=[948,2346][1020,2418]  Berikutnya=[1092,2346][1164,2418]
[after_expanded_rotation] play=[948,2346][1020,2418] container=[0,2289][1224,2475]
[current]  play=[948,2346][1020,2418] container=[0,2289][1224,2475]   ← rapid + mid-drag
[final_clean] play=[948,2346][1020,2418] container=[0,2289][1224,2475]
```

Artefak: `.verify/rot_portrait_before.jpg`, `.verify/rot_landscape.jpg`, `.verify/rot_portrait_after.jpg`, `.verify/rot_state_now.jpg`.

---

## 6. Rekomendasi perbaikan paling minimal

Karena gejala **tidak tereproduksi** dan **tidak ada cacat terverifikasi** pada jalur Aeris, rekomendasi utama adalah **tidak melakukan perubahan kode apa pun saat ini**. Perubahan tanpa reproduksi berisiko memperkenalkan regresi pada jalur yang saat ini benar.

Namun, bila setelah klarifikasi pelapor (§7.3) gejala berhasil direproduksi, berikut adalah perbaikan **paling minimal** untuk dua titik defensif yang secara kode *terlihat* rapuh. Keduanya **belum tentu diperlukan**.

### 6.1 P-opsi A (defensif, risiko sangat rendah): reset nilai saat bound berubah

`BottomSheet.kt:713` — tambahkan bound ke key `remember` agar `Animatable` dibuat ulang ketika geometri berubah:

```kotlin
// sebelum
val animatable =
    remember(isDismissible) { ... }

// sesudah (usulan)
val animatable =
    remember(isDismissible, collapsedBound, expandedBound) { ... }
```

**Efek:** pada rotasi, `Animatable` baru langsung lahir pada bound yang benar alih-alih bergantung pada `updateBounds` untuk mengoreksi. **Risiko:** `Animatable` baru juga me-reset `velocity` dan memutus animasi berjalan — sehingga bila user sedang men-drag saat rotasi, sheet akan melompat ke anchor. Ini bisa jadi **lebih buruk** daripada perilaku sekarang. **Rekomendasi: JANGAN diterapkan tanpa reproduksi.**

### 6.2 P-opsi B (defensif, risiko rendah): kunci `remember` pada orientasi

`MetrolistApp.kt:799–800` — tambahkan orientasi ke key:

```kotlin
val orientation = LocalConfiguration.current.orientation
var navigationBarContentInset by remember(navigationSuiteType, useFloatingNavBar, orientation) { mutableStateOf(0.dp) }
```

**Efek:** memaksa `0.dp` pada frame pertama setelah rotasi, lalu `onSizeChanged` mengisi nilai baru. **Catatan:** ini **tidak** menyentuh jalur Aeris (yang memakai `aerisNavigationInset`), jadi hanya relevan untuk floating nav bar di jalur Metrolist. **Risiko:** satu frame dengan inset 0 dapat menyebabkan kedipan singkat. **Rekomendasi: JANGAN diterapkan tanpa reproduksi.**

### 6.3 Yang **tidak** direkomendasikan

- Mengubah `AerisMiniPlayerHeight` (64dp) agar sama dengan `AerisDock.miniPlayerHeight` (72dp). Ini **bukan** penyebab gejala (tidak ada variasi tinggi antar-orientasi di jalur Aeris) dan akan melanggar nilai desain yang disetujui serta menyebabkan gap, karena `collapsedHeaderHeight` di `MetrolistApp.kt:1837` sudah memakai 64dp yang konsisten.
- Menambahkan `offset`/`padding` absolut ke `AerisMiniPlayer` atau `AerisBottomNav`. Keduanya saat ini bebas posisi absolut; menambahkannya justru menciptakan sumber pergeseran baru.
- Menyentuh `configChanges` di manifest. Menghapus `orientation` akan memaksa recreate Activity — perubahan besar dengan risiko kehilangan state playback/UI.

---

## 7. Risiko regresi dan skenario pengujian perangkat fisik

### 7.1 Risiko regresi bila P-opsi A/B diterapkan

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Sheet melompat saat rotasi **sementara user men-drag** | Posisi sheet tiba-tiba berpindah ke anchor | Uji skenario 6 (mid-drag rotation) sebelum & sesudah |
| Animasi expand/collapse terputus saat rotasi | Sheet tampak "berkedip" | Uji rotasi saat sheet **sedang beranimasi** (buka Now Playing lalu langsung putar) |
| Kedipan satu frame (P-opsi B) | Inset 0 sesaat → konten bergeser 1 frame | Rekam dengan `screenrecord` + `--bugreport`, periksa frame |
| Regresi pada `BottomSheet` **non-player** (dipakai juga untuk sheet lain di `shared/ui`) | Sheet lain ikut berubah perilaku | Grep seluruh pemakaian `rememberBottomSheetState`; uji tiap sheet |
| Regresi jalur Metrolist legacy (MODERN/EXPRESSIVE) | `miniPlayerBottomSpacing` salah | Uji dengan `Settings.shared.miniPlayerType` ketiga nilai |

### 7.2 Skenario pengujian perangkat fisik (yang sudah dijalankan — hasil: tidak ada pergeseran)

Semua dijalankan pada Infinix X6873 (GT 30 Pro), Android 16, 1224×2720 @480dpi, build debug `com.metrolist.music.debug`.

| # | Skenario | Status | Hasil |
|---|---|---|---|
| 1 | Portrait baseline, cold start, playback aktif | ✅ dijalankan | `[948,2346][1020,2418]` |
| 2 | P → L → P (1 siklus) | ✅ dijalankan | identik |
| 3 | P → L → P (2 siklus) | ✅ dijalankan | identik |
| 4 | Rotasi dengan **IME terbuka** di Search | ✅ dijalankan | identik |
| 5 | Rotasi saat **Now Playing expanded** (`Ciutkan`/`Sampul album` terlihat) | ✅ dijalankan | identik setelah collapse |
| 6 | Rotasi **cepat berturut-turut** (4× dalam <2s) + rotasi **saat mid-drag** sheet | ✅ dijalankan | identik |

### 7.3 Skenario yang BELUM diuji — diperlukan bila gejala harus dikejar

| # | Skenario | Alasan relevan |
|---|---|---|
| 7 | **Mode navigasi 3-tombol** (bukan gestur). `cmd overlay enable com.android.internal.systemui.navbar.threebutton` | Tinggi `navigationBars` berubah berbeda saat rotasi (H-5) |
| 8 | **`Settings.shared.forceBottomNavBar = true`** → landscape tetap memakai bar bawah Aeris | Menghilangkan pergantian komponen; bila gejala hilang, H-3 terkonfirmasi |
| 9 | **`Settings.shared.slimNavBar = true`** | Mengubah cabang `navigationSuiteType` (`:744`) |
| 10 | **Tablet / layar lebar** (mis. 800dp+ portrait) di mana landscape tetap `NavigationBar` | Geometri inset berbeda per kelas perangkat |
| 11 | **OEM lain** (Samsung One UI, Xiaomi HyperOS) | Urutan callback inset berbeda (H-4) |
| 12 | Rotasi sambil **memutar musik** vs **paused** vs **buffering** | Memicu perubahan `shouldRenderMiniPlayer` |
| 13 | Rotasi lalu **langsung tekan Back** sebelum animasi settle | Menguji interaksi `previousAnchor` (`:710`) |
| 14 | Rotasi di layar **Antrean/Lirik** (state player dalam) | Sub-layar player mungkin punya inset sendiri |
| 15 | **Freeform / split-screen** resize tanpa rotasi | Menguji jalur `BoxWithConstraints` saja |

### 7.4 Klarifikasi yang dibutuhkan dari pelapor

Agar audit ini dapat dilanjutkan secara produktif, mohon konfirmasi:

1. **Apa yang dimaksud "bergeser"?** Apakah MiniPlayer (a) naik/turun beberapa dp, (b) menimpa bar navigasi, (c) berubah menjadi kartu mengambang di sudut, atau (d) hilang lalu muncul kembali?
2. **Apakah landscape memang menampilkan bar bawah Aeris?** Jika ya, perangkat tersebut tidak masuk cabang `WideNavigationRailCollapsed` — berarti lebar layar di bawah breakpoint MEDIUM, dan jalur kodenya berbeda dari yang diuji.
3. **Apakah gejala bertahan permanen** setelah kembali ke portrait, atau hanya sekilas saat animasi?
4. **Perangkat & mode navigasi** yang digunakan (gestur vs 3-tombol), serta versi Android.
5. **Build** yang diuji (commit hash / apakah memuat Phase 2.11 ke atas).

Tanpa jawaban ini, kemungkinan besar yang dikejar adalah **H-3** (persepsi pergantian komponen), yang penyelesaiannya bukan perbaikan posisi melainkan **keputusan desain**: apakah landscape seharusnya tetap menampilkan `AerisMiniPlayer` + bar Aeris (gap Phase 2.9 yang disetujui), bukan bug rotasi.

---

## 8. Ringkasan akhir

| Pertanyaan audit | Jawaban |
|---|---|
| Komponen mana yang menentukan posisi vertikal? | `BottomSheet.kt:251–260` — `translationY = (expandedBound − state.value)`; `AerisMiniPlayer`/`AerisBottomNav` tidak memposisikan diri sendiri |
| Apakah inset/offset menjadi stale setelah rotasi? | **Tidak** pada jalur Aeris — `aerisNavigationInset` (`:839–841`) dan `safeBottomPadding` (`:801–806`) dihitung ulang tiap recomposition; `calculateMiniPlayerInsets` murni. Nilai `remember`-ed `navigationBarContentInset` (`:799`) tidak dipakai di jalur Aeris |
| Apakah BottomSheet mempertahankan posisi/anchor lama? | **Anchor ya** (by design, `rememberSaveable:710`), **posisi tidak** — dikoreksi via `LaunchedEffect:746` → `updateBounds` → `snapTo(target)`:485 |
| Apakah ada modifier yang menghitung posisi dari konfigurasi pra-rotasi? | **Tidak ditemukan.** `isLandscape` (`:409`) tidak di-`remember`; `maxHeight` dari `BoxWithConstraints` selalu segar; kedua komponen Aeris bebas posisi absolut |
| Root cause paling mungkin + bukti | **Tidak terverifikasi** — gejala tidak tereproduksi pada 6 skenario perangkat (bounds identik). Hipotesis terkuat: **H-3**, persepsi akibat pergantian `AerisMiniPlayer` ↔ MiniPlayer legacy di landscape (gap Phase 2.9 yang disetujui) |
| Bug sudah diperbaiki? | **Tidak.** Tidak ada kode yang diubah. Ini murni audit READ-ONLY. |

### Status kepatuhan batasan

- ✅ Tidak ada file Kotlin diubah/dibuat/dihapus (`MetrolistApp.kt`, `AerisMiniPlayer.kt`, `AerisBottomNav.kt`, `BottomSheet.kt` tidak tersentuh)
- ✅ Tidak ada perubahan Gradle, dependency, konfigurasi, atau resource
- ✅ Tidak ada refactor
- ✅ Tidak ada commit / push / stash / reset / clean / pembersihan cache — `HEAD = bc6c185094e921e54c21e970fa01b964e3c1eb0b`, branch `main`, **0 ahead**, **0 stash**
- ✅ Tidak ada build dijalankan (tidak diperlukan untuk audit ini)
- ✅ Perangkat dikembalikan: `user_rotation=0`, `accelerometer_rotation=0`, aplikasi di foreground pada Home

### Keterbatasan yang diakui

- Pengujian dilakukan pada **satu perangkat, satu OEM, satu mode navigasi (gestur)**, dan satu varian lebar layar. **Tidak** mewakili semua konfigurasi — lihat §7.3.
- Pengukuran posisi memakai `uiautomator dump` (bounds layout nyata), **bukan** analisis piksel; metode piksel terbukti tidak andal untuk band selebar MiniPlayer (lihat catatan V-1).
- Klaim "tidak ada regresi visual" **tidak** dibuat — audit ini tidak memvalidasi aspek visual lain.
