---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.6-ringkasan-rekor
Related: -
---

# Feature Report — T36.7: Keselamatan dan Sensor

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.7-keselamatan-sensor`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Keselamatan: kontak jadi daftar dengan hitungan "1 dari 3". Isian nomor baru muncul setelah Tambah kontak diketuk, dan tertutup sendiri setelah kontak masuk. Contoh SMS tampil seperti pesan, di bawah nama pengendara.

Sensor: tiga jenis sensor selalu terlihat, dengan "Belum ada" untuk yang kosong. Cari sensor jadi tombol utama. Hasil pencarian muncul paling atas.

![Keselamatan, isian kontak, Sensor dengan dua sensor, dan Sensor di 320 dp huruf 130%](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:feature-settings`) | `SafetyScreen` | Tata letak baru |
| Presentation (`:feature-sensors`) | `SensorsScreen` | Tata letak baru, tombol cari ikut digulir di posisi mendatar |
| Presentation (`:app`) | `RideCompApp` | Tinggi menu bawah tidak dihitung dua kali saat keyboard terbuka |
| Presentation (`:ui-common`) | `ic_bluetooth` | Ikon baru |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Pemindaian BLE tidak diubah: tetap berhenti sendiri dan saat halaman ditinggalkan.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Nomor kontak tetap disamarkan di daftar.

## 6. Hasil testing
- Tidak ada test baru: ViewModel tidak berubah dan test lamanya lulus. Perubahannya hanya tampilan.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL pada kode akhir.
- Emulator Android 17: 360 dp gelap dan terang, 320 dp huruf 130%, Sensor posisi mendatar. Alur yang dicoba: tambah kontak dengan mengetik, nomor salah, buka buku telepon, cari dan hentikan pindai, pasangkan dua sensor simulasi, dialog lupakan sensor.
- Code review: 3 catatan kecil, tanpa perubahan kode. Isian kontak ikut tertutup kalau kontak lain dihapus, tetapi ketikannya tidak hilang. Power memang selalu dihitung dari kecepatan kalau tidak ada power meter. Halaman lain yang kena perubahan keyboard (editor workout dan editor kartu) sudah dibuka dengan keyboard dan tampil benar.
- Belum dilihat di layar: memilih kontak dari buku telepon (buku telepon emulator kosong), kirim SMS uji, tiga kontak penuh, sensor Bluetooth sungguhan, HP fisik. Dua sensor di gambar saya isi sendiri di database emulator.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru. Validasi nomor tidak berubah.

## 8. Penyimpangan dari mockup
- Isian nama tidak punya teks bantuan "Isi namamu". Komponennya belum mendukung, dan judulnya sudah jelas.

## 9. Risiko & bug yang diketahui
- B1 di [BUGS.md](BUGS.md): celah kosong di atas keyboard. Sudah dibetulkan.

## 10. Cara menguji
1. Setelan, Keselamatan, Tambah kontak, ketik nomor, Tambah nomor.
2. Setelan, Sensor, Cari sensor.
