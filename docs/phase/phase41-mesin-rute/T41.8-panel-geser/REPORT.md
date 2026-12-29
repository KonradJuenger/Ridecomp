---
Phase: phase41-mesin-rute
Status: in-progress
Depends on: T41.7
Related: T27.7, T31.3, D-325, D-326
---

# Feature Report — T41.8: Panel yang bisa dikecilkan dan tombol peta

**Tanggal:** 2026-12-29
**Branch:** `feature/T41.8-panel-geser`
**Status:** Uji emulator sedang berjalan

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
- Unit test baru: 8 (`PlannerSheetTest`, `PlannerMapStyleTest`).
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Ukuran APK release arm64: 16,9 MB, batasnya 20 MB.
- Uji emulator: BELUM DIISI.

## 6. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru.

## 7. Penyimpangan
- Di peta yang pendek tombolnya jadi blok 2 × 2, tidak sebaris. Satu baris empat tombol menghabiskan lebar layar 320 dp dan mendorong tulisan sumber peta.

## 8. Risiko & bug yang diketahui
- Di 3D, mengetuk atap bangunan memilih tanah di belakangnya. Titiknya tetap menempel ke jalan terdekat.
- Lihat [BUGS.md](BUGS.md).

## 9. Cara menguji
Buka Buat rute, ketuk dua titik, lalu geser panel ke bawah. Tambah beberapa titik, ketuk salah satunya, lalu "Selesai". Coba tombol 2D/3D dan zoom.
