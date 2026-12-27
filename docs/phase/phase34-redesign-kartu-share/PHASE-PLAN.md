# Rencana Fase 34 — Redesign kartu share

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 34 — Redesign kartu share

**Hasil/tujuan:** Hasil share terlihat modern dan bisa diatur hampir seluruhnya oleh pengguna, termasuk memakai fotonya sendiri.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai (0/9). Mockup dan rencana disetujui pemilik 2026-12-28. Pemilik mendelegasikan keputusan selama pengerjaan, termasuk merge ke `development`. Push dan rilis tidak termasuk.

**Terkait:** [spesifikasi §11](../../core/12-FEATURE-SPECS.md), T10.6 galeri share (D-100).

## Mockup
Canvas: https://claude.ai/artifact/G7xBw4YpHL3UG6emA8L3GQ (privat, milik pemilik). Salinan yang dipakai:

| Bagian | Gambar |
|---|---|
| Kartu | [kartu.png](mockup/kartu.png) |
| Kaca | [kaca.png](mockup/kaca.png) |
| Transparan baru | [transparan.png](mockup/transparan.png) |
| Foto dan Peta, contoh hasil dengan foto | [foto_peta.png](mockup/foto_peta.png) |
| Galeri, tumpukan kartu, halaman atur | [halaman.png](mockup/halaman.png) |
| Tab Foto, Elemen, Teks, Gayaku | [atur.png](mockup/atur.png) |
| Elemen yang bisa digeser | [geser.png](mockup/geser.png) |
| Tingkat sudut | [sudut.png](mockup/sudut.png) |
| Format kotak dan enam warna | [kotak_warna.png](mockup/kotak_warna.png) |

## Isi: 36 desain, 5 kategori
| Kategori | Desain |
|---|---|
| Kartu (8) | Jalur, Puncak, Nomor start, Kartu perjalanan, Warna kecepatan, Grafik, Papan split, Rekor |
| Kaca (4) | Kaca foto, Kaca rute, Kaca petak, Kaca grafik |
| Transparan (20) | Rute, Label, Bukit, Grafik, dan 16 stiker lama (referensi pemilik dari Strava) |
| Foto (2) | Foto, Foto dan grafik |
| Peta (2) | Terang, gelap |

Dihapus: Peta, Peta berbingkai, Poster, Foto, dan Klasik yang lama.

- Rekor hanya muncul kalau ride itu memecahkan rekor. Peta hanya muncul kalau ada peta. Grafik, Puncak, Bukit, dan Papan split hanya muncul kalau datanya ada.
- Grafik memakai bentuk Kolom. Kalau rutenya datar, otomatis memakai bentuk Cermin.

## Aturan tampilan
- Enam warna siap pakai: navy, grafit, hijau hutan, marun, biru baja, putih. Pengguna juga bisa membuat warna latar dan garis sendiri. Warna teks otomatis hitam atau putih supaya terbaca.
- Tidak ada latar oranye penuh. Oranye hanya aksen.
- Font: Outfit (lisensi OFL, ikut di APK), serta Ramping, Serif, dan Mono bawaan Android.
- **Logo RideComp selalu tampil.** Bisa digeser, tidak bisa disembunyikan. Stiker "Angka besar" yang belum punya logo ditambahi.
- Atribusi peta selalu tampil dan tidak bisa digeser.

## Halaman
1. **Galeri:** semua desain dengan data ride asli, disaring per kategori.
2. **Atur:** kartu tampil sebagai tumpukan yang bisa dilempar ke kiri atau kanan. Kartu yang dilempar kembali ke paling belakang. Warna halaman mengikuti kartu.
3. **Tab:** Foto, Elemen, Teks, Warna, Kaca (khusus kategori Kaca), Sudut, Data, Ukuran, Gayaku.
4. **Bawah:** Simpan dan Bagikan. Instagram dan WhatsApp muncul di daftar Bagikan milik Android.

Arti geseran di kartu: di tab Foto memindahkan foto, di tab Elemen memindahkan elemen, di tab lain mengganti desain.

## Kustomisasi
| Bagian | Yang bisa diatur |
|---|---|
| Foto | Foto sendiri di semua desain: posisi, besar, redup, blend dengan warna kartu |
| Elemen | Geser, besarkan, miringkan, sembunyikan. Garis bantu di tengah. Elemen tidak bisa keluar dari kartu |
| Teks | Judul dan font |
| Warna | Siap pakai atau buat sendiri |
| Kaca | Buram dan gelap |
| Sudut | Sudut kartu (bawaan 0) dan sudut isi (bawaan 50) |
| Data | Angka yang tampil, sembunyikan awal dan akhir rute |
| Ukuran | Story atau kotak |
| Gayaku | Simpan gaya, pakai lagi, hapus. Foto tidak ikut disimpan |

