# Bug & temuan — T30.8 Perbaikan landing page di HP

"fixed" berarti sudah diperbaiki di branch, belum tayang di situs.

| # | Temuan | Sumber | Status | Penyebab dan perbaikan |
|---|---|---|---|---|
| 1 | Gambar HP hitam menutupi judul saat halaman baru dibuka. | Pemilik | fixed | Elemen HTML tampil di pojok kiri atas sebelum adegan 3D memindahkannya. Sekarang tersembunyi sampai gambar pertama. |
| 2 | Teks menyatu dengan latar di mode gelap. | Pemilik | fixed | `color-scheme:light` tidak menolak mode gelap paksa di browser: teks dibalik, gambar 3D tidak. Diganti `only light`. |
| 3 | Scroll harus berkali-kali. | Pemilik | fixed | Tur setinggi 6 layar dengan gambar yang diam, dan grafik menangkap usapan miring. Langkah tur jadi 60% layar, grafik digeser dari sepedanya. |
| 4 | Pembukaan lag. | Pemilik | fixed, perlu dicek di HP | Kompilasi shader menahan halaman, dan penyesuaian kelancaran dihitung per gambar sehingga makin lambat HP-nya makin lama menunggu. Sekarang kompilasi berjalan di samping dan hitungannya per waktu. |
| 5 | Titik tengah tombol di langkah "Pengingat minum" tidak bisa ditekan. | Uji | fixed | Teks langkah berikutnya yang transparan menutupinya. |
| 6 | Teks langkah terakhir tur hampir hilang saat bilah alamat browser menyusut. | Uji | fixed | Langkah dihitung dari `innerHeight`, padahal tingginya memakai `svh`. |
