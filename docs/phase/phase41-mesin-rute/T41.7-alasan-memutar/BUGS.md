# Bug & temuan — T41.7 Alasan memutar dan pilihan per potongan

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | **Jalan pribadi tidak pernah tertutup.** Aturannya ada di kode sejak T27.0, tapi paket peta tidak membawa tanda `access`: 0 dari 397.632 ruas di seperlima petak setiap paket (38 paket). D-323 dan mockup T41.7 menyebut sebaliknya. | Pemeriksaan paket peta | wontfix | Dibiarkan terbuka atas persetujuan pemilik (D-324). Pilihan yang menyebut jalan pribadi dihapus, dokumen dikoreksi. |
| 2 | Di antara dua titik di satu ruas satu arah, arah yang salah langsung dipakai tanpa dibandingkan dengan jalur seberang. | Unit test | fixed | Arah yang salah hanya dipakai kalau lebih murah dari jalan lain. |
| 3 | Kartu berkata "Di peta tidak ada jalan yang lebih lurus" padahal panelnya menawarkan satu. Kena 23 dari 3.747 rute memutar: jalannya boleh dilewati, hanya kurang nyaman. | Uji 23.700 rute | fixed | Alasan ketiga: "Ada jalan yang lebih pendek, tapi kurang nyaman." |
| 4 | Panjang rute sedikit berubah tergantung jalan mana yang masih tersimpan di memori dari pencarian sebelumnya. Kena 50 dari 23.700 rute; dari memori kosong, 38 di antaranya kembali sama. Sudah ada sejak area dibaca per potongan (T31.1). | Uji 23.700 rute | wontfix | Kedua garisnya lewat jalan yang benar. Membaca peta ulang setiap kali akan memperlambat semua rute. |
| 5 | Rute tersimpan yang dulu tidak punya jalan lurus bisa berubah sendiri saat dibuka, kalau petanya sudah diperbarui. | Code review | fixed | Potongan tersimpan dianggap sudah diketahui apa pun pilihannya. Ada tes. |
| 6 | Kartu potongan lain hilang sebentar selama alasan potongan berikutnya dicari. | Code review | fixed | Yang ditampilkan potongan terakhir yang alasannya sudah diketahui. Ada tes. |
| 7 | Jarak jalan kaki dari backup yang rusak tidak diperiksa, jadi waktu tempuh bisa di bawah nol. | Code review | fixed | Angka negatif atau bukan angka ditolak, dan tidak bisa lebih panjang dari potongannya. Ada tes. |
| 8 | Titik bisa pindah ke seberang jalan memakai rencana lama kalau titik lain digeser saat pencarian berjalan. | Code review | wontfix | Hasilnya sama dengan kalau pengguna menunggu dulu baru menggeser. Titiknya tetap di jalan, paling jauh 40 m dari ketukan. |
| 9 | Jaringan jalan kedua memakan memori di HP kecil. | Code review | wontfix | Diukur di Jakarta, 15 rute 4–14 km: tambahannya 1–4 MB dan 7–44 ms. Puncak memori tetap saat memuat jalan biasa, sama seperti sebelumnya. |
| 10 | Mengurungkan pilihan menutup panel titik yang sedang terbuka. | Code review | wontfix | Tidak terjadi. Ada tes, lulus tanpa perbaikan. |
