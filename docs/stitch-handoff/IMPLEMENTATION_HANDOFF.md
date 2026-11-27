# AERIS — Implementation Handoff

> Dokumen serah-terima dari desain Stitch ke implementasi aplikasi berbasis **Metrolist**.
> Semua nilai di sini berasal dari ekstraksi Stitch read-only (`projects/4348236858345870012`).
> **Dokumen ini bukan instruksi untuk mulai coding** — ini spesifikasi rujukan.

| Field | Nilai |
|---|---|
| Project Stitch | `projects/4348236858345870012` |
| Design System | **Midnight Slate** (`assets/37947e547d78449fbae4dbb9848ff4b9`, v1) |
| Target Host | Metrolist fork (Kotlin / Jetpack Compose) |
| Total screen Stitch | 16 (4 kanonik + 4 alternatif + 8 lain) |
| Dokumen pendamping | `DESIGN_SYSTEM.md`, `SCREEN_INVENTORY.md`, `SCREEN_COMPARISON.md`, `DESIGN_GAPS.md` |
| Status | Handoff siap — implementasi **belum dimulai** |

---

## 0. PRINSIP HANDOFF

1. **Identitas Aeris dipertahankan.** Metrolist adalah *host teknis*, bukan acuan visual. Jangan meniru tampilan Metrolist (warna, radius, tipografi, shell navigasi). Semua keputusan visual mengikuti Midnight Slate.
2. **Named colors adalah satu-satunya sumber warna.** Prosa `designMd` yang bertentangan dengan token **diabaikan** (lihat `DESIGN_SYSTEM.md` §8).
3. **Tanpa copy-paste HTML.** HTML Stitch hanya referensi visual. Yang ditransfer: token, hierarki layout, struktur komponen, dan perilaku interaksi.
4. **Kanınik v1 untuk 4 layar inti.** Home / Now Playing / Search / Library memakai versi `v1` (lihat `SCREEN_COMPARISON.md`). Alternatif **tidak dihapus** dari Stitch.
5. **Jangan mengarang desain.** Layar yang belum ada (Queue, Album/Artist/Playlist Detail, Settings penuh) → ditandai gap, bukan diisi improvisasi desain produksi.
6. **Stitch dan MCP tidak disentuh.** Tidak ada `update_*`, `delete_project`, `generate_*`, atau `edit_screens`. Tool yang dipakai hanya read-only.

---

## 1. ARSITEKTUR HANDOFF DESAIN → IMPLEMENTASI METROLIST

### 1.1 Alur sumber → tujuan

```
┌──────────────────────────────────────────────────────────────┐
│ SUMBER DESAIN (Stitch, read-only)                            │
│  • design_system "Midnight Slate"  → namedColors, typography │
│  • 16 screen HTML + 15 screenshot                            │
│  • designMd (prosa: komponen, elevasi, motion)               │
└──────────────────────────────┬───────────────────────────────┘
                               │  (dibaca manual, tidak otomatis)
                               ▼
┌──────────────────────────────────────────────────────────────┐
│ LAPISAN TOKEN (Aeris Design Layer)                           │
│  AerisColors · AerisTypography · AerisSpacing · AerisRadius  │
│  → menggantikan / membungkus MaterialTheme Metrolist         │
└──────────────────────────────┬───────────────────────────────┘
                               ▼
┌──────────────────────────────────────────────────────────────┐
│ LAPISAN KOMPONEN GLOBAL (Aeris Components)                   │
│  AerisMiniPlayer · AerisBottomNav · AerisTrackRow            │
│  AerisChip · AerisScrubber · AerisCard · AerisSearchBar      │
│  → komponen bersama, tidak bergantung pada layar             │
└──────────────────────────────┬───────────────────────────────┘
                               ▼
┌──────────────────────────────────────────────────────────────┐
│ LAPISAN SCREEN (Aeris Screens di atas Metrolist)             │
│  Home · NowPlaying · Search · Library · Profile · Auth       │
│  AudioSettings · DeviceMgmt · Insights · (gap screens)       │
│  → memakai ViewModel/player Metrolist yang sudah ada         │
└──────────────────────────────┬───────────────────────────────┘
                               ▼
┌──────────────────────────────────────────────────────────────┐
│ LAPISAN DATA (Metrolist, TIDAK diubah desainnya)             │
│  Player engine · Repository · Database · Provider streaming  │
└──────────────────────────────────────────────────────────────┘
```

