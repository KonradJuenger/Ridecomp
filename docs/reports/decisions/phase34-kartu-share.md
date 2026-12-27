# Keputusan — Fase 34: Redesign kartu share

Indeks: [../DECISIONS.md](../DECISIONS.md)

| ID | Tanggal | Task | Keputusan | Alternatif | Alasan | Oleh |
|---|---|---|---|---|---|---|
| D-296 | 2026-12-28 | Mockup Fase 34 | Halaman share memakai arah B: galeri dulu, lalu halaman atur dengan tumpukan kartu yang dilempar kiri atau kanan. | Alat di samping kartu (A); warna halaman mengikuti kartu dengan semua alat di satu layar (C) | Ada 36 desain, lebih enak dilihat sekaligus. | pemilik |
| D-297 | 2026-12-28 | Mockup Fase 34 | Warna tua ala jersey tim dengan garis terang sebagai aksen. | Latar oranye penuh; pastel | Oranye terlalu mencolok di media sosial, pastel terlalu lembut untuk aplikasi olahraga. | pemilik |
| D-298 | 2026-12-28 | Mockup Fase 34 | Font Outfit ikut di APK. | Unbounded; Bricolage Grotesque; font bawaan Android | Pilihan pemilik. Lisensi OFL membolehkan. | pemilik |
| D-299 | 2026-12-28 | Rencana Fase 34 | Logo RideComp selalu tampil dan hanya bisa digeser. 16 stiker transparan lama tetap ada, lima desain lama lain dihapus. Mengubah isi galeri D-100. | Logo bisa disembunyikan; semua desain lama dihapus | Stiker lama dibuat dari referensi pemilik di Strava. | pemilik |
| D-300 | 2026-12-28 | Rencana Fase 34 | Tombol langsung Instagram dan WhatsApp diganti satu tombol Bagikan. | Tombol langsung tetap ada | Layar lebih lega. Kedua aplikasi tetap ada di daftar Bagikan. | pemilik (mockup B) |
| D-301 | 2026-12-28 | T34.1 | Buram untuk efek kaca dihitung sendiri di gambar 270×480 lalu dibesarkan, di semua versi Android. | `RenderEffect` di Android 12 ke atas dan cara lain untuk versi lama | Satu kode dan satu hasil di semua HP. Sekitar 3 ms di emulator Android 8. | agent (delegasi) |
| D-302 | 2026-12-28 | T34.1 | Kartu baru digambar langsung ke gambar dengan koordinat tetap. | Tetap memakai susunan Compose lalu ditangkap | 36 thumbnail bisa dibuat di luar thread utama, dan hasil akhir pasti sama dengan pratinjau. | agent (delegasi) |
| D-303 | 2026-12-28 | T34.4 | Angka posisi di kode gambar kartu (`ui/share/Card*.kt`) boleh ditulis langsung (`RULE-EXCEPTION` KT-06). | Semua angka jadi konstanta bernama | Angka itu koordinat mockup. Ratusan nama konstanta yang dipakai sekali membuat kode lebih sulit dicocokkan dengan mockup. | agent (delegasi) |
