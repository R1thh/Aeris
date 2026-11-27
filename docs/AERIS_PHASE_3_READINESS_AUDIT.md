# AERIS Phase 3.0 — Stitch Visual Reconstruction Readiness Audit

**Jenis dokumen:** audit READ-ONLY (tidak ada perubahan source code)
**Tanggal:** 2026-02-19
**Cakupan:** seluruh UI Aeris saat ini vs 12 layar referensi Google Stitch
**Status:** audit selesai — **tidak ada file Kotlin dibuat/diubah/dihapus/dipindahkan**

> **Pernyataan pembuka.** Audit ini **tidak** mengimplementasikan apa pun, **tidak** melakukan refactor, dan **tidak** menyentuh playback engine, queue, database, DI, API, streaming, Gradle, dependency, maupun konfigurasi proyek. Seluruh temuan berasal dari pembacaan source code + screenshot perangkat nyata + dokumen handoff Stitch. Setiap klaim ditandai **TERVERIFIKASI** (dibuktikan dari kode/perangkat) atau **ASUMSI** (inferensi, belum diuji). Bukti READ-ONLY lengkap ada di §7.

---

## 1. Ringkasan kondisi UI saat ini

### 1.1 Temuan inti

**Hanya 1 dari 12 layar yang sudah menggunakan Aeris. 11 lainnya masih 100% UI Metrolist.**

Metode verifikasi: pencarian seluruh `androidApp/src/main/kotlin` untuk impor `com.metrolist.android.ui.aeris.*`. Hasilnya **hanya 8 file** yang menyentuh paket Aeris:

| File | Peran |
|---|---|
| `MetrolistApp.kt` | Merangkai `AerisBottomNav` + `AerisMiniPlayer` + `AerisProfileScreen` |
| `aeris/screens/AerisProfileScreen.kt` | Satu-satunya layar Aeris |
| `aeris/components/AerisArtwork.kt` | Komponen |
| `aeris/components/AerisBottomNav.kt` | Komponen |
| `aeris/components/AerisIconButton.kt` | Komponen |
| `aeris/components/AerisMiniPlayer.kt` | Komponen |
| `aeris/components/AerisSectionHeader.kt` | Komponen |
| `aeris/components/AerisTrackRow.kt` | Komponen |

**Tidak ada** file di `ui/screens/` selain `AerisProfileScreen.kt` yang mengimpor Aeris. Artinya `HomeScreen.kt` (21.285 B), `SearchScreen.kt` (36.828 B), `LibraryScreen.kt` (42.695 B), `LoginScreen.kt` (35.263 B), `SettingsScreen.kt` (31.983 B), `StatsScreen.kt` (13.985 B), dan `HistoryScreen.kt` (6.572 B) **masih murni Metrolist**.

**TERVERIFIKASI.**

### 1.2 Bukti visual: Home saat ini

Screenshot perangkat (`.verify/phase3_home_current.jpg`, Infinix X6873, Android 16, 1224×2720 @480dpi, build debug):

Yang terlihat di layar Home saat ini:

- Header "Beranda" gaya Metrolist dengan 3 ikon kanan (`Riwayat`, `Dengar Bersama`, `Profil`)
- Baris chip mood (`Tidur`, `Bersantai`, `Mengisi energi`, `Romansa`, `Sedih`, …) — **gaya chip Metrolist**, bukan `AerisChip`
- Seksi **"Speed dial"** — grid 3×3 kartu dengan label di bawah, radius & tipografi Metrolist. **Seksi ini tidak ada di Stitch sama sekali.**
- Seksi **"Mix lagu"** — daftar track dengan cover 40px, judul + subtitle "Tulus • 240 jt pemutaran" (format Metrolist), tombol tiga-titik, dan grid kecil di kanan. **"Mix lagu" tidak ada di Stitch.**
- Bar bawah 4 tab Aeris (`Beranda`, `Cari`, `Koleksi`, `Profil`) — **ini Aeris, benar**
- Mini player 64dp berisi artwork + judul + artis + `Putar` + `Berikutnya` — **ini Aeris, benar**

Kesimpulan: **shell navigasi sudah Aeris, isi layar masih Metrolist.** Ini persis yang diharapkan dari fase 2.x (integrasi shell + profile), tetapi berarti **rekonstruksi visual belum dimulai untuk konten**.

**TERVERIFIKASI (screenshot + pembacaan kode).**

### 1.3 Bukti visual: Profile saat ini

Screenshot `.verify/phase3_profile_current.jpg` + dump `uiautomator`:

Node yang ada: `Profil` (header), avatar placeholder abu-abu, nama `Profil`, `Masuk`, `Masuk` (tombol), `Pengaturan`.

Yang **belum ada** dibanding Stitch **Account Dashboard** (`b7681881…`):

- `Marcus Vane` / nama akun nyata (saat signed-out memang kosong — wajar)
- `Cloud Vault Synchronization`
- `Authorized Devices (3/5)`
- `Security & Credentials`
- `Session & Architecture`
- Profil drawer sebagaimana `Home v1` §3.4 (`AERIS Studio Master Tier`, `Acoustic Room Calibration`, `Streaming Bitrate`, `Theme Preset`, `DAC & Amp Profiles`)

Jadi `AerisProfileScreen` saat ini adalah **kerangka identitas + 3 baris navigasi**, bukan Account Dashboard lengkap.

**TERVERIFIKASI.**

### 1.4 Skor kesiapan rekonstruksi

| Kategori | Jumlah | Catatan |
|---|---|---|
| Layar sudah Aeris penuh | **1** | Profile (parsial — belum Account Dashboard lengkap) |
| Layar masih Metrolist penuh | **11** | Home, Now Playing, Search, Library, Account Dashboard, Sign In, Create Account, Audio Settings, Account Welcome, Device Management, Listening Insights |
| Komponen Aeris tersedia | **6** | `AerisArtwork`, `AerisBottomNav`, `AerisIconButton`, `AerisMiniPlayer`, `AerisSectionHeader`, `AerisTrackRow` |
| Komponen Aeris yang diminta handoff tapi BELUM ada | **9** | `AerisScaffold`, `AerisCard`, `AerisChip`, `AerisButton`, `AerisSearchBar`, `AerisScrubber`, `AerisProfileDrawer`, `AerisEqualizerBars`, `AerisEmptyState`, `AerisEqSlider` |
| Token layer | **Lengkap** | 8 file di `ui/theme/aeris/` — `AerisColors`, `AerisTypography`, `AerisSpacing`, `AerisRadius`, `AerisElevation`, `AerisShapes`, `AerisFonts`, `AerisTheme` |

**Estimasi realistis:** rekonstruksi visual penuh 12 layar = pekerjaan besar, bukan satu fase. Lihat §4 untuk urutan.

---

## 2. Matriks perbandingan 12 layar

### Legenda status

| Simbol | Arti |
|---|---|
| ✅ | Sudah Aeris |
| 🟡 | Sebagian Aeris (shell saja, atau komponen parsial) |
| ❌ | Masih 100% Metrolist |

### Legenda prioritas

| Kode | Arti |
|---|---|
| **P0** | Wajib — layar inti, dipakai tiap sesi |
| **P1** | Penting — akun & auth |
| **P2** | Pelengkap |
| **P3** | Opsional |

