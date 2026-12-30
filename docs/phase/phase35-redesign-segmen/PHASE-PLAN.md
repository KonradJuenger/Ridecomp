# Rencana Fase 35 — Redesign segmen dan bottom nav

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 35 — Redesign segmen dan bottom nav

**Hasil/tujuan:** Halaman segmen terlihat modern dan langsung menunjukkan rekor serta perkembangan. Bottom nav ikut diperbarui.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai (0/3). Mockup dan rencana disetujui pemilik 2026-12-28. Push dan rilis tidak termasuk.

**Terkait:** [spesifikasi §9](../../core/12-FEATURE-SPECS.md).

## Mockup
| Bagian | Gambar |
|---|---|
| Daftar segmen, sebelum dan sesudah | [daftar.png](mockup/daftar.png) |
| Detail segmen, sebelum dan sesudah | [detail.png](mockup/detail.png) |
| **Bottom nav final** | [bottom-nav-final.png](mockup/bottom-nav-final.png) |
| Pilihan yang dibandingkan | [bentuk](mockup/bottom-nav.png) · [tombol menonjol](mockup/bottom-nav-floating.png) · [set ikon](mockup/ikon-nav.png) · [ikon Ride](mockup/ikon-ride.png) |

## Task
| Task | Isi |
|---|---|
| T35.1 | Daftar segmen |
| T35.2 | Detail segmen |
| T35.3 | Bottom nav dan ikonnya |

## T35.1 Daftar segmen
- Satu kartu per segmen: bentuk jalur, nama, panjang, kemiringan, jumlah dilewati, rekor.
- Baris bawah: kapan terakhir dilewati, waktunya, selisih dari rekor.
- Ride terakhir memecahkan rekor: "Rekor baru" warna hijau. Baru sekali dilewati: waktu saja, tanpa selisih.
- Belum pernah dilewati: tulisan "Belum pernah dilewati", tanpa rekor dan tanpa baris bawah.
- Urutan: terakhir dilewati di atas. Yang belum pernah dilewati di bawah, terbaru dibuat dulu.
- Data: query daftar ditambah waktu dan tanggal effort terakhir. Skema database tidak berubah.
- Titik jalur dibaca hanya untuk kartu yang tampil di layar, sama seperti daftar rute.

## T35.2 Detail segmen
- Urutan: peta, kartu rekor, tiga angka, grafik, lima waktu tercepat.
- Peta memakai komponen peta yang sudah ada. Tanpa internet dan tanpa peta tersimpan: gambar garis jalur.
- Grafik: titik per ride, garis putus-putus di rekor, tanggal awal dan akhir. Tampil mulai dari dua effort. Di atas 30 effort, titik kecil disembunyikan dan titik rekor tetap ada.
- Waktu tercepat: nomor peringkat, selisih dari rekor, kecepatan. Ketuk untuk membuka ride. Tahun ditulis hanya kalau beda dari tahun ini.
- "Hapus segmen" pindah ke menu titik tiga. Dialog konfirmasi tetap.
- "Grade rata-rata" menjadi "Kemiringan".

## T35.3 Bottom nav
- Bar menjadi kartu membulat dengan jarak di kiri, kanan, dan bawah. Tab aktif diberi kotak `accentTint`.
- Tombol Ride bulat 64 dp, naik 24 dp di atas kartu, dengan celah warna latar di sekelilingnya. Label "Ride" berwarna `accent` saat halamannya aktif. Menggantikan D-168.
- Ikon garis, terisi penuh saat aktif: kalender (Riwayat), grafik batang (Latihan), pin (Rute), slider (Setelan). Ride memakai speedometer seperti logo.
- Semua halaman utama diberi ruang bawah supaya isi terakhir bisa digulir sampai lepas dari tombol. Dulu isi pernah tertutup tombol (D-166).
- Area sentuh tab minimal 56 dp, juga di layar 320 dp.

## Batasan
- Tanpa dependency baru, blur, bayangan berat, atau animasi terus-menerus.
- Warna dan ukuran dari token `:ui-common`. Teks di `strings.xml`, Indonesia dan Inggris.
- Preview tema terang dan gelap, termasuk keadaan kosong. Harus muat di layar 320 dp dan font besar.
- Peta dilepas saat halaman ditutup (dokumen 09 §1).

## Tidak termasuk
- Halaman buat segmen.
- Profil tanjakan. Ketinggian per titik tidak disimpan di segmen.
- Pencocokan segmen dan segmen live saat ride.

## Pendekatan yang dipertimbangkan
| Pilihan | Untung | Rugi |
|---|---|---|
| **Bentuk jalur di daftar, peta di detail (dipilih)** | Ringan, tetap terlihat tanpa internet | Daftar tidak menunjukkan jalan sekitar |
| Potongan peta di tiap kartu daftar | Lokasi langsung terlihat | Lebih berat di HP low-end, kartu lebih tinggi |
| Hanya memoles daftar lama | Paling cepat | Perkembangan tetap tidak terlihat |

## Uji
- Test query: effort terakhir, urutan, segmen tanpa effort, waktu yang sama.
- Test ViewModel dan aturan teks selisih.
- Emulator: tema terang dan gelap, layar kecil, tanpa internet, segmen kosong.
