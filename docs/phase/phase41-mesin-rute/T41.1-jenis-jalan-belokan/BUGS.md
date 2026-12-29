# Bug & temuan — T41.1 Jenis jalan dan belokan

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Dua putaran kecil di halaman gedung dilewati melawan arah: Tuban (`-6.87788, 112.02467`, 47 m) dan Dumai (`1.65792, 101.43392`, 27 m). Kena 3 dari 23.700 rute sampel, sama di mesin lama dan baru. Keduanya termasuk 15 garis yang dibiarkan skrip koreksi arah sejak T32.2, karena jalannya melingkar dan kembali ke titik yang sama sehingga tempat memotongnya tidak pasti. | Pemeriksaan arah terhadap OSM | open | Skrip bisa memotong garis di titik yang dilewati dua kali. Dikerjakan saat daftar koreksi dibuat ulang, dampaknya paling jauh 47 m. |
| 2 | Rute yang diperiksa terhadap OSM sebelum ini hanya dibandingkan panjangnya. Rute seimbang memang lebih panjang, jadi cara itu tidak bisa menemukan arah yang salah. | Persiapan pemeriksaan | fixed | Setiap ruas rute dibandingkan dengan arah jalan OSM di bawahnya. Kontrol: rute yang sengaja dibalik langsung ketahuan (672 dari 1.186 rute kontrol). |