---

### 2.1 Home

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `47df835b589e4cc1b7f8833d97a81b9e` (kanonik v1) |
| **File Kotlin** | `ui/screens/HomeScreen.kt` (21.285 B), `ui/screens/HomeSectionScreen.kt`, `ui/screens/HomeItemMenu.kt` |
| **Titik masuk** | `MetrolistApp.kt:2503–2526` `entry<Screen.Home>` → `HomeScreen(...)` |
| **Status** | ❌ **Metrolist penuh** (isi) + 🟡 shell Aeris |
| **Komponen Aeris** | Hanya `AerisBottomNav` + `AerisMiniPlayer` (dirender dari `MetrolistApp.kt:1776–1804`, `:1865–1888`, bukan dari `HomeScreen.kt`) |
| **Komponen Metrolist** | Seluruh isi: chip mood, grid `Speed dial`, daftar `Mix lagu`, header 3-ikon, kartu album custom |

**Perbedaan konkret vs Stitch Home v1.** Heading Stitch v1 (terverifikasi dari `SCREEN_COMPARISON.md:60–64`):

```
Home · Good evening, Marcus · Jump Back In · Made For You · Popular Albums
Recommended Tracks · Explore Sonic Domains · Your Library · Echoes in the Mist · Marcus Vance
```

Pemetaan ke kondisi sekarang:

| Seksi Stitch | Status sekarang |
|---|---|
| `Good evening, Marcus` (sapaan dinamis) | ❌ Tidak ada. Header sekarang teks statis "Beranda" |
| `Jump Back In` | ❌ Tidak ada |
| `Made For You` | ❌ Tidak ada |
| `Popular Albums` | ❌ Tidak ada |
| `Recommended Tracks` | ❌ Tidak ada |
| `Explore Sonic Domains` | ❌ Tidak ada |
| `Your Library` | ❌ Tidak ada |
| `Echoes in the Mist` (mini player) | 🟡 Mini player ada, tapi 64dp bukan 72dp spec |
| `Marcus Vance` (profile drawer) | ❌ Drawer tidak ada |
| — | ➕ **`Speed dial`** ada di app, **tidak ada di Stitch** |
| — | ➕ **`Mix lagu`** ada di app, **tidak ada di Stitch** |
| — | ➕ **Baris chip mood** ada di app, tidak ada di Home Stitch |

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. `HomeShelfCache` & `homeContentText()` — optimasi Phase 2.12.1 (`HomeScreen.kt:252–255`). Jangan rusak.
2. Pull-to-refresh & `scrollToTopEvents` (`HomeScreen.kt`, `MetrolistApp.kt:2524`).
3. Navigasi ke Album/Artist/Playlist/Podcast/Browse/HomeSection/Recognition (`MetrolistApp.kt:2506–2523`).
4. `HomeItemMenu` (menu tiga-titik per item) — perilaku eksisting Metrolist.
5. `floatingActionsBottomInset` — offset tombol aksi mengambang terhadap mini player.
6. Mood chips → filter ke `Screen.Library` via `Settings.shared.libraryFilter` (`MetrolistApp.kt:2511–2513`).
7. Home section "lebih banyak" → `Screen.HomeSection`.

**Dependensi:** `HomeViewModel`, `HomeShelfCache`, `Settings.shared`, `LocalPlayerConnection`, `MetrolistIcons`, `Navigation.kt`. **Tidak menyentuh** playback/DB/DI.

**Prioritas rekonstruksi: P0** (layar inti, kesenjangan terbesar).

---

### 2.2 Now Playing

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `e704437cf42b40aca8e7fdd128a0cba4` (kanonik v1) |
| **File Kotlin** | `shared/src/commonMain/.../components/BottomSheet.kt` (player sheet), konten player dari shared |
| **Titik masuk** | `MetrolistApp.kt:1807–1837` `BottomSheet(...)` + `expandedContent` |
| **Status** | ❌ **Metrolist penuh** |
| **Komponen Aeris** | Hanya `AerisMiniPlayer` sebagai `collapsedContent` (`:1872`); konten expanded = Metrolist |
| **Komponen Metrolist** | Seluruh konten Now Playing expanded: artwork, scrubber, kontrol, tab Lagu/Video |

**Perbedaan konkret vs Stitch Now Playing v1.** Bukti perangkat (dump `uiautomator` saat sheet expanded):

Node yang benar-benar ada: `Lagu`, `Video`, `Ciutkan`, `Putar di TV dan pengeras suara`, `Sampul album`, `Bagikan`, `Suka`, `Posisi pemutaran`, `Sebelumnya`, `Berikutnya`, `Antrean`, `Waktu tidur`, `Acak`, `Lirik`, `Ulang: Nonaktif`, `Opsi lainnya`.

| Elemen Stitch | Status sekarang |
|---|---|
| Art besar | 🟡 Ada (`Sampul album` 72–1152 x, 1080w) tapi radius/padding Metrolist |
| Judul + artis | 🟡 Ada, tipografi Metrolist |
| Scrubber track 4px, thumb 14→18px | ❌ Tidak sesuai spec. Metrolist pakai `Slider` default |
| Timestamp tabular (`tnum`) | ❌ Tidak dijamin — Metrolist tidak memakai `body-sm` Inter tnum |
| Kontrol utama play/pause | 🟡 Ada, ukuran Metrolist |
| Shuffle/repeat | 🟡 Ada (`Acak`, `Ulang`), styling Metrolist |
| Aksi sekunder (like, queue, lyrics) | 🟡 Ada (`Suka`, `Antrean`, `Lirik`), styling Metrolist |
| Tab `Lagu`/`Video` | ➕ Ada di app, **tidak ada di Stitch** |
| `Putar di TV dan pengeras suara` | ➕ Ada di app, tidak ada di Stitch |
| `Waktu tidur` (sleep timer) | ➕ Ada di app, tidak ada di Stitch |
| Tanpa bottom nav | ✅ Sudah benar (by design) |

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. `BottomSheet` anchor/state machinery (`state.expandSoft()`, `collapseSoft()`, drag, `previousAnchor`) — sudah diaudit Phase 2.12, stabil.
2. `AerisMiniPlayer` sebagai collapsed content + alpha transition (`morphCollapsedContainer`).
3. Tab Lagu/Video (fitur Metrolist: video playback) — **jangan hapus**, Stitch tidak punya konsep video.
4. Queue (`Antrean`), Lyrics (`Lirik`), Sleep timer (`Waktu tidur`), Cast (`Putar di TV`) — semua fitur nyata Metrolist. **Stitch tidak mendesainnya** (DESIGN_GAPS G1, G6).
5. `preserveContentWhenCollapsed`, `isDraggableWhenCollapsed`, predictive back.
6. `LocalPlayerSheetContainer` untuk mini player morph.
7. Progress updates tanpa rekomposisi penuh.

**Dependensi:** `shared/ui/components/BottomSheet.kt` (shared, dipakai Desktop/iOS — **risiko tinggi**), `PlayerViewModel`/`playerConnection`, `AerisMiniPlayer`.

