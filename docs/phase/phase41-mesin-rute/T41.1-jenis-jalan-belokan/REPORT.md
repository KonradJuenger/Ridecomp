---
Phase: phase41-mesin-rute
Status: in-progress
Depends on: T32.7
Related: T31.1, D-319, D-320
---

# Feature Report — T41.1: Jenis jalan dan belokan

**Tanggal:** 2026-12-29
**Branch:** `feature/T41.1-jenis-jalan-belokan`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Buat rute tidak lagi selalu memilih yang terpendek. Garisnya mendahulukan jalan kelas menengah dan menghindari gang, setapak, dan jalan nasional kalau ada jalan lain yang tidak jauh berbeda. Belokan di simpang juga dihitung, jadi rute zigzag kalah dari rute yang lurus. Satu potongan paling jauh 20% ditambah 100 m lebih panjang dari yang terpendek.

Jalur balik saat ride tetap mencari yang terpendek. Rute yang sudah disimpan tidak berubah sampai titiknya diubah. Tampilan belum berubah; pilihan rute dikerjakan di T41.3 dan T41.4.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/wayback/RoadKind` (baru) | Delapan jenis jalan dari tanda `kind_detail` di paket peta, dan biaya per jenis |
| Domain (`:core`) | `engine/wayback/RoadTrip` (baru) | Pencarian rute per ruas dengan biaya belok, menggantikan `RoadNetwork.wayBetween` |
| Domain (`:core`) | `engine/planner/RouteStyle` (baru) | Bobot rute seimbang dan terpendek (D-320) |
| Domain (`:core`) | `engine/planner/RoadArea`, `LegFinder`, `PlannerConfig` | Batas 20% + 100 m. Kalau lewat, bobot dikurangi setengah, lalu jatuh ke yang terpendek |
| Domain (`:core`) | `engine/wayback/RoadTile`, `RoadPieces`, `RoadJoiner`, `RoadNetwork` | Meneruskan jenis jalan |
| Skrip | `scripts/maps/route-kinds` (baru) | Merangkum jenis jalan dan belokan dari rute sampel |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru. Pencarian tetap di `Dispatchers.Default` dan jalan yang dimuat dilepas seperti sebelumnya.

## 5. Hasil terhadap sasaran
Diukur dengan 2 × 11.850 rute di 38 provinsi. Bobot disetel dengan set pertama, lalu diperiksa dengan set kedua.

| Ukuran | Sasaran | Set 1: terpendek → seimbang | Set 2 | Tercapai |
|---|---|---|---|---|
| Jarak lewat setapak, jalan ladang, trotoar | Turun setengah | 881 → 492 km (−44%) | 822 → 432 km (−47%) | **Belum** |
| Belokan per km | Turun | 3,15 → 2,50 | 3,14 → 2,46 | Ya |
| Jarak lewat jalan nasional | Tidak naik | 11,9% → 10,0% | 11,6% → 9,4% | Ya |
| Rute putus | 0 | 0 | 0 | Ya |
| Rute melawan arah | 0 | 2 rute, sama dengan mesin lama | 1 rute, sama | **Tidak nol**, lihat di bawah |
| Lewat batas 20% + 100 m | 0 | 0 | 0 | Ya |
| Waktu potongan 5 km di emulator | Paling lama 2 kali | 1,02–1,15 kali | | Ya |
| Memori | Muat 48 MB | Muat, juga di 40 MB | | Ya |

**Setapak.** Sebagian besar yang tersisa tidak bisa dihindari karena titik awal atau tujuannya sendiri di setapak. Tanpa rute seperti itu, turunnya 77% (set 1) dan 80% (set 2). Menaikkan bobotnya dari 4 ke 8 hanya mengurangi 86 km jadi 83 km di set penyetelan.

**Melawan arah.** Pemeriksaannya baru: setiap ruas dibandingkan dengan arah jalan OSM di bawahnya. Ketemu 3 rute di dua putaran kecil di halaman gedung, paling jauh 47 m. Asalnya daftar koreksi arah sejak T32.2, tidak dari mesin baru ([BUGS](BUGS.md) nomor 1).

**Yang lain:**
- Rute seimbang rata-rata 2,8% lebih panjang. Nilai tengahnya 16 m, 90% rute paling banyak bertambah 215 m.
- 37% rute garisnya sama persis dengan yang terpendek, 45% belokannya berkurang, 8% bertambah. Dua yang paling banyak bertambah dilihat di gambar: jalan gunung yang berkelok, yang oleh alat ukur dihitung sebagai belokan.
- Gang (`living_street`, `service`) turun dari 8,6% ke 5,6% jarak. Jalan kelas menengah (`tertiary`, `secondary`) naik dari 26,8% ke 35,0%.
- Dengan gaya terpendek, mesin baru memberi panjang yang sama dengan mesin lama di semua 23.700 rute.

**Waktu di emulator Android 17** (baca peta dan cari rute, nilai tengah, mesin lama → baru):

| Tempat | 5 km | 10 km |
|---|---|---|
| Desa di Gunungkidul | 28 → 33 ms | 45 → 54 ms |
| Yogyakarta | 97 → 107 ms | 147 → 180 ms |
| Bandung | 121 → 132 ms | 180 → 206 ms |
| Jakarta | 152 → 156 ms | 240 → 291 ms |

Kalau jalannya sudah dimuat, misalnya saat titik digeser, pencarian 5 km jadi 2,4–2,9 kali lebih lama, tapi tetap 4–16 ms.

## 6. Hasil testing
- Unit test baru: 11. Sepuluh di `RouteStyleTest` untuk kasus 1–7 di rencana, satu bahwa jalur balik tetap yang terpendek. Aturan jenis jalan, belokan, dan batas panjang sudah dicoba dirusak satu per satu, dan tesnya gagal seperti seharusnya.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Ukuran APK release arm64: 16,9 MB, batasnya 20 MB.
- Emulator Android 17, **build release** dipasang di atas 0.13.1, peta DI Yogyakarta diunduh dari aplikasi:

| Yang diuji | Hasil |
|---|---|
| Rute A di 0.13.1 | 3,65 km, zigzag lewat gang |
| Rute A di versi baru | 3,81 km, lurus lewat Jalan Jenderal Sudirman lalu ke utara |
| Rute A lama dibuka lagi setelah pembaruan | Tetap 3,65 km dengan garis yang sama |
| Rute lama ditambah satu titik | Garis lama tidak berubah, hanya potongan baru yang dihitung |
| Rute A baru: urungkan titik lalu ketuk lagi, kembali ke awal lalu dibuka lagi, simpan lalu buka lagi | 3,81 km setiap kali. Dengan kembali ke awal 7,74 km |
| Rute B, 2,6 km garis lurus | 4,47 km, muncul paling lama 3 detik setelah titik kedua (termasuk jeda alat uji) |

- Peta yang sudah diunduh tetap ada setelah pembaruan. Tidak ada crash.
- Belum diuji: HP fisik, menggeser titik di emulator, dan jalur balik saat ride di emulator.

![Rute yang sama di Yogyakarta: kiri 0.13.1, kanan versi baru](hasil.png)

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru. Jenis jalan yang tidak dikenal dibaca sebagai `service`. Pencarian dibatasi 100.000 ruas seperti sebelumnya, dan arah jalan yang diukur di simpang dibatasi 10 ruas untuk peta yang rusak.

## 8. Penyimpangan
- Sasaran setapak dan arah tidak tercapai penuh, lihat bagian 5.
- Mengubah titik di rute lama memakai mesin baru untuk potongan yang dihitung ulang. Rencana menyebut rute lama dianggap Terpendek; itu baru berlaku setelah pilihan rute ada di T41.4.

## 9. Risiko & bug yang diketahui
- Peta tidak punya data kemacetan, jalan rusak, dan larangan belok, jadi rute seimbang belum tentu yang paling nyaman.
- Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Unduh peta DI Yogyakarta, buka Buat rute, lalu ketuk dua titik: dekat `-7.78734, 110.38845` (selatan Jalan Solo), lalu `-7.77483, 110.36633` (Karangwaru). Garisnya harus lurus ke barat lewat Jalan Jenderal Sudirman lalu ke utara, sekitar 3,8 km. Di 0.13.1 garisnya zigzag lewat Terban, sekitar 3,7 km.
