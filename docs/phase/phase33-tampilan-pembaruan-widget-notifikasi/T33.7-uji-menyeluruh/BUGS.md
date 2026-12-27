# Bug & temuan — T33.7 Uji menyeluruh

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | **Progres rute melompat saat pengendara menjauh dari rute.** Di rute pulang-pergi atau melingkar, titik terdekat dari jauh bisa ada di bagian lain. Jarak tersisa di layar ride, widget, dan notifikasi ikut salah sampai app menyatakan keluar rute (10 detik), lalu tertahan di angka itu sampai kembali ke rute. Bug lama. | Membaca kode untuk kasus 8 | fixed | Progres berhenti kalau jarak ke rute lebih dari 50 m. Ada tesnya. Akibatnya, saat GPS meleset lebih dari 50 m progres diam sampai posisinya membaik. |
