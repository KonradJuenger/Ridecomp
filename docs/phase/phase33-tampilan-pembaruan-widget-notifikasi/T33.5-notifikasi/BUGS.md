# Bug & temuan — T33.5 Notifikasi saat ride

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Notifikasi menulis "SMS darurat terkirim" walau semua SMS gagal. Bug lama. | Membaca kode | fixed | Tiga keadaan: terkirim, dicoba lagi, gagal. Ada tesnya. |
| 2 | Live Update tidak pernah aktif di Android 16 ke atas, juga di versi yang sudah beredar. Izin `POST_PROMOTED_NOTIFICATIONS` tidak diminta. Aplikasi percobaan T33.1 memakainya, tapi laporannya tidak menyebutkan. | Emulator Android 17 | fixed | Izin ditambahkan (D-293). |
| 3 | Label "time" tetap berbahasa Inggris saat bahasa app Indonesia dan bahasa HP Inggris. | Emulator Android 11 | fixed | Label diisi dari kode. |
| 4 | Tombol dan teks insiden terpotong di lebar 320 dp. | Emulator Android 11 | fixed | Tombol jadi "SAYA OKE" dan "KIRIM SMS", teks boleh dua baris. |
| 5 | **App tertutup saat mengirim SMS darurat.** `SmsManager.divideMessage` melempar `SecurityException: getGroupIdLevel1` di luar `try` (`AndroidSmsGateway.kt:46`). Terjadi kalau sistem punya daftar operator tanpa dukungan SMS panjang. Bug lama. | Emulator Android 17, dicocokkan dengan kode sumber Android | open | Belum. Usulan: pecah pesan sendiri kalau sistem menolak. |
| 6 | **SMS darurat tidak terkirim di emulator Android 8.** Sistem meminta izin `READ_PHONE_STATE`, yang tidak dideklarasikan app. Bug lama. | Emulator Android 8 | open | Belum. Izin baru yang sensitif, perlu keputusan pemilik. |
| 7 | **App bisa tertutup di Android 8 sampai 10** saat status GPS berubah, misalnya GPS dimatikan. `LocationListener` ditulis sebagai lambda, padahal di Android lama tiga metodenya wajib ada (`AndroidLocationSource.kt:43`). Terjadi dua kali di emulator Android 8. Bug lama. | Emulator Android 8 | open | Belum. Usulan: pakai `LocationListenerCompat` dari `androidx.core` yang sudah terpasang. |
