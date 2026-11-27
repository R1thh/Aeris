# AERIS — Screen Comparison (Duplikat & Versi Kanonik)

> Analisis perbandingan 4 pasangan screen duplikat di project Stitch AERIS.
> **Tidak ada screen yang dihapus.** Semua 8 screen dalam 4 pasangan tetap utuh di Stitch.

| Field | Nilai |
|---|---|
| Project ID | `projects/4348236858345870012` |
| Pasangan dianalisis | 4 |
| Extraction Date | 2026-11-17 |

---

## 1. METODOLOGI

Setiap pasangan dibandingkan pada metrik **terukur** dari API Stitch:

| Metrik | Sumber |
|---|---|
| Ukuran HTML (byte) | `download_file` |
| Jumlah heading (h1/h2/h3) | parsing HTML |
| Jumlah `<img>` | parsing HTML |
| Jumlah handler interaksi | parsing `onclick` |
| Bottom nav | regex `nav-tab` / `navLabels` |
| Mini player | regex mini-player |
| Keberadaan drawer | regex `drawer-panel` |
| Format & resolusi screenshot | `download_file` → `imageMetadata` |
| Kepatuhan warna token | hitung kemunculan hex resmi vs prosa |

---

## 2. RINGKASAN KEPUTUSAN

| Pasangan | **KANONIK** | Alternatif | Alasan utama |
|---|---|---|---|
| Home | `47df835b…` (v1) | `58211910…` (v2) | +77% konten, bottom nav, mini player, drawer, screenshot full-res |
| Now Playing | `e704437c…` (v1) | `adf9167e…` (v2) | +44% konten, `navigateToScreen` berfungsi |
| Search | `350935ad…` (v1) | `a387389b…` (v2) | +57% konten, satu-satunya dengan bottom nav |
| Library | `caf1450f…` (v1) | `bd3c76d8…` (v2) | +71% konten, bottom nav, mini player, drawer |

> **Pola konsisten:** semua **v1** = versi lengkap dengan shell navigasi. Semua **v2** = versi ramping tanpa shell. v2 memakai path file `projects/…/files/…` (file lepas), v1 memakai `projects/…/screens/…/fileEntries/…` — menandakan v2 dibuat lebih awal.

---

## 3. HOME

| Metrik | v1 `47df835b589e4cc1b7f8833d97a81b9e` | v2 `5821191005d34cc4b38b289df39c8b97` | Selisih |
|---|---|---|---|
| Ukuran kanvas | 780 × 3852 | 780 × 3804 | v1 +48px tinggi |
| HTML | 68.732 byte | 38.770 byte | **v1 +77%** |
| Jumlah heading | **10** | 6 | v1 +4 |
| Jumlah `<img>` | **20** | 18 | v1 +2 |
| Bottom nav | ✅ | ❌ | v1 unggul |
| Mini player | ✅ | ❌ | v1 unggul |
| Profile drawer | ✅ | ❌ | v1 unggul |
| Handler interaksi | 1 | 2 | v2 +1 |
| Format screenshot | **PNG** (full) | JPEG 390×1942 | v1 unggul |
| Ukuran screenshot | 1.9 MB | 119 KB | v1 jauh lebih detail |

**Heading v1:**
```
Home · Good evening, Marcus · Jump Back In · Made For You · Popular Albums
Recommended Tracks · Explore Sonic Domains · Your Library · Echoes in the Mist · Marcus Vance
```

**Heading v2:**
```
Home · Good evening, Marcus · Jump Back In · Made For You · Popular Albums · Recommended Tracks
```

**Seksi yang hanya ada di v1:** `Explore Sonic Domains`, `Your Library`, `Echoes in the Mist` (mini player), `Marcus Vance` (drawer).

### ✅ KEPUTUSAN: **v1 `47df835b589e4cc1b7f8833d97a81b9e` = KANONIK**

Alasan:
1. Satu-satunya Home dengan **bottom nav 4-tujuan** — mendefinisikan shell aplikasi
2. Memuat **mini player** — komponen global wajib
3. Memuat **profile drawer** — sumber konten Settings parsial
4. 2 seksi konten tambahan yang tidak ada di v2
5. Screenshot PNG resolusi penuh untuk verifikasi visual

---

## 4. NOW PLAYING

| Metrik | v1 `e704437cf42b40aca8e7fdd128a0cba4` | v2 `adf9167e84274474bfef0432c6c5365f` | Selisih |
|---|---|---|---|
| Ukuran kanvas | 780 × 2324 | 780 × 2304 | v1 +20px |
| HTML | 29.224 byte | 20.280 byte | **v1 +44%** |
| Jumlah heading | 2 | 2 | sama |
| Jumlah `<img>` | 3 | 3 | sama |
| Bottom nav | ❌ | ❌ | sama (by design) |
| Handler interaksi | `navigateToScreen` | handler generik | v1 lebih eksplisit |
| Format screenshot | **PNG** (full) | JPEG 390×1152 | v1 unggul |
| Ukuran screenshot | 900 KB | 38 KB | v1 jauh lebih detail |

**Heading (identik):** `Now Playing · Echoes in the Mist`

### ✅ KEPUTUSAN: **v1 `e704437cf42b40aca8e7fdd128a0cba4` = KANONIK**

Alasan:
1. **+44% HTML** — kemungkinan memuat kontrol & scrubber lebih lengkap
2. Handler `navigateToScreen` eksplisit — mengindikasikan routing yang berfungsi
3. Screenshot PNG resolusi penuh

