# Keputusan — Fase 33: Tampilan pembaruan, widget, dan notifikasi

Indeks: [../DECISIONS.md](../DECISIONS.md)

| ID | Tanggal | Task | Keputusan | Alternatif | Alasan | Oleh |
|---|---|---|---|---|---|---|
| D-289 | 2026-12-27 | Mockup Fase 33 | Kartu pembaruan memakai gaya B4: dua perubahan dalam satu kalimat, daftar lengkap di Setelan. | Satu baris tanpa isi (A); daftar centang (B); speedometer besar, oranye penuh, ikon per fitur (B1 sampai B3) | B terlalu datar, B1 terlalu ramai. Pemilik memilih B4. | pemilik |
| D-290 | 2026-12-27 | Mockup Fase 33 | Widget memakai bentuk campuran: tiap keadaan punya bentuk sendiri, warna dan sudut tetap satu keluarga. | Satu bentuk untuk semua keadaan (kotak, cincin, atau garis rute) | Pemilik tidak mau tampilannya monoton. | pemilik |
| D-291 | 2026-12-27 | Rencana Fase 33 | Notifikasi gabungan: format bawaan dan Live Update di Android 16 ke atas, tata letak tiga angka di Android 8 sampai 15. Bar hanya untuk progres rute. Mengubah D-173 dan bagian bar per jam di rencana Fase 17. | Format bawaan saja; tata letak khusus saja | Tata letak khusus tidak bisa menjadi Live Update, format bawaan kurang terbaca di Android lama. Usulan agent, disetujui pemilik bersama rencana. | pemilik |
| D-292 | 2026-12-27 | T33.1 | Saat insiden di Android 16 ke atas, notifikasi memakai merah penuh dan berhenti menjadi Live Update sampai insiden selesai. | Tetap Live Update dengan latar biasa | Keadaan darurat harus paling cepat terlihat. Akibatnya chip di status bar hilang selama insiden. Usulan agent, disetujui pemilik. | pemilik |
| D-293 | 2026-12-27 | T33.5 | Menambah izin `POST_PROMOTED_NOTIFICATIONS` supaya notifikasi ride bisa menjadi Live Update di Android 16 ke atas. | Tanpa izin, notifikasi biasa tanpa chip | Rancangan yang disetujui (D-291) tidak jalan tanpa izin ini. Diberikan otomatis, tanpa dialog, dan tidak membuka data apa pun. | agent |
| D-294 | 2026-12-27 | T33.5 | Menambah izin `READ_PHONE_STATE` khusus Android 8.0, diminta bersama izin SMS saat deteksi insiden dinyalakan. | Tanpa izin, lalu memberi tahu pengguna bahwa SMS darurat tidak jalan di Android 8.0 | Android 8.0 menolak mengirim SMS tanpa izin ini, jadi fitur keselamatan tidak berfungsi. Usulan agent; pemilik meminta semua bug diperbaiki. | pemilik |
