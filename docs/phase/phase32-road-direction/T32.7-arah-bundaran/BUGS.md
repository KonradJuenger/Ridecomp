# Bug & temuan — T32.7 Arah bundaran

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Bundaran bisa dilewati melawan arah ([T32.6](../T32.6-sambungan-pendek/BUGS.md) nomor 7). | Pemeriksaan 38 provinsi | fixed | 2.641 koreksi untuk bundaran di `oneway-fixes.bin`. |
| 2 | Satu bundaran di Jawa Barat (`-6.52333, 108.01023`) terlewat oleh skrip: ada jalan yang melewatinya tanpa terputus di OSM, jadi garisnya tidak bisa dipotong di situ. | Pemeriksaan per bundaran | fixed | Garis boleh dipotong di titik temu bundaran dan jalan lain, ada tesnya. |
| 3 | Pembanding di pemeriksaan rute hanya mencari di kotak sampel 5,5 × 5,5 km. Satu rute di Aceh tercatat 2,9 km terlalu pendek, padahal hasil aplikasi (5.598 m) cocok dengan jarak terpendek di OSM tanpa batas itu (5.585 m). | Pelacakan rute Aceh | wontfix | Bukan kesalahan aplikasi. Dicatat di `scripts/maps/README.md`. |
