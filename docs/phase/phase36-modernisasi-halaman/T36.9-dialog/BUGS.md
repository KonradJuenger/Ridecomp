---
Phase: phase36-modernisasi-halaman
Status: done
Depends on: T36.8-pemeriksaan-akhir
Related: -
---

# Bug T36.9

| ID | Tanggal | Status | Gejala | Sebab | Perbaikan |
|---|---|---|---|---|---|
| B1 | 2026-12-28 | fixed | App tertutup saat tujuan latihan dipilih pertama kali. Terjadi di RMX3830; kode sejak T16.3, jadi versi rilis juga kena | Beranda dan Latihan sama-sama membuat rencana harian. `DailyPlanRepositoryImpl.save` mengecek dulu baru menambah, jadi yang kedua melanggar indeks unik | Satu perintah `INSERT OR REPLACE`. Pola yang sama di `TrainingGoalRepositoryImpl` ikut dibetulkan. Test: `TrainingPlanStorageTest` |
