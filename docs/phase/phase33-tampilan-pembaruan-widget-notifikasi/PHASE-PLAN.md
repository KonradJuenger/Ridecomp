# Rencana Fase 33 — Tampilan pembaruan, widget, dan notifikasi

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 33 — Tampilan pembaruan, widget, dan notifikasi

**Hasil/tujuan:** Kartu pembaruan menjelaskan isi versi baru. Widget dan notifikasi terbaca sekilas di setiap keadaan, di Android 8 sampai yang terbaru.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai (0/7). Mockup dan rencana disetujui pemilik 2026-12-27.

**Terkait:** [T10.9 cek pembaruan](../../reports/decisions/phase10-beta-release.md) (D-103), [T9.2 widget](../phase09-trainer-widget/T9.2-home-widget/REPORT.md), [Fase 17 notifikasi](../phase17-live-update-notification/PHASE-PLAN.md) (D-172 sampai D-176).

## Mockup
Canvas: https://claude.ai/artifact/G7xBw4YpHL3UG6emA8L3GQ (privat, milik pemilik). Salinan yang dipakai:

| Bagian | Pilihan | Gambar |
|---|---|---|
| Kartu pembaruan | B4, halaman Setelan dengan daftar lengkap | [pembaruan.png](mockup/pembaruan.png) |
| Widget | Campuran, 12 keadaan, tiga ukuran | [widget.png](mockup/widget.png) |
| Notifikasi | Gabungan (D-291) | [notifikasi.png](mockup/notifikasi.png) |

## Keadaan sekarang
- App hanya menyimpan nomor versi dan link rilis. Isi rilis ada di balasan GitHub yang sama, jadi tidak perlu permintaan jaringan tambahan.
- Widget punya satu tata letak teks. Tidak ada gambar pratinjau untuk Android 8 sampai 11.
- Bar notifikasi penuh setiap satu jam lalu mulai lagi. Artinya tidak jelas bagi pengguna.

## 1. Kartu pembaruan
- Beranda: dua perubahan teratas dalam satu kalimat, lalu "N perubahan lain". Ketuk kalimatnya untuk membuka Setelan → Pembaruan aplikasi. Kalau tidak muat dua baris, jumlah perubahan yang disebut berkurang.
- Setelan: semua perubahan dengan penjelasannya, bisa digulir, tombol Unduh menempel di bawah.
- Tombol Unduh tetap membuka halaman rilis di browser (D-103).
- Hanya isi rilis terbaru yang ditampilkan, juga untuk pengguna yang melewati beberapa versi.
- Bahasa mengikuti app: `Yang baru` dan `Perbaikan`, atau `What's new` dan `Fixes`.

**Format catatan rilis mulai versi berikutnya:** tiap poin `- **Judul pendek.** Penjelasan.`, judul paling banyak 40 huruf (dua yang pertama 24), yang terpenting di atas. Pemeriksa di `scripts/` menolak catatan rilis yang tidak sesuai.

Isi rilis adalah input luar (SEC-IN): jumlah poin dan panjang teks dibatasi, ditampilkan sebagai teks biasa, link di dalamnya tidak bisa diketuk.

## 2. Widget
Satu fungsi murni di `:core` menentukan keadaan. Lapisan Android hanya menggambar.

| # | Keadaan | Bentuk | Ketuk tombol |
|---|---|---|---|
| 1 | Latihan belum mulai | Cincin dan titik hari | Mulai ride |
| 2 | Latihan sebagian jalan | Sisa menit besar | Mulai ride |
| 3 | Target tercapai | Kartu hijau gelap, centang | Buka app |
| 4 | Hari istirahat | Bulan biru, tombol kecil | Mulai ride |
| 5 | Belum ada rencana | Garis ride terakhir | Mulai ride |
| 6 | Rencana selesai | Piala | Buka Latihan |
| 7 | Merekam, ikut rute | Garis rute terisi | Buka ride |
| 8 | Merekam, tanpa rute | Kotak angka | Buka ride |
| 9 | Dijeda | Kartu kuning | Buka ride |
| 10 | Jeda otomatis | Cincin kuning | Buka ride |
| 11 | Selesai, belum disimpan | Ringkasan dan Simpan | Buka ride |
| 12 | Data belum terbaca | Satu tombol besar | Mulai ride |

