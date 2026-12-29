# Rencana Fase 41 — Mesin rute lebih pintar

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 41 — Mesin rute lebih pintar

**Hasil/tujuan:** Garis di Buat rute lewat jalan yang wajar untuk sepeda, tidak sekadar yang terpendek. Pengguna bisa memilih dari 2–3 rute.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai. Arah disetujui pemilik 2026-12-29 (D-319): rute utama seimbang, dikerjakan sebelum Fase 37. Rencana ini disetujui pemilik 2026-12-29.

**Terkait:** [Buat rute](../phase31-route-builder/PHASE-PLAN.md), [arah jalan](../phase32-road-direction/PHASE-PLAN.md), paket tanjakan (D-252).

## Keadaan sekarang
Mesin mencari jarak terpendek dan tidak melihat apa pun selain itu. Diukur di 2.330 rute sampel (5.778 km, 38 provinsi, 2026-12-29):

| Jenis jalan | Bagian jarak | Rute yang melewatinya (lebih dari 100 m) |
|---|---|---|
| Perumahan (`residential`) | 36,2% | 90,2% |
| Kelas menengah (`tertiary`, `secondary`, `unclassified`) | 34,8% | |
| Jalan nasional (`trunk`) | 12,3% | 33,3% |
| Jalan provinsi (`primary`) | 6,7% | 18,5% |
| Gang (`living_street`, `service`) | 7,1% | |
| Setapak (`path`) | 1,0% | 7,5% |
| Jalan ladang (`track`) | 1,0% | 4,2% |
| Trotoar dan jalan pejalan kaki (`footway`, `pedestrian`) | 0,8% | 3,3% (trotoar saja) |

Belokan dan tanjakan tidak dihitung.

## Pilihan cara membangun
| Pilihan | Kelebihan | Kekurangan |
|---|---|---|
| **A. Beri bobot di mesin yang ada (dipakai)** | Tetap offline, tanpa dependency, paket peta tidak perlu diunduh ulang | Bobotnya harus disetel sendiri |
| B. Layanan rute online | Paling mirip Google Maps, tahu kemacetan | Butuh internet dan mengirim lokasi pengguna keluar, bertentangan dengan D-266 |
| C. Mesin rute sumber terbuka dengan data sendiri | Sudah matang | Dependency baru dan paket data kedua yang harus dibuat, disimpan, dan diunduh |

## Cara kerja
**Biaya satu ruas** = panjang × bobot jenis jalan + biaya belok + biaya nanjak. Mesin mencari biaya terkecil. Angka awal di bawah disetel lagi dari pengukuran di T41.1 dan T41.2.

| Jenis jalan | Bobot awal (seimbang) | Setelah disetel di T41.1 (D-320) |
|---|---|---|
| `tertiary`, `secondary`, jalur sepeda | 1,0 | 1,0 |
| `unclassified` | 1,05 | 1,05 |
| `primary` | 1,1 | 1,2 |
| `residential` | 1,15 | 1,2 |
| `living_street` | 1,25 | 1,5 |
| `trunk` | 1,3 | 1,6 |
| `service` | 1,4 | 1,7 |
| `path`, `pedestrian`, `footway`, `track` | 2,5 | 5,0 |

- **Belokan:** hanya di simpang, saat arahnya berubah lebih dari 45°. Awal: setara 60 m tambahan, setelah disetel 80 m. Jalan yang berkelok tanpa simpang tidak dihitung.
- **Tanjakan:** setiap meter naik setara tambahan jarak, awal 10 m, setelah disetel di T41.2 jadi 20 m (D-327). Tinggi diambil dari paket tanjakan yang sudah diunduh.
- **Batas:** satu potongan paling jauh 20% ditambah 100 m lebih panjang dari yang terpendek. Kalau lewat, bobotnya dikurangi setengah, lalu jatuh ke yang terpendek. Batas ini berlaku untuk semua pilihan rute.
- Setapak dan gang tetap dipakai kalau itu satu-satunya jalan. Arah jalan dan larangan yang sudah ada tidak berubah.

**Pilihan rute** berlaku untuk seluruh rute, tidak per potongan. Selain Seimbang, dihitung juga Terpendek, Landai, Jalan besar, dan Jalan kecil. Yang ditampilkan paling banyak tiga: Seimbang dan dua yang paling berbeda. Rute yang hampir sama tidak ditampilkan. Pilihannya ikut disimpan bersama rute (`plan_json`, tanpa mengubah skema DB).

## Di luar lingkup
- Kemacetan, larangan belok, dan jalan rusak. Datanya tidak ada di paket peta, dan 94% jalan perumahan di OSM tidak punya data permukaan.
- Jalur balik saat ride tetap mencari yang terpendek.
- Unduhan baru, layanan luar, izin baru, dependency baru.