### 1.2 Pembagian tanggung jawab

| Lapisan | Diambil dari Aeris | Diambil dari Metrolist | Aturan |
|---|---|---|---|
| **Token** | 100% nilai warna/tipe/spacing/radius | — | Metrolist `MaterialTheme` di-override penuh |
| **Komponen global** | Shell, mini player, bottom nav, track row | — | Ditulis baru sebagai `Aeris*` composable |
| **Screen** | Layout, hierarki, urutan seksi | — | Composable baru; jangan reuse layout Metrolist |
| **State / ViewModel** | *tidak ada* (Stitch statis) | ViewModel, Repository, player state | Pakai milik Metrolist |
| **Data** | *tidak ada* | Semua data nyata | Jangan hardcode "Marcus Vance"/"Echoes in the Mist" |

### 1.3 Aturan integrasi konkret

- **Theme**: Buat `AerisTheme { ... }` yang membungkus `MaterialTheme` dengan `colorScheme` hasil mapping token, lalu set sebagai root theme aplikasi. `colorMode = DARK` permanen (tidak ada varian terang).
- **Navigasi**: Pertahankan arsitektur navigasi Metrolist (NavHost), ganti hanya *presentation layer*. Rute wajib = 4 destinasi bottom nav (Home/Search/Library/Profile) + rute detail + rute auth.
- **Player**: Mini player & Now Playing **membaca** `playerState` Metrolist. Jangan buat player engine kedua.
- **Aset**: Ikon → Material Symbols (sesuai Stitch). Font → Plus Jakarta Sans + Inter sebagai font resource lokal (Stitch hanya memuat Material Symbols via CDN).
- **Yang bukan tugas desain**: playback logic, caching, sinkronisasi cloud, auth backend. Semua tetap milik Metrolist.

### 1.4 Batas kerja fase ini

| Boleh | Tidak boleh |
|---|---|
| Membaca dokumen handoff | Mengubah Google Stitch |
| Merencanakan urutan implementasi | Mengubah konfigurasi MCP |
| Menyiapkan daftar token | Menulis source code aplikasi |
| Menandai gap | Mengisi gap dengan desain improvisasi produksi |

---

## 2. SCREEN YANG PERLU DIIMPLEMENTASIKAN

### 2.1 Ringkasan scope

| # | Screen | Screen ID | Status | Prioritas |
|---|---|---|---|---|
| 1 | Home | `47df835b589e4cc1b7f8833d97a81b9e` | Kanonik v1 | P0 |
| 2 | Now Playing | `e704437cf42b40aca8e7fdd128a0cba4` | Kanonik v1 | P0 |
| 3 | Search | `350935ad01a243b7896030e2cef34153` | Kanonik v1 | P0 |
| 4 | Library | `caf1450fac564baca584e9b3d5effda5` | Kanonik v1 | P0 |
| 5 | Account Dashboard | `b7681881fbda4ccd94cd9a851035d1de` | Kanonik (Profile) | P1 |
| 6 | Sign In | `5c58b19abca34b5e93ffe8d8d26e9c81` | Kanonik | P1 |
| 7 | Create Account | `f8bf971815c9458fbc54c7c96c68c4a8` | Kanonik | P1 |
| 8 | Audio Settings | `54f186e9a2b8492e99c4813f24096723` | Kanonik | P1 |
| 9 | Account Welcome | `4c28c541f49043b8b95700aab0a53527` | Kanonik (onboarding) | P2 |
| 10 | Device Management | `9d115636b5324190ad39ab782281ed3c` | Kanonik | P2 |
| 11 | Listening Insights | `e7311503f04442aba6a8c6748f2f3af4` | Kanonik (opsional) | P3 |
| — | Hi-Res Streaming App | `f306976f93c04a3da03cbc1ecd98e396` | PROTOTYPE_V2 — referensi saja | — |
| — | Home (alt) | `5821191005d34cc4b38b289df39c8b97` | Referensi | — |
| — | Now Playing (alt) | `adf9167e84274474bfef0432c6c5365f` | Referensi | — |
| — | Search (alt) | `a387389b1de241768e92ee851b7c1aa4` | Referensi | — |
| — | Library (alt) | `bd3c76d8f7b84113afd323ec062c13e0` | Referensi | — |

