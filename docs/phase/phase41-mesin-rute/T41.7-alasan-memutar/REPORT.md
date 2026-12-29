---
Phase: phase41-mesin-rute
Status: in-progress
Depends on: T41.1
Related: T31.2, T31.5, D-322, D-323, D-324
---

# Feature Report — T41.7: Alasan memutar dan pilihan per potongan

**Tanggal:** 2026-12-29
**Branch:** `feature/T41.7-alasan-memutar`
**Status:** Menunggu diterima pemilik

## 1. Ringkasan
Kalau rute antara dua titik memutar jauh, Buat rute sekarang memberi tahu alasannya. Pengguna bisa mengubah potongan itu sendiri: ikuti arah jalan, lewat jalan lurus, atau garis lurus. Rute otomatis tetap jadi bawaan.

"Lewat jalan lurus" boleh melawan jalan satu arah, tidak pernah lewat tol. Bagian yang melawan arah digambar putus-putus dan waktunya dihitung dengan kecepatan jalan kaki. Pilihan tersimpan bersama rute dan bisa diurungkan.

Titik yang diketuk di sisi jalan yang salah pindah ke seberang kalau rutenya jadi jauh lebih pendek.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/planner/LegNote` (baru) | Alasan (`LegNote`), pilihan (`LegOptions`), dan batas kapan rute disebut memutar |
| Domain (`:core`) | `engine/planner/RoutePlan`, `RoutePlanner`, `LegFinder`, `SavedPlan` | Pilihan per potongan (`LegChoice`), pencarian lewat jalan lurus, sisi jalan seberang |
| Domain (`:core`) | `engine/wayback/RoadNetwork`, `RoadTrip`, `RoadKind` | Jaringan kedua yang boleh melawan satu arah, dibuat hanya kalau dipakai |
| Data (`:data`) | `json/RoutePlanJson` | Pilihan dan jarak jalan kaki di `plan_json`, tanpa mengubah skema DB |
| Presentation (`:feature-routes`) | `LegChoicePanel` (baru), `RoutePlannerViewModel`, panel, ringkasan, halaman simpan | Kartu, panel pilihan, waktu tempuh |
| Presentation (`:ui-common`) | `RoutePlannerMap`, `PlannerPins`, `RadioCard` | Garis putus-putus mengikuti jalan, garis tipis abu untuk cara yang tidak dipilih. `RadioCard` pindah dari `:feature-settings` |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru. Pencarian tetap di `Dispatchers.Default`, satu per satu. Jaringan kedua dilepas bersama jalan yang dimuat.

## 5. Hasil di rute sampel
**Rute otomatis tidak berubah.** Mesin menghasilkan garis yang sama persis dengan sebelum T41.7 di 29.240 rute (2 × 11.850 rute biasa dan 5.540 rute daerah sepi).

Lewat perencana baru, 23.700 rute:

| Ukuran | Jumlah |
|---|---|
| Memutar sebelum → sesudah sisi seberang dicoba | 3.826 → 3.747 |
| Titik pindah ke seberang | 101 rute, rata-rata 1,2 km lebih pendek |
| Alasan: satu arah | 1.082 |
| Alasan: ada jalan lebih pendek tapi kurang nyaman | 23 |
| Alasan: tidak ada jalan yang lebih lurus | 2.642 |

**Titik di sisi jalan yang salah (rute D, Jalan Abu Bakar Ali).** Dihitung di 162 posisi ketukan di sekitar titik yang sama. Mesin sebelum T41.7 memutar 2,7 sampai 2,8 km di 96 posisi. Sesudah T41.7 semuanya di bawah 1 km.

Memori diukur di 15 rute Jakarta, 4–14 km: jaringan kedua menambah 1–4 MB dan 7–44 ms. Puncak memori tetap saat memuat jalan biasa. Dengan heap 48 MB, satu rute 11,6 km kehabisan memori di langkah itu, yang tidak disentuh T41.7.

## 6. Hasil testing
- Unit test baru: 25.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Ukuran APK release arm64: 16,9 MB, batasnya 20 MB.
- Uji emulator (Pixel 10 Pro, build release arm64, peta DI Yogyakarta): tidak ada crash, ANR, atau koordinat di log. [Screenshot](hasil.png).

| Yang diuji di emulator | Hasil |
|---|---|
| Rute yang disimpan di 0.13.1, dibuka setelah pembaruan | Jarak dan garis tetap |
| Rute A: ikuti arah, lewat jalan lurus, garis lurus | 4,03 km 16 mnt · 2,55 km 14 mnt · 1,91 km 8 mnt |
| Rute D, ketukan yang sama persis | 2,76 km di build T41.1, 0,85 km di T41.7. Pin tidak melompat, angka lama sempat tampil sekejap |
| Tiga potongan memutar sekaligus | Kartu tentang potongan terakhir. Potongan 1 ke 2 diubah lewat garisnya. Jarak total cocok dengan jumlah potongannya |
| Urungkan | Mundur satu pilihan setiap kali |
| Simpan, matikan aplikasi, buka lagi, ubah rute | Pilihan tiap potongan tetap |
| Balik arah rute, lalu urungkan | Pilihan ikut pindah ke potongan yang benar, lalu kembali seperti semula |
| Geser, sisip, hapus titik, balik ke awal | Nomor di kartu ikut menyesuaikan |
| HP kecil (720x1280), huruf 1,3, mendatar, tema terang dan gelap, bahasa Inggris | Benar setelah perbaikan BUGS nomor 11 dan 12 |

Tidak diuji: HP asli dan kecepatan di HP low-end.

**Code review (high, 2026-12-29).** Enam catatan kecil. Tiga diperbaiki, tiga tidak diubah dengan alasan ([BUGS](BUGS.md) nomor 5 sampai 10).

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru. Pilihan dan jarak jalan kaki dari `plan_json` diperiksa saat dibaca; yang rusak membuat rute tidak bisa diubah, tetap bisa dipakai.

## 8. Penyimpangan
- Mockup menyebut jalan pribadi. Paket peta tidak menandainya, jadi bagian itu dihapus (D-324).
- Ada alasan ketiga yang tidak ada di mockup: "Ada jalan yang lebih pendek, tapi kurang nyaman."

## 9. Risiko & bug yang diketahui
- "Lewat jalan lurus" mengikuti tanda satu arah di peta. Kalau tandanya salah, sarannya ikut salah.
- Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Unduh peta DI Yogyakarta, buka Buat rute, lalu ketuk dua titik: `-7.79121, 110.36350` dan `-7.78254, 110.37853`. Rutenya sekitar 4 km dengan kartu "Titik 1 ke 2 memutar". Ketuk "Ubah", lalu coba ketiga pilihannya.
