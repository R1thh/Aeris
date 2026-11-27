# AERIS — Design System: Midnight Slate

> Sumber kebenaran tunggal untuk token desain AERIS.
> Diekstrak dari Google Stitch MCP (read-only) pada project `4348236858345870012`.

| Field | Nilai |
|---|---|
| Project ID | `projects/4348236858345870012` |
| Project Type | `TEXT_TO_UI_PRO` |
| Platform | `MOBILE` |
| Design System Asset | `assets/37947e547d78449fbae4dbb9848ff4b9` |
| Design System Name | **Midnight Slate** |
| Version | `1` |
| Source | `harness` |
| Extraction Date | 2026-11-17 |
| Metode | Read-only: `get_project`, `list_design_systems`, `download_file` |

---

## ⚠️ KEPUTUSAN PALET (WAJIB DIBACA)

Stitch menyimpan **dua set warna yang saling bertentangan**. Keputusan sementara proyek:

> **`namedColors` (token M3 ter-generate) adalah SATU-SATUNYA sumber warna resmi untuk implementasi.**

| Peran | **DIPAKAI** (`namedColors`) | **JANGAN DIPAKAI** (prosa `designMd`) |
|---|---|---|
| Canvas | `#0f1419` | ~~`#20252B`~~ |
| Card surface | `#1b2026` | ~~`#292F36`~~ |
| Elevated surface | `#30353b` | ~~`#323A42`~~ |
| Teks utama | `#dee3eb` | ~~`#E2E5E5`~~ |
| Teks sekunder | `#c2c7cb` | ~~`#A0AAAF`~~ |
| Divider/outline | `#42484b` | ~~`#3A4249`~~ |
| Secondary accent | `#b8cace` | ~~`#A4B5B9`~~ |
| Primary accent | `#aecbda` | — |

### Bukti kuantitatif (kemunculan di 16 file HTML Stitch)

```
Token resmi : #0f1419=64  #aecbda=59  #dee3eb=59  #30353b=32  #252a31=18  #1b2026=16  #c2c7cb=16
Prosa       : #a0aaaf=27  #e2e5e5=20  #3a4249=14  #20252b=8   #292f36=4
```

**Catatan penting:** warna prosa **masih benar-benar dipakai** di sebagian screen (bukan sisa kode mati). Saat implementasi, sisa-sisa ini **harus diganti** ke padanan token resmi terdekat. Lihat tabel pemetaan di bagian 8.

**Asal angka prosa:** `overrideNeutralColor: "#20252b"` dan `customColor: "#8da9b8"` di-generate menjadi palet M3 yang berbeda dari prosa.

---

## 1. KONFIGURASI TEMA

| Token | Nilai | Fungsi |
|---|---|---|
| `colorMode` | `DARK` | Mode gelap permanen; tidak ada varian terang |
| `colorVariant` | `FIDELITY` | Varian fidelity — mempertahankan seed color apa adanya |
| `customColor` | `#8da9b8` | Seed / accent kustom |
| `roundness` | `ROUND_FULL` | Radius default = pill penuh |
| `spacingScale` | `2` | Skala spacing level "normal" (0=minimal, 3=spacious) |
| `backgroundTheme` | `NOT AVAILABLE` | Tidak di-set (null) |

### Override Warna

| Token | Nilai | Catatan |
|---|---|---|
| `overridePrimaryColor` | `#8da9b8` | = `primary_container` di namedColors |
| `overrideSecondaryColor` | `#a4b5b9` | Tidak muncul sebagai token M3; pakai `secondary` `#b8cace` |
| `overrideTertiaryColor` | `NOT AVAILABLE` | null |
| `overrideNeutralColor` | `#20252b` | = token `neutral`; **bukan** canvas |

---

## 2. FONT

| Token | Enum | Family | Fungsi |
|---|---|---|---|
| `headlineFont` | `PLUS_JAKARTA_SANS` | Plus Jakarta Sans | Display / headline |
| `bodyFont` | `INTER` | Inter | Body, list, metadata |
| `labelFont` | `INTER` | Inter | Label, chip, timestamp |
| `font` | `PLUS_JAKARTA_SANS` | — | **DEPRECATED** — gunakan `headlineFont` |

**Pemuatan font di Stitch:** hanya `Material Symbols Outlined` via Google Fonts CDN. Plus Jakarta Sans & Inter **tidak** di-load eksplisit — di Android gunakan font resource lokal (lihat IMPLEMENTATION_HANDOFF §4).