> ⚠️ **Catatan:** karena heading & jumlah gambar identik, perbedaan ada di **detail kontrol playback**. Sebelum implementasi, lakukan perbandingan visual screenshot kedua versi untuk memastikan tidak ada kontrol yang hanya ada di v2.

---

## 5. SEARCH

| Metrik | v1 `350935ad01a243b7896030e2cef34153` | v2 `a387389b1de241768e92ee851b7c1aa4` | Selisih |
|---|---|---|---|
| Ukuran kanvas | 780 × 2976 | 780 × 2568 | v1 +408px |
| HTML | 58.153 byte | 36.916 byte | **v1 +57%** |
| Jumlah heading | **7** | 6 | v1 +1 |
| Jumlah `<img>` | **8** | 7 | v1 +1 |
| Bottom nav | ✅ | ❌ | v1 unggul |
| Mini player | ✅ | ✅ | sama |
| Format screenshot | **PNG** (full) | JPEG 390×1284 | v1 unggul |

**Heading v1:**
```
Search · Recent Searches · Trending In The Vault · Top Audio Hits
Browse Soundscapes · Echoes in the Mist · Listener Profile
```

**Heading v2:** sama tanpa `Listener Profile`.

### ✅ KEPUTUSAN: **v1 `350935ad01a243b7896030e2cef34153` = KANONIK**

Alasan:
1. Satu-satunya Search dengan **bottom nav**
2. Memuat blok tambahan **`Listener Profile`**
3. +57% konten HTML
4. Screenshot PNG resolusi penuh

---

## 6. LIBRARY

| Metrik | v1 `caf1450fac564baca584e9b3d5effda5` | v2 `bd3c76d8f7b84113afd323ec062c13e0` | Selisih |
|---|---|---|---|
| Ukuran kanvas | 780 × 2406 | 780 × 1936 | v1 +470px |
| HTML | 48.082 byte | 28.166 byte | **v1 +71%** |
| Jumlah heading | **3** | 1 | v1 +2 |
| Jumlah `<img>` | **8** | 6 | v1 +2 |
| Bottom nav | ✅ | ❌ | v1 unggul |
| Mini player | ✅ | ✅ | sama |
| Profile drawer | ✅ | ✅ (parsial) | v1 unggul |
| Handler interaksi | **3** (`showToast`, drawer) | 1 | v1 unggul |
| Format screenshot | **PNG** (full) | JPEG 390×968 | v1 unggul |

**Heading v1:** `Library · Echoes in the Mist · Alex Mercer`
**Heading v2:** `Library`

### ✅ KEPUTUSAN: **v1 `caf1450fac564baca584e9b3d5effda5` = KANONIK**

Alasan:
1. Satu-satunya Library dengan **bottom nav** + mini player + drawer
2. 2 heading tambahan (konten mini player)
3. 3 handler interaktif vs 1
4. +71% konten HTML

---

## 7. KONSISTENSI WARNA TOKEN (SEMUA 16 SCREEN)

Diverifikasi: **semua 16 screen memakai token resmi** `#0f1419` sebagai canvas.

| Kluster | Contoh screen | Hex resmi | Hex prosa |
|---|---|---|---|
| Bersih | Home v1, Now Playing, Sign In, Device Mgmt, Audio Settings, Account Welcome, Listening Insights, Create Account, Hi-Res, Home v2, Account Dashboard | 25 uniq | 1 sisa |
| Campuran | Search v1/v2, Library v1/v2 | 25 uniq | 6 sisa |

**Contoh terburuk (Library v1 & Search v1):** 43 hex unik, 6 di antaranya dari palet prosa (`#A0AAAF`, `#E2E5E5`, `#3A4249`, `#20252B`).

> Ini problem **implementasi**, bukan problem pemilihan kanonik. Di Compose, semua warna dibaca dari token — sehingga sisa prosa otomatis hilang saat migrasi ke `AerisColors`.
>
> 📌 **Tidak ada screen yang lebih "benar" warna karena versi.** Kedua versi di setiap pasangan sama-sama mencampur. Keputusan kanonik murni berbasis kelengkapan.

---

## 8. TABEL ALTERNATIF (DISIMPAN SEBAGAI REFERENSI)

| Screen | ID Alternatif | Gunakan untuk |
|---|---|---|
| Home | `5821191005d34cc4b38b289df39c8b97` | Referensi layout ringkas / varian tanpa shell |
| Now Playing | `adf9167e84274474bfef0432c6c5365f` | Pembanding detail kontrol playback |
| Search | `a387389b1de241768e92ee851b7c1aa4` | Referensi layout search tanpa nav |
| Library | `bd3c76d8f7b84113afd323ec062c13e0` | Referensi layout library minimal |

> ✅ **Semua tetap ada di Stitch.** Jangan hapus. Jangan modifikasi.

---

## 9. REKOMENDASI TINDAK LANJUT

1. **Verifikasi visual Now Playing** — bandingkan screenshot v1 & v2 sebelum implementasi, karena HTML-nya berbeda 44% namun heading identik.
2. **Jangan gabungkan v1 + v2** — pilih satu per screen untuk menghindari inkonsistensi spacing/komponen.
3. **Alternatif tidak dipakai sebagai sumber token** — token hanya dari `list_design_systems`.
4. Setelah implementasi Metrolist berjalan, alternatif bisa diarsipkan sebagai "design history" — bukan dihapus.