- Geser elemen berlaku di semua kategori kecuali desain yang susunannya rapat: Papan split, Grafik, Kartu perjalanan, Nomor start, dan Rekor. Di sana yang bisa digeser hanya logo.
- **Urungkan dan Ulangi:** sampai 50 langkah. Satu gerakan jari dihitung satu langkah. Atur ulang juga bisa diurungkan. Ganti desain tidak dihitung. Tiap desain punya riwayat dan editannya sendiri selama halaman Bagikan terbuka.

## Daftar task
- [x] T34.1 Percobaan: kecepatan buram dan blend di Android 8, kelancaran galeri, dan sudut transparan saat dibagikan.
- [x] T34.2 Data: kecepatan sepanjang rute, split tanpa batas 20 km, dan rekor dengan nilai lamanya.
- [x] T34.3 Model gaya: warna, sudut, font, letak elemen, riwayat langkah, dan penyimpanan Gayaku.
- [ ] T34.4 Delapan desain Kartu dan font Outfit.
- [ ] T34.5 Desain Transparan, Foto, dan Peta. Stiker lama ikut gaya baru.
- [ ] T34.6 Desain Kaca.
- [ ] T34.7 Galeri, halaman atur, dan tumpukan kartu. Desain lama dihapus di sini.
- [ ] T34.8 Kustomisasi: foto, elemen, teks, Gayaku, Urungkan dan Ulangi.
- [ ] T34.9 Uji menyeluruh dengan build release, panduan pengguna, dan laporan.

Setiap task: kode dan test, code review, uji emulator, laporan, lalu merge ke `development`.

## Kasus yang harus benar
| # | Kasus | Yang terjadi |
|---|---|---|
| 1 | Ride tanpa GPS, tanpa ketinggian, atau di bawah 2 km | Desain yang butuh data itu tidak muncul. Tidak ada kartu kosong. |
| 2 | Ride 200 km | Grafik dan Papan split tetap terbaca. |
| 3 | Judul sangat panjang atau kosong | Judul dipotong, tidak menimpa elemen lain. |
| 4 | Foto rusak, sangat besar, atau posisi miring dari kamera | Gagal dengan pesan, tidak crash. Arah foto benar. |
| 5 | 500 m awal dan akhir disembunyikan | Berlaku di semua desain, juga garis kecepatan dan peta. |
| 6 | Warna buatan sendiri sangat terang atau sangat gelap | Teks tetap terbaca. |
| 7 | Elemen digeser ke tepi | Tetap berada di dalam kartu. |
| 8 | Urungkan sampai awal lalu mengubah sesuatu | Langkah Ulangi yang lama terhapus. |
| 9 | Gambar hasil | Sama dengan pratinjau, 1080×1920 atau 1080×1080. |
| 10 | Gayaku rusak atau dari versi lebih baru | Diabaikan, tidak crash. |
| 11 | Satuan mil dan bahasa Inggris | Semua desain muat. |
| 12 | Animasi dimatikan di setelan HP | Kartu berganti tanpa animasi. |
| 13 | TalkBack | Ganti desain dan geser elemen punya tombol alternatif. |

## Keamanan dan privasi
- Foto dipilih lewat Photo Picker, tanpa izin baru. Hasilnya gambar baru, jadi data lokasi di foto asli tidak ikut.
- Tidak ada koordinat atau nama tempat di gambar, kecuali di kategori Peta yang memang memperlihatkan peta. Catatan privasinya tetap tampil.
- Judul dan Gayaku dibatasi panjang dan rentangnya saat dibaca.
- File dibagikan lewat FileProvider dan dihapus saat app dibuka berikutnya.

## Risiko
- **Buram di HP lama.** `RenderEffect` baru ada di Android 12. Kalau T34.1 menunjukkan lambat, buram dihitung di gambar kecil lalu dibesarkan.
- **Memori galeri.** 36 desain digambar bertahap, foto dikecilkan dulu.
- **Sudut transparan** bisa diisi hitam atau putih oleh aplikasi lain. Karena itu bawaannya 0.

## Di luar lingkup
Dependency baru, izin baru, perubahan skema database, stiker bergerak atau video, teks tambahan bebas, dan pengeditan wajah atau penghapusan latar foto.

## DoD
- Semua kasus di atas punya unit test atau bukti uji, dicatat per nomor di laporan task.
- Screenshot 36 desain dibandingkan dengan mockup.
- `./gradlew ktlintCheck detekt lint test koverVerify` lulus. APK di bawah 20 MB.