**Prioritas rekonstruksi: P0**, **tetapi** dengan catatan besar: `BottomSheet.kt` adalah `shared/commonMain`. Mengubah isinya menyentuh Desktop/iOS. Rekomendasi: rekonstruksi **konten** (`expandedContent`) saja, biarkan `BottomSheet` mekanis tetap.

---

### 2.3 Search

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `350935ad01a243b7896030e2cef34153` (kanonik v1) |
| **File Kotlin** | `ui/screens/SearchScreen.kt` (36.828 B) |
| **Titik masuk** | `MetrolistApp.kt:2598` → `SearchScreen(...)` |
| **Status** | ❌ **Metrolist penuh** + 🟡 shell Aeris |
| **Komponen Aeris** | Hanya bottom nav + mini player |
| **Komponen Metrolist** | Search bar, filter chips, seluruh hasil & seksi |

**Perbedaan konkret vs Stitch Search v1.** Heading Stitch v1 (`SCREEN_COMPARISON.md:122–126`):

```
Search · Recent Searches · Trending In The Vault · Top Audio Hits
Browse Soundscapes · Echoes in the Mist · Listener Profile
```

| Seksi Stitch | Status sekarang |
|---|---|
| Search bar (focus border → `primary`) | 🟡 Ada search bar, styling Metrolist |
| `Recent Searches` | 🟡 Metrolist punya riwayat pencarian, label berbeda |
| `Trending In The Vault` | ❌ Tidak ada |
| `Top Audio Hits` | ❌ Tidak ada |
| `Browse Soundscapes` | ❌ Tidak ada |
| `Echoes in the Mist` | 🟡 Mini player ada |
| `Listener Profile` | ❌ Tidak ada |
| State hasil pencarian | ⚠️ **Stitch tidak mendesain** (DESIGN_GAPS §5.7) — jangan dikarang |

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. **State hasil pencarian aktif** — fungsi inti, walau desainnya gap. Jangan hilang.
2. `searchResultsVisible` → memengaruhi `shouldShowNavigationBar` (`MetrolistApp.kt:735`, `:811`). Bar Aeris sengaja tetap tampil (`:1773–1775`).
3. Keyboard/IME handling + `adjustResize` (sudah diuji Phase 2.12).
4. Riwayat pencarian & penghapusannya (`search_history_removal_failed`).
5. Filter chips → tab Library.
6. Navigasi hasil ke Album/Artist/Playlist.

**Dependensi:** `SearchViewModel`, `SearchScreen.kt`, `RecognitionScreen.kt` (Kenali musik), `Settings.shared`.

**Prioritas rekonstruksi: P0** (pre-query state), hasil pencarian **P3/gap**.

---

### 2.4 Library

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `caf1450fac564baca584e9b3d5effda5` (kanonik v1) |
| **File Kotlin** | `ui/screens/LibraryScreen.kt` (42.695 B) |
| **Titik masuk** | `MetrolistApp.kt:2580` → `LibraryScreen(...)` |
| **Status** | ❌ **Metrolist penuh** + 🟡 shell Aeris |
| **Komponen Aeris** | Hanya bottom nav + mini player |
| **Komponen Metrolist** | Tabs, filter chips, seluruh daftar |

**Perbedaan konkret vs Stitch Library v1.** Heading Stitch v1 (`SCREEN_COMPARISON.md:154`): `Library · Echoes in the Mist · Alex Mercer`.

| Elemen Stitch | Status sekarang |
|---|---|
| Header `Library` | 🟡 Ada ("Koleksi"), tipografi Metrolist |
| Filter chips | 🟡 Ada, `Chip` Metrolist bukan `AerisChip` |
| `Echoes in the Mist` (now-playing state) | 🟡 Mini player ada; *track row* now-playing state belum Aeris |
| `Alex Mercer` (artist/collection) | 🟡 Ada sebagai baris list, styling Metrolist |
| Mini player | 🟡 Aeris 64dp |
| Bottom nav | ✅ Aeris |
| Profile drawer | ❌ Tidak ada |
| Tab internal Library | ➕ Ada di Metrolist, tidak ada di Stitch |

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. Semua tab/filter Library (lagu, album, artis, playlist, podcast, unduhan).
2. `libraryScrollToTopEvents` (`MetrolistApp.kt:2498`, `:2524`).
3. `libraryViewModel` (`:2499`) — jangan diubah.
4. Long-press menu item / multi-select bila ada.
5. Podcast library integration (`PodcastLibraryScreen.kt`).
6. Sort & view-mode preferences.

**Dependensi:** `LibraryViewModel`, `LibraryScreen.kt` (42 KB — file besar), `PodcastLibraryScreen.kt`.

**Prioritas rekonstruksi: P0**.

---

### 2.5 Profile

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `b7681881fbda4ccd94cd9a851035d1de` (Account Dashboard, kanonik) |
| **File Kotlin** | `ui/aeris/screens/AerisProfileScreen.kt` (15.062 B) |
| **Titik masuk** | `MetrolistApp.kt:2528–2538` `entry<Screen.Profile>` → `AerisProfileScreen(...)` |
| **Status** | ✅ **Aeris** (parsial — kerangka, bukan Dashboard penuh) |
| **Komponen Aeris** | `AerisSectionHeader`, `AerisArtwork`, baris navigasi custom, `HorizontalDivider` token |
| **Komponen Metrolist** | Tidak ada (kecuali ikon dari `MetrolistIcons`) |

**Perbedaan konkret vs Stitch Account Dashboard.**

| Seksi Stitch | Status sekarang |
|---|---|
| `Profile` header | ✅ Ada (`AerisSectionHeader`) |
| `Marcus Vane` (nama akun) | 🟡 Ada, tapi fallback "Profil"/"Masuk" saat signed-out — benar secara logika, beda secara visual |
| Avatar | ✅ `AerisArtwork` dengan placeholder token |
| `Cloud Vault Synchronization` | ❌ Tidak ada |
| `Authorized Devices (3/5)` | ❌ Tidak ada |
| `Security & Credentials` | ❌ Tidak ada |
| `Session & Architecture` | ❌ Tidak ada |
| Bottom nav Profile aktif | ✅ Benar (pill indicator terlihat di screenshot) |
| Baris `Pengaturan` | ➕ Ada di app, tidak ada di Account Dashboard Stitch |
| Baris `Statistik` / `Riwayat` | ➕ Ada di app (saat signed-in), tidak ada di Stitch |

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. Tiga callback navigasi: `onNavigateToSettings`, `onNavigateToStatistics`, `onNavigateToHistory` (`MetrolistApp.kt:2531–2533`).
2. `onSignIn` → `Screen.Login`.
3. **`onLogout = null`** — sengaja nonaktif. Komentar di `MetrolistApp.kt:2534–2536` menjelaskan: flow logout terverifikasi juga me-relaunch proses (`:952–964`), yang tidak boleh dilakukan screen ini. **Jangan aktifkan tanpa menyelesaikan itu.**
4. State signed-out eksplisit (tombol "Masuk").
5. `authManager.isLoggedIn` / `accountName` / `accountThumbnail` dibaca langsung dari snapshot state — **jangan** di-`remember` (komentar `AerisProfileScreen.kt:137–139`).
6. Fallback "User" untuk nama kosong (`:208–210`).
7. Vertical scroll unconditional (`:110–112`) — penting untuk landscape pendek.

