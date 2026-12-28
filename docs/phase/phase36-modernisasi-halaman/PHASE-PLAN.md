# Rencana Fase 36 — Modernisasi halaman

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 36 — Modernisasi halaman

**Hasil/tujuan:** Halaman yang dinilai kurang modern di [audit](../phase35-redesign-segmen/AUDIT-TAMPILAN.md) didesain ulang.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai (0/9). Fase diminta pemilik 2026-12-28. Mockup 1–13 disetujui pemilik 2026-12-28. Dikerjakan setelah Fase 35.

## Mockup sebelum dan sesudah
Semua halaman sekaligus: buka [index.html](mockup/index.html) di browser. "Sebelum" adalah potret layar asli. Angka contoh bukan data pemilik.

| No | Halaman | Gambar | Task |
|---|---|---|---|
| 1 | Beranda | [01-beranda.png](mockup/01-beranda.png) | T36.1 |
| 2 | Latihan (belum ada tujuan) | [02-latihan.png](mockup/02-latihan.png) | T36.2 |
| 3 | Profil aktivitas | [03-profil-aktivitas.png](mockup/03-profil-aktivitas.png) | T36.3 |
| 4 | Ubah profil | [04-ubah-profil.png](mockup/04-ubah-profil.png) | T36.3 |
| 5 | HP saya mematikan app | [05-hp-mematikan-app.png](mockup/05-hp-mematikan-app.png) | T36.4 |
| 6 | Upload ke Strava (bantuan) | [06-upload-strava.png](mockup/06-upload-strava.png) | T36.4 |
| 7 | Ride, layar & baterai | [07-ride-layar-baterai.png](mockup/07-ride-layar-baterai.png) | T36.3 |
| 8 | Ringkasan ride | [08-ringkasan-ride.png](mockup/08-ringkasan-ride.png) | T36.6 |
| 9 | Rekor | [09-rekor.png](mockup/09-rekor.png) | T36.6 |
| 10 | Detail rute | [10-detail-rute.png](mockup/10-detail-rute.png) | T36.5 |
| 11 | Keselamatan | [11-keselamatan.png](mockup/11-keselamatan.png) | T36.7 |
| 12 | Sensor | [12-sensor.png](mockup/12-sensor.png) | T36.7 |
| 13 | Rencana latihan | [13-rencana-latihan.png](mockup/13-rencana-latihan.png) | T36.2 |
| 14 | Dialog seluruh aplikasi | [14-dialog.png](mockup/14-dialog.png) · [dialog.html](mockup/dialog.html), **pemilik memilih A (lembar bawah), 2026-12-28** | T36.9 |

## Task
| Task | Isi |
|---|---|
| T36.1 | Beranda |
| T36.2 | Latihan dan Rencana latihan |
| T36.3 | Profil aktivitas, Ubah profil, dan Ride, layar & baterai |
| T36.4 | Bantuan: HP mematikan app dan Upload ke Strava |
| T36.5 | Detail rute |
| T36.6 | Ringkasan ride dan Rekor |
| T36.7 | Keselamatan dan Sensor |
| T36.8 | Periksa halaman yang belum dinilai audit, seragamkan tulisan tombol, uji menyeluruh |
| T36.9 | Satu gaya dialog untuk seluruh aplikasi: konfirmasi, pilih jam, pilih tanggal, pilihan, menu. Diminta pemilik 2026-12-28, dikerjakan sebelum T36.3 |

## Perubahan perilaku yang ikut
- Beranda: pemberitahuan tampil satu per waktu. Berikutnya muncul setelah yang pertama ditutup atau selesai. Pemulihan ride tetap paling utama.
- Profil dan pengaturan ride: pilihan dibuka lewat lembar dari bawah. Mengubah nilai butuh satu ketukan tambahan.
- Detail rute dan Profil aktivitas: aksi yang jarang dipakai pindah ke tombol titik tiga (dibuat di T35.2).
- HP saya mematikan app: tombol baru membuka halaman info aplikasi Android. Tanpa izin baru.

## Batas
Tanpa dependency baru, tanpa perubahan database, tanpa izin baru. Semua pengaturan lama tetap ada.
