---
Phase: phase33-tampilan-pembaruan-widget-notifikasi
Status: done
Depends on: -
Related: D-291, T17.1, T33.5
---

# Laporan — T33.1: Percobaan notifikasi

**Tanggal:** 2026-12-27
**Branch:** `feature/T33.1-percobaan-notifikasi`
**Status:** Menunggu review pemilik

## Ringkasan
Rancangan notifikasi gabungan (D-291) bisa dibuat. Dicoba dengan aplikasi kecil terpisah di emulator, memakai foreground service dan `androidx.core` versi yang sama dengan RideComp. Kode RideComp belum berubah.

## Hasil
| Android | Yang dicoba | Hasil |
|---|---|---|
| 8 (API 26) | Tiga angka, kuning, merah, delapan pergantian keadaan | Berhasil setelah satu perbaikan (lihat bawah). [Gambar](gambar/android8.png) |
| 11 (API 30) | Sama, tema terang dan gelap | Berhasil. Huruf 1,3 kali dicek di tema gelap, keadaan rute: tidak terpotong. [Gambar](gambar/android11-gelap.png) |
| 17 (API 37) | Live Update | Dipromosikan. Chip jarak tampil di status bar, bar rute oranye, kuning saat dijeda. [Gambar](gambar/android17-live.png) |
| 17 (API 37) | Tata letak khusus | Kuning dan merah tampil. Saat merekam hanya bentuk ringkas yang terlihat, karena notifikasinya terlipat. |

## Temuan untuk T33.5
1. **Android 8 bisa menahan tampilan lama.** Notifikasi insiden tanpa tata letak khusus tetap menampilkan angka ride di latar merah; pertanyaan "Kamu baik-baik saja?" tidak muncul. Penyebab yang paling mungkin: sistem memakai ulang tampilan sebelumnya. Setelah insiden punya tata letak sendiri dan tiap keadaan mengisi semua bagiannya, delapan pergantian benar. Aplikasi yang sekarang beredar tidak memakai tata letak khusus.
2. **Keadaan dijeda butuh berkas tata letak sendiri** dengan teks hitam. Warna teks yang diganti lewat kode bisa terbawa ke keadaan berikutnya.
3. **Live Update tidak memakai latar penuh.** Di Android 16 ke atas, dijeda ditandai bar kuning dan teks "Dijeda". Warna chip mengikuti sistem.
4. **Insiden di Android 16 ke atas perlu dipilih:** merah penuh tanpa chip, atau Live Update berlatar biasa. Usulan: merah penuh, karena keadaan darurat harus paling mudah terlihat. Perpindahan dari Live Update ke merah belum dicoba.

## Yang belum diuji
- Android 12 sampai 16. Image-nya tidak diunduh. Android 17 dipakai sebagai gambaran.
- Tampilan merek HP (Samsung, Xiaomi, Oppo, dan lainnya).
- Layar kunci: emulator tidak memakai kunci layar.
- Pembaruan tiap detik selama ride. Diuji di T33.5.

## Alat sementara
Image Android 8 dan 11 (6,3 GB) serta AVD `tmp_api26` dan `tmp_api30` masih terpasang untuk T33.5 sampai T33.7. **Wajib dihapus di akhir Fase 33.** Semua emulator sudah dimatikan.

## Keamanan
Tidak ada perubahan pada aplikasi, izin, atau dependency.