### 2.2 Konten per screen (struktur yang harus muncul)

**Home** — sapaan `Good evening, Marcus` (dinamis dari jam + nama user), lalu seksi berurutan:
`Jump Back In` → `Made For You` → `Popular Albums` → `Recommended Tracks` → `Explore Sonic Domains` → `Your Library`; plus mini player + bottom nav + profile drawer.
Carousel horizontal menembus margin dengan padding leading 20px (`margin`). Tanpa divider antar seksi — hanya vertical space 24–32px.

**Now Playing** — art besar, judul + artis, scrubber penuh (track 4px, thumb 14→18px saat drag), timestamp tabular, kontrol playback (play/pause utama + prev/next + shuffle/repeat), aksi sekunder (like, queue, lyrics). **Tanpa bottom nav** (by design).

**Search** — search bar (focus border → `primary`), `Recent Searches`, `Trending In The Vault`, `Top Audio Hits`, `Browse Soundscapes`, `Listener Profile`; mini player + bottom nav. State hasil pencarian **belum didesain** (gap §6).

**Library** — header `Library`, filter chips, `Echoes in the Mist` (now playing state), `Alex Mercer` (artist/collection), mini player + bottom nav + profile drawer.

**Account Dashboard (Profile)** — `Profile · Marcus Vane`, `Cloud Vault Synchronization`, `Authorized Devices (3/5)`, `Security & Credentials`, `Session & Architecture`; bottom nav dengan tab Profile aktif.

**Sign In** — `Welcome Back`, field email/password, link `reset` & `create-account`.

**Create Account** — `Craft Your Aeris Identity`, field + toggle visibilitas password, link balik ke sign in.

**Audio Settings** — `Aeris Audio Settings`, `10-Band EQ Engine` (slider band + preset: `applyPreset`, `resetSliders`), `Spatial Engine & Stage` (`setSpatialMode`), `savePresetPrompt`.

**Account Welcome** — headline `Your music, your space.` — basis empty state/onboarding.

**Device Management** — `Active Seats`, `Universal Device Synchronization`, aksi `handleRevokeAll`, `confirmDeviceSignOut`.

**Listening Insights** — `19-Day Audio Streak`, `Top Soundscapes`, `Most-Played Artists`, `Acoustic Fidelity Metrics`.

---

## 3. KOMPONEN YANG PERLU DIIMPLEMENTASIKAN

| Komponen | Prioritas | Dipakai di | Sumber spesifikasi |
|---|---|---|---|
| `AerisTheme` (token layer) | P0 | seluruh app | `DESIGN_SYSTEM.md` §3–6 |
| `AerisBottomNav` | P0 | 10 screen | §4.7 dokumen ini |
| `AerisMiniPlayer` | P0 | Home, Search, Library | §4.1 dokumen ini |
| `AerisScaffold` (shell) | P0 | semua tab screen | §4.8 dokumen ini |
| `AerisTrackRow` | P0 | Home, Search, Library, Queue (nanti) | `DESIGN_SYSTEM.md` §9.5 |
| `AerisCard` (album/playlist) | P0 | Home, Search, Library | §9 + elevasi L1 |
| `AerisChip` (filter) | P1 | Search, Library | §9.4 |
| `AerisSearchBar` | P1 | Search | §9.6 |
| `AerisButton` (primary/ghost/icon) | P1 | semua | §9.3 |
| `AerisScrubber` | P1 | Now Playing, mini player | §9.2 |
| `AerisSectionHeader` | P1 | Home, Search, Library | tipografi `headline-md` |
| `AerisProfileDrawer` | P2 | Home, Library | `SCREEN_INVENTORY.md` §3.4 |
| `AerisEqualizerBars` | P2 | track row playing state | `DESIGN_SYSTEM.md` §9.5 |
| `AerisEmptyState` | P2 | Library/Search kosong | pola Account Welcome |
| `AerisEqSlider` (10-band) | P2 | Audio Settings | Audio Settings screen |

**Aturan komponen:** semua menerima warna dari `AerisColors` (bukan literal hex), semua teks dari `AerisTypography`, semua jarak dari `AerisSpacing`. Tidak ada nilai desain yang ditulis langsung di composable layar.

---

## 4. DESIGN TOKENS LENGKAP

> Nilai di bawah ini identik dengan `DESIGN_SYSTEM.md`. Bila berbeda, `DESIGN_SYSTEM.md` menang.