**Dependensi:** `AuthManager`, `AerisSectionHeader`, `AerisArtwork`, `MetrolistIcons`.

**Prioritas rekonstruksi: P1** (memperluas ke Account Dashboard lengkap: Cloud Vault, Authorized Devices, Security, Session).

---

### 2.6 Account Dashboard

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `b7681881fbda4ccd94cd9a851035d1de` |
| **File Kotlin** | **Belum ada.** Tidak ada rute `Screen.AccountDashboard` |
| **Titik masuk** | — |
| **Status** | ❌ **Tidak ada layar terpisah** |
| **Komponen Aeris** | — |
| **Komponen Metrolist** | — |

**Catatan penting.** Stitch memperlakukan **Profile** dan **Account Dashboard** sebagai layar yang **sama** (`SCREEN_INVENTORY.md:100` — "Kanonik untuk Profile/Account"). Di app, `Screen.Profile` → `AerisProfileScreen`. Jadi "Account Dashboard" **bukan rute terpisah**; ia adalah **target kelengkapan** dari `AerisProfileScreen`.

| Seksi Stitch Account Dashboard | Status |
|---|---|
| Profile identity | ✅ (kerangka) |
| Cloud Vault Synchronization | ❌ |
| Authorized Devices (3/5) | ❌ |
| Security & Credentials | ❌ |
| Session & Architecture | ❌ |
| Bottom nav Profile aktif | ✅ |

**Fitur lama wajib dipertahankan:** identik dengan §2.5.

**Dependensi:** `AuthManager`, `Settings.shared`, modul sync (bila Cloud Vault mau diimplementasi — **di luar scope visual**, butuh backend).

**Prioritas rekonstruksi: P1**. **Catatan:** "Cloud Vault Synchronization" & "Authorized Devices" adalah **fitur backend yang tidak ada di Metrolist**. Merekonstruksi UI-nya tanpa backend = UI kosong/mock. **Jangan dikarang** (DESIGN_GAPS roh aturan: jangan mengarang desain/detail). Rekomendasi: tampilkan seksi hanya bila data nyata tersedia, atau tandai "belum tersedia".

---

### 2.7 Sign In

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `5c58b19abca34b5e93ffe8d8d26e9c81` |
| **File Kotlin** | `ui/screens/LoginScreen.kt` (35.263 B) |
| **Titik masuk** | `MetrolistApp.kt:2620`, `:2627` → `LoginScreen(...)` |
| **Status** | ❌ **Metrolist penuh** |
| **Komponen Aeris** | **Nol** (diverifikasi: `Aeris refs: 0`) |
| **Komponen Metrolist** | 27 pemakaian Material3 API (`OutlinedTextField`, `Button`, `Text`, …) |

**Perbedaan konkret vs Stitch Sign In.**

| Elemen Stitch | Status sekarang |
|---|---|
| Heading `Welcome Back` | 🟡 Ada heading login, teks berbeda |
| Field email | 🟡 Ada (`OutlinedTextField` Metrolist) |
| Field password | 🟡 Ada |
| Link `reset` (reset password) | 🟡 Kemungkinan ada (Metrolist punya reset flow) |
| Link `create-account` | 🟡 Ada (navigasi ke `Screen.Login` varian) |
| Styling token Aeris | ❌ Tidak ada. Field & tombol M3 default |

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. **Seluruh alur autentikasi Metrolist** — ini backend nyata (InnerTube). Jangan disentuh.
2. `DiscordLoginFlow.kt` (3.192 B) — integrasi Discord.
3. Reset password flow.
4. Validasi & pesan error (string resource).
5. Web-auth / cookie handling.
6. `LoginScreen.kt` **35 KB** menandakan banyak state (loading, error, 2FA, dsb). Rekonstruksi visual **harus** memetakan semuanya, bukan hanya happy path.

**Dependensi:** `LoginViewModel`, auth backend, `AuthManager`, `DiscordLoginFlow.kt`.

**Prioritas rekonstruksi: P1**. **Risiko tinggi** — file besar, alur kritikal.

---

### 2.8 Create Account

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `f8bf971815c9458fbc54c7c96c68c4a8` |
| **File Kotlin** | Bagian dari `ui/screens/LoginScreen.kt` (mode create) |
| **Titik masuk** | `MetrolistApp.kt:2620`/`:2627` (varian) |
| **Status** | ❌ **Metrolist penuh** |
| **Komponen Aeris** | **Nol** |
| **Komponen Metrolist** | Material3 fields & buttons |

**Perbedaan konkret vs Stitch Create Account.**

| Elemen Stitch | Status sekarang |
|---|---|
| Heading `Craft Your Aeris Identity` | 🟡 Ada heading, teks Metrolist |
| Field (email/password/dst) | 🟡 Ada |
| Toggle visibilitas password | 🟡 Kemungkinan ada |
| Link balik ke sign in | 🟡 Ada |
| Styling token Aeris | ❌ |

**Catatan blocker.** Metrolist **tidak mendukung pembuatan akun internal** — autentikasi via Google/YouTube account. Stitch mendesain alur create-account penuh, tetapi backend-nya **tidak ada**. **JANGAN mengarang** layar create-account yang tidak berfungsi. Ini gap produk, bukan gap visual.

**Fitur lama wajib dipertahankan:** alur auth yang ada (§2.7).

**Dependensi:** `LoginScreen.kt`, auth backend.

**Prioritas rekonstruksi: P2** — **dengan prasyarat keputusan produk**: apakah create-account akan didukung sama sekali.

---

### 2.9 Audio Settings

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `54f186e9a2b8492e99c4813f24096723` |
| **File Kotlin** | **Tidak ada layar Aeris.** EQ engine ada di `androidApp/src/main/kotlin/.../playback/EqualizerAudioProcessor.kt` (3.583 B), `SystemAudioEffects.kt` (2.733 B), `MetroEqProfilePicker.kt` (2.082 B) |
| **Titik masuk** | Tidak ada rute `Screen.AudioSettings` |
| **Status** | ❌ **Tidak ada UI** |
| **Komponen Aeris** | — |
| **Komponen Metrolist** | Tidak ada layar EQ. Hanya file-picker profil EQ (`rememberMetroEqProfilePicker`, `MetroEqProfilePicker.kt:19–20`) |

**Perbedaan konkret vs Stitch Audio Settings.**

| Seksi Stitch | Status |
|---|---|
| `Aeris Audio Settings` header | ❌ |
| `10-Band EQ Engine` (slider + preset `applyPreset`, `resetSliders`) | ❌ **Tidak ada UI sama sekali** |
| `Spatial Engine & Stage` (`setSpatialMode`) | ❌ Tidak ada |
| `savePresetPrompt` | ❌ Tidak ada |

**Temuan penting.** EQ **engine** sudah ada (`EqualizerAudioProcessor`, `SystemAudioEffects`), tetapi **tidak ada layar untuk mengendalikannya** selain pemilihan file profil (`MetroEqProfilePicker`). Jadi ini adalah **celah UI nyata**: fungsionalitas ada, presentasi tidak.

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. `EqualizerAudioProcessor` — jangan diubah (aturan: jangan sentuh audio).
2. `SystemAudioEffects` — `android.media.audiofx`.
3. `MetroEqProfilePicker` — import profil EQ dari file.
4. `NormalizationAudioProcessor` — normalisasi loudness.
5. `AudioOffloadEligibility`, `AudioOutputDiagnostics`, `AudioOutputRecovery`.