## Daftar task
Urutan pengerjaan seperti di bawah. T41.6 dan T41.7 ditambahkan setelah T41.1 (D-322), jadi nomornya tidak urut.

- [x] T41.1 Jenis jalan dan belokan di mesin, disetel dengan rute sampel 38 provinsi.
- [⏸] T41.6 Jalan yang dilarang untuk sepeda tidak dilewati (`bicycle=no` di OSM, [Bugs](T41.1-jenis-jalan-belokan/BUGS.md) nomor 14). · Dibatalkan 2026-12-29: hanya jalan tol yang ditutup, dan itu sudah (D-323).
- [x] T41.7 Alasan kalau rute memutar jauh, pilihan lurus per potongan, dan coba sisi jalan seberang. Mulai dari mockup, butuh persetujuan pemilik.
- [x] T41.8 Panel bawah di Buat rute bisa dikecilkan seperti bottom sheet, dan tombol 2D/3D dan zoom di petanya (D-325, [mockup](mockup/panel-geser.png)). Dikerjakan setelah T41.7 diterima.
- [x] T41.2 Tanjakan ikut dihitung kalau paketnya ada.
- [x] T41.9 Jalan yang jauh lebih pendek selalu disebut dan bisa dipilih di kartu "memutar". Ditambahkan 2026-12-29 dari temuan T41.2.
- [x] T41.3 Mockup pilihan rute. Butuh persetujuan pemilik.
- [x] T41.4 Pilihan rute di Buat rute, ikut tersimpan, bisa diurungkan.
- [x] T41.5 Uji menyeluruh di emulator dengan build release, panduan pengguna, dan laporan.

## Sasaran
Diukur dengan 2 × 11.850 rute sampel, sebelum dan sesudah.

| Ukuran | Sasaran |
|---|---|
| Jarak lewat setapak, jalan ladang, dan trotoar | Turun paling sedikit setengah |
| Belokan per km | Turun |
| Jarak lewat jalan nasional | Tidak naik |
| Rute yang putus atau melawan arah | Tetap 0 |
| Potongan yang melewati batas 20% + 100 m | 0 |
| Waktu satu potongan 5 km | Paling lama 2 kali sekarang di emulator, supaya tetap di bawah 1 detik di HP kecil |
| Memori | Tetap muat 48 MB dengan 100.000 ruas |

Kalau ada sasaran yang tidak tercapai, lapor pemilik sebelum lanjut.

## Kasus yang harus benar
| # | Kasus | Yang terjadi |
|---|---|---|
| 1 | Titik ada di gang atau setapak | Rute keluar ke jalan yang layak, lalu lanjut. |
| 2 | Satu-satunya jalan adalah setapak atau jembatan kecil | Tetap dipakai. |
| 3 | Jalan pintas lewat setapak menghemat sedikit | Tidak dipakai. |
| 4 | Jalan pintas menghemat jauh | Dipakai, karena batas 20%. |
| 5 | Jalan nasional satu-satunya penghubung antarkota | Dipakai. |
| 6 | Dua rute sama panjang, satu lurus dan satu zigzag | Yang lurus. |
| 7 | Bundaran | Tidak dihitung sebagai banyak belokan, arahnya tetap benar. |
| 8 | Paket tanjakan belum ada atau hanya sebagian | Bagian tanpa data dianggap datar, tanpa pesan gagal. |
| 9 | Pilihan lain hampir sama dengan Seimbang | Hanya satu rute yang tampil. |
| 10 | Titik digeser setelah memilih Terpendek | Pilihannya tetap Terpendek. |
| 11 | Rute lama dibuka lagi | Garisnya tidak berubah. Rute lama dianggap Terpendek sampai pengguna memilih yang lain. |
| 12 | Aplikasi dimatikan Android, atau backup dipulihkan | Pilihan rute ikut kembali. |
| 13 | Rute memakai garis lurus karena petanya belum ada | Tidak ada pilihan rute. |

## Rencana T41.1
1. Tes dulu: kasus 1–7 dengan peta buatan, ditambah satu tes bahwa jalur balik hasilnya sama persis.
2. `RoadTile` membaca jenis jalan, diteruskan lewat `RoadPiece` ke ruas di `RoadNetwork`.
3. `RoadNetwork.wayBetween` menerima bobot. Pencariannya per ruas, karena biaya belok bergantung pada jalan sebelumnya.
4. `LegFinder` menerapkan batas 20% + 100 m.
5. Pemeriksa rute 38 provinsi ditambah jenis jalan, jumlah belokan, dan waktu. Bobot disetel dengan set pertama, lalu diperiksa dengan set kedua.

