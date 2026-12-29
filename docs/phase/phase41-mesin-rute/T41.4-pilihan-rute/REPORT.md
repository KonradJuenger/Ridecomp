---
Phase: phase41-mesin-rute
Status: done
Depends on: T41.3
Related: T41.1, T41.2, T41.7, D-329, D-330
---

# Feature Report — T41.4: Pilihan rute

**Tanggal:** 2026-12-29
**Branch:** `feature/T41.4-pilihan-rute`
**Status:** Diterima pemilik 2026-12-30

## 1. Ringkasan
Di Buat rute sekarang ada tab "Pilih rute" kalau ada jalan lain yang cukup berbeda. Paling banyak tiga: Seimbang, lalu dua yang paling beda dari Terpendek, Landai, Jalan besar, dan Jalan kecil. Rute lain tampil abu-abu di peta dengan label nama. Memilih bisa dari tab atau dari label.

Pilihannya tersimpan bersama rute, ikut backup, dan bisa diurungkan. Rute lama tidak berubah.

![Hasil](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `planner/RouteStyle` | Tiga gaya baru: Landai, Jalan besar, Jalan kecil (D-330) |
| Domain (`:core`) | `planner/RouteChoices` (baru) | Memutuskan rute mana yang layak ditawarkan dan di mana labelnya |
| Domain (`:core`) | `planner/RoutePlanner`, `RoutePlan`, `LegFinder` | Rute punya satu gaya. Rute lain dicari setelah rute utama, tanjakan, dan alasan memutar selesai |
| Data (`:data`) | `RoutePlanJson` | Kunci `s` di `plan_json`, tanpa mengubah skema DB. Rute tanpa `s` dianggap Terpendek |
| Presentation (`:ui-common`) | `RadioTabs` (baru) | Tab dengan bulatan. Bersusun ke bawah kalau tidak muat sebaris |
| Presentation (`:ui-common`) | `PlannerPins`, `RoutePlannerMap`, `MapColors.otherRoute` | Garis abu-abu dan label yang bisa diketuk |
| Presentation (`:feature-routes`) | `RoutePlannerViewModel`, `RoutePlannerSummary`, `RoutePlannerScreen` | Baris pilihan dan pilihan dari peta |
| Skrip | `scripts/maps/route-choices` (baru), `RouteSamplesTest` | Merangkum pilihan di rute sampel |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru. Pencarian rute lain berjalan di pencarian yang sudah ada, satu per satu, dan berhenti saat halaman ditutup. Kalau titiknya diubah, pencarian yang sedang berjalan diselesaikan dulu, lalu rute baru didahulukan.

## 5. Hasil
Bobotnya disetel di 1.310 rute pendek dan 517 rute jauh, lalu diperiksa di set kedua yang tidak dipakai untuk menyetel:

| | Tidak ada pilihan lain | Dua pilihan | Tiga pilihan |
|---|---|---|---|
| Rute pendek, set kedua (11.850) | 41% | 42% | 17% |
| Rute jauh (570) | 15% | 35% | 50% |

Dibanding Seimbang, nilai tengah dari rute yang ditawarkan:

| Pilihan | Muncul (pendek / jauh) | Jarak (pendek / jauh) | Tanjakan (pendek / jauh) |
|---|---|---|---|
| Terpendek | 15,5% / 21,8% | −7,4% / −6,3% | 0 m / 0 m |
| Landai | 1,8% / 14,4% | +6,0% / +3,4% | −15 m / −22 m |
| Jalan besar | 20,6% / 34,9% | +8,1% / +4,6% | 0 m / 0 m |
| Jalan kecil | 38,4% / 63,3% | +3,7% / +6,1% | 0 m / +2 m |

**Waktu:** rencananya memperkirakan 4–5 kali satu rute. Kenyataannya mencari semua pilihan hanya menambah 0,5–0,8 kali waktu rute utama, karena jalannya sudah dimuat. Di emulator, rute 17 km tampil sekitar 2,3 detik setelah ketukan dan tabnya sekitar 0,3 detik kemudian (dihitung dari tangkapan layar, ketelitian ±0,4 detik).

## 6. Hasil testing
- Unit test baru: 27. 20 untuk aturan pilihan, 6 untuk layar, 1 untuk penyimpanan. Aturannya sengaja dirusak satu per satu untuk memastikan tesnya gagal.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL. APK arm64 16.966.960 byte.
- Code review: tidak ada crash atau putaran tanpa akhir. Dua temuan diperbaiki ([BUGS](BUGS.md) nomor 7 dan 8).
- Emulator Android 17, build release, DI Yogyakarta:

| Yang diuji | Hasil |
|---|---|
| Pilih dari tab dan dari label di peta | Garis, angka, dan grafik ikut berubah. Tidak ada titik yang bertambah |
| Ketuk garis abu-abu | Titik ketiga ditambahkan. Urungkan mengembalikan dua titik dan tab yang sama |
| Geser titik setelah memilih Jalan kecil | Pilihannya tetap Jalan kecil, jarak semua tab dihitung ulang |
| Simpan dengan Terpendek, lalu Ubah rute | Terpendek tetap terpilih dengan jarak yang sama. Pertanyaan "Buang perubahan?" hanya muncul setelah pilihannya diganti |
| Aplikasi dimatikan sistem | Titik dan pilihannya kembali |
| Mode 3D dan panel kecil | Label tetap bisa diketuk |
| Kelima pilihan | Semuanya pernah muncul. Jalan besar di Sleman lewat Ring Road |
| "Balik ke awal" di rute 17 km, lalu "Hapus semua" | Tab ikut berubah, lalu hilang |
| 360 dp, 320 dp, huruf 1,0, 1,3, dan 2,0, layar mendatar | Tidak ada teks tab yang terpotong. Tab bersusun kalau tidak muat, panel bisa digulir sampai Simpan |
| Tema terang, bahasa Inggris | Terbaca |
| Daerah tanpa peta (APK final) | Garis lurus, tanpa tab. Setelah peta diunduh, tabnya muncul |
| Log | Tidak ada crash atau ANR |

- Setelah dua perbaikan dari code review, yang diulang di emulator hanya memilih dari tab, urungkan, dan daerah tanpa peta.
- Belum diuji di HP fisik.

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru. Nilai `s` yang tidak dikenal di backup membuat rute tidak bisa diubah, tapi tetap bisa dipakai, sama seperti data rusak lainnya.

## 8. Penyimpangan
- Di atas 20 titik, Seimbang dan pilihan yang sedang dipakai tetap tampil. Rencananya tidak ada pilihan sama sekali, tapi pengguna jadi tidak bisa kembali ke Seimbang.
- Kalau hanya sebagian rute berupa garis lurus karena petanya belum ada, pilihan tetap ditawarkan untuk bagian yang ada petanya. Kalau semuanya garis lurus, tidak ada pilihan.

## 9. Risiko & bug yang diketahui
- Label bisa tertutup tombol atau pesan di atas peta. Geser petanya, atau pilih dari tab.
- Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Dengan peta DI Yogyakarta, buat rute dari dekat `-7.79269, 110.38743` ke `-7.77727, 110.37231`. Harus ada tiga tab: Seimbang, Terpendek, dan Jalan kecil. Ketuk "Terpendek" di tab, lalu "Seimbang" di peta.
