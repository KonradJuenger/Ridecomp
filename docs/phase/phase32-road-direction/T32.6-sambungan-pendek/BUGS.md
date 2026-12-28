# Bug & temuan — T32.6 Sambungan pendek

Angka berasal dari 11.850 rute sampel di 38 provinsi yang dipakai sejak T32.5, kecuali disebut lain.

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Jalan di bawah sekitar 6 m tidak ada di paket peta. Penyebab 81% rute gagal ([T32.5](../T32.5-batas-petak/BUGS.md) nomor 2). | Pemeriksaan 38 provinsi | fixed | Daftar 75.046 sambungan dari OSM (`road-links.bin`). |
| 2 | Ujung jembatan yang bertemu tengah jalan lurus tidak disambung ([T32.5](../T32.5-batas-petak/BUGS.md) nomor 3). | Pemeriksaan 38 provinsi | fixed | 4.228 titik temu di daftar yang sama. |
| 3 | Ujung jalan disambung ke jalan lain sampai 3 m, juga kalau di OSM tidak bertemu. Rute jadi menembus. | Pelacakan rute yang terlalu pendek | fixed | Jarak sambung 1,5 m. Yang lebih jauh dan memang bertemu ada di daftar. |
| 4 | Jalan yang membelok tepat di garis batas petak tetap putus. Di Balikpapan (`-1.27431, 116.87195`) kena 4 rute. Sisa dari T32.5. | Pelacakan rute gagal | fixed | Titik itu ditandai sebagai terpotong, ada tesnya. |
| 5 | Titik di simpang hanya menempel ke satu jalan. Kalau itu jalan satu arah, rutenya memutar atau tidak ada ([T32.5](../T32.5-batas-petak/BUGS.md) nomor 5). | Pelacakan rute gagal | fixed | Semua jalan sampai 1,5 m lebih jauh dari yang terdekat ikut dihitung. |
| 6 | Kalau satu-satunya jembatan lebih dari 1 km dari garis lurus, aplikasi bilang tidak ada jalan. 51 dari 59 rute putus yang tersisa sesudah nomor 1. | Pelacakan rute gagal | fixed | Dicari sekali lagi sampai 3 km ke samping, juga kalau rutenya memutar jauh. |
| 7 | **Bundaran bisa dilewati melawan arah.** 2.651 bundaran di OSM tidak punya tanda satu arah karena arahnya sudah tersirat. Paket peta meneruskannya sebagai jalan dua arah. Terlihat di 15 rute sampel dan 30 rute dari sampel kedua. Bedanya umumnya 50 sampai 150 m. Ralat 2026-12-28: satu rute di Aceh yang tercatat 2,9 km lebih pendek hanya 33 m karena bundaran, sisanya karena pembandingnya dibatasi kotak sampel. | Pelacakan rute yang terlalu pendek | fixed | [T32.7](../T32.7-arah-bundaran/REPORT.md): arah bundaran masuk daftar koreksi arah. |
| 8 | 34 rute lebih pendek karena aplikasi menyambung jalan yang di OSM tidak punya titik temu, padahal jaraknya di bawah 1,5 m atau garisnya bersilangan di permukaan yang sama. Sekitar 15 tempat. | Pelacakan rute yang terlalu pendek | wontfix | Di lapangan jalannya hampir pasti bertemu, yang kurang data OSM-nya. |
| 9 | 27 rute "lebih pendek" karena pembandingnya dibatasi kotak sampel atau jalannya cocok dengan OSM. | Pelacakan rute yang terlalu pendek | wontfix | Bukan kesalahan aplikasi. |
| 10 | 7 rute masih 129 sampai 638 m lebih panjang. Enam karena jalan terpendeknya keluar dari area yang dibaca, satu di jalan setapak yang tidak tersambung ke jalan lain. | Pemeriksaan 38 provinsi | wontfix | Membaca area lebih luas memperlambat semua rute di HP kecil. |
| 11 | Jalur balik bisa mulai di jalur seberang jalan dua jalur, kalau kedua jalurnya hampir sama dekat. Terbawa dari perbaikan nomor 5. | Code review | fixed | Jalur balik memakai batas lama 0,5 m, hanya titik Buat rute yang memakai 1,5 m. |
| 12 | Jalan di seberang batas paket provinsi tidak dibaca walau peta provinsi sebelah sudah diunduh. Sudah ada sejak T27.0, makin terasa dengan pencarian sampai 3 km. | Code review | fixed | Peta dalam sekitar 6 km ikut dibuka, untuk Buat rute dan jalur balik. |
| 13 | Daftar dengan nomor petak yang tidak urut atau di luar dunia tetap diterima. | Code review | fixed | Dianggap rusak, daftarnya dikosongkan. |
| 14 | Daftar yang rusak tidak tercatat di log. | Code review | fixed | Ada peringatan, juga untuk daftar koreksi arah. |
| 15 | Sambungan bisa menempel ke jalan di atas atau di bawahnya. | Code review | wontfix | Dicek di semua provinsi: 23 tempat dari 134.468 ujung sambungan. Melarangnya akan memutus 428 sambungan yang benar di tengah jembatan. |
| 16 | Pencarian sampai 3 km bisa berulang di daerah yang jalannya terputus. | Code review | wontfix | Paling banyak satu kali per pasangan titik, hasilnya disimpan. Di emulator sekitar 1 detik. |
| 17 | Daftar tidak mencatat versi paket peta. | Code review | wontfix | Isinya posisi jalan dari OSM, bukan dari paket, jadi tetap berlaku di paket lain. Daftar tetap dibuat ulang bersama paket. |
