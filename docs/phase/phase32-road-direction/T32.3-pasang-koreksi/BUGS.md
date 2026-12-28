# Bug & temuan — T32.3 Pasang koreksi

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | `androidContext()` dipanggil saat modul Koin disusun, dua tes `AppModulesTest` gagal. | Unit test | fixed | Dipanggil saat berkas dibuka. |
| 2 | Potongan jalan yang sangat pendek (sambungan ±4 m, jembatan kecil) tidak ada di paket peta, jadi jalannya terputus dan rute memutar. Di Bandung 20 tempat menjelaskan 110 dari 112 rute yang masih lebih panjang. Satu tempat di Jl. HOS. Cokroaminoto (`-6.91454, 107.59812`) kena 79 rute. | Pengukuran Bandung | open | Belum ada. Usulan: daftar sambungan yang hilang, dibuat dengan cara yang sama. Ditunda, dicatat sebagai keterbatasan di catatan rilis 0.13.1. Ukuran di semua provinsi ada di [T32.5](../T32.5-batas-petak/BUGS.md) nomor 2, dikerjakan di T32.6. |
| 3 | Semua garis, termasuk yang tanpa koreksi, ikut dipotong dan disalin. | Code review | fixed | Garis tanpa koreksi langsung dipakai apa adanya. |
| 4 | Dua koreksi untuk bagian yang sama bisa dijalankan dua kali kalau yang pertama berhenti di tengah ruas. Tidak terjadi di daftar sekarang. | Code review | fixed | Koreksi kedua dilewati, ada tesnya. |
