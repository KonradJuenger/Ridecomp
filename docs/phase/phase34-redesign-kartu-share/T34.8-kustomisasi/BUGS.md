---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.8
Related: T34.7, T34.9
---

# Bug — T34.8 (code review Fase 34 dan uji emulator)

| # | Temuan | Status | Perbaikan |
|---|---|---|---|
| 1 | Logo bisa tertutup panel kaca, petak, atau sumber peta | fixed | Logo digambar paling akhir dan menghindari tulisan sumber peta |
| 2 | Ganti Story ke Kotak bisa membuat elemen, termasuk logo, keluar dari kartu | fixed | Posisi dikembalikan ke dalam kartu setiap kali digambar |
| 3 | Halaman terkunci kalau sistem menutup app saat pemilih lokasi terbuka (Android 8 dan 9) | fixed | Simpan dan bagikan diabaikan kalau tidak ada desain yang terbuka |
| 4 | Elemen berputar hampir satu putaran saat sudutnya ditarik melewati garis datar | fixed | Putaran dijaga di antara -180 dan 180 derajat |
| 5 | Memakai Gayaku bisa menampilkan lagi 500 m awal dan akhir rute | fixed | Pilihan privasi tidak disimpan di Gayaku |
| 6 | Satu gaya rusak menghapus semua Gayaku | fixed | Hanya yang rusak dilewati |
| 7 | Foto yang terlambat dibuka menimpa foto lain, dan kartu bisa dikirim sebelum fotonya siap | fixed | Foto usang dibuang, tombol menunggu foto |
| 8 | Ketikan judul dan geseran yang terputus menyatu dengan langkah berikutnya | fixed | Langkah ditutup saat tab atau desain berganti |
| 9 | Setelah GPS hilang lama, split berikutnya bisa bernilai ribuan km/jam | fixed | Split di bagian tanpa sinyal berbagi waktu dan ketinggian |
| 10 | Ride tanpa ketinggian menampilkan "0 m tanjakan" | fixed | Tanjakan disembunyikan |
| 11 | Desain Stiker tanpa rute berongga besar | fixed | Hanya muncul kalau ada rute |
| 12 | Galeri tidak kembali ke atas saat ganti saringan | fixed | Posisi gulir per saringan |
| 13 | Rekor kecepatan tertulis "lebih banyak" | fixed | "lebih cepat" dan "lebih jauh" |
| 14 | Editan hilang kalau sistem menutup app di latar belakang | wontfix | Halaman mulai lagi dari galeri. Menyimpan editan butuh penyimpanan tambahan |