---

## 3. WARNA — `namedColors` (48 token, LENGKAP)

Semua nilai di bawah ini adalah **nilai aktual** dari project, bukan asumsi.

### 3.1 Surface & Background

| Token | Nilai | Fungsi |
|---|---|---|
| `background` | `#0f1419` | Kanvas dasar aplikasi |
| `surface` | `#0f1419` | Permukaan dasar (sama dengan canvas) |
| `surface_dim` | `#0f1419` | Surface redup (sama dengan canvas) |
| `surface_bright` | `#353a40` | Surface paling terang |
| `surface_container_lowest` | `#0a0f14` | Kontainer tergelap |
| `surface_container_low` | `#171c22` | Kontainer rendah |
| `surface_container` | `#1b2026` | **Card & row dasar** |
| `surface_container_high` | `#252a31` | Kontainer tinggi |
| `surface_container_highest` | `#30353b` | **Elevated: mini player, sheet, popover** |
| `surface_variant` | `#30353b` | Varian surface (sama dengan highest) |
| `surface_tint` | `#aecbda` | Tint overlay (= primary) |

### 3.2 Primary

| Token | Nilai | Fungsi |
|---|---|---|
| `primary` | `#aecbda` | **Accent utama** — playback aktif, progress fill, nav terpilih |
| `on_primary` | `#183440` | Teks/ikon di atas primary |
| `primary_container` | `#8da9b8` | Kontainer primary (seed asli) |
| `on_primary_container` | `#233e4b` | Teks di atas primary_container |
| `inverse_primary` | `#476270` | Primary terbalik |
| `primary_fixed` | `#cae7f7` | Primary tetap (terang) |
| `primary_fixed_dim` | `#aecbda` | Primary tetap (redup) |
| `on_primary_fixed` | `#001f2a` | Teks di atas primary_fixed |
| `on_primary_fixed_variant` | `#2f4a57` | Teks varian |

### 3.3 Secondary

| Token | Nilai | Fungsi |
|---|---|---|
| `secondary` | `#b8cace` | Accent sekunder — badge metadata |
| `on_secondary` | `#233336` | Teks di atas secondary |
| `secondary_container` | `#3c4c4f` | Kontainer sekunder |
| `on_secondary_container` | `#aabbbf` | Teks di atas secondary_container |
| `secondary_fixed` | `#d4e6ea` | Sekunder tetap (terang) |
| `secondary_fixed_dim` | `#b8cace` | Sekunder tetap (redup) |
| `on_secondary_fixed` | `#0e1e21` | Teks di atas secondary_fixed |
| `on_secondary_fixed_variant` | `#3a494d` | Teks varian |

### 3.4 Tertiary

| Token | Nilai | Fungsi |
|---|---|---|
| `tertiary` | `#eabe9f` | Accent tersier — highlight hangat |
| `on_tertiary` | `#452a15` | Teks di atas tertiary |
| `tertiary_container` | `#c69d80` | Kontainer tersier |
| `on_tertiary_container` | `#51351e` | Teks di atas tertiary_container |
| `tertiary_fixed` | `#ffdcc4` | Tersier tetap (terang) |
| `tertiary_fixed_dim` | `#eabe9f` | Tersier tetap (redup) |
| `on_tertiary_fixed` | `#2d1604` | Teks di atas tertiary_fixed |
| `on_tertiary_fixed_variant` | `#5e4029` | Teks varian |

### 3.5 Error

| Token | Nilai | Fungsi |
|---|---|---|
| `error` | `#ffb4ab` | Error / destructive |
| `on_error` | `#690005` | Teks di atas error |
| `error_container` | `#93000a` | Kontainer error |
| `on_error_container` | `#ffdad6` | Teks di atas error_container |

### 3.6 On-Surface & Outline

| Token | Nilai | Fungsi |
|---|---|---|
| `on_surface` | `#dee3eb` | **Teks utama** — judul lagu, header |
| `on_surface_variant` | `#c2c7cb` | **Teks sekunder** — artis, durasi, ikon nonaktif |
| `on_background` | `#dee3eb` | Teks di atas background |
| `inverse_surface` | `#dee3eb` | Surface terbalik |
| `inverse_on_surface` | `#2c3137` | Teks di atas inverse_surface |
| `outline` | `#8c9195` | Garis outline utama |
| `outline_variant` | `#42484b` | **Divider & border halus** |
| `neutral` | `#20252b` | Netral (dari overrideNeutral) |

---

