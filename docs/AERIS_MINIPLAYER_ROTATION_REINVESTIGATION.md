# AERIS — Reinvestigasi Rotasi Global Mini Player

**Jenis:** investigasi READ-ONLY
**Status:** root cause belum terbukti secara device; terdapat kandidat kode yang kuat pada jalur horizontal shared.
**Perubahan source:** tidak ada.

## 1. Kesimpulan

Seluruh halaman menggunakan satu jalur Mini Player bersama di `MetrolistApp.kt`: satu `playerBottomSheetState`, satu `BottomSheet`, dan satu `collapsedContent`. Home, Search, Library, dan Profile tidak memiliki Mini Player sendiri.

`AerisMiniPlayer` tidak memiliki `offset` atau `translation` horizontal. Namun pemanggilnya menerapkan dua lapis geometri horizontal yang bergantung pada konfigurasi:

- `windowInsetsPadding(horizontalSystemBars.only(Horizontal))`;
- custom `layout` yang menghitung `miniPlayerRailPadding()` lalu mengurangi constraint dan menempatkan child dengan `start`.

Kandidat paling kuat untuk gejala global adalah stale atau campuran nilai pada jalur layout horizontal tersebut ketika `navigationSuiteType` berubah saat landscape masuk lalu kembali ke portrait. Nilai ini tidak terbukti stale dalam investigasi statis dan belum direproduksi pada device dalam sesi ini. Karena itu laporan ini tidak menyatakan root cause sebagai fakta.

BottomSheet sendiri mengelola posisi vertikal, bukan horizontal. Mekanisme anchor dan bound vertikal memang diperbarui setelah perubahan ukuran. Tidak ditemukan state BottomSheet yang secara langsung menyimpan koordinat X.

## 2. Jalur bersama seluruh halaman

1. `MetrolistApp.kt:399–409` membaca `LocalConfiguration.current.orientation`.
2. `MetrolistApp.kt:737–751` menghitung `navigationSuiteType`.
3. Landscape touch pada breakpoint medium dapat memilih `WideNavigationRailCollapsed` (`:739–741`), sedangkan portrait kembali ke navigation bar.
4. `MetrolistApp.kt:752–759` menurunkan `useNavigationRail`, `aerisBottomNavigation`, dan `useFloatingNavBar`.
5. `MetrolistApp.kt:1383–1435` memasang `MetrolistNavigationScaffold` untuk semua route.
6. `MetrolistApp.kt:1052–1069` membuat atau memakai state BottomSheet di dalam `BoxWithConstraints`.
7. `MetrolistApp.kt:1807–1933` merender satu shared `BottomSheet` dan `collapsedContent`.
8. `MetrolistApp.kt:1866–1888` memakai `AerisMiniPlayer` ketika `aerisBottomNavigation` aktif; selain itu memakai legacy `MiniPlayer` (`:1889–1929`).
9. `MetrolistApp.kt:2924–2932` menyediakan `LocalMiniPlayerBottomInset` ke seluruh navigation content.

Dengan demikian Home, Search, Library, dan Profile hanya berbeda pada content route dan consumer inset. Mereka tidak mempunyai instance Mini Player terpisah.

Consumer yang terkonfirmasi antara lain:

- Home: `HomeScreen.kt:209`;
- Search: `SearchScreen.kt:241`;
- Library: `LibraryScreen.kt:323`;
- Profile dan halaman top-level lain menerima jalur scaffold/provider yang sama; route Profile tercantum dalam `MetrolistApp.kt:475`, `:766`, dan mapping navigasi `:2461–2476`.

Perubahan pada satu shared parent dapat menjelaskan gejala yang muncul lintas halaman.

## 3. Portrait versus landscape

Portrait pada kondisi Aeris memakai:

- `navigationSuiteType.isNavigationBar`;
- `aerisBottomNavigation = true`;
- `AerisBottomNav` di `MetrolistApp.kt:1778–1805`;
- `AerisMiniPlayer` di `MetrolistApp.kt:1866–1888`.

Landscape touch pada breakpoint medium dapat memakai:

- `WideNavigationRailCollapsed` di `MetrolistApp.kt:739–741`;
- `useNavigationRail = true` di `:752`;
- `aerisBottomNavigation = false` di `:755`;
- legacy `MiniPlayer` di `:1889–1929`;
- `miniPlayerRailPadding()` yang dapat bernilai lebar rail di `:901–908`.

`AerisBottomNav.kt` sendiri hanya membuat bar flow layout: `Column.fillMaxWidth()` (`:186–191`) dan `Row.fillMaxWidth()` (`:202–207`). Tidak ada offset horizontal atau pembacaan inset di komponen itu. Inset horizontal bar diterapkan oleh caller di `MetrolistApp.kt:1782–1790`.

`AerisMiniPlayer.kt:155–162` juga hanya memakai `fillMaxWidth()` dan tinggi 64dp. Tidak ada `offset`, `absoluteOffset`, `graphicsLayer.translationX`, atau alignment horizontal absolut di dalam komponen.

