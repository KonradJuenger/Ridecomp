# Bug & temuan — T41.5 Uji menyeluruh

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | **Rute melawan arah di lima tempat:** Probolinggo (236 m), Pangkalpinang (232 m), Tegal (157 m), Tuban (47 m), dan Dumai (27 m). Di Bekasi dan Yogyakarta arah di datanya juga salah, tapi tidak ada rute uji yang lewat. Jalannya melingkar, dan garisnya di paket peta melewati titik yang sama dua kali. Skrip koreksi arah membiarkannya sejak T32.2. [T41.1](../T41.1-jenis-jalan-belokan/BUGS.md) nomor 1 mencatat dua tempat saja, paling jauh 47 m. | Pemeriksaan arah untuk tiga gaya baru | fixed | Garis satu arah dipotong di titik yang dilewati dua kali. Daftar koreksi bertambah tepat 7, tidak ada yang hilang. 472 rute di sekitar tujuh tempat itu dicari dengan lima gaya: 182 hasil melawan arah jadi 0, dan tidak ada yang jadi putus. |
| 2 | Angka ketinggian di grafik tanjakan bertumpuk di layar 320 dp dengan huruf 200% ([T41.9](../T41.9-jalan-lebih-pendek/BUGS.md) nomor 1). | Temuan T41.9 | fixed | Angka yang akan menutupi angka di bawahnya tidak ditulis. |
| 3 | Panduan di aplikasi tidak menyebut Buat rute sama sekali. Tips di tab Rute hanya menyebut file GPX. | Pengecekan panduan | fixed | Topik baru "Buat rute sendiri". Tipsnya menyebut keduanya. |