**Dependensi:** `EqualizerAudioProcessor`, `SystemAudioEffects`, `MetroEqProfilePicker`, `Settings.shared` (persist profil).

**Prioritas rekonstruksi: P1** — satu-satunya Settings yang ada di Stitch, dan engine-nya sudah siap. Nilai tinggi.

---

### 2.10 Account Welcome

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `4c28c541f49043b8b95700aab0a53527` |
| **File Kotlin** | **Tidak ada.** Tidak ada rute onboarding/welcome |
| **Titik masuk** | — |
| **Status** | ❌ **Tidak ada** |
| **Komponen Aeris** | — |
| **Komponen Metrolist** | — |

**Perbedaan konkret vs Stitch Account Welcome.**

| Elemen Stitch | Status |
|---|---|
| Headline `Your music, your space.` | ❌ |
| Basis empty state / onboarding | ❌ |
| Tanpa bottom nav (layar fokus) | — |

**Catatan.** Stitch mendefinisikan ini sebagai **onboarding/empty state** (`SCREEN_INVENTORY.md:113` — "Kanonik — onboarding/empty state"). Metrolist tidak punya onboarding; ia langsung ke Home.

**Fitur lama wajib dipertahankan:** startup flow Metrolist (`LocalStartupPresentation`, splash, `homeRequired`) — **jangan** disisipi layar yang memblokir startup.

**Dependensi:** navigasi startup (`MetrolistApp.kt` startup presentation).

**Prioritas rekonstruksi: P2**. Sebagai **basis `AerisEmptyState`** (DESIGN_GAPS A6) ia lebih bernilai daripada sebagai layar onboarding.

---

### 2.11 Device Management

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `9d115636b5324190ad39ab782281ed3c` |
| **File Kotlin** | `ui/screens/DeviceConnectSheet.kt` (6.240 B) — **bukan** Device Management |
| **Titik masuk** | `DeviceConnectSheet` **tidak** direferensikan di `MetrolistApp.kt` |
| **Status** | ❌ **Tidak ada layar** (ada dokumen terpisah `docs/device-connect.md`) |
| **Komponen Aeris** | — |
| **Komponen Metrolist** | `DeviceConnectSheet` — fungsi berbeda (connect ke device/perangkat) |

**Perbedaan konkret vs Stitch Device Management.**

| Seksi Stitch | Status |
|---|---|
| `Device Management` header | ❌ |
| `Active Seats` (3/5) | ❌ |
| `Universal Device Synchronization` | ❌ |
| `handleRevokeAll` | ❌ |
| `confirmDeviceSignOut` | ❌ |
| Bottom nav | ❌ |

**Catatan blocker.** "Active Seats (3/5)" dan "Universal Device Synchronization" adalah **konsep langganan/akun cloud** yang tidak ada di Metrolist. `docs/device-connect.md` menjelaskan fitur *berbeda* (koneksi perangkat playback, bukan seat management akun).

**Fitur lama wajib dipertahankan:** `DeviceConnectSheet` sebagai fitur terpisah; jangan digabung/dihapus.

**Dependensi:** backend akun (tidak ada), `DeviceConnectSheet.kt` (fitur lain).

**Prioritas rekonstruksi: P3** — **diblokir backend**. UI tanpa data = mock. Jangan dikarang.

---

### 2.12 Listening Insights

| Field | Nilai |
|---|---|
| **Screen ID Stitch** | `e7311503f04442aba6a8c6748f2f3af4` |
| **File Kotlin** | `ui/screens/StatsScreen.kt` (13.985 B), `ui/screens/settings/StatsScreen.kt` (13.985 B) |
| **Titik masuk** | `MetrolistApp.kt:2862` → `StatsScreen(...)`, dari Profile `onNavigateToStatistics` |
| **Status** | ❌ **Metrolist penuh** |
| **Komponen Aeris** | Nol |
| **Komponen Metrolist** | Seluruh statistik |

**Perbedaan konkret vs Stitch Listening Insights.**

| Seksi Stitch | Status |
|---|---|
| `Listening Insights` header | 🟡 Ada "Statistik" (judul berbeda) |
| `19-Day Audio Streak` | ❌ Tidak ada |
| `Top Soundscapes` | ❌ Tidak ada |
| `Most-Played Artists` | 🟡 Ada padanan (top artists), styling Metrolist |
| `Acoustic Fidelity Metrics` | ❌ Tidak ada |
| Bottom nav | 🟡 Shell Aeris ada |

**Fitur/perilaku lama yang WAJIB dipertahankan**

1. Seluruh perhitungan statistik Metrolist (top songs/artists/albums, waktu dengar).
2. Sumber data: database lokal / play history — **jangan diubah**.
3. Navigasi dari Profile (`onNavigateToStatistics`).
4. `StatisticsDetail` (`MetrolistApp.kt` — rute detail).

**Dependensi:** `StatsScreen.kt`, database statistik, `HistoryScreen.kt` (terkait).

**Prioritas rekonstruksi: P3** (DESIGN_GAPS A9: "masuk scope v1 atau ditunda" — belum diputuskan).

---

## 3. Daftar komponen bersama yang perlu direkonstruksi

### 3.1 Sudah ada (6) — verifikasi terhadap spec handoff

| Komponen | File | Spec handoff | Kondisi | Catatan |
|---|---|---|---|---|
| `AerisBottomNav` | 11.855 B | §6.2: tinggi 64px, border atas 1px, pill indicator, `label-sm` | ✅ Ada & dipakai | — |
| `AerisMiniPlayer` | 14.230 B | §6.1: 72px, radius 24, artwork 52px, scrubber 2px | 🟡 Ada tapi **64dp**, bukan 72dp | Konstanta lokal `AerisMiniPlayerHeight = 64.dp` (`:105`). `AerisDock.miniPlayerHeight = 72.dp` tidak dipakai — sengaja, terdokumentasi `:97–104` |
| `AerisTrackRow` | 14.640 B | §9.5: row 64px, drag handle 24px, art 44px, equalizer | ✅ Ada | **Belum dipakai di layar mana pun** (hanya internal) |
| `AerisSectionHeader` | 7.619 B | `headline-md` 20/500 | ✅ Ada, dipakai di Profile | — |
| `AerisArtwork` | 7.084 B | — | ✅ Ada, dipakai di Profile/MiniPlayer/TrackRow | — |
| `AerisIconButton` | 6.376 B | §9.3: touch target 44×44, ikon 24px | ✅ Ada | — |

**Temuan:** `AerisTrackRow` sudah dibuat dan lengkap tetapi **tidak dipakai** di Home/Search/Library (ketiganya masih Metrolist). Ini aset siap-pakai yang bisa langsung dipakai di fase rekonstruksi.

### 3.2 Belum ada (prioritas menurut handoff §3)