## 4. TYPOGRAPHY (10 skala)

| Token | Family | Size | Weight | Line Height | Letter Spacing | Fungsi |
|---|---|---|---|---|---|---|
| `headline-xl` | Plus Jakarta Sans | 36px | 600 | 44px | -0.02em | Display besar (tablet/desktop) |
| `headline-xl-mobile` | Plus Jakarta Sans | 28px | 600 | 34px | -0.015em | **Display mobile** |
| `headline-lg` | Plus Jakarta Sans | 24px | 600 | 32px | -0.01em | Judul seksi utama |
| `headline-md` | Plus Jakarta Sans | 20px | 500 | 28px | — | Sub-judul |
| `title-md` | Inter | 16px | 500 | 24px | — | Judul track, judul card |
| `body-lg` | Inter | 16px | 400 | 24px | — | Body besar |
| `body-md` | Inter | 14px | 400 | 20px | — | **Body default** |
| `body-sm` | Inter | 12px | 400 | 16px | — | Metadata, artis, durasi |
| `label-md` | Inter | 13px | 500 | 18px | 0.01em | Label tombol, chip |
| `label-sm` | Inter | 11px | 500 | 14px | 0.04em | Label nav, badge kecil |

### ⚠️ Catatan penting

1. **`headline-xl-mobile` tidak ada di `manifest.tokens.type`** — hanya ada di `designTheme.typography` dan prosa `designMd`. Array `tokens.type` hanya berisi **9** entri. Tetap gunakan 28px untuk mobile.
2. **Tabular figures (`tnum`)** wajib untuk durasi, timestamp, dan scrubber — memastikan angka rata vertikal (disebut eksplisit di designMd).
3. Headline memakai **negative tracking** untuk kohesi di atas permukaan gelap.

---

## 5. SPACING

| Token | Nilai | Piksel | Fungsi |
|---|---|---|---|
| `space-xs` | 0.25rem | 4px | Baseline terkecil |
| `space-sm` | 0.5rem | 8px | Gap antar item list |
| `space-md` | 1rem | 16px | Gap default |
| `space-lg` | 1.5rem | 24px | Pemisah modul |
| `space-xl` | 2rem | 32px | Pemisah seksi |
| `space-2xl` | 3rem | 48px | Blok besar |
| `gutter` | 1rem | 16px | Gutter mobile (grid 4-kolom) |
| `gutter-tablet` | 1.5rem | 24px | Gutter tablet (grid 8-kolom) |
| `gutter-desktop` | 2rem | 32px | Gutter desktop |
| `margin` | 1.25rem | 20px | **Margin layar mobile** |
| `margin-tablet` | 2rem | 32px | Margin tablet |
| `margin-desktop` | 3rem | 48px | Margin desktop |

### Ritme vertikal (dari designMd)

- Baseline ketat **4px / 8px**.
- Pemisahan modul utama: `space-lg` (24px) s/d `space-xl` (32px).
- **Tanpa divider solid** antar seksi — gunakan ruang vertikal.
- Carousel horizontal menembus margin, padding leading 20px.

### System dock insets (WAJIB)

```
Bottom inset = Android nav bar
             + bottom navigation bar (64px)
             + docked mini player (72px)
```

---

## 6. RADIUS

| Token | Nilai | Piksel | Fungsi |
|---|---|---|---|
| `sm` | 0.5rem | 8px | Chip kecil, thumbnail |
| `cardArtwork` | 1rem | 16px | **Artwork di dalam card** (`rounded-DEFAULT`) |
| `md` | 1.5rem | 24px | Search bar, input field |
| `DEFAULT` | **9999px** | pill | **Default global** (`ROUND_FULL`) |
| `lg` | 2rem | 32px | Card konten |
| `xl` | 3rem | 48px | Container besar |
| `full` | 9999px | pill | Tombol, chip, thumb scrubber |

> **Catatan `cardArtwork` (16px):** theme Stitch asli mendefinisikan `rounded.DEFAULT = 1rem`
> (16px) dan markup Home memakainya pada setiap artwork album
> (`class="... aspect-square rounded-DEFAULT ..."`). Tabel §6 di atas tidak memuat langkah 16px,
> jadi token ini ditambahkan agar artwork card tidak perlu memakai literal. Nilainya **lebih
> kecil** dari radius card (`lg` 32px) — ini disengaja, sesuai render referensi. Nama `DEFAULT`
> tidak bisa dipakai karena sudah menjadi alias pill di §1 (`roundness = ROUND_FULL`), sehingga
> token dinamai menurut satu-satunya pemakaiannya di desain: artwork card.

