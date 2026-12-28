# Bug & temuan T35.3

| ID | Status | Temuan | Rencana |
|---|---|---|---|
| B1 | fixed | Posisi mendatar: di Rute, dua tombol bawah dan bar menyisakan ruang sangat sedikit untuk daftar. Belum dibandingkan dengan bar lama. | Dibetulkan di T36.5: tombol ikut digulir bersama daftar |
| B2 | fixed | Tombol Ride tidak berfungsi di halaman yang dibuka dari Beranda (Sensor, Peta, Backup). `navigateToTopLevel` menyimpan halaman itu atas nama Beranda lalu memulihkannya. Sudah ada sebelum T35.3. | Dibetulkan di T36.1, diuji di emulator |