### 4.1 Warna — `namedColors` (48 token)

**Surface & Background**

| Token | Hex |
|---|---|
| `background` | `#0f1419` |
| `surface` | `#0f1419` |
| `surface_dim` | `#0f1419` |
| `surface_bright` | `#353a40` |
| `surface_container_lowest` | `#0a0f14` |
| `surface_container_low` | `#171c22` |
| `surface_container` | `#1b2026` |
| `surface_container_high` | `#252a31` |
| `surface_container_highest` | `#30353b` |
| `surface_variant` | `#30353b` |
| `surface_tint` | `#aecbda` |

**Primary**

| Token | Hex |
|---|---|
| `primary` | `#aecbda` |
| `on_primary` | `#183440` |
| `primary_container` | `#8da9b8` |
| `on_primary_container` | `#233e4b` |
| `inverse_primary` | `#476270` |
| `primary_fixed` | `#cae7f7` |
| `primary_fixed_dim` | `#aecbda` |
| `on_primary_fixed` | `#001f2a` |
| `on_primary_fixed_variant` | `#2f4a57` |

**Secondary**

| Token | Hex |
|---|---|
| `secondary` | `#b8cace` |
| `on_secondary` | `#233336` |
| `secondary_container` | `#3c4c4f` |
| `on_secondary_container` | `#aabbbf` |
| `secondary_fixed` | `#d4e6ea` |
| `secondary_fixed_dim` | `#b8cace` |
| `on_secondary_fixed` | `#0e1e21` |
| `on_secondary_fixed_variant` | `#3a494d` |

**Tertiary**

| Token | Hex |
|---|---|
| `tertiary` | `#eabe9f` |
| `on_tertiary` | `#452a15` |
| `tertiary_container` | `#c69d80` |
| `on_tertiary_container` | `#51351e` |
| `tertiary_fixed` | `#ffdcc4` |
| `tertiary_fixed_dim` | `#eabe9f` |
| `on_tertiary_fixed` | `#2d1604` |
| `on_tertiary_fixed_variant` | `#5e4029` |

**Error**

| Token | Hex |
|---|---|
| `error` | `#ffb4ab` |
| `on_error` | `#690005` |
| `error_container` | `#93000a` |
| `on_error_container` | `#ffdad6` |

**On-Surface & Outline**

| Token | Hex |
|---|---|
| `on_surface` | `#dee3eb` |
| `on_surface_variant` | `#c2c7cb` |
| `on_background` | `#dee3eb` |
| `inverse_surface` | `#dee3eb` |
| `inverse_on_surface` | `#2c3137` |
| `outline` | `#8c9195` |
| `outline_variant` | `#42484b` |
| `neutral` | `#20252b` |

**Pemetaan prosa → token (wajib dipakai saat migrasi)**

| Prosa (jangan) | Token | Nilai |
|---|---|---|
| `#20252B` | `background` | `#0f1419` |
| `#292F36` | `surface_container` | `#1b2026` |
| `#323A42` | `surface_container_highest` | `#30353b` |
| `#3A4249` | `outline_variant` | `#42484b` |
| `#8DA9B8` | `primary` (accent) / `primary_container` (fill) | `#aecbda` / `#8da9b8` |
| `#A4B5B9` | `secondary` | `#b8cace` |
| `#E2E5E5` | `on_surface` | `#dee3eb` |
| `#A0AAAF` | `on_surface_variant` | `#c2c7cb` |

### 4.2 Tipografi (10 skala)

| Token | Family | Size | Weight | Line | Tracking |
|---|---|---|---|---|---|
| `headline-xl` | Plus Jakarta Sans | 36 | 600 | 44 | -0.02em |
| `headline-xl-mobile` | Plus Jakarta Sans | 28 | 600 | 34 | -0.015em |
| `headline-lg` | Plus Jakarta Sans | 24 | 600 | 32 | -0.01em |
| `headline-md` | Plus Jakarta Sans | 20 | 500 | 28 | — |
| `title-md` | Inter | 16 | 500 | 24 | — |
| `body-lg` | Inter | 16 | 400 | 24 | — |
| `body-md` | Inter | 14 | 400 | 20 | — |
| `body-sm` | Inter | 12 | 400 | 16 | — (tnum) |
| `label-md` | Inter | 13 | 500 | 18 | 0.01em |
| `label-sm` | Inter | 11 | 500 | 14 | 0.04em |

