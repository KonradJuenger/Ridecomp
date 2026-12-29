---
Phase: phase41-mesin-rute
Status: in-progress
Depends on: T41.7
Related: T41.2, D-328
---

# Feature Report — T41.9: Jalan yang lebih pendek selalu disebut

**Tanggal:** 2026-12-29
**Branch:** `feature/T41.9-jalan-lebih-pendek`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Kartu "memutar" di Buat rute kadang berkata "Di peta tidak ada jalan yang lebih lurus", padahal ada. Sekarang jalan yang menghemat 200 m atau lebih selalu disebut dan bisa dipilih. Kalau tidak ada, kalimatnya jadi "Di peta tidak ada jalan yang jauh lebih lurus", karena jalan yang hanya sedikit lebih pendek memang tidak ditawarkan.

Rute otomatisnya tidak berubah.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/planner/LegNote`, `PlannerConfig` | Jalan lain layak disebut kalau hemat 200 m, atau sepertiga dari kelebihan jarak seperti sebelumnya (minimal 50 m) |
| Presentation (`:feature-routes`) | `strings.xml` (dua bahasa) | "jauh lebih lurus" di kartu dan di panel pilihan |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru.

## 5. Hasil
Diukur di 11.850 rute sampel (set 2) dengan data tanjakan. 1.909 di antaranya memutar.

| Isi kartu | Sebelum | Sesudah |
|---|---|---|
| Jalan yang lebih lurus satu arah | 566 | 873 |
| Ada jalan yang lebih pendek, tapi kurang nyaman | 14 | 155 |
| Tidak ada jalan yang (jauh) lebih lurus | 1.329 | 881 |
| **Berkata tidak ada, padahal ada yang hemat 200 m atau lebih** | **448** | **0** |

- 340 dari 881 kartu terakhir masih punya jalan yang 50–199 m lebih pendek. Itu sebabnya kalimatnya ditambah kata "jauh".
- Rute yang tidak memutar juga bisa diubah lewat ketukan di garis. Di sana jalan pendek ditawarkan di 2.722 rute, sebelumnya 1.796.

## 6. Hasil testing
- Unit test baru: 1. Hemat 250 m disebut dan ditawarkan, hemat 150 m tidak. Tesnya gagal di kode lama.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL.
- Emulator Android 17, build release, DI Yogyakarta:

| Yang diuji | Hasil |
|---|---|
| Rute Kulon Progo dari T41.2 (8,49 km) | "Ada jalan yang lebih pendek, tapi kurang nyaman." |
| Ubah, lalu "Lewat jalan lurus" | 7,08 km, 455 m tanjakan |
| Urungkan | Kembali 8,49 km, 250 m |
| Rute kota yang jalan lainnya hanya 148 m lebih pendek | "Di peta tidak ada jalan yang jauh lebih lurus." Pilihannya tidak aktif |
| Layar 320 dp dengan huruf 200% | Kalimat baru di kartu dan panel terbaca penuh |

- Tidak ada crash. Belum diuji di HP fisik.

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru.

## 8. Penyimpangan
Tidak ada.

## 9. Risiko & bug yang diketahui
Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Dengan peta dan data tanjakan DI Yogyakarta, buat rute dari dekat `-7.74324, 110.19630` ke `-7.75437, 110.17243`. Kartunya harus berkata ada jalan yang lebih pendek. Tekan Ubah, pilih "Lewat jalan lurus", dan rutenya jadi sekitar 7,1 km.