- Tiga ukuran: lebar, pipih (tinggi 110 dp), dan 2×2.
- Jarak diperbarui paling sering sekali semenit (BAT-03). Pergantian keadaan, misalnya dijeda, langsung digambar.
- Waktu berjalan memakai `Chronometer`, digerakkan oleh sistem tanpa update dari app.
- Tidak ada kecepatan sesaat, karena akan basi.
- Garis rute digambar jadi gambar kecil berukuran tetap, tanpa peta dan tanpa nama tempat. Bisa dimatikan di Setelan, bawaan menyala. Kalau mati, keadaan 5 dan 7 memakai cincin.
- Tombol selalu membuka app. Tidak ada jeda atau simpan langsung dari widget.

## 3. Notifikasi saat ride
| Android | Tampilan |
|---|---|
| 16 ke atas | Format bawaan (`ProgressStyle`), Live Update, jarak di status bar |
| 12 sampai 15 | Tiga angka besar, kuning saat dijeda, merah saat insiden |
| 10 dan 11 | Sama, mengikuti tema terang atau gelap HP |
| 8 dan 9 | Sama, panel putih |

- Bar hanya muncul saat mengikuti rute dan menunjukkan progres rute. Bar per jam dihapus.
- Tetap berlaku: tanpa suara, paling cepat sekali per detik, hanya saat isi berubah (BAT-06). Tombol jeda, lanjut, dan insiden tidak berubah.
- Warna penuh memakai `setColorized`. Kalau merek HP tidak mendukung, latar kembali ke bawaan dan teks harus tetap terbaca.

## Daftar task
- [x] T33.1 Percobaan notifikasi: warna penuh dan tata letak khusus di Android 8 dan 11, Live Update di 17. Android 12 sampai 16 belum diuji. Hasilnya menentukan T33.5.
- [x] T33.2 Isi rilis: pembaca catatan rilis, penyimpanan, dan pemeriksa format.
- [x] T33.3 Kartu pembaruan di Beranda dan halaman Setelan.
- [x] T33.4 Data widget: penentu 12 keadaan, menit latihan hari ini, hari yang sudah gowes, garis rute.
- [x] T33.5 Notifikasi gabungan untuk semua versi Android.
- [x] T33.6 Tampilan widget tiga ukuran, gambar pratinjau, dan pilihan garis rute di Setelan.
- [ ] T33.7 Uji menyeluruh dengan build release, laporan, dan panduan pengguna.

## Kasus yang harus benar
| # | Kasus | Yang terjadi |
|---|---|---|
| 1 | Rilis berisi 1, 2, 3, dan 20 poin | Kalimat benar, tinggi kartu tidak bertambah. |
| 2 | Catatan rilis kosong, format lama, atau rusak | Kartu menampilkan versi dan tombol saja. |
| 3 | Catatan berisi link, HTML, atau teks sangat panjang | Tampil sebagai teks biasa, dipotong sesuai batas. |
| 4 | "Nanti" ditekan | Kartu hilang sampai ada versi berikutnya. |
| 5 | Pindah hari saat widget terpasang | Keadaan hari baru tampil paling lambat 30 menit. |
| 6 | Ride dijeda lalu dilanjutkan | Widget dan notifikasi langsung berganti, waktu tidak meloncat. |
| 7 | App dimatikan sistem saat ride, lalu pulih | Widget tidak menampilkan waktu yang terus berjalan sendiri. |
| 8 | Keluar rute | Progres tidak mundur atau melompat. |
| 9 | Ukuran huruf HP paling besar | Angka utama tidak terpotong. |
| 10 | Satuan mil dan bahasa Inggris | Semua keadaan muat. |
| 11 | Insiden saat ride dijeda | Tampilan insiden menang, kedua tombolnya bisa diketuk. |

## Risiko
- **Tampilan tiap merek berbeda.** Karena itu T33.1 dikerjakan pertama.
- **Dua tampilan notifikasi** harus dirawat. Teks dan datanya dibuat dari satu sumber.
- **Emulator Android 8 dan 11 terpasang sementara** dengan izin pemilik (2026-12-27). Image dan AVD `tmp_api26`, `tmp_api30` wajib dihapus di T33.7.

## Di luar lingkup
Mengunduh dan memasang APK dari dalam app, izin baru, dependency baru, perubahan database, tombol jeda di widget. Redesign kartu share dikerjakan setelah fase ini.

## DoD
- Semua kasus di atas punya unit test atau bukti uji, dicatat per nomor di laporan task.
- Screenshot 12 keadaan widget dan semua keadaan notifikasi, dibandingkan dengan mockup.
- `./gradlew ktlintCheck detekt lint test koverVerify` lulus.