Catatan: `headline-xl-mobile` **tidak ada** di `manifest.tokens.type` (9 entri) — tetap dipakai; sumbernya `designTheme.typography`. Tabular figures wajib untuk durasi/timestamp/scrubber.

### 4.3 Spacing

| Token | rem | px |
|---|---|---|
| `space-xs` | 0.25 | 4 |
| `space-sm` | 0.5 | 8 |
| `space-md` | 1 | 16 |
| `space-lg` | 1.5 | 24 |
| `space-xl` | 2 | 32 |
| `space-2xl` | 3 | 48 |
| `gutter` | 1 | 16 |
| `gutter-tablet` | 1.5 | 24 |
| `gutter-desktop` | 2 | 32 |
| `margin` | 1.25 | 20 |
| `margin-tablet` | 2 | 32 |
| `margin-desktop` | 3 | 48 |

### 4.4 Radius

| Token | px | Penggunaan |
|---|---|---|
| `sm` | 8 | chip kecil, thumbnail |
| `md` | 24 | search bar, input, mini player, sheet |
| `lg` | 32 | card konten |
| `xl` | 48 | container besar |
| `DEFAULT` / `full` | 9999 | pill global (`ROUND_FULL`), tombol, thumb |

> Prosa menyebut card 20px & `rounded-lg`; **token menang** (`lg = 32px`).

### 4.5 Elevasi

| Level | Fill | Border / Shadow |
|---|---|---|
| L0 Canvas | `#0f1419` | — |
| L1 Card/Row | `#1b2026` | `1px #42484b @ 40%` |
| L2 Docked/Elevated | `#30353b` | `1px #42484b`, shadow `0 8px 32px rgba(10,12,14,.45)`, inset highlight `#dee3eb @ 8%` |
| Scrim modal | — | blur 16px + `rgba(20,24,28,.72)` |

### 4.6 Motion (dari prosa)

| Interaksi | Nilai |
|---|---|
| Button press | scale `0.97` |
| Scrubber thumb | 14px → 18px saat touch, + haptic |
| Equalizer bars | 3-bar loop selama playing |
| Drawer / sheet | slide standar Material |

### 4.7 Ringkasan Compose

```kotlin
object AerisColors {
    val background              = Color(0xFF0F1419)
    val surfaceContainerLowest  = Color(0xFF0A0F14)
    val surfaceContainerLow     = Color(0xFF171C22)
    val surfaceContainer        = Color(0xFF1B2026)
    val surfaceContainerHigh    = Color(0xFF252A31)
    val surfaceContainerHighest = Color(0xFF30353B)
    val primary                 = Color(0xFFAECBDA)
    val onPrimary               = Color(0xFF183440)
    val primaryContainer        = Color(0xFF8DA9B8)
    val secondary               = Color(0xFFB8CACE)
    val tertiary                = Color(0xFFEABE9F)
    val onSurface               = Color(0xFFDEE3EB)
    val onSurfaceVariant        = Color(0xFFC2C7CB)
    val outline                 = Color(0xFF8C9195)
    val outlineVariant          = Color(0xFF42484B)
    val error                   = Color(0xFFFFB4AB)
    val onError                 = Color(0xFF690005)
    val errorContainer          = Color(0xFF93000A)
    val onErrorContainer        = Color(0xFFFFDAD6)
    val neutral                 = Color(0xFF20252B)
}

object AerisSpacing { val xs=4; val sm=8; val md=16; val lg=24; val xl=32; val xxl=48
                      val margin=20; val gutter=16; val bottomNav=64; val miniPlayer=72 }
object AerisRadius  { val sm=8; val md=24; val lg=32; val xl=48; val full=9999 }
object AerisElevation { val cardBorderAlpha = 0.40f; val scrim = 0.72f; val shadow = 0.45f }
```

---

## 5. NAVIGASI ANTAR-SCREEN

### 5.1 Peta destinasi

