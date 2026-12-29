# Keputusan Fase 41 — Mesin rute lebih pintar

| ID | Tanggal | Task | Keputusan | Alternatif | Alasan | Oleh |
|---|---|---|---|---|---|---|
| D-319 | 2026-12-29 | Rencana | Rute utama di Buat rute seimbang: jalan kelas menengah didahulukan, jalan nasional dan gang hanya kalau jauh lebih pendek. Fase 41 dikerjakan sebelum Fase 37. Mesinnya tetap offline | Mendahulukan jalan besar, atau jalan kecil; layanan rute online | Jalan besar ramai truk dan bus, jalan kecil banyak belokan. Keduanya tetap bisa dipilih sebagai rute lain. Layanan online mengirim lokasi pengguna keluar (D-266) | pemilik (rute utama), urutan dan cara: usulan agent |
| D-320 | 2026-12-29 | T41.1 | Bobot rute seimbang setelah disetel: provinsi 1,2, perumahan 1,2, `living_street` 1,5, nasional 1,6, `service` 1,7, setapak dan trotoar 5,0, belokan setara 80 m. Dua belokan yang berjarak kurang dari 30 m dihitung satu | Angka awal di rencana; tujuh kombinasi lain | Diukur di 2.370 rute. Angka awal menurunkan jalan nasional hanya dari 11,8% ke 11,3% jarak, kombinasi ini ke 9,7%, dengan belokan sedikit lebih jarang (2,48 → 2,47 per km). Setapak lebih dari 5,0 hampir tidak mengubah apa pun | agent (didelegasikan) |