### ⚠️ Konflik radius

| Sumber | Klaim |
|---|---|
| `designMd` prosa | Card = "20px corner radius (`rounded-lg`)", mini player "22–24px" |
| Token aktual | `lg = 32px`, `md = 24px` |

> **Gunakan token.** Untuk card gunakan `lg` (32px); untuk mini player & sheet gunakan `md` (24px) — ini kebetulan cocok dengan prosa "22–24px".

---

## 7. ELEVASI & KEDALAMAN

Hierarki dibangun lewat **tonal stepping + border halus**, bukan drop shadow.

| Level | Token | Nilai | Penggunaan |
|---|---|---|---|
| **L0 — Canvas** | `background` | `#0f1419` | Latar halaman |
| **L1 — Cards & Rows** | `surface_container` | `#1b2026` | Card, row list |
| **L2 — Docked & Elevated** | `surface_container_highest` | `#30353b` | Mini player, bottom sheet, popover |

### Resep L1 (card)
```
background: #1b2026
border: 1px solid #42484b @ 40% opacity
```

### Resep L2 (elevated)
```
background: #30353b
border: 1px solid #42484b
shadow: 0 8px 32px rgba(10, 12, 14, 0.45)
top highlight: 1px inset #dee3eb @ 8% opacity
```

### Modal scrim
```
backdrop blur: 16px
dim layer: rgba(20, 24, 28, 0.72)
```

> Angka `rgba(20,24,28,0.72)` dan `rgba(10,12,14,0.45)` berasal dari prosa designMd — ini **satu-satunya nilai prosa yang tetap dipakai** karena tidak ada padanan token M3 untuk scrim & shadow.

---

## 8. PEMETAAN WARNA PROSA → TOKEN RESMI

Saat migrasi, ganti semua warna prosa ke padanan token berikut:

| Prosa (jangan dipakai) | → Token resmi | Nilai final |
|---|---|---|
| `#20252B` (main canvas) | `background` | `#0f1419` |
| `#292F36` (card surface) | `surface_container` | `#1b2026` |
| `#323A42` (elevated) | `surface_container_highest` | `#30353b` |
| `#3A4249` (structural lines) | `outline_variant` | `#42484b` |
| `#8DA9B8` (primary accent) | `primary` | `#aecbda` |
| `#A4B5B9` (secondary accent) | `secondary` | `#b8cace` |
| `#E2E5E5` (primary text) | `on_surface` | `#dee3eb` |
| `#A0AAAF` (secondary text) | `on_surface_variant` | `#c2c7cb` |

> ⚠️ Perhatikan: `#8DA9B8` **bukan dihapus** — ia tetap ada sebagai `primary_container`. Bila elemen butuh fill lebih pekat (mis. tombol primary solid), `primary_container` `#8da9b8` adalah pilihan yang sah. Tapi untuk *accent* (teks aktif, progress fill) gunakan `primary` `#aecbda`.

---

## 9. KOMPONEN (dari prosa designMd)

> `manifest.components` **KOSONG** (`isGeneratingComponents: false`). Definisi berikut hanya tersedia sebagai prosa di `designMd` — **bukan** token terstruktur.

### 9.1 Mini Player (Docked & Persistent)
- Float **8px** di atas bottom navigation
- Fill `surface_container_highest` `#30353b`, radius **20–24px**, border `1px outline_variant` `#42484b`
- Thumbnail **52px** kiri (radius 12px)
- Judul track 1 baris: `on_surface` `#dee3eb`, `title-md`
- Artis: `on_surface_variant` `#c2c7cb`, `body-sm`
- Kontrol inline Play/Pause + Next
- **Integrated scrubber**: garis 2px di tepi bawah, fill `primary` `#aecbda`

### 9.2 Full Audio Scrubber
- Track belum diputar: `outline_variant` `#42484b`, tinggi **4px**, `rounded-full`
- Segmen aktif: `primary` `#aecbda`
- Thumb: **14px** circular `on_surface` `#dee3eb`, membesar ke **18px** saat disentuh (+ haptic)
- Timestamp: `on_surface_variant` `#c2c7cb`, `body-sm`, tabular numbers