Belum ada perubahan tampilan di task ini, tapi garis di Buat rute langsung memakai mesin baru.

**Risiko:** ruas pendek di simpang arahnya tidak pasti karena pembulatan peta, jadi bisa terhitung belok. Arah diukur sepanjang belasan meter, tidak dari ruas terdekat saja.

## Rencana T41.2 (disetujui pemilik 2026-12-29)
1. Setiap meter naik dihitung sebagai tambahan jarak. Dari dua jalan yang hampir sama panjang, yang lebih landai dipilih.
2. Batas 20% + 100 m tetap berlaku.
3. Hanya kalau data tanjakan provinsinya sudah diunduh. Kalau belum, rutenya sama seperti sebelumnya.
4. Diukur dengan rute sampel 38 provinsi: jarak, tanjakan, dan waktu, sebelum dan sesudah. Angka 10 m boleh berubah dari hasilnya.
5. Tidak ada perubahan tampilan. Rute yang sudah disimpan tidak berubah.

## Rencana T41.4 (disetujui pemilik 2026-12-29)
Mockup: [pilihan-rute-3.png](mockup/pilihan-rute-3.png). Pemilik memilih tab dengan jarak dan meminta tanda yang jelas bahwa tab itu bisa dipilih, karena warna saja kurang dipahami.

**Tujuan:** pengguna bisa memilih rute lain dengan sekali ketuk.

1. **Tab "Pilih rute"** di atas angka, dengan bulatan pilihan, nama, dan jarak. Urutannya tetap: Seimbang, Terpendek, Landai, Jalan besar, Jalan kecil. Yang tampil paling banyak tiga. Di layar sempit atau dengan huruf besar, tabnya bersusun ke bawah.
2. **Di peta** rute lain digambar abu-abu dengan label nama. Label bisa diketuk. Ketukan di garis abu-abunya tetap menambah titik, karena jalan itu bisa jadi memang mau dilewati.
3. **Yang ditampilkan** harus beda dan sesuai namanya:
   - paling sedikit 20% garisnya, dan 300 m, tidak lewat jalan yang sama dengan pilihan lain,
   - Terpendek: hemat paling sedikit 100 m dan 3%,
   - Landai: nanjaknya berkurang paling sedikit 10 m dan 10%,
   - Jalan besar dan Jalan kecil: bagian jalan besarnya jelas lebih banyak atau lebih sedikit. Angkanya ditentukan dari rute sampel.
4. **Tidak ada yang cukup beda:** tabnya tidak muncul. Pilihan yang sedang dipakai selalu tetap tampil, juga setelah titiknya digeser.
5. **Rute utama muncul dulu.** Rute lain dicari setelah tanjakan dan alasan memutar selesai, dan berhenti begitu titiknya diubah. Hanya untuk rute sampai 20 titik, supaya HP kecil tidak terbebani.
6. **Tersimpan** di `plan_json` tanpa mengubah skema DB, ikut backup, dan bisa diurungkan. Garis rute lama tidak berubah.
7. Pilihan per potongan dari T41.7 (jalan lurus, garis lurus) tetap berlaku di semua pilihan rute.
8. Bobot Landai, Jalan besar, dan Jalan kecil disetel dengan rute sampel 38 provinsi, lalu diperiksa dengan set kedua. Batas 20% + 100 m tetap berlaku.

Percobaan awal dengan bobot sementara, 3.531 rute sampel dan data tanjakan:

| | Tidak ada rute lain | Dua pilihan | Tiga pilihan |
|---|---|---|---|
| Rute pendek (2.963) | 40% | 41% | 19% |
| Rute jauh (568) | 15% | 37% | 48% |

**Risiko:** mencari semua pilihan butuh 4–5 kali waktu satu rute. Diukur di emulator, dan jumlah pilihan yang dicari dikurangi kalau terlalu lama.

Di luar lingkup: jalur balik saat ride. Tanpa dependency baru.

**Hasil 2026-12-29 (D-330):** semua pilihan hanya menambah 0,5–0,8 kali waktu satu rute, jadi tidak ada yang dikurangi. Jalan besar dan Jalan kecil ditawarkan kalau bagian jalan besarnya beda paling sedikit 10 poin persen. Berubah dari rencana: di atas 20 titik, Seimbang dan pilihan yang sedang dipakai tetap tampil, supaya pengguna bisa kembali ke Seimbang.

## Rencana T41.7 (disetujui pemilik 2026-12-29)
Mockup: [rute-memutar.png](mockup/rute-memutar.png).

