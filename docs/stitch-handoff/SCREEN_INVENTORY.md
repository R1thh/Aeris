# AERIS — Screen Inventory

> Daftar lengkap 16 screen dalam project Stitch AERIS beserta status aset.
> Semua data dari `list_screens`, `get_screen`, dan `download_file` (read-only).

| Field | Nilai |
|---|---|
| Project ID | `projects/4348236858345870012` |
| Total Screens | **16** |
| Extraction Date | 2026-11-17 |

---

## 1. RINGKASAN KETERSEDIAAN ASET

| Aset | Tersedia | Total | Persentase |
|---|---|---|---|
| **HTML source** | 16 | 16 | **100%** |
| **Screenshot** | 15 | 16 | **93.75%** |
| Design tokens | ✅ | — | Lengkap |
| `manifest.components` | ❌ | — | Kosong |
| Data prototype terstruktur | ❌ | — | NOT AVAILABLE |

**Satu-satunya aset hilang:** screenshot untuk `AERIS Hi-Res Music Streaming App` (`f306…`). Field `screenshot.name` bernilai `null` — **HTML tetap tersedia** (36.748 byte).

**Catatan format:** screenshot v1 berformat **PNG** (resolusi penuh 780px), sedangkan v2 (alternatif) berformat **JPEG** 390px (setengah resolusi).

---

## 2. INVENTARIS LENGKAP

Legenda: **K** = Kanonik (keputusan sementara), **A** = Alternatif (disimpan sebagai referensi).

### 2.1 Home
| Field | v1 (K) | v2 (A) |
|---|---|---|
| **Screen ID** | `47df835b589e4cc1b7f8833d97a81b9e` | `5821191005d34cc4b38b289df39c8b97` |
| Title | AERIS - Home | AERIS - Home |
| Ukuran | 780 × 3852 | 780 × 3804 |
| Screen Type | DESIGN | DESIGN |
| Device | MOBILE | MOBILE |
| HTML | 68.732 byte | 38.770 byte |
| Screenshot | PNG 1.9 MB | JPEG 390×1942, 119 KB |
| Bottom nav | ✅ Home/Search/Library/Profile | ❌ |
| Mini player | ✅ | ❌ |
| Profile drawer | ✅ | ❌ |
| Deskripsi | Beranda utama: sapaan, Jump Back In, Made For You, Popular Albums, Recommended Tracks, Explore Sonic Domains, Your Library, mini player, bottom nav, profile drawer | Versi ringkas tanpa shell navigasi |

### 2.2 Now Playing
| Field | v1 (K) | v2 (A) |
|---|---|---|
| **Screen ID** | `e704437cf42b40aca8e7fdd128a0cba4` | `adf9167e84274474bfef0432c6c5365f` |
| Title | AERIS - Now Playing | AERIS - Now Playing |
| Ukuran | 780 × 2324 | 780 × 2304 |
| HTML | 29.224 byte | 20.280 byte |
| Screenshot | PNG 900 KB | JPEG 390×1152, 38 KB |
| Interaksi | `navigateToScreen` ✅ | handler generik |
| Deskripsi | Layar pemutaran penuh: art besar, judul "Echoes in the Mist", scrubber, kontrol playback | Versi lebih ramping |

### 2.3 Search
| Field | v1 (K) | v2 (A) |
|---|---|---|
| **Screen ID** | `350935ad01a243b7896030e2cef34153` | `a387389b1de241768e92ee851b7c1aa4` |
| Title | AERIS - Search | AERIS - Search |
| Ukuran | 780 × 2976 | 780 × 2568 |
| HTML | 58.153 byte | 36.916 byte |
| Screenshot | PNG 820 KB | JPEG 390×1284, 77 KB |
| Bottom nav | ✅ | ❌ |
| Deskripsi | Pencarian: Recent Searches, Trending In The Vault, Top Audio Hits, Browse Soundscapes, Listener Profile | Tanpa Listener Profile & tanpa nav |

### 2.4 Library
| Field | v1 (K) | v2 (A) |
|---|---|---|
| **Screen ID** | `caf1450fac564baca584e9b3d5effda5` | `bd3c76d8f7b84113afd323ec062c13e0` |
| Title | AERIS - Library | AERIS - Library |
| Ukuran | 780 × 2406 | 780 × 1936 |
| HTML | 48.082 byte | 28.166 byte |
| Screenshot | PNG 514 KB | JPEG 390×968, 61 KB |
| Bottom nav | ✅ | ❌ |
| Mini player | ✅ | ✅ |
| Deskripsi | Koleksi pengguna: Library, Echoes in the Mist, Alex Mercer, drawer profil | Versi minimal 1 heading |

### 2.5 Now Playing — catatan tambahan
Tidak ada bottom nav di kedua versi (layar fokus penuh). Ini **by design**, bukan gap.