### 9.3 Buttons
| Varian | Spesifikasi |
|---|---|
| **Primary** | Pill (`rounded-full`), bg `primary` `#aecbda`, ikon/teks `on_primary` `#183440`, `label-md`. Active: scale `0.97` |
| **Secondary/Ghost** | Transparan, border `1px outline_variant`. Teks `on_surface`. Pressed bg `surface_container` |
| **Icon** | Touch target min **44×44px**, ikon **24px** `on_surface`. Ikon sekunder nonaktif `on_surface_variant` |

### 9.4 Filter Chips
| State | Spesifikasi |
|---|---|
| Resting | bg `surface_container` `#1b2026`, border `1px outline_variant`, teks `on_surface_variant` `#c2c7cb`, pill, padding `8px 16px` |
| Selected | bg `primary` `#aecbda`, teks `on_primary` `#183440`, border hilang |

### 9.5 Queue Lists & Track Rows
- Tinggi row **64px**
- Drag handle kiri (`on_surface_variant`, 24px) untuk reorder
- Track number atau album art **44px**
- Kolom detail track
- Tombol tiga-titik trailing
- **Playing state:** judul berubah ke `primary` `#aecbda` + equalizer 3-bar animasi di samping judul
- Separasi: **tanpa divider**, hanya vertical space 8px

### 9.6 Input Fields
- Search bar: bg `surface_container` `#1b2026`, border `1px outline_variant`, radius **16px** (`md` ≈ 24px token — gunakan token), padding `12px 16px`
- Teks input `on_surface`, placeholder `on_surface_variant`
- Ikon search leading `on_surface_variant`
- **Focus:** border → `primary` `#aecbda`, tanpa neon ring

### 9.7 Bottom Navigation (M3-inspired)
- Container: ground ke bawah layar, fill `background` `#0f1419`, border atas `1px outline_variant`
- Item nonaktif: ikon + label `on_surface_variant` `#c2c7cb`
- Item aktif: pill indicator elips `surface_container_highest` `#30353b` membingkai ikon `primary` `#aecbda`, label `on_surface` `#dee3eb`

---

## 10. CATATAN BUG DATA STITCH

| Item | Temuan | Tindakan |
|---|---|---|
| `tokens.surface.light` | Identik dengan `dark` (`#0f1419`) — bukan palet terang | **Abaikan** blok `light` |
| `tokens.type` | Hanya 9 entri; `headline-xl-mobile` hilang | Ambil dari `designTheme.typography` |
| `manifest.components` | Kosong | Gunakan prosa designMd §9 |
| `designMd` vs token | 8 warna berbeda | Pakai `namedColors` (lihat §8) |
| `designMd` vs radius token | `lg` 20px vs 32px | Pakai token |

---

## 11. RINGKASAN TOKEN SIAP-IMPLEMENTASI

```kotlin
// Contoh pemetaan Compose — nilai dari namedColors resmi
object AerisColors {
    val background            = Color(0xFF0F1419)
    val surface               = Color(0xFF0F1419)
    val surfaceContainerLow   = Color(0xFF171C22)
    val surfaceContainer      = Color(0xFF1B2026)  // card & row
    val surfaceContainerHigh  = Color(0xFF252A31)
    val surfaceContainerHighest = Color(0xFF30353B) // elevated
    val primary               = Color(0xFFAECBDA)  // accent
    val onPrimary             = Color(0xFF183440)
    val primaryContainer      = Color(0xFF8DA9B8)
    val secondary             = Color(0xFFB8CACE)
    val tertiary              = Color(0xFFEABE9F)
    val onSurface             = Color(0xFFDEE3EB)  // teks utama
    val onSurfaceVariant      = Color(0xFFC2C7CB)  // teks sekunder
    val outline               = Color(0xFF8C9195)
    val outlineVariant        = Color(0xFF42484B)  // divider
    val error                 = Color(0xFFFFB4AB)
}
```

```kotlin
object AerisTypography {
    // Plus Jakarta Sans — display
    val headlineXlMobile = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp, letterSpacing = (-0.015).em)
    val headlineLg       = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp, letterSpacing = (-0.01).em)
    val headlineMd       = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium,   lineHeight = 28.sp)
    // Inter — body
    val titleMd = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp)
    val bodyLg  = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp)
    val bodyMd  = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp)
    val bodySm  = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, fontFeatureSettings = "tnum")
    val labelMd = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp, letterSpacing = 0.01.em)
    val labelSm = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp, letterSpacing = 0.04.em)
}
```

---

*Dokumen ini adalah sumber kebenaran untuk seluruh token desain AERIS.
Setiap nilai berasal dari ekstraksi Stitch read-only — tidak ada yang diarang.*