| # | Komponen | Prioritas handoff | Dipakai di | Blocker |
|---|---|---|---|---|
| 1 | `AerisScaffold` | P0 | semua tab screen | — |
| 2 | `AerisCard` (album/playlist) | P0 | Home, Search, Library | — |
| 3 | `AerisChip` (filter) | P1 | Search, Library | — |
| 4 | `AerisSearchBar` | P1 | Search | — |
| 5 | `AerisButton` (primary/ghost/icon) | P1 | semua | — |
| 6 | `AerisScrubber` | P1 | Now Playing, mini player | — |
| 7 | `AerisProfileDrawer` | P2 | Home, Library | — |
| 8 | `AerisEqualizerBars` | P2 | track row playing state | — |
| 9 | `AerisEmptyState` | P2 | Library/Search kosong | pola Account Welcome |
| 10 | `AerisEqSlider` (10-band) | P2 | Audio Settings | butuh ikat ke `EqualizerAudioProcessor` |

### 3.3 Yang dibutuhkan tetapi TIDAK ada di handoff (gap)

| Kebutuhan | Mengapa | Rekomendasi |
|---|---|---|
| `AerisSpeedDialGrid` | Home app punya "Speed dial", Stitch tidak | **Jangan dikarang.** Keputusan produk: pertahankan (pakai token) atau hapus |
| `AerisMoodChip` | Chip mood app, Stitch hanya punya filter chip generik | Pakai `AerisChip` + tandai sebagai ekstensi |
| `AerisQueueSheet` | Queue = GAP TOTAL (DESIGN_GAPS §2) | Tunggu desain. `AerisTrackRow` bisa dipakai lebih awal |
| `AerisLyricsScreen` | Lyrics = GAP (§5.4) | Pakai `body-md` + `onSurfaceVariant` (asumsi A5) |
| `AerisVideoTab` | Now Playing app punya tab Video, Stitch tidak | Pertahankan; styling pakai token |

---

## 4. Urutan implementasi yang direkomendasikan

### Prinsip pengurutan

1. **Komponen bersama dulu, layar kemudian** — mini player & bottom nav dipakai di 10 layar (handoff §8 "Aturan urutan").
2. **Layar dengan gap Stitch terkecil dulu** — hasil terlihat cepat, risiko rendah.
3. **Jangan kerjakan layar yang diblokir backend** (Device Management, Account Dashboard seksi cloud, Create Account).
4. **Jangan sentuh `shared/`** kecuali terpaksa — menyentuh Desktop/iOS.

### Fase 3.1 — Fondasi komponen (tanpa menyentuh layar)

| Urutan | Pekerjaan | Alasan | Risiko |
|---|---|---|---|
| 1 | `AerisScaffold` — insets 64 + 72 + 8 | Semua tab screen butuh. Menyatukan perhitungan inset yang sekarang tersebar di `MetrolistApp.kt:796–877` | **Sedang** — inset sudah rumit & pernah jadi sumber bug (lihat audit rotasi) |
| 2 | `AerisCard` (album/playlist) | Dipakai Home + Search + Library | Rendah |
| 3 | `AerisButton` (primary/ghost/icon) | Dipakai semua | Rendah |
| 4 | `AerisChip` (filter) | Search + Library | Rendah |
| 5 | `AerisSearchBar` | Search | Rendah |
| 6 | `AerisScrubber` (thumb 14→18, track 4px) | Now Playing + mini player | Rendah (presentational) |
| 7 | `AerisEqualizerBars` | Track row playing state | Rendah |

**Gate:** setiap komponen diverifikasi terhadap screenshot Stitch PNG kanonik sebelum lanjut.

### Fase 3.2 — Library (layar dengan gap terkecil)

**Mengapa Library dulu, bukan Home:** struktur Stitch Library hanya 3 heading (`Library · Echoes in the Mist · Alex Mercer`) — paling sederhana dari 4 layar inti. Home punya 10 heading + 6 seksi. Mulai dari yang paling kecil memberi feedback loop cepat dan membangun pola (chips, track row) yang dipakai ulang.

Pekerjaan: header `AerisSectionHeader`, `AerisChip` filter row, `AerisTrackRow` untuk list, integrasi `AerisCard` untuk album/playlist. **Pertahankan** semua tab/filter/sort/`libraryViewModel`.

### Fase 3.3 — Search (pre-query state)

Header, `AerisSearchBar`, `AerisChip`, seksi `Recent Searches`. **State hasil pencarian = gap**, tetap pakai layout Metrolist dengan token Aeris, tandai sebagai gap.

### Fase 3.4 — Home

Paling besar. Butuh keputusan produk dulu:

- Apakah `Speed dial` dipertahankan? (tidak ada di Stitch)
- Apakah `Mix lagu` dipertahankan? (tidak ada di Stitch)
- Apakah baris chip mood dipertahankan sebagai Home section?
- Apakah 6 seksi Stitch (`Jump Back In`, `Made For You`, `Popular Albums`, `Recommended Tracks`, `Explore Sonic Domains`, `Your Library`) akan dipetakan ke data Metrolist? **Ini butuh pemetaan data nyata, bukan sekadar UI.**

**Blocker parsial:** seksi Stitch yang tidak punya padanan data Metrolist (mis. `Explore Sonic Domains`) **tidak boleh dikarang**. Perlu keputusan: hapus, atau ganti dengan seksi nyata Metrolist bergaya Aeris.

### Fase 3.5 — Now Playing (konten saja)

**Jangan** ubah `shared/ui/components/BottomSheet.kt`. Rekonstruksi hanya `expandedContent`: artwork, scrubber (`AerisScrubber`), kontrol, aksi sekunder. **Pertahankan** tab Lagu/Video, Queue, Lyrics, Sleep timer, Cast.

### Fase 3.6 — Profile/Account Dashboard (perluas)

Tambah seksi yang punya data nyata. `Cloud Vault Synchronization` / `Authorized Devices` / `Security & Credentials` / `Session & Architecture` → **hanya bila backend tersedia**; selain itu tandai "belum tersedia".

### Fase 3.7 — Audio Settings (nilai tinggi, engine siap)

Satu-satunya Settings di Stitch. `AerisEqSlider` 10-band diikat ke `EqualizerAudioProcessor` + `SystemAudioEffects`. **Wajib:** audio engine tidak boleh diubah — hanya UI baru yang memanggil API yang sudah ada.

### Fase 3.8 — Auth (Sign In)

`LoginScreen.kt` 35 KB. Risiko tertinggi. Rekonstruksi visual **tanpa** menyentuh alur auth. Petakan semua state (loading, error, 2FA, reset).

### Fase 3.9 — Opsional / diblokir

- Account Welcome → utamakan sebagai `AerisEmptyState` (A6)
- Listening Insights (A9 belum diputuskan)
- Device Management (diblokir backend)
- Create Account (diblokir backend — Metrolist tidak punya registrasi internal)

---

## 5. Risiko regresi dan dependensi

### 5.1 Risiko berdasarkan lapisan

