# Keputusan — Fase 32: Perbaikan arah jalan satu arah

Indeks: [../DECISIONS.md](../DECISIONS.md)

| ID | Tanggal | Task | Keputusan | Alternatif | Alasan | Oleh |
|---|---|---|---|---|---|---|
| D-288 | 2026-12-27 | T32.1 | Ruas satu arah yang terbalik di paket peta dibetulkan dengan daftar koreksi dari data OSM, dikirim di dalam APK. | Menebak dari bentuk jalan; membangun ulang paket peta; boleh melawan arah dengan penalti | Menebak hanya membetulkan 12% ruas (T32.1). Pemilik memilih cara yang paling akurat. Pengguna tidak perlu mengunduh ulang peta. | pemilik |
| D-315 | 2026-12-28 | T32.5 | Jalan yang terpotong batas petak disambung sampai 10 m, hanya antar ujung di dua petak berbeda yang tingkat dan arahnya cocok. Jarak sambung umum tetap 3 m dan 1,2 m. | Melonggarkan jarak sambung untuk semua ujung jalan | Dicoba 5,5 m di 38 provinsi: rute yang menembus jalan yang tidak tersambung naik 142 → 515. | agent |
| D-316 | 2026-12-28 | T32.6 | Jalan pendek yang hilang dari paket peta dilengkapi dengan daftar dari data OSM di dalam APK. Karena daftar itu ada, jarak sambung ujung jalan turun dari 3 m (D-315) ke 1,5 m. | Melonggarkan jarak sambung; membangun ulang paket peta | Daftarnya hanya 340 KB dan pengguna tidak perlu mengunduh ulang peta. Jarak 1,5 m memotong rute yang terlalu pendek dari 119 ke 70 tanpa menambah rute memutar. | pemilik (daftar), agent (jarak) |
| D-317 | 2026-12-28 | T32.6 | Kalau tidak ada jalan, atau rutenya lebih dari dua kali (jarak lurus + 1 km), jalan dicari sekali lagi sampai 3 km ke samping. | Selalu membaca 3 km; membiarkan garis lurus | Hanya sekitar 2% rute yang butuh pencarian kedua, jadi rute lain tidak ikut lambat. | agent |
| D-318 | 2026-12-28 | T32.7 | Bundaran tanpa tanda satu arah di OSM (`junction=roundabout` dan `circular`) dianggap satu arah, sesuai urutan titiknya. Koreksinya masuk `oneway-fixes.bin` yang sudah ada. | Berkas ketiga; mengenali bundaran dari bentuknya di aplikasi | Aturan OSM: `roundabout` tersirat satu arah. `circular` (40 jalan) diperlakukan sama seperti di pemeriksa rute. Satu berkas berarti satu pembaca dan satu skrip. | pemilik (daftar), agent (berkas, `circular`) |
