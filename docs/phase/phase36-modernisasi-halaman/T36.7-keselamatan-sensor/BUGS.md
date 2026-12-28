---
Phase: phase36-modernisasi-halaman
Status: done
Depends on: T36.7-keselamatan-sensor
Related: -
---

# Bug T36.7

| ID | Tanggal | Status | Gejala | Sebab | Perbaikan |
|---|---|---|---|---|---|
| B1 | 2026-12-28 | fixed | Celah kosong setinggi menu bawah di antara halaman dan keyboard | `imePadding()` menghitung tinggi menu bawah yang sudah dipotong `Scaffold` | `consumeWindowInsets(innerPadding)` di `RideCompApp`; berlaku untuk semua halaman yang memakai `imePadding()` |