## 4. Bukti kandidat horizontal

Kedua implementasi Mini Player pada `MetrolistApp.kt` memiliki modifier berikut:

```kotlin
.windowInsetsPadding(horizontalSystemBars.only(WindowInsetsSides.Horizontal))
.layout { measurable, constraints ->
    val start = miniPlayerRailPadding().roundToPx()
    val child = measurable.measure(constraints.offset(horizontal = -start))
    layout(child.width + start, child.height) { child.placeRelative(start, 0) }
}
```

Lokasi Aeris: `MetrolistApp.kt:1872–1881`.
Lokasi legacy: `MetrolistApp.kt:1906–1928`.

`miniPlayerRailPadding()` berasal dari `useNavigationRail` dan `navigationVisibilityProgress` (`:901–908`). Saat rotasi, `useNavigationRail`, `navigationSuiteType`, system horizontal insets, dan ukuran parent dapat berubah dalam recomposition/layout pass yang berdekatan. Jika child sempat diukur dengan kombinasi constraint lama dan parent/inset baru, gejala yang cocok adalah:

- sisi kiri child ditempatkan di luar viewport;
- title terpotong;
- kontrol kanan tetap terlihat karena child masih diukur dan ditempatkan sebagian;
- masalah tampak di semua halaman karena modifier berada pada shared BottomSheet.

Ini adalah **kandidat mekanis**, bukan root cause terbukti. Source audit tidak dapat membuktikan urutan callback/layout yang terjadi pada perangkat pengguna.

Catatan penting: `fillMaxWidth()` pada `AerisMiniPlayer` tidak menjamin lebar layar penuh setelah parent lebih dulu mengubah constraints dan posisi melalui custom `layout` serta `windowInsetsPadding`.

## 5. BottomSheet dan state setelah rotasi

`BottomSheet.kt` mengatur posisi vertikal:

- `BottomSheet.kt:251–260` menghitung `translationY` dari `state.expandedBound - state.value`;
- `BottomSheet.kt:382–383` memberi collapsed content lebar penuh dan tinggi `collapsedHeaderHeight`;
- `BottomSheet.kt:433–492` memperbarui bound ketika dismissed/expanded/collapsed berubah;
- `BottomSheet.kt:746–748` menjalankan `updateBounds` ketika bound berubah.

`rememberBottomSheetState` menyimpan `previousAnchor` (`BottomSheet.kt:710–712`) dan `Animatable` dibuat dengan key `isDismissible` (`:713–725`). Hal ini berarti anchor memang bertahan melewati perubahan konfigurasi, tetapi tidak ada koordinat X yang disimpan di state tersebut.

`expandedBound` datang dari `BoxWithConstraints.maxHeight` (`MetrolistApp.kt:1064`) dan `collapsedBound` dihitung ulang dari inset/tinggi player (`:872–877`). Jalur ini dapat menjelaskan masalah vertikal atau transisi sheet, tetapi tidak menjelaskan crop horizontal secara langsung.

Kesimpulan: stale anchor BottomSheet bukan penjelasan yang cukup untuk gejala yang dilaporkan. Investigasi berikutnya harus menginstrumentasi ukuran/posisi X pada custom layout dan parent, bukan mengubah tinggi Mini Player atau menambahkan `remember`/`key` secara spekulatif.

## 6. Inset dan navigation suite

`navigationBarContentInset` dan `floatingNavBarHeight` disimpan dengan `remember(navigationSuiteType, useFloatingNavBar)` (`MetrolistApp.kt:799–800`) dan diperbarui melalui `onSizeChanged` (`:1580–1588`). Nilai tersebut dapat mengalami satu pass transisi saat suite berubah.

Namun jalur Aeris memilih `aerisNavigationInset` secara langsung (`:839–848`), bukan `navigationBarContentInset`. `AerisBottomNav` juga memakai `WindowInsets.navigationBars` langsung di caller (`:1782–1790`). Karena itu nilai inset bawah yang stale bukan bukti root cause horizontal, meskipun perubahan suite tetap penting karena mengaktifkan/mematikan custom rail padding dan mengganti implementasi Mini Player.

`MetrolistNavigationScaffold` menerima `navigationSuiteType` dan `aerisNavigation` (`Navigation.kt:113–130`), lalu memilih daftar item yang sesuai (`:135–145`). Scaffold ini shared untuk seluruh route.

## 7. Mengapa audit sebelumnya tidak menangkap bug

Audit sebelumnya (`docs/AERIS_MINIPLAYER_ROTATION_AUDIT.md`) menyimpulkan bug tidak tereproduksi pada enam skenario device. Audit itu valid untuk bukti yang tersedia saat itu, tetapi tidak cukup untuk kasus baru karena:

1. Pengguna kini melaporkan gejala horizontal/crop, sedangkan audit sebelumnya terutama mengukur bounds vertikal dengan `uiautomator`.
2. Audit sebelumnya menganggap ketiadaan `offset` di `AerisMiniPlayer` sebagai bukti kuat bahwa posisi stabil; custom parent `layout` di `MetrolistApp.kt:1877–1881` dan `:1924–1928` perlu diberi bobot lebih besar.
3. Audit sebelumnya menguji satu perangkat dan konfigurasi inset/navigation tertentu; OEM, mode navigasi sistem, breakpoint, atau urutan dispatch inset dapat berbeda.
4. Audit sebelumnya mengamati bahwa landscape mengganti Aeris dengan legacy Mini Player, tetapi belum menguji apakah perpindahan implementasi itu meninggalkan constraint/placement campuran pada frame kembali ke portrait.
5. Audit sebelumnya tidak membuktikan invariant horizontal: parent width, child measured width, `start`, left/right inset, dan posisi layar setelah P→L→P.
6. Audit sebelumnya menyebut H-3 (pergantian komponen) sebagai hipotesis, tetapi gejala baru berupa crop title dengan kontrol kanan masih konsisten dengan custom horizontal measurement dan bukan hanya perbedaan visual komponen.

## 8. Root cause status

**Belum terbukti.** Tidak ada bukti statis yang cukup untuk menyatakan satu baris tertentu sebagai root cause final, dan investigasi ini tidak melakukan reproduksi device baru.

Bukti terkuat menunjuk ke shared placement path berikut:

```text
orientation
 → navigationSuiteType
 → useNavigationRail / aerisBottomNavigation
 → miniPlayerRailPadding + horizontal system insets
 → custom layout constraint/placeRelative
 → BottomSheet collapsed content
 → AerisMiniPlayer.fillMaxWidth
```

Perlu dibedakan dari dua hal yang tidak terbukti sebagai penyebab:

- `AerisMiniPlayer` sendiri menyimpan offset horizontal: tidak ditemukan;
- BottomSheet mempertahankan koordinat X lama: tidak ada state X di `BottomSheetState`.

## 9. Rekomendasi perbaikan minimal

Jangan mengubah tinggi Mini Player, playback, queue, navigation ownership, atau menambahkan `remember`/`key` spekulatif.

Perbaikan minimal yang direkomendasikan setelah reproduksi dan instrumentation adalah menyederhanakan satu sumber geometri horizontal pada shared Mini Player path:

1. Pastikan parent Mini Player diukur terhadap constraint width portrait terbaru setelah `navigationSuiteType` kembali ke navigation bar.
2. Hindari menggabungkan horizontal system inset dengan custom rail padding pada child yang sama bila keduanya sudah diterapkan oleh parent/scaffold.
3. Jika rail padding memang diperlukan untuk landscape legacy path, pisahkan placement policy legacy dari Aeris path sehingga Aeris kembali langsung ke `fillMaxWidth()` pada parent portrait.
4. Jika instrumentation membuktikan custom `layout` menyimpan/menyalahgunakan width lama, ubah hanya blok `layout` tersebut agar menggunakan constraint dan inset saat measure pass aktif; jangan reset state playback atau BottomSheet.

Rekomendasi ini sengaja bersyarat. Tanpa bukti log ukuran/posisi pada frame rotasi, memilih satu perubahan konkret akan menjadi spekulatif.

## 10. Rencana validasi

Pada perangkat yang menunjukkan bug, dengan lagu aktif dan screenshot/bounds sebelum dan sesudah rotasi, ulangi untuk Home, Search, Library, dan Profile:

1. Portrait baseline: catat window width, parent BottomSheet width, child measured width, left/right inset, `start`, dan posisi layar.
2. Putar ke landscape: catat perubahan `navigationSuiteType`, `aerisBottomNavigation`, `useNavigationRail`, implementasi Mini Player, dan semua nilai horizontal.
3. Kembali ke portrait: catat nilai pada setiap layout pass sampai stabil, bukan hanya hasil akhir.
4. Verifikasi invariant: Aeris child left >= 0, right <= parent width, measured width sesuai parent setelah inset, dan title/control berada di dalam bounds.
5. Ulangi dengan system gesture navigation dan 3-button navigation bila tersedia.
6. Ulangi dengan IME terbuka, navigation bar visible/hidden, sheet collapsed, dan sheet expanded.
7. Ulangi pada empat route: Home, Search, Library, Profile. Karena jalurnya shared, hasil harus konsisten.
8. Ambil screenshot portrait baseline dan portrait setelah P→L→P untuk membandingkan crop horizontal, bukan hanya koordinat vertikal.
9. Setelah kandidat fix diterapkan, jalankan rotasi berulang minimal 10 kali per route dan pastikan tidak ada frame akhir dengan child keluar viewport.

## 11. Batas investigasi

Tidak dilakukan:

- perubahan source code;
- perubahan tinggi Mini Player;
- perubahan playback, queue, atau navigation;
- commit, push, reset, clean, cache cleanup, atau Gradle change;
- device reproduction baru dalam sesi ini;
- klaim bahwa Home/Search/Library/Profile sudah lolos validasi perilaku.
