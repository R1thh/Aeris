# AERIS — Design Gaps

> Analisis celah desain antara project Stitch AERIS dan kebutuhan aplikasi music player berbasis Metrolist.
> Semua temuan berbasis verifikasi langsung atas 16 HTML screen — bukan asumsi.

| Field | Nilai |
|---|---|
| Project ID | `projects/4348236858345870012` |
| Screen dianalisis | 16 |
| Extraction Date | 2026-11-17 |

---

## 1. RINGKASAN GAP

| # | Kebutuhan | Status | Dampak |
|---|---|---|---|
| 1 | **Queue** | ❌ **GAP TOTAL** | Tinggi — fitur inti music player |
| 2 | **Settings non-audio** | ⚠️ **GAP PARSIAL** | Menengah |
| 3 | **Profile / Account** | ✅ **LENGKAP** | — |
| 4 | Album / Artist / Playlist Detail | ❌ GAP | Tinggi |
| 5 | Lyrics | ❌ GAP | Menengah |
| 6 | Download / Offline | ❌ GAP | Menengah |
| 7 | Splash / Onboarding | ⚠️ Sebagian | Rendah |
| 8 | Empty & Error States | ❌ GAP | Menengah |
| 9 | Search Results (aktif) | ⚠️ Sebagian | Rendah |
| 10 | Screenshot Hi-Res screen | ❌ NOT AVAILABLE | Rendah |

---

## 2. QUEUE — ❌ GAP TOTAL

### Temuan
Pencarian menyeluruh atas 16 file HTML menemukan **hanya satu kemunculan** kata "queue":

```html
<!-- Track 1: Currently Queued/Playing State -->
```

Itu adalah **komentar pada baris track di Home v1** — merepresentasikan state "lagi diputar" pada satu baris, **bukan** layar Queue.

### Bukti tambahan
- **Tidak ada screen** berjudul "Queue" di `list_screens`
- **Tidak ada destinasi navigasi** Queue di bottom nav manapun (hanya Home/Search/Library/Profile)
- **Tidak ada `href="#queue"`** di seluruh screen

### Yang SUDAH tersedia (spesifikasi, bukan layar)
`designMd` mendefinisikan komponen **"Queue Lists & Track Rows"** secara lengkap:

| Properti | Spesifikasi |
|---|---|
| Tinggi row | 64px |
| Drag handle | Kiri, `on_surface_variant` `#c2c7cb`, 24px |
| Album art / nomor | 44px |
| Trailing action | Tombol tiga-titik |
| Playing state | Judul → `primary` `#aecbda` + equalizer 3-bar animasi |
| Separasi | Tanpa divider, vertical space 8px |

### Keputusan sementara proyek
> **Queue menjadi screen baru pada fase desain berikutnya.**

### Rekomendasi
1. Desain screen Queue di Stitch (fase berikutnya) — **jangan** langsung implementasi tanpa desain.
2. Struktur yang disarankan: header "Queue" + sumber (Now Playing / Album / Playlist) + daftar track reorderable + kontrol "Clear queue" / "Save as playlist".
3. Komponen `QueueRow` **bisa dibangun sekarang** dari spesifikasi designMd di atas — tidak perlu menunggu layar.
4. Karena bottom nav memakai 4 destinasi, **Queue bukan tab**. Buka via sheet/modal dari Now Playing atau mini player.

---

## 3. SETTINGS NON-AUDIO — ⚠️ GAP PARSIAL

### Apa yang SUDAH ada

**A. Profile / Settings Drawer (embedded di Home v1)**

Markup: `<!-- Profile / Settings Drawer Modal -->` → `id="profile-drawer-panel"`

Konten terverifikasi:
```
Marcus Vance · AERIS Studio Master Tier
Acoustic Room Calibration · Calibrated
Streaming Bitrate · Lossless ALAC
Theme Preset · Midnight Slate
DAC & Amp Profiles
```

**B. Screen Audio Settings** (`54f186e9a2b8492e99c4813f24096723`)

Seksi terverifikasi:
```
Aeris Audio Settings
10-Band EQ Engine
Spatial Engine & Stage
```
Interaksi: `applyPreset`, `resetSliders`, `setSpatialMode`, `savePresetPrompt`

### Apa yang BELUM ada
Tidak ada screen "Settings" generik yang memuat:

