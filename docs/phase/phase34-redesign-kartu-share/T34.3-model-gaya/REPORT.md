---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.2
Related: T34.7, T34.8, D-299
---

# Laporan — T34.3: Model gaya, riwayat langkah, dan Gayaku

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.3-model-gaya`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
Semua yang bisa diatur pengguna sekarang punya model di `:core`. Belum ada perubahan tampilan.

## Perubahan
| Bagian | Isi |
|---|---|
| `ShareDesign` | 36 desain, kebutuhan datanya, elemen yang bisa digeser dan disembunyikan. Logo ada di semua desain, bisa digeser, tidak bisa disembunyikan. |
| `ShareColors` | Pengguna memilih warna latar dan garis. Warna teks, label, dan bidang dihitung supaya terbaca. |
| `ElementPlacement` | Geser, besar, miring, sembunyi. Elemen selalu tetap di dalam kartu. |
| `EditHistory` | Urungkan dan Ulangi, 50 langkah, satu gerakan jari satu langkah. |
| `ShareStyleRepository` | Gayaku, paling banyak 20, di tabel `settings` tanpa migrasi. Foto dan judul tidak ikut disimpan. |

## Test
12 test baru di `ShareStyleTest` dan `ShareStyleRepositoryImplTest`. Kontras teks diuji di 5.832 warna latar: angka minimal 4,0 banding 1, label 3,0 banding 1 (kasus 6). Elemen di tepi (kasus 7), langkah Ulangi terhapus (kasus 8), Gayaku rusak (kasus 10).

Test model ditulis sebelum kodenya. Test penyimpanan Gayaku ditulis bersamaan dengan kodenya.

`./gradlew ktlintCheck detekt test koverVerify`: BUILD SUCCESSFUL.

## Keamanan
JSON dari database dianggap tidak tepercaya: angka dibatasi rentangnya, desain yang tidak dikenal dilewati, dan kalau setelan privasi rusak, ujung rute disembunyikan.
