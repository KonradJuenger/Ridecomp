---
Phase: phase41-mesin-rute
Status: in-progress
Depends on: T41.7
Related: T27.7, T31.3, D-325, D-326
---

# Feature Report — T41.8: Panel yang bisa dikecilkan dan tombol peta

**Tanggal:** 2026-12-29
**Branch:** `feature/T41.8-panel-geser`
**Status:** Menunggu persetujuan pemilik

## 1. Ringkasan
Panel bawah di Buat rute bisa dikecilkan. Geser ke bawah atau ketuk pegangannya. Yang tersisa satu baris: jarak, tanjakan, waktu, dan tanda "Memutar" kalau rutenya memutar. Menambah titik tidak membuka panelnya. Mengetuk titik atau garis membukanya, dan setelah selesai panel kembali kecil.

Petanya mendapat tombol 2D/3D, zoom + dan −, sama dengan halaman peta interaktif. Garis rute sekarang di atas nama jalan.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:feature-routes`) | `PlannerSheet` (baru) | Panel dengan pegangan, geser, dan bentuk kecil |
| Presentation (`:feature-routes`) | `RoutePlannerScreen`, `RoutePlannerSummary` | Peta penuh di belakang panel, `SmallSummary` |
| Presentation (`:ui-common`) | `PlannerView` (baru) | Kamera peta yang tahu bagian bawahnya tertutup panel |
| Presentation (`:ui-common`) | `MapControls` (baru, dipindah dari `RouteMapDetail`) | Tombol peta untuk dua halaman |
| Presentation (`:ui-common`) | `OfflineMapStyle` | `MapUse` menggantikan `isDetail`. Di Buat rute, garis di atas semua nama dan ada bangunan 3D |

Domain dan data tidak berubah.

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru. Ukuran MapView tidak lagi berubah saat panel berubah, jadi permukaan gambarnya tidak dibuat ulang. Petanya sekarang setinggi layar, seperti halaman peta interaktif.

## 5. Hasil testing
- Unit test baru: 9 (`PlannerSheetTest`, `PlannerMapStyleTest`).
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL, 2026-12-29.
- Ukuran APK release arm64: 17,0 MB, batasnya 20 MB.
- Uji emulator dengan build release, dua putaran:

| Yang diuji | Hasil |
|---|---|
| Geser pelan, cepat, pendek, dan ketuk pegangan, lebih dari 50 kali | Panel selalu berhenti terbuka atau kecil. Keterangan pegangannya cocok. |
| Peta saat panel dibuka dan dikecilkan | Diam, geserannya 0 piksel setelah lima kali |
| Tambah 5 titik saat panel kecil | Panel tetap kecil, angkanya ikut berubah |
| Panel titik, sisipkan titik, daftar titik, dan "Dari titik 1 ke 2" | Terbuka, lalu kecil lagi setelah selesai atau ditarik ke bawah |
| Ketuk dan geser titik di 3D | Titik mendarat di tempat yang diketuk |
| HP kecil 320 dp dan 360 dp, huruf 1,0, 1,3, dan 2,0 | Tombol, judul, dan panel tidak bertumpuk. Pesan tiga baris terpotong di 320 dp dengan huruf 2,0 ([BUGS nr 11](BUGS.md)). |
| Layar mendatar, putar layar 6 kali, aplikasi dimatikan sistem | Titik, tampilan, 3D, dan panel kecil kembali |
| Tema terang, bahasa Inggris | Terbaca |
| Daerah tanpa peta | Pertanyaannya utuh, tanpa pegangan. Garis lurus jalan. |
| Peta layar penuh sebuah rute | Tombolnya bekerja seperti sebelumnya |
| Log | Tidak ada crash, ANR, atau koordinat |

- Buka-tutup panel 10 kali di emulator: 11,8% frame terlambat, separuh frame selesai dalam 17 ms. Geser peta tidak terukur dengan `gfxinfo`, karena peta digambar di permukaannya sendiri.
- Code review: 7 temuan, tidak ada yang perlu mengubah kode. Yang ditandai penting adalah panel macet kalau geseran terputus. Ini diuji di emulator dengan sentuhan dibatalkan sistem, tombol Kembali, pindah aplikasi, dan putar layar saat panel sedang ditarik. Panel selalu berhenti di posisi terbuka atau kecil.
- Belum diuji: HP asli.

![Hasil](hasil.png)

## 6. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru.

## 7. Penyimpangan
- Di peta yang pendek tombolnya jadi blok 2 × 2, tidak sebaris. Empat tombol sebaris menghabiskan lebar layar 320 dp. Kalau 2 × 2 pun tidak muat, tinggal tombol lokasi. Yang lain muncul lagi begitu panel dikecilkan. Mencubit peta tetap bisa untuk zoom.
- Tulisan sumber peta dibatasi 1,3 kali di huruf besar. Ini berlaku di semua peta.

## 8. Risiko & bug yang diketahui
- Di 3D, mengetuk atap bangunan memilih tanah di belakangnya. Titiknya tetap menempel ke jalan terdekat.
- Peta offline mewarnai sungai kecil sebagai bidang biru lebar. Bug lama, diusulkan sebagai perbaikan tersendiri ([BUGS nr 9](BUGS.md)).
- Lihat [BUGS.md](BUGS.md).

## 9. Cara menguji
Buka Buat rute, ketuk dua titik, lalu geser panel ke bawah. Tambah beberapa titik, ketuk salah satunya, lalu "Selesai". Coba tombol 2D/3D dan zoom.