| Kategori | Status |
|---|---|
| Akun & profil | ⚠️ Ada di Account Dashboard, tapi tidak terhubung ke Settings |
| Privasi | ❌ |
| Notifikasi | ❌ |
| Penyimpanan / Storage | ❌ |
| Unduhan / Offline | ❌ |
| Kualitas streaming | ⚠️ Hanya di drawer (bitrate), bukan layar |
| Tema / Appearance | ⚠️ Hanya di drawer (Theme Preset) |
| Equalizer | ✅ Audio Settings |
| Spasial audio | ✅ Audio Settings |
| Perangkat (DAC) | ⚠️ Drawer menyebut "DAC & Amp Profiles", tanpa layar |
| Tentang / About | ❌ |

### Keputusan sementara proyek
> **Settings non-audio dicatat sebagai gap.**

### Rekomendasi
- **Fase ini:** implementasi hanya komponen yang sudah ada (Audio Settings + drawer entries).
- **Fase berikutnya:** desain layar "Settings" penuh dengan grup: Playback, Audio, Account, Storage, Notifications, About.
- **Sementara:** entri drawer yang ada bisa dijadikan anchor menuju Audio Settings.

---

## 4. PROFILE / ACCOUNT — ✅ LENGKAP

Tidak ada gap. Dilayani oleh **3 aset**:

| Aset | ID | Peran |
|---|---|---|
| **Account Dashboard** | `b7681881fbda4ccd94cd9a851035d1de` | Layar profil utama |
| **Account Welcome** | `4c28c541f49043b8b95700aab0a53527` | Onboarding / empty state |
| **Profile Drawer** | embedded di Home v1 | Quick access |

### Isi Account Dashboard (terverifikasi)
```
Profile · Marcus Vane
Cloud Vault Synchronization
Authorized Devices (3/5)
Security & Credentials
Session & Architecture
```

### Catatan inkonsistensi nama (perlu diklarifikasi)
Nama pengguna **berbeda** antar layar — kemungkinan placeholder desain:
- Home v1: **"Marcus Vance"**
- Account Dashboard: **"Marcus Vane"**
- Default: perlu ditetapkan satu nama atau jadikan data dinamis (tidak masalah untuk implementasi, karena berasal dari API).

### Keputusan sementara proyek
> **Profile/Account menggunakan screen yang sudah tersedia.**

---

## 5. GAP TAMBAHAN YANG DITEMUKAN

Saya memverifikasi 16 screen dan menemukan beberapa celah yang tidak ada di daftar permintaan awal namun **penting untuk Metrolist**:

### 5.1 Album Detail — ❌ GAP
- Home & Search menampilkan **card album** ("Popular Albums", "Made For You")
- **Tidak ada layar detail album** yang menampilkan track list lengkap
- Komentar Home v1 menyebut `Echoes in the Mist` sebagai context album/track, tapi tanpa layar tujuan
- **Dampak: TINGGI** — Metrolist wajib punya `AlbumScreen`

### 5.2 Artist Detail — ❌ GAP
- Ada "Most-Played Artists" di Listening Insights (daftar)
- **Tidak ada layar profil artis** dengan discography & top tracks
- **Dampak: TINGGI** — Metrolist wajib punya `ArtistScreen`

### 5.3 Playlist Detail — ❌ GAP
- Ada referensi playlist di navigasi (`#library`) tapi tidak ada layar playlist
- "Cloud Vault Synchronization" menyiratkan playlist tersinkron
- **Dampak: TINGGI** — Metrolist wajib punya `PlaylistScreen`

### 5.4 Lyrics — ❌ GAP
- Tidak ada layar maupun referensi lirik di 16 screen
- **Dampak: MENENGAH** — Metrolist mendukung lirik; tanpa desain, gunakan style token yang ada

### 5.5 Download / Offline — ❌ GAP
- "Streaming Bitrate: Lossless ALAC" ada, tapi **tidak ada UI unduhan**
- Tidak ada indikator offline / downloaded badge
- **Dampak: MENENGAH** — Metrolist punya fitur offline

### 5.6 Empty & Error States — ❌ GAP
- Tidak ada screen empty state (library kosong, pencarian tanpa hasil, offline)
- `Account Welcome` bisa jadi basis empty state profil, tapi belum ada yang lain
- **Dampak: MENENGAH**