---

### 2.6 Account Dashboard
| Field | Nilai |
|---|---|
| **Screen ID** | `b7681881fbda4ccd94cd9a851035d1de` |
| Title | AERIS - Account Dashboard |
| Ukuran | 780 × 3912 |
| Screen Type | DESIGN |
| HTML | 28.739 byte |
| Screenshot | ✅ PNG 708 KB |
| Bottom nav | ✅ (Profile aktif) |
| Seksi | Profile, Marcus Vane, Cloud Vault Synchronization, Authorized Devices (3/5), Security & Credentials, Session & Architecture |
| Interaksi | `history.back` |
| Status | **Kanonik** untuk Profile/Account |

### 2.7 Account Welcome
| Field | Nilai |
|---|---|
| **Screen ID** | `4c28c541f49043b8b95700aab0a53527` |
| Title | AERIS - Account Welcome |
| Ukuran | 780 × 2034 |
| HTML | 11.737 byte |
| Screenshot | ✅ PNG 439 KB |
| Bottom nav | ❌ (layar fokus) |
| Konten | Headline "Your music, your space." |
| Interaksi | `history.back` |
| Status | Kanonik — onboarding/empty state |

### 2.8 Audio Settings
| Field | Nilai |
|---|---|
| **Screen ID** | `54f186e9a2b8492e99c4813f24096723` |
| Title | AERIS - Audio Settings |
| Ukuran | 780 × 2828 |
| HTML | 36.374 byte |
| Screenshot | ✅ PNG 405 KB |
| Bottom nav | ❌ (layar fokus) |
| Seksi | Aeris Audio Settings, 10-Band EQ Engine, Spatial Engine & Stage |
| Interaksi | `applyPreset`, `resetSliders`, `setSpatialMode`, `savePresetPrompt`, `history.back` |
| Status | Kanonik — satu-satunya Settings yang ada (audio) |

### 2.9 Device Management
| Field | Nilai |
|---|---|
| **Screen ID** | `9d115636b5324190ad39ab782281ed3c` |
| Title | AERIS - Device Management |
| Ukuran | 780 × 3456 |
| HTML | 23.121 byte |
| Screenshot | ✅ PNG 556 KB |
| Bottom nav | ✅ |
| Seksi | Device Management, Active Seats, Universal Device Synchronization |
| Interaksi | `handleRevokeAll`, `confirmDeviceSignOut`, `history.back` |
| Status | Kanonik — manajemen perangkat (3/5 seat) |

### 2.10 Sign In
| Field | Nilai |
|---|---|
| **Screen ID** | `5c58b19abca34b5e93ffe8d8d26e9c81` |
| Title | AERIS - Sign In |
| Ukuran | 780 × 1768 |
| HTML | 13.822 byte |
| Screenshot | ✅ PNG 201 KB |
| Bottom nav | ❌ (flow autentikasi) |
| Konten | "Welcome Back", link `reset` & `create-account` |
| Interaksi | `history.back` |
| Status | Kanonik |

### 2.11 Create Account
| Field | Nilai |
|---|---|
| **Screen ID** | `f8bf971815c9458fbc54c7c96c68c4a8` |
| Title | AERIS - Create Account |
| Ukuran | 780 × 2508 |
| HTML | 16.872 byte |
| Screenshot | ✅ PNG 465 KB |
| Bottom nav | ❌ (flow autentikasi) |
| Konten | "Craft Your Aeris Identity", link balik ke `signin` |
| Interaksi | `toggleKeyVisibility`, `history.back` |
| Status | Kanonik |

### 2.12 Listening Insights
| Field | Nilai |
|---|---|
| **Screen ID** | `e7311503f04442aba6a8c6748f2f3af4` |
| Title | AERIS - Listening Insights |
| Ukuran | 780 × 3336 |
| HTML | 33.695 byte |
| Screenshot | ✅ PNG 538 KB |
| Bottom nav | ✅ |
| Seksi | Listening Insights, 19-Day Audio Streak, Top Soundscapes, Most-Played Artists, Acoustic Fidelity Metrics |
| Status | Kanonik — statistik mendalam (bukan permintaan awal, tapi aset berguna) |

### 2.13 Hi-Res Music Streaming App
| Field | Nilai |
|---|---|
| **Screen ID** | `f306976f93c04a3da03cbc1ecd98e396` |
| Title | AERIS Hi-Res Music Streaming App |
| Ukuran | 390 × 884 (kanvas HP asli, beda dari lainnya) |
| Screen Type | **PROTOTYPE_V2** |
| HTML | 36.748 byte |
| Screenshot | ❌ **NOT AVAILABLE** (`screenshot.name = null`) |
| Bottom nav | ✅ |
| Konten | Home, Good evening Marcus, Jump Back In, Made For You, Popular Albums, Recommended Tracks |
| Status | Prototipe awal / versi 390px — **referensi saja** |

