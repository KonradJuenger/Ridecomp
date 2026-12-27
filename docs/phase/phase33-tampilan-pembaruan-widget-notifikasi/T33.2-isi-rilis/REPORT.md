---
Phase: phase33-tampilan-pembaruan-widget-notifikasi
Status: done
Depends on: -
Related: D-103, D-289
---

# Laporan — T33.2: Isi rilis

**Tanggal:** 2026-12-27
**Branch:** `feature/T33.2-isi-rilis`
**Status:** Diterima pemilik 2026-12-27

## Ringkasan
App sekarang ikut menyimpan teks rilis saat mengecek pembaruan, dan bisa memecahnya menjadi daftar perubahan sesuai bahasa app. Belum ada tampilan yang berubah; daftar ini dipakai di T33.3.

## Perubahan
| Lapisan | File | Keterangan |
|---|---|---|
| Domain | `ReleaseNotes.kt` | Memecah teks rilis menjadi judul dan penjelasan. |
| Domain | `AppUpdates.kt` | `AppRelease.notes`, batas 16.000 huruf. |
| Data | `UpdateRepositoryImpl.kt` | Satu baris setelan baru, `update.latest_notes`. Skema database tidak berubah. |
| Platform | `GitHubReleaseSource.kt` | Membaca `body` dari balasan yang sudah diminta sebelumnya. |
| Alat | `scripts/check-release-notes.py`, `docs/templates/RELEASE_NOTES.md` | Format catatan rilis dan pemeriksanya. |

Dependency, izin, dan permintaan jaringan baru: tidak ada.

## Tes
- 9 tes baru, ditulis sebelum kodenya: 7 di `ReleaseNotesTest`, 2 di `UpdateRepositoryImplTest`.
- Kasus rencana nomor 2 (kosong, format lama, rusak) dan 3 (link, HTML, teks panjang): bagian pembacanya teruji. Tampilannya diuji di T33.3.
- Pemeriksa format: template lulus; catatan 0.9.3, 0.13.0, dan 0.13.1 ditolak sesuai harapan karena dibuat sebelum format ini.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Belum diuji di perangkat. Pembacaan `body` dari GitHub sungguhan dicek di T33.3 saat tampilannya ada.

## Keamanan
Teks rilis adalah input luar. Jumlah poin (20 per bagian), panjang judul (80), dan penjelasan (300) dibatasi. Tanda markdown, alamat link, dan karakter kontrol dibuang. HTML tidak diterjemahkan, hanya tampil sebagai teks.

## Yang perlu diketahui
Pengguna 0.13.1 masih melihat kartu lama saat memperbarui ke versi berikutnya. Kartu baru pertama kali terlihat pada pembaruan sesudahnya.
