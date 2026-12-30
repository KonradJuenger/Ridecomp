# Bug & temuan — T32.5 Batas petak

Angka berasal dari 11.850 rute sampel di 38 provinsi, sesudah perbaikan T32.5. 955 rute punya titik gagal yang bisa dilacak.

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Jalan putus di batas petak karena kedua bagiannya berselisih lebih dari 1,2 m. | Laporan pengguna, Gresik | fixed | Ujung di batas petak disambung ke pasangannya (`TileEdges`). |
| 2 | Sambungan jalan di bawah 6 m tidak ada di paket peta, umumnya jembatan kecil dan ujung jalan di dekat simpang. Penyebab 778 dari 955 rute gagal (81%). Pembuat peta membuang potongan garis yang terlalu pendek. Sama dengan [T32.3](../T32.3-pasang-koreksi/BUGS.md) nomor 2, tapi terjadi di semua daerah. | Pemeriksaan 38 provinsi | fixed di [T32.6](../T32.6-sambungan-pendek/REPORT.md) | Daftar sambungan dari OSM. Melonggarkan jarak sambung dari 3 ke 5,5 m sudah dicoba dan ditolak: rute memutar turun 911 → 287, tapi rute yang menembus jalan yang tidak tersambung naik 142 → 515. |
| 3 | Ujung jembatan yang bertemu tengah jalan lurus tidak disambung. Penyebab sekitar 52 rute, 28 di antaranya satu jembatan di Jakarta. | Pemeriksaan 38 provinsi | fixed di [T32.6](../T32.6-sambungan-pendek/REPORT.md) | Titik temunya masuk daftar yang sama. |
| 4 | 106 rute lebih dari 50 m lebih pendek dari hitungan OSM (105 sebelum T32.5). 6 karena pembandingnya dibatasi kotak sampel. 63 cocok dengan jalan yang di OSM satu arah atau tertutup. 36 belum pasti, 1 tidak bisa dicek. | Pemeriksaan 38 provinsi | fixed di [T32.6](../T32.6-sambungan-pendek/BUGS.md) | Sambungan yang salah dibetulkan. Yang melawan arah semuanya bundaran, masih open di sana (nomor 7). |
| 5 | Sekitar 120 rute gagal walau jalannya ada di paket dan tingkatnya sama. Dugaan: titik awal atau tujuan menempel ke jalan satu arah di sebelahnya. | Pemeriksaan 38 provinsi | fixed di [T32.6](../T32.6-sambungan-pendek/BUGS.md) nomor 5 | Titik di simpang berlaku untuk semua jalan di simpang itu. |
| 6 | Versi pertama `route-samples` mengambil rute di luar batas paket, di Singapura, dan di Timor Leste, jadi angkanya terlalu buruk. | Pengecekan hasil | fixed | Tempat dipilih di dalam batas paket dan di dalam Indonesia. |
| 7 | Gradle tidak menjalankan ulang `RouteSamplesTest` kalau hanya `samples.tsv` yang berubah, jadi hasil lama terbaca lagi. | Pengecekan hasil | fixed | Jalankan dengan `--rerun`, dicatat di `scripts/maps/README.md`. |