---

## 3. NAVIGASI ANTAR-SCREEN (dari markup)

### 3.1 Bottom Navigation — 4 destinasi
Terverifikasi di: Home v1, Home v2, Search v1, Search v2, Library v1, Library v2, Account Dashboard, Listening Insights, Device Management, Hi-Res.

```
[ Home ]  [ Search ]  [ Library ]  [ Profile ]
```

> ⚠️ **Tidak ada destinasi Queue atau Settings.** Queue adalah gap (lihat DESIGN_GAPS.md).

### 3.2 Layar tanpa bottom nav (flow terpisah)
- `Now Playing` (v1 & v2) — layar fokus penuh
- `Account Welcome` — onboarding
- `Audio Settings` — sub-halaman (dibuka dari profile drawer)
- `Sign In` — flow autentikasi
- `Create Account` — flow autentikasi

### 3.3 Target navigasi eksplisit (dari `href`)

| Dari | Ke | Mekanisme |
|---|---|---|
| Home | `#profile` | link |
| Home | `#search` | link |
| Home | `#library` | link |
| Home | `#now_playing` | `onclick` |
| Library v1 | `profile`, `home`, `search`, `library` | `href` |
| Listening Insights | `profile`, `search`, `library` | link |
| Sign In | `create-account`, `reset` | `href` |
| Create Account | `signin` | `href` |
| Audio Settings | `#audio_settings` | `window.location.hash` |
| Account Dashboard | (back) | `history.back` |

### 3.4 Profile Drawer (embedded di Home v1)
Overlay `profile-drawer-panel`, berisi:
```
Marcus Vance · AERIS Studio Master Tier
Acoustic Room Calibration · Calibrated
Streaming Bitrate · Lossless ALAC
Theme Preset · Midnight Slate
DAC & Amp Profiles
```

---

## 4. KOMPONEN UI YANG BERULANG

| Komponen | Ditemukan di |
|---|---|
| Bottom navigation (4 tab) | 10 screen |
| Mini player | Home v1, Search v1/v2, Library v1/v2, Hi-Res |
| Profile drawer | Home v1, Library v1 |
| Track row (now-playing state) | Home v1 |
| Scrubber | Now Playing v1/v2, mini player |
| Filter chip | Search, Library |
| Search bar | Search v1/v2 |
| Card album/playlist | Home, Search, Library |

---

## 5. INDEKS SCREEN ID (untuk referensi cepat)

```
47df835b589e4cc1b7f8833d97a81b9e   Home (KANONIK)
5821191005d34cc4b38b289df39c8b97   Home (alternatif)
e704437cf42b40aca8e7fdd128a0cba4   Now Playing (KANONIK)
adf9167e84274474bfef0432c6c5365f   Now Playing (alternatif)
350935ad01a243b7896030e2cef34153   Search (KANONIK)
a387389b1de241768e92ee851b7c1aa4   Search (alternatif)
caf1450fac564baca584e9b3d5effda5   Library (KANONIK)
bd3c76d8f7b84113afd323ec062c13e0   Library (alternatif)
b7681881fbda4ccd94cd9a851035d1de   Account Dashboard
4c28c541f49043b8b95700aab0a53527   Account Welcome
54f186e9a2b8492e99c4813f24096723   Audio Settings
9d115636b5324190ad39ab782281ed3c   Device Management
5c58b19abca34b5e93ffe8d8d26e9c81   Sign In
f8bf971815c9458fbc54c7c96c68c4a8   Create Account
e7311503f04442aba6a8c6748f2f3af4   Listening Insights
f306976f93c04a3da03cbc1ecd98e396   Hi-Res Streaming App (PROTOTYPE_V2, tanpa screenshot)
```

---

## 6. CATATAN TEKNIS HTML

Seluruh 16 screen berbagi stack yang sama:
- **Tailwind CSS via CDN** (`cdn.tailwindcss.com`)
- **Material Symbols Outlined** (Google Fonts)
- **Inline `<style>`** ~481 byte (token CSS variables)
- **2–3 blok `<script>`** inline (interaksi vanilla JS, bukan framework)
- **Tidak ada Alpine.js / React / Vue** — semua DOM manipulation manual
- Gambar: 0–20 `<img>` per screen (sebagian placeholder eksternal)
- Viewport: `width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover`
- Meta: `shell-type = mobile_tab`

> **Implikasi:** HTML Stitch adalah **referensi visual**, bukan kode produksi. Tidak ada yang bisa disalin langsung ke Compose. Yang ditransfer adalah **nilai token, struktur layout, dan hierarki informasi**.
