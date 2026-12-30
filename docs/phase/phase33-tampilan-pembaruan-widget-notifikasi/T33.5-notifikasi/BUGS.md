# Bug & temuan — T33.5 Notifikasi saat ride

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Notifikasi menulis "SMS darurat terkirim" walau semua SMS gagal. Bug lama. | Membaca kode | fixed | Tiga keadaan: terkirim, dicoba lagi, gagal. Ada tesnya. |
| 2 | Live Update tidak pernah aktif di Android 16 ke atas, juga di versi yang sudah beredar. Izin `POST_PROMOTED_NOTIFICATIONS` tidak diminta. Aplikasi percobaan T33.1 memakainya, tapi laporannya tidak menyebutkan. | Emulator Android 17 | fixed | Izin ditambahkan (D-293). |
| 3 | Label "time" tetap berbahasa Inggris saat bahasa app Indonesia dan bahasa HP Inggris. | Emulator Android 11 | fixed | Label diisi dari kode. |
| 4 | Tombol dan teks insiden terpotong di lebar 320 dp. | Emulator Android 11 | fixed | Tombol jadi "SAYA OKE" dan "KIRIM SMS", teks boleh dua baris. |
| 5 | **App tertutup saat mengirim SMS darurat.** `SmsManager.divideMessage` melempar `SecurityException: getGroupIdLevel1` di luar `try` (`AndroidSmsGateway.kt:46`). Terjadi kalau sistem punya daftar operator tanpa dukungan SMS panjang. Bug lama. | Emulator Android 17, dicocokkan dengan kode sumber Android | fixed | App memotong pesannya sendiri kalau sistem menolak (`smsParts`, ada tesnya). Diuji di emulator Android 17: sistem menolak, SMS terkirim, app tetap hidup. |
| 6 | **SMS darurat tidak terkirim di emulator Android 8.** Sistem meminta izin `READ_PHONE_STATE`, yang tidak dideklarasikan app. Bug lama. | Emulator Android 8 | fixed | Izin Telepon diminta bersama izin SMS, hanya di Android 8.0 (D-294). Diuji di emulator Android 8: SMS uji dan SMS insiden terkirim. |
| 7 | **App bisa tertutup di Android 8 sampai 10** saat status GPS berubah, misalnya GPS dimatikan. `LocationListener` ditulis sebagai lambda, padahal di Android lama tiga metodenya wajib ada (`AndroidLocationSource.kt:43`). Terjadi dua kali di emulator Android 8. Bug lama. | Emulator Android 8 | fixed | Memakai `LocationListenerCompat`. Diuji di emulator Android 8: GPS dimatikan dan dinyalakan di tengah ride, app tetap hidup. |
| 8 | Widget membaca seluruh titik rute dari database tiap menit selama ride. | Code review | fixed | Dibaca sekali per ride, ada tesnya. |
| 9 | Rilis tanpa keterangan tersimpan sebagai teks "null". Tidak terlihat pengguna. | Code review | fixed | Disimpan kosong. |
| 10 | Catatan rilis: emoji gabungan terpecah dan gambar meninggalkan tanda seru. | Code review | fixed | Ada tesnya. |

## Code review Fase 33 (2026-12-27)
Sepuluh temuan. Selain nomor 8 sampai 10 di atas, tiga lagi dibereskan: aturan izin Android 8.0 kini satu sumber (`SafetyConfig.PHONE_PERMISSION_SDK`), izinnya tercatat (D-294), dan judul bagian catatan rilis jadi konstanta.

Yang tidak diubah:
- **Notifikasi dikirim ulang tiap detik saat dijeda.** Keliru: isi yang sama tidak dikirim ulang, dan waktu bergerak berhenti saat dijeda.
- **Kartu pembaruan tidak menghitung ulang saat layar atau ukuran huruf berubah.** Keliru: Android membuat ulang layarnya, jadi hitungannya mulai dari awal.
- **Nama seperti "Google Drive" jadi huruf kecil di kalimat kartu.** Batas yang sudah diketahui; format catatan rilis melarang nama di kata pertama.
- **Potongan SMS buatan app lebih pendek dari yang mungkin.** Disengaja: isi SMS insiden memuat tanda ±, jadi batas pendek memang berlaku.