```
        ┌────────────── Bottom Navigation (4 destinasi) ──────────────┐
        │   Home        Search        Library        Profile          │
        └────┬───────────┬─────────────┬───────────────┬──────────────┘
             │           │             │               │
             ▼           ▼             ▼               ▼
        ┌────────┐  ┌────────┐   ┌─────────┐   ┌──────────────────┐
        │  Home  │  │ Search │   │ Library │   │ Account Dashboard│
        └───┬────┘  └───┬────┘   └────┬────┘   └────┬─────────┬───┘
            │           │             │             │         │
            │ tap track │ tap track   │ tap row     │         │
            ▼           ▼             ▼             ▼         ▼
        ┌──────────────────────────────────┐  ┌────────────┐ ┌──────────────┐
        │          Now Playing             │  │ Device Mgmt│ │Audio Settings│
        │      (full-screen, no nav)       │  └────────────┘ └──────────────┘
        └──────────────────────────────────┘
            ▲
            │ tap mini player (dari Home/Search/Library)

        Drawer profil (overlay dari Home/Library):
            └─► Audio Settings · Device Management · Sign In / Sign Out

        Auth flow (tanpa bottom nav):
            Sign In ──► Create Account ──► (Account Welcome) ──► Home
            Sign In ──► Reset password
```

### 5.2 Tabel rute

| Dari | Ke | Pemicu | Shell |
|---|---|---|---|
| Home | Now Playing | tap mini player / track | tanpa bottom nav |
| Search | Now Playing | tap hasil | tanpa bottom nav |
| Library | Now Playing | tap row | tanpa bottom nav |
| Bottom nav | Home / Search / Library / Profile | tap tab | dengan bottom nav |
| Home / Library | Profile Drawer | tap avatar | overlay |
| Profile Drawer | Audio Settings | tap entri | tanpa bottom nav |
| Profile Drawer | Device Management | tap entri | dengan bottom nav |
| Account Dashboard | Device Management | tap `Authorized Devices` | dengan bottom nav |
| Account Welcome | Home | `history.back` / lanjut | — |
| Sign In | Create Account | link | tanpa bottom nav |
| Create Account | Sign In | link | tanpa bottom nav |
| Account Dashboard | (back) | `history.back` | — |
| Listening Insights | Profile / Search / Library | tap tab | dengan bottom nav |

### 5.3 Aturan navigasi

1. **Bottom nav hanya 4 destinasi.** Queue & Settings **bukan** tab (keputusan proyek + asumsi A1/A7).
2. **Now Playing = layar fokus penuh**, tanpa bottom nav. Kembali via gesture/back atau chevron.
3. **Mini player tetap terlihat** di Home/Search/Library; disembunyikan di Now Playing.
4. **Deep link / back stack**: Now Playing harus bisa dibuka dari mana pun tapi back kembali ke layar asal.
5. **Auth sebagai flow terpisah** — tidak menampilkan bottom nav; setelah sukses masuk ke Home.

---

## 6. KOMPONEN GLOBAL: MINI PLAYER & BOTTOM NAVIGATION

### 6.1 `AerisMiniPlayer` (docked, persisten)

| Properti | Spesifikasi |
|---|---|
| Posisi | Docked di atas bottom nav, mengambang **8px** (`space-sm`) di atasnya |
| Fill | `surface_container_highest` `#30353b` (L2) |
| Radius | **24px** (`md`) |
| Border | `1px` `outline_variant` `#42484b` |
| Shadow | `0 8px 32px rgba(10,12,14,.45)` |
| Thumbnail | **52px** kiri, radius **12px** |
| Judul | `title-md` Inter 16/500, `on_surface` `#dee3eb`, **1 baris ellipsis** |
| Artis | `body-sm` Inter 12/400 `tnum`, `on_surface_variant` `#c2c7cb`, 1 baris |
| Kontrol | Inline Play/Pause + Next, ikon 24px, touch target 44×44px |
| Scrubber | Garis **2px** di tepi bawah mini player, fill `primary` `#aecbda`, sisa `outline_variant` |
| Aksi tap body | Buka **Now Playing** |
| Visibilitas | Tampil bila ada track aktif; tinggi 72px termasuk scrubber |

**Perilaku:** state play/pause sinkron dengan player Metrolist; scrubber update progres tanpa rekomposisi penuh; swipe-up (opsional) membuka Now Playing.

### 6.2 `AerisBottomNav` (M3-inspired, 4 item)