**Tujuan:** pengguna tahu kenapa rutenya memutar, dan bisa memilih lewat jalan yang lurus.

Diukur di 23.700 rute sampel: 14% lebih dari dua kali jarak lurus dan lebih dari 500 m lebih panjang. Dari 395 contohnya, 46% karena jalan satu arah (seluruhnya atau sebagian). Sisanya karena di peta memang tidak ada jalan yang lebih lurus.

Perubahan saat dikerjakan (D-324): mockup dan rencana awal juga menyebut jalan pribadi. Ternyata paket peta tidak menandainya, jadi rute otomatis memang sudah boleh lewat sana, dan bagian itu dihapus.

1. **Alasan** tampil di bawah angka kalau satu potongan lebih dari dua kali jarak lurus dan lebih dari 500 m lebih panjang: satu arah, atau tidak ada jalan.
2. **Pilihan per potongan**, dari tombol "Ubah" atau dari ketukan di garis:
   - Ikuti arah jalan (bawaan).
   - Lewat jalan lurus: jalan terpendek tanpa melihat arah, tidak pernah lewat tol. Hanya muncul kalau hasilnya lebih pendek. Bagian yang berlawanan arah dihitung dengan kecepatan jalan kaki.
   - Garis lurus, dengan peringatan.
3. **Titik di sisi jalan yang salah:** kalau rutenya memutar jauh, jalan lain di dekat titik dicoba dulu. Dipakai kalau jauh lebih pendek.
4. Pilihan ikut tersimpan bersama rute (`plan_json`, tanpa mengubah skema DB) dan bisa diurungkan. Rute lama tidak berubah.

Di luar lingkup: pilihan untuk seluruh rute (T41.3), dan jalur balik saat ride.

## Rencana T41.8 (disetujui pemilik 2026-12-29)
Mockup: [panel-geser.png](mockup/panel-geser.png). Diminta pemilik 2026-12-29.

**Tujuan:** peta lebih luas saat mengetuk titik di Buat rute.

1. Panel bawah diberi pegangan. Geser ke bawah atau ketuk pegangan untuk mengecilkan, geser ke atas atau ketuk untuk membuka.
2. Saat kecil, jarak, tanjakan, dan waktu tetap tampil satu baris, dengan tanda "Memutar" kalau ada. Tombol-tombolnya tersembunyi.
3. Menambah titik saat panel kecil tidak membukanya. Mengetuk titik atau garis membuka panelnya, dan setelah selesai panel kembali kecil.
4. Peta tetap di tempat saat panel digeser. Tombol peta dan sumber peta ikut naik turun supaya tidak tertutup.
5. Tombol peta sama dengan halaman peta interaktif: 2D/3D, lokasi, zoom + dan −. Tampil juga di layar mendatar. Kalau petanya terlalu pendek untuk empat tombol (HP kecil dengan panel terbuka), tombolnya berjajar ke samping.
   Mengetuk dan menggeser titik harus tetap tepat saat peta miring (3D).
6. Panel di layar mendatar tidak berubah, sudah di samping.
7. Di Buat rute, garis rute digambar di atas nama jalan (D-326).

Tanpa dependency baru.

## Rencana T41.5 (keputusan didelegasikan pemilik 2026-12-30)
1. Ukur ulang semua sasaran fase dengan mesin final di keempat set rute sampel (29.810 rute), dan bandingkan dengan hasil tiap task.
2. Memori dan waktu di emulator, termasuk pencarian semua pilihan rute, dengan heap 48 MB.
3. Uji 13 kasus di atas di emulator dengan build release, ditambah pembaruan dari 0.13.1, jalur balik saat ride, dan backup.
4. Panduan di app: topik baru "Buat rute sendiri" (Indonesia dan Inggris). README ikut diperbarui.
5. Perbaiki angka ketinggian yang bertumpuk di grafik tanjakan ([T41.9](T41.9-jalan-lebih-pendek/BUGS.md) nomor 1). Temuan terbuka lain tidak dikerjakan di sini: mengisi tanjakan rute lama ([T41.2](T41.2-tanjakan/BUGS.md) nomor 6) mengubah rute yang sudah tersimpan, jadi butuh rencana sendiri.
   Ditambahkan 2026-12-30: jalan satu arah yang dilewati melawan arah ([T41.1](T41.1-jenis-jalan-belokan/BUGS.md) nomor 1), karena pengukuran ulang menunjukkan dampaknya sampai 236 m (D-331).
6. Pemeriksaan akhir fase: CVE, lisensi, manifest release, threat model.

Tidak dikerjakan tanpa perintah pemilik: push, rilis, dan memasang alat baru di Mac.