### 5.7 Search Results Aktif — ⚠️ SEBAGIAN
- Search v1 punya "Recent Searches" & "Trending" — **state sebelum mengetik**
- **Tidak ada state hasil pencarian** (list hasil dengan query)
- Komponen track row dari designMd dapat dipakai, tapi layout hasil belum didesain

### 5.8 Settings non-audio (lihat §3) — ⚠️

### 5.9 Screenshot Hi-Res Streaming App — ❌ NOT AVAILABLE
- HTML ada (36.748 byte), screenshot `null`
- Dampak rendah: screen `PROTOTYPE_V2` 390px, statusnya referensi saja

---

## 6. MATRIKS KESIAPAN IMPLEMENTASI

| Screen/Mode | Desain | HTML | Screenshot | Siap Implementasi |
|---|---|---|---|---|
| Home | ✅ v1 | ✅ | ✅ | ✅ **SIAP** |
| Now Playing | ✅ v1 | ✅ | ✅ | ✅ **SIAP** |
| Search | ✅ v1 | ✅ | ✅ | ✅ **SIAP** |
| Library | ✅ v1 | ✅ | ✅ | ✅ **SIAP** |
| Account Dashboard | ✅ | ✅ | ✅ | ✅ **SIAP** |
| Account Welcome | ✅ | ✅ | ✅ | ✅ **SIAP** |
| Audio Settings | ✅ | ✅ | ✅ | ✅ **SIAP** |
| Device Management | ✅ | ✅ | ✅ | ✅ **SIAP** |
| Sign In | ✅ | ✅ | ✅ | ✅ **SIAP** |
| Create Account | ✅ | ✅ | ✅ | ✅ **SIAP** |
| Listening Insights | ✅ | ✅ | ✅ | ✅ (opsional) |
| Hi-Res (prototipe) | ⚠️ | ✅ | ❌ | ⚠️ referensi saja |
| **Queue** | ❌ | ❌ | ❌ | ❌ **BLOK** |
| Album Detail | ❌ | ❌ | ❌ | ❌ **BLOK** |
| Artist Detail | ❌ | ❌ | ❌ | ❌ **BLOK** |
| Playlist Detail | ❌ | ❌ | ❌ | ❌ **BLOK** |
| Settings (non-audio) | ❌ | ❌ | ❌ | ⚠️ parsial |
| Lyrics | ❌ | ❌ | ❌ | ⚠️ pakai token |
| Download/Offline | ❌ | ❌ | ❌ | ⚠️ pakai token |

**Skor kesiapan: 11 dari 18 layar siap (61%).**

---

## 7. ASUMSI YANG BELUM DIPUTUSKAN

| # | Asumsi | Perlu keputusan dari |
|---|---|---|
| A1 | Queue berupa sheet/modal, **bukan** tab ke-5 | Desain |
| A2 | Album/Artist/Playlist detail mengikuti pola komponen designMd, tanpa desain Stitch baru | Desain |
| A3 | Settings final menyatukan drawer + Audio Settings menjadi 1 layar | Desain |
| A4 | Nama pengguna dinamis dari API (Marcus Vance/Vane hanya placeholder) | Backend |
| A5 | Lyrics memakai styling `body-md` + `on_surface_variant` | Desain |
| A6 | Empty state memakai pola `Account Welcome` | Desain |
| A7 | Bottom nav tetap 4 destinasi (Queue tidak masuk nav) | Desain |
| A8 | Layar tablet/desktop tidak diprioritaskan (Stitch hanya MOBILE 780px) | Produk |
| A9 | `Listening Insights` masuk scope v1 atau ditunda | Produk |
| A10 | `Device Management` dipertahankan (ya — sudah ada desainnya) | Produk |

---

## 8. REKOMENDASI PRIORITAS

### Blocker (harus selesai sebelum implementasi layar terkait)
1. **Desain Queue** — fase desain berikutnya (keputusan proyek)
2. **Desain Album Detail** — wajib untuk Metrolist
3. **Desain Artist Detail**
4. **Desain Playlist Detail**

### Dapat ditunda (gunakan token & komponen existing)
5. Settings non-audio
6. Lyrics
7. Download/Offline
8. Empty & error states

### Tidak memblokir
9. Screenshot Hi-Res
10. Search results aktif