| Properti | Spesifikasi |
|---|---|
| Container | Fill `background` `#0f1419`, border atas `1px` `outline_variant` `#42484b` |
| Tinggi | **64px** (belum termasuk Android nav bar inset) |
| Item | Home · Search · Library · Profile |
| Ikon | Material Symbols, 24px, touch target 44×44px |
| Label | `label-sm` Inter 11/500, tracking 0.04em |
| Nonaktif | Ikon + label `on_surface_variant` `#c2c7cb` |
| Aktif | Pill indicator elips `surface_container_highest` `#30353b` membingkai ikon `primary` `#aecbda`; label `on_surface` `#dee3eb` |
| Animasi | Indicator pill slide + fade antar tab |

### 6.3 `AerisScaffold` — shell dan insets

```
screen bottom padding = Android nav bar inset
                      + bottom nav           (64px)
                      + mini player          (72px, bila terlihat)
                      + space-sm             (8px gap)
```

Aturan:
- Pada **Now Playing**, mini player **dan** bottom nav disembunyikan → insets hanya Android nav bar.
- `WindowInsets` harus diterapkan agar konten tidak tertutup dockedi player.
- Carousel horizontal pada Home/Search menembus margin; padding leading tetap `margin` 20px.

### 6.4 Interaksi global

| Aksi | Efek |
|---|---|
| Tap mini player | Navigate → Now Playing |
| Tap tab aktif | Scroll ke atas layar tersebut (opsional) |
| Swipe down di Now Playing | Kembali ke layar asal |
| Back dari Now Playing | Pop ke layar asal |
| Track berakhir | Mini player tetap; state berubah |

---

## 7. GAP & ASUMSI YANG BELUM DIPUTUSKAN

### 7.1 Gap (ringkas — detail di `DESIGN_GAPS.md`)

| # | Kebutuhan | Status | Dampak |
|---|---|---|---|
| G1 | **Queue** | ❌ Gap total — menjadi screen fase desain berikutnya | Tinggi |
| G2 | Settings non-audio | ⚠️ Gap parsial (hanya drawer + Audio Settings) | Menengah |
| G3 | Album Detail | ❌ Gap | Tinggi |
| G4 | Artist Detail | ❌ Gap | Tinggi |
| G5 | Playlist Detail | ❌ Gap | Tinggi |
| G6 | Lyrics | ❌ Gap | Menengah |
| G7 | Download/Offline UI | ❌ Gap | Menengah |
| G8 | Empty & error states | ❌ Gap (kecuali Account Welcome) | Menengah |
| G9 | Search results aktif | ⚠️ Sebagian (hanya pre-query state) | Rendah |
| G10 | Screenshot Hi-Res | ❌ NOT AVAILABLE (HTML ada) | Rendah |
| — | Profile / Account | ✅ Lengkap (Account Dashboard + Welcome + Drawer) | — |

**Yang tidak boleh dilakukan:** mengarang desain produksi untuk G1–G8 tanpa keputusan desain. Boleh memakai komponen/token yang ada sebagai basis sementara, tapi harus ditandai.

### 7.2 Asumsi belum diputuskan

| # | Asumsi | Pemilik keputusan |
|---|---|---|
| A1 | Queue berupa sheet/modal, **bukan** tab ke-5 | Desain |
| A2 | Album/Artist/Playlist detail mengikuti pola komponen designMd tanpa desain Stitch baru | Desain |
| A3 | Settings final menyatukan drawer + Audio Settings jadi 1 layar | Desain |
| A4 | Nama pengguna dinamis dari API (Marcus Vance / Marcus Vane = placeholder) | Backend |
| A5 | Lyrics memakai `body-md` + `on_surface_variant` | Desain |
| A6 | Empty state memakai pola `Account Welcome` | Desain |
| A7 | Bottom nav tetap 4 destinasi | Desain |
| A8 | Tablet/desktop tidak diprioritaskan (Stitch hanya MOBILE 780px) | Produk |
| A9 | `Listening Insights` masuk scope v1 atau ditunda | Produk |
| A10 | `Device Management` dipertahankan (desain sudah ada) | Produk |

### 7.3 Bug data Stitch yang harus diabaikan saat implementasi

| Item | Temuan | Tindakan |
|---|---|---|
| `tokens.surface.light` | Identik dengan dark | Abaikan; app dark-only |
| `tokens.type` | Hanya 9 entri, `headline-xl-mobile` hilang | Ambil dari `designTheme.typography` |
| `manifest.components` | Kosong | Pakai prosa designMd |
| designMd vs namedColors | 8 warna berbeda | Pakai namedColors |
| designMd vs radius | card 20px vs token 32px | Pakai token |

