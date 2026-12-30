# Rencana Fase 39 — Event aplikasi

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 39 — Event aplikasi

**Hasil/tujuan:** Event musiman dengan kartu share dan tantangan, muncul dan hilang sesuai tanggal.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai. Urutan fase disetujui pemilik 2026-12-28 (D-314). Rencana ini menunggu persetujuan pemilik.

**Terkait:** [Fase 34 kartu share](../phase34-redesign-kartu-share/PHASE-PLAN.md), [tantangan bulanan T22.4](../phase22-post-ride/PHASE-PLAN.md), cek pembaruan (D-103), urutan kartu Beranda (D-307).


## Cara kerja
File `events.json` dan gambar bingkai ditaruh di GitHub Pages proyek (`gh-pages`). App membacanya paling sering sekali sehari saat dibuka, seperti cek pembaruan. Tidak ada kerja di background dan tidak ada data pengguna yang dikirim.

| Pilihan | Kelebihan | Kekurangan |
|---|---|---|
| **A. Daftar event di GitHub Pages (usulan)** | Event baru, salah ketik, atau pembatalan tidak butuh rilis APK | Perlu pemeriksaan isi yang ketat |
| B. Event ditanam di APK | Tanpa jaringan, paling sederhana | Tiap event butuh rilis, dan yang tidak memperbarui tidak kebagian |
| C. Firebase Remote Config | Panel jadi | Dilarang DEP-03 |

Pengguna harus punya versi app yang memuat fase ini. Versi lama tidak akan melihat event.

## Isi satu event
Id, tanggal mulai dan selesai, judul dan teks (Indonesia dan Inggris), warna aksen, bingkai Story dan Kotak, dan tantangan bila ada. Bingkai adalah PNG transparan di atas kartu. Tata letak angka dan rute sudah ada di app.

## Yang dilihat pengguna
- **Beranda:** satu kartu event dengan sisa hari. Prioritasnya paling rendah (D-307) dan bisa ditutup.
- **Kartu share:** kategori **Event** di urutan pertama selama event berjalan.
- **Tantangan:** kemajuan dihitung dari ride di HP, misalnya 40 dari 100 km. Kalau selesai, bingkai "Selesai" terbuka.
- **Setelan:** tombol untuk mematikan event.

Lewat tanggal, semuanya hilang, juga tanpa internet. Gambar yang sudah disimpan atau dibagikan pengguna tetap ada.

## Kalender usulan
| Event | Waktu | Kartu | Tantangan |
|---|---|---|---|
| Ramadan | Ikut penetapan pemerintah | Ngabuburit | 5 ride sore |
| Lebaran | Ikut penetapan pemerintah, 7 hari | Lebaran | Tanpa tantangan |
| Hari Sepeda Sedunia | 3 Juni | Hari Sepeda | Satu ride hari itu |
| Kemerdekaan | 1–17 Agustus | Merah putih | Total 78 km, atau satu ride 17 km |
| Hari Pahlawan | 10 November | Pahlawan | Satu ride 10 km |
| NATARU | 20 Desember – 1 Januari | Natal, Tahun Baru | Total 100 km |

Contoh dari luar: Rapha Festive 500 (500 km pada 24–31 Desember, badge di Strava) dan jersey digital Zwift untuk event yang sama.

Versi pertama mendukung tiga jenis tantangan: total jarak, jumlah ride, dan satu ride sejauh X km. "Ride sore" butuh syarat jam, jadi untuk Ramadan dipakai jumlah ride biasa dulu.

## Keamanan
- Isi file adalah input luar: ukuran, jumlah event, panjang teks, tanggal, dan warna dibatasi. Yang tidak lolos dilewati.
- Alamat gambar harus di folder event proyek. Ukuran file, dimensi, dan SHA-256 dicek sebelum gambar dibuka.
- Teks tampil sebagai teks biasa. Tidak ada tautan yang bisa diketuk.
- Domain baru `wahyurama-creator.github.io` dicatat di SEC-NET-03 dan kebijakan privasi.
- Karena tidak ada pelacakan, jumlah peserta tidak bisa dihitung dari app. Gantinya tagar di kartu.

## Daftar task
- [ ] T39.1 Mockup: kartu Beranda, kategori Event, kemajuan tantangan, dan bingkai event pertama.
- [ ] T39.2 Model event, pembaca file, tanggal, dan pemeriksa file di `scripts/`.
- [ ] T39.3 Pengambil dan penyimpan event serta gambar.
- [ ] T39.4 Kategori Event di kartu share.
- [ ] T39.5 Kartu Beranda, tantangan, dan Setelan.
- [ ] T39.6 Event pertama dan panduan singkat membuat event untuk pemilik.
- [ ] T39.7 Uji menyeluruh, laporan, dan panduan pengguna.

## Kasus yang harus benar
| # | Kasus | Yang terjadi |
|---|---|---|
| 1 | Sehari sebelum mulai, hari pertama, hari terakhir, sehari setelahnya | Muncul dan hilang tepat pukul 00.00 waktu HP. |
| 2 | Event lewat Tahun Baru | Tanggal benar. |
| 3 | HP offline setelah event terunduh | Event tetap jalan dan tetap berakhir. |
| 4 | File rusak, terlalu besar, atau hash gambar salah | Event tidak tampil, app normal. |
| 5 | Dua event bersamaan | Beranda menampilkan yang berakhir lebih dulu, kartu share menampilkan keduanya. |
| 6 | Event dibatalkan dari server | Hilang setelah pengecekan berikutnya. |
| 7 | Editor kartu terbuka saat event berakhir | Tidak crash, kartu masih bisa disimpan. |
| 8 | Gayaku memakai bingkai yang sudah berakhir | Kembali ke desain biasa. |
| 9 | Ride mulai sebelum tengah malam hari terakhir | Dihitung, berdasarkan waktu mulai. |
| 10 | Event dimatikan di Setelan | Tidak ada permintaan jaringan. |

## Risiko
- **Jam HP bisa diubah** untuk membuka event. Dibiarkan, karena hadiahnya hanya gambar.
- **Gambar event** harus buatan sendiri atau berlisensi bebas.
- **`gh-pages` juga memuat file Search Console.** Jangan terhapus saat menambah event.

## Di luar lingkup
Hadiah fisik, papan peringkat, notifikasi event, lencana permanen, event buatan pengguna.

## Keputusan yang ditunggu
1. Pilihan A dan domain barunya.
2. Event pertama. Lebaran 2027 jatuh sekitar 10 Maret, jadi butuh rilis sebelum itu. Kalau terlalu mepet, mulai dari Hari Sepeda Sedunia 3 Juni.

## DoD
- Semua kasus di atas punya unit test atau bukti uji, dicatat per nomor di laporan task.
- `./gradlew ktlintCheck detekt lint test koverVerify` lulus.
- Satu event uji muncul dan hilang di build release dengan jam HP diubah.
- Mengunggah ke `gh-pages` hanya atas izin pemilik.
