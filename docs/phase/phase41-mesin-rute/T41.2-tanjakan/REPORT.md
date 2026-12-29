---
Phase: phase41-mesin-rute
Status: in-progress
Depends on: T41.1, T27.3
Related: T31.4, D-319, D-327
---

# Feature Report — T41.2: Tanjakan

**Tanggal:** 2026-12-29
**Branch:** `feature/T41.2-tanjakan`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Buat rute sekarang ikut menghitung tanjakan. Dari dua jalan yang hampir sama panjang, yang lebih landai dipilih. Satu meter naik dihitung sama dengan 20 m jarak. Rutenya tetap paling jauh 20% + 100 m lebih panjang dari yang terpendek.

Ini hanya berlaku kalau data tanjakan provinsinya sudah diunduh. Tanpa data itu rutenya sama persis dengan sebelumnya. Rute yang sudah disimpan dan jalur balik saat ride tidak berubah. Tampilan tidak berubah.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/wayback/RoadClimbs` (baru) | Tinggi tiap titik jalan, dan tanjakan sepanjang satu ruas atau satu rute |
| Domain (`:core`) | `engine/wayback/RoadTrip`, `RoadKind` (`RideCosts`) | Biaya nanjak. Rute dicari dengan dan tanpa tanjakan, lalu dipilih yang lebih murah |
| Domain (`:core`) | `engine/planner/LegFinder`, `RoadArea`, `RouteStyle` | Tinggi dibaca sekali saat jalan dimuat. Data yang rusak atau tidak ada tidak menghentikan pencarian |
| Domain (`:core`) | `engine/planner/RoutePlanner` | Data tanjakan yang baru diunduh dipakai mulai potongan berikutnya |
| Domain (`:core`) | `engine/elevation/ElevationPack`, `TerrainClimb` | Pembacaan tinggi lebih cepat. Hitungan tanjakannya dipakai bersama |
| Presentation (`:feature-routes`) | `RoutePlannerViewModel` | Memberi tahu mesin saat data tanjakan berubah |
| Skrip | `scripts/maps/route-climbs` (baru), `RouteSamplesTest` | Membandingkan rute tanpa dan dengan data tanjakan |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
| Resource | Diakuisisi | Dilepas | Diverifikasi dengan |
|---|---|---|---|
| File data tanjakan | Jalan dimuat di Buat rute | Begitu tingginya terbaca, juga kalau gagal (`finally` yang sudah ada) | Unit test data rusak, uji emulator |

Tinggi disimpan bersama jalan yang dimuat, 4 byte per titik, dan dilepas bersamanya.

## 5. Hasil terhadap sasaran
Diukur dengan 29.810 rute di 38 provinsi, tanpa dan dengan data tanjakan. Angkanya disetel dengan sebagian set 1 dan sebagian set rute jauh. Set 2 dan daerah sepi hanya dipakai untuk memeriksa.

| | Set 1 | Set 2 | Daerah sepi | Rute jauh |
|---|---|---|---|---|
| Rute | 11.850 | 11.850 | 5.540 | 570 |
| Garisnya berubah | 6,2% | 5,7% | 2,7% | 19,0% |
| Total tanjakan | −2,9% | −2,7% | −0,9% | −4,4% |
| Total jarak | −0,1% | −0,1% | 0% | −0,2% |
| Tanjakan bertambah | 22 rute | 18 rute | 7 rute | 1 rute |
| Lewat batas 20% + 100 m | 0 | 0 | 0 | 0 |
| Tanpa data: garis sama dengan T41.1 | semua | semua | semua | semua |

- Kebanyakan rute tidak berubah karena tidak ada jalan lain yang lebih landai di dalam batas. Rute yang tanjakannya lebih dari 50 m berubah 15–16% di set 1 dan 2, dan 25% di rute jauh.
- Dari rute yang berubah, nilai tengahnya hemat 5–8 m tanjakan. Yang terbesar 702 → 430 m di Bali, dengan jarak 33,8 → 29,5 km.
- Jenis jalannya praktis sama. Yang berubah hanya jalan nasional: 9,5% → 9,8% dari jarak di set 2, dan 16,2% → 17,0% di rute jauh. Jalan besar biasanya lebih landai.
- Tanjakan yang bertambah hampir semuanya beberapa meter ([BUGS](BUGS.md) nomor 2).

**Waktu di emulator Android 17** (baca peta dan cari rute, nilai tengah, tanpa → dengan data tanjakan):

| Tempat | 5 km | 10 km |
|---|---|---|
| Desa di Gunungkidul | 31 → 47 ms | 50 → 75 ms |
| Yogyakarta | 99 → 135 ms | 167 → 232 ms |
| Bandung | 123 → 164 ms | 199 → 267 ms |
| Jakarta | 147 → 190 ms | 263 → 376 ms |

Pencarian 1,3–1,5 kali lebih lama. Kalau jalannya sudah dimuat, 5 km jadi 1,4–1,8 kali lebih lama, tapi tetap 7–24 ms. Memorinya muat di 40 MB, sama seperti sebelumnya.

## 6. Hasil testing
- Unit test baru: 11, semuanya di `HillTest`. Isinya antara lain bukit yang dihindari, bukit rendah yang tidak, batas jarak, tanpa data, data tidak lengkap, data rusak, rute terpendek tetap lewat bukit, pohon di pinggir jalan, dan data yang diunduh belakangan. Tes pohon dan tes data yang diunduh belakangan sudah dilihat gagal tanpa perbaikannya.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL.
- Ukuran APK release arm64: 17,0 MB, batasnya 20 MB.
- Emulator Android 17, **build release**, peta dan data tanjakan DI Yogyakarta diunduh dari aplikasi:

| Yang diuji | Hasil |
|---|---|
| Rute Kulon Progo tanpa data tanjakan | 7,08 km, tanjakan tidak diketahui, ada tombol unduh |
| Data tanjakan diunduh dari panel, lalu kembali | Garis tetap 7,08 km, tanjakannya terisi 455 m |
| Titik ke-3 ditambah, lalu diurungkan | 15,73 km dan 520 m, lalu kembali 7,08 km dan 455 m |
| Rute yang sama dibuat dari awal, sudah ada data | 8,49 km dan 250 m, sama dengan hitungan di Mac. Muncul 2,2 detik setelah titik kedua, termasuk jeda alat uji |
| Rute yang disimpan sebelum ada data dibuka lagi | Tetap 7,08 km dengan garis yang sama |
| Titik digeser lalu diurungkan, Balik ke awal | 7,73 km lalu kembali 8,49 km; 16,98 km lalu kembali 8,49 km |
| Rute kota Yogyakarta | 4,20 km, sama dengan dan tanpa data |
| Wifi dan data seluler mati | 8,49 km dan 250 m, sama |
| Data tanjakan dihapus | Kembali 7,08 km, tombol unduh muncul lagi |

- Tidak ada crash, ANR, atau koordinat di log.
- Belum dicoba: tombol "Balik arah rute".

![Rute yang sama di Kulon Progo: kiri tanpa hitungan tanjakan, kanan dengan hitungan tanjakan](hasil.png)

- Belum diuji: HP fisik.

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru. Data tanjakan dibaca oleh kode yang sudah ada, dengan batas ukuran yang sama. Koordinat tidak dicatat di log.

## 8. Penyimpangan
Angka 10 m di rencana menjadi 20 m (D-327). Rencana mengizinkannya berubah dari hasil pengukuran.

## 9. Risiko & bug yang diketahui
- Data tanjakan berasal dari satelit dengan jarak antartitik sekitar 60 m. Jembatan dan terowongan mengikuti bentuk tanah di bawah atau di atasnya.
- Pengguna yang belum mengunduh data tanjakan tidak merasakan perubahan ini.
- Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Unduh peta dan data tanjakan DI Yogyakarta. Buka Buat rute, lalu ketuk dua titik di Kulon Progo: dekat `-7.74324, 110.19630`, lalu `-7.75437, 110.17243`. Rutenya harus sekitar 8,5 km dengan tanjakan sekitar 250 m. Tanpa data tanjakan sekitar 7,1 km, dan jalan itu nanjaknya sekitar 450 m.