---

## 8. URUTAN IMPLEMENTASI YANG DIREKOMENDASIKAN

### Fase 0 — Fondasi token (tanpa UI)
1. `AerisColors`, `AerisTypography`, `AerisSpacing`, `AerisRadius`, `AerisElevation`.
2. `AerisTheme` membungkus `MaterialTheme` (colorMode DARK, tanpa tema terang).
3. Daftarkan font resource: Plus Jakarta Sans (display/headline) + Inter (body/label).
4. Verifikasi: preview satu `Text` + satu `Surface` terhadap screenshot Stitch.

### Fase 1 — Shell & komponen global (tidak ada layar penuh)
5. `AerisBottomNav` (4 destinasi, pill indicator).
6. `AerisMiniPlayer` (docked, scrubber 2px).
7. `AerisScaffold` + insets (nav bar + 64 + 72 + 8).
8. `AerisTrackRow`, `AerisCard`, `AerisSectionHeader`, `AerisChip`, `AerisButton`.
9. Verifikasi shell dengan konten dummy terhadap Home v1.

### Fase 2 — Layar inti P0
10. **Home** (kanonik `47df835b…`) — 6 seksi + carousel.
11. **Library** (kanonik `caf1450f…`) + filter chips + drawer.
12. **Search** (kanonik `350935ad…`) — pre-query state.
13. **Now Playing** (kanonik `e704437c…`) — scrubber + kontrol playback, tanpa shell nav.

### Fase 3 — Akun & auth P1
14. **Account Dashboard** (`b7681881…`).
15. **Sign In** (`5c58b19a…`) + **Create Account** (`f8bf9718…`).
16. **Audio Settings** (`54f186e9…`).
17. **Account Welcome** (`4c28c541…`) sebagai empty/onboarding.

### Fase 4 — Pelengkap P2/P3
18. **Device Management** (`9d115636…`).
19. **Listening Insights** (`e7311503…`) — bila A9 disetujui.
20. `AerisProfileDrawer` final + integrasi entri Settings.

### Fase 5 — Bergantung pada desain baru (blocker)
21. **Queue** — tunggu fase desain berikutnya; `QueueRow` bisa disiapkan lebih awal dari spesifikasi designMd.
22. **Album / Artist / Playlist Detail** — tunggu desain.
23. Settings penuh, Lyrics, Download/Offline, Empty/Error — tunggu desain.

### Aturan urutan

- **Jangan** mengerjakan layar sebelum komponen globalnya ada (mini player & bottom nav dipakai di 10 screen).
- **Jangan** memulai Fase 5 sebelum keputusan desain tercatat.
- Setiap fase harus diverifikasi terhadap screenshot PNG kanonik (full-res) sebelum lanjut.
- Alternatif v2 hanya dipakai sebagai pembanding visual, **tidak** sebagai sumber layout.

---

## 9. CHECKLIST SERAH-TERIMA

- [x] Token warna final ditetapkan (namedColors, 48 token)
- [x] Pemetaan prosa → token tersedia
- [x] Tipografi 10 skala lengkap termasuk `headline-xl-mobile`
- [x] Spacing & radius final (token menang atas prosa)
- [x] Resep elevasi L0/L1/L2 + scrim
- [x] Versi kanonik per layar inti ditetapkan (v1)
- [x] Alternatif dipertahankan sebagai referensi
- [x] Navigasi 4 destinasi + rute detail + flow auth
- [x] Spesifikasi mini player & bottom nav
- [x] Insets dockedi (64 + 72 + 8)
- [x] Gap G1–G10 terdaftar
- [x] Sepuluh asumsi A1–A10 terdaftar
- [x] Urutan implementasi 6 fase
- [ ] **Keputusan desain Queue** (fase berikutnya)
- [ ] **Keputusan desain Album/Artist/Playlist** (blocker Metrolist)
- [ ] **Keputusan Settings penuh** (A3)
- [ ] Implementasi aplikasi — **belum dimulai sesuai instruksi**

---

*Dokumen ini adalah pintu masuk tunggal untuk implementasi AERIS di atas Metrolist.
Rujuk `DESIGN_SYSTEM.md` untuk token, `SCREEN_INVENTORY.md` untuk aset,
`SCREEN_COMPARISON.md` untuk keputusan kanonik, dan `DESIGN_GAPS.md` untuk celah desain.*