| Lapisan | Risiko | Mitigasi |
|---|---|---|
| **`shared/` (BottomSheet, TrackRow, FocusOutline, SpeedDialGrid)** | **TERTINGGI** — dipakai Desktop & iOS | Jangan ubah signature. Rekonstruksi hanya di `androidApp`. Bila terpaksa, jalankan `:shared:desktopTest` |
| **Playback/audio** | Tinggi | Aturan mutlak: jangan ubah `EqualizerAudioProcessor`, `SystemAudioEffects`, `playerConnection` |
| **Inset & posisi MiniPlayer** | Sedang | Sudah pernah jadi sumber bug rotasi (Phase 2.12). `AerisScaffold` harus **menggantikan**, bukan menambah, perhitungan di `MetrolistApp.kt:796–877` |
| **Auth flow (`LoginScreen.kt` 35 KB)** | Sedang-tinggi | Visual-only; petakan semua state; uji login nyata |
| **`HomeShelfCache` / `homeContentText()`** | Sedang | Optimasi Phase 2.12.1 (`HomeScreen.kt:252–255`) — jangan rusak |
| **Navigasi/rute** | Sedang | Pertahankan `Navigation.kt` & semua `Screen.*` key; hanya ganti presentation |
| **String resource** | Rendah | Semua teks lewat `Res.string.*`; jangan hardcode |
| **`pureBlack` / tema** | Rendah | Aeris token berlaku unconditional (Phase 2.11); jangan konsultasikan `pureBlack` di jalur Aeris |

### 5.2 Fitur yang TIDAK boleh hilang (ringkasan lintas layar)

| Fitur | Ada di | Stitch punya? |
|---|---|---|
| Speed dial | Home | ❌ |
| Mix lagu | Home | ❌ |
| Mood chips | Home | ❌ (hanya filter chip generik) |
| Tab Lagu/Video | Now Playing | ❌ |
| Queue / Antrean | Now Playing | ❌ GAP |
| Lyrics / Lirik | Now Playing | ❌ GAP |
| Sleep timer / Waktu tidur | Now Playing | ❌ |
| Cast / Putar di TV | Now Playing | ❌ |
| Search results aktif | Search | ❌ GAP |
| Library tabs & podcast | Library | ❌ |
| Statistik (top songs/artists/albums) | Listening Insights | 🟡 sebagian |
| EQ profile import | Audio Settings | ❌ |
| Discord login | Sign In | ❌ |
| Logout relaunch flow | Profile | ❌ |

**Prinsip:** **Stitch bukan acuan untuk menghapus fitur.** Yang direkonstruksi adalah *presentasi*, bukan *kapabilitas*. Setiap fitur di atas harus tetap berfungsi setelah rekonstruksi, dengan styling Aeris.

### 5.3 Dependensi berisiko

| Dependensi | Kenapa berisiko |
|---|---|
| `shared/ui/components/BottomSheet.kt` | Shared KMP — Desktop/iOS |
| `AerisDock.miniPlayerHeight` (72dp) vs `AerisMiniPlayerHeight` (64dp) | Dua nilai berbeda & disengaja. Rekonsiliasi butuh keputusan desain |
| `MetrolistApp.kt` (2.500+ baris) | File terbesar; perubahan inset berdampak global |
| `AuthManager` | Snapshot state; jangan di-`remember` |
| `Settings.shared` | Sumber `libraryFilter`, `miniPlayerType`, `forceBottomNavBar` |

### 5.4 Risiko "mengarang desain"

DESIGN_GAPS §7.1 & handoff §7.1 melarang mengarang desain untuk G1–G8. Risiko konkret di fase 3:

| Gap | Risiko bila dikarang |
|---|---|
| Queue (G1) | Layout tanpa acuan → inkonsisten, harus didesain ulang |
| Search results (G9) | Sama |
| Album/Artist/Playlist detail (G3–G5) | Sama, dan ini layar besar |
| Settings penuh (G2) | Sama |
| Lyrics (G6), Download (G7), Empty state (G8) | Sama |

**Rekomendasi:** untuk gap, gunakan komponen & token Aeris yang **sudah ada**, dan **tandai eksplisit** di kode sebagai "token-based, menunggu desain".

---

## 6. Rencana pengujian visual setelah implementasi

### 6.1 Prasyarat

- Screenshot Stitch **PNG kanonik full-res** sebagai acuan (`SCREEN_INVENTORY.md`: Home 1.9 MB, Now Playing 900 KB, Search 820 KB, Library 514 KB, Account Dashboard 708 KB, Audio Settings 405 KB, Device Management 556 KB, Sign In 201 KB, Create Account 465 KB, Listening Insights 538 KB, Account Welcome 439 KB)
- Perangkat uji: Infinix X6873, Android 16, 1224×2720 @480dpi, build debug `com.metrolist.music.debug`
- **Catatan jujur:** Stitch dirancang untuk kanvas **780px** (mobile). Perangkat uji **1224px** (408dp lebar) — bukan perbandingan 1:1 piksel. Verifikasi harus pada **proporsi, spacing token, tipografi, warna**, bukan piksel absolut.

### 6.2 Protokol per layar

| Langkah | Metode |
|---|---|
| 1. Baseline | Screenshot perangkat sebelum perubahan (`.verify/phase3_<screen>_before.jpg`) |
| 2. Implementasi | Rekonstruksi |
| 3. Capture | `adb shell screencap` → pull → downscale ~400px → `.verify/phase3_<screen>_after.jpg` |
| 4. Bandingkan | Sisi-banding Stitch PNG vs after |
| 5. Verifikasi token | Sampling piksel: canvas `#0f1419`, card `#1b2026`, elevated `#30353b`, primary `#aecbda`, onSurface `#dee3eb`, onSurfaceVariant `#c2c7cb`, outlineVariant `#42484b` |
| 6. Verifikasi tipografi | Plus Jakarta Sans untuk headline, Inter untuk body/label; timestamp tabular |
| 7. Verifikasi radius | 8 / 24 / 32 / 48 / full |
| 8. Verifikasi spacing | 4/8/16/24/32/48, margin 20, gutter 16 |

### 6.3 Checklist fungsional per layar (wajib, bukan opsional)

| Layar | Uji fungsional |
|---|---|
| Home | Pull-to-refresh; scroll-to-top saat tap tab aktif; tap album/artist/playlist/podcast/browse; mood chip → Library terfilter; item menu; Home section "lebih banyak" |
| Now Playing | Drag expand/collapse; tab Lagu↔Video; queue sheet; lyrics; sleep timer; cast; shuffle/repeat; scrub; prev/next |
| Search | Ketik query → hasil muncul; riwayat pencarian & hapus; filter chip; keyboard tidak menutupi mini player; navigasi hasil |
| Library | Semua tab; sort; long-press menu; podcast; scroll-to-top; mini player tetap di posisi |
| Profile | Signed-out → tombol Masuk; signed-in → nama/avatar; Settings/Statistics/History navigasi; **logout tetap nonaktif** |
| Sign In | Login nyata (akun uji); error invalid; reset password; Discord flow; 2FA bila ada |
| Audio Settings | Slider EQ mengubah audio (uji dengan track); preset apply/reset; import profil file |
| Listening Insights | Data statistik cocok dengan play history nyata |

### 6.4 Matriks regresi lintas-orientasi & lintas-tema

Wajib untuk setiap layar yang selesai:

| Skenario | Alasan |
|---|---|
| Portrait | Baseline |
| Portrait → Landscape → Portrait | **Posisi mini player & inset** — sudah pernah jadi sumber bug (audit rotasi Phase 2.12) |
| Landscape dengan bar bawah Aeris (`forceBottomNavBar = true`) | Jalur Aeris penuh |
| Landscape rail (default) | Gap Phase 2.9 — pastikan tidak makin buruk |
| Keyboard terbuka (Search) | IME inset + mini player |
| Now Playing expanded saat rotasi | Anchor sheet |
| System light mode | Aeris dark-only harus tetap gelap |
| `pureBlack` aktif | Tidak boleh bocor ke jalur Aeris |
| Teks besar (font scale 1.3×–2×) | Truncation, tinggi row |
| Signed-out vs signed-in | Profile, Library |

### 6.5 Gate kualitas per fase

1. `:androidApp:ktlintCheck` (dengan `--rerun-tasks` untuk hindari false UP-TO-DATE)
2. `:androidApp:compileDebugKotlin`
3. `:androidApp:assembleDebug`
4. Bila `shared/` tersentuh: `:shared:ktlintCommonMainSourceSetCheck` + `:shared:desktopTest`
5. Screenshot verifikasi disimpan di `.verify/`
6. **Tidak ada klaim "visual terverifikasi" tanpa screenshot perangkat nyata**

### 6.6 Yang TIDAK boleh dilakukan saat pengujian

- Menyatakan layar "sesuai desain" hanya dari pembacaan kode
- Menganggap screenshot emulator = perangkat fisik
- Menguji dengan data mock padahal data nyata tersedia
- Melewatkan uji landscape (sumber bug paling sering di proyek ini)

---

## 7. Bukti audit READ-ONLY

### 7.1 Bukti Git

Diambil **sebelum** dan **sesudah** penulisan laporan ini.

| Pemeriksaan | Nilai |
|---|---|
| `git rev-parse HEAD` | `bc6c185094e921e54c21e970fa01b964e3c1eb0b` (tidak berubah) |
| `git rev-parse --abbrev-ref HEAD` | `main` |
| `git rev-list --count origin/main..HEAD` | **0** (tidak ada commit) |
| `git stash list` | **kosong** (tidak ada stash) |
| `git diff --stat` | **6 files changed, 263 insertions(+), 101 deletions(-)** — identik dengan baseline pra-audit (perubahan Phase 2.12.1, **bukan** dari audit ini) |
| `git diff --name-only` | `MetrolistApp.kt`, `Navigation.kt`, `HomeScreen.kt`, `FocusOutline.kt`, `SpeedDialGrid.kt`, `Screen.kt` — **keenamnya sudah modified sebelum audit ini dimulai** |

**Bukti kunci:** tidak ada file Kotlin baru yang muncul di `git status`. Tidak ada file Kotlin yang berubah hash-nya.

### 7.2 Bukti hash dokumen

Hash SHA-256 seluruh file `docs/*.md` yang ada dicatat **sebelum** penulisan laporan (32 file). Setelah penulisan, hash dibandingkan ulang — **semuanya identik**. Satu-satunya file baru adalah `docs/AERIS_PHASE_3_READINESS_AUDIT.md` itu sendiri.

### 7.3 Bukti operasi yang TIDAK dilakukan

| Larangan | Status |
|---|---|
| Membuat/mengubah/menghapus/memindahkan file source | ✅ Tidak dilakukan (hanya 1 file laporan baru, sesuai permintaan output) |
| Refactor | ✅ Tidak dilakukan |
| Mengubah playback engine / queue / database / DI / API / streaming | ✅ Tidak disentuh |
| Mengubah Gradle / dependency / konfigurasi | ✅ Tidak disentuh |
| Commit / push | ✅ Tidak dilakukan (0 ahead, 0 stash) |
| Optimasi performa | ✅ Tidak dilakukan |
| Mengarang detail desain | ✅ Tidak dilakukan — semua seksi yang tidak ada di Stitch ditandai eksplisit |

### 7.4 Operasi yang DILAKUKAN (semuanya read-only terhadap kode)

- Membaca file Kotlin & dokumen handoff
- `grep`/`Select-String` untuk inventarisasi
- `adb shell dumpsys`, `uiautomator dump`, `screencap` (observasi perangkat)
- Menjalankan aplikasi yang **sudah terpasang** (`com.metrolist.music.debug`) — **tidak ada build**
- Menyimpan 2 screenshot verifikasi ke `.verify/` (direktori artefak yang sudah ada, bukan source code)

### 7.5 Catatan tentang `.verify/`

Dua file baru ditambahkan ke `.verify/`:
- `phase3_home_current.jpg` (screenshot Home)
- `phase3_profile_current.jpg` (screenshot Profile)

`.verify/` adalah direktori artefak verifikasi (sudah ada sejak fase sebelumnya, berisi log build, screenshot, dsb.) — **bukan source code**, dan sudah berstatus untracked di git. Ini adalah **bukti audit**, bukan perubahan implementasi. Bila dikehendaki, file ini dapat dihapus tanpa memengaruhi apa pun.

---

## 8. Ringkasan eksekutif

| Pertanyaan | Jawaban |
|---|---|
| Berapa layar yang sudah Aeris? | **1 dari 12** — Profile (dan itupun parsial) |
| Berapa yang masih Metrolist? | **11 dari 12** |
| Shell navigasi? | ✅ Sudah Aeris penuh (bottom nav + mini player) |
| Token layer? | ✅ Lengkap (8 file) |
| Komponen Aeris tersedia? | 6 (1 di antaranya, `AerisTrackRow`, belum dipakai di layar mana pun) |
| Komponen yang masih harus dibuat? | 10 (per handoff §3) |
| Gap terbesar? | **Home** — 6 seksi Stitch tidak ada, 3 seksi app tidak ada di Stitch |
| Layar paling siap direkonstruksi? | **Library** (3 heading Stitch) |
| Layar paling berisiko? | **Sign In** (`LoginScreen.kt` 35 KB, alur kritikal) dan **Now Playing** (`BottomSheet` shared KMP) |
| Layar yang diblokir? | **Device Management**, **Create Account**, seksi cloud **Account Dashboard** — backend tidak ada |
| Layar dengan engine siap tapi UI belum ada? | **Audio Settings** — EQ engine ada, UI nol |
| Estimasi fase? | 9 sub-fase (3.1–3.9) |

### Rekomendasi langkah berikut

1. **Putuskan dulu** 4 pertanyaan produk yang memblokir:
   - Apakah `Speed dial` / `Mix lagu` / mood chips dipertahankan?
   - Apakah `Explore Sonic Domains` dan seksi Stitch lain dipetakan ke data nyata atau diganti?
   - Apakah create-account & device management akan didukung backend?
   - Apakah `Listening Insights` masuk scope?
2. Mulai **Fase 3.1** (`AerisScaffold` + 6 komponen) — tidak menyentuh layar, risiko rendah, membuka jalan.
3. Lanjut **Fase 3.2** (Library) sebagai pilot pola.
4. **Jangan** menyentuh `shared/` selama Phase 3.

**Tidak ada klaim bahwa pekerjaan rekonstruksi sudah dimulai atau selesai. Ini audit kesiapan saja.**
