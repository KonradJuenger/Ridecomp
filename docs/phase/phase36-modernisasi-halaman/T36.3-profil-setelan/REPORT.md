---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.9-dialog
Related: -
---

# Feature Report — T36.3: Profil aktivitas, Ubah profil, dan Ride, layar & baterai

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.3-profil`
**Status:** Menunggu review pemilik

## 1. Ringkasan
- Ketiga halaman punya tombol kembali dan kartu dengan jarak tepi yang sama dengan halaman lain.
- Profil aktivitas: kartu berikon. Duplikat dan Hapus pindah ke titik tiga. Hapus hanya ada di profil buatan sendiri.
- Ubah profil dan Ride, layar & baterai: satu baris per pengaturan dengan nilainya di kanan. Ketuk baris, pilihannya muncul dari bawah.
- Pengingat minum dan makan: menit dan km jadi satu daftar. Dulu harus memilih Waktu atau Jarak lebih dulu (D-312).
- Penjelasan panjang (ride panjang, pengumuman suara) pindah ke lembar pilihannya.

![Profil aktivitas, ubah profil, ride layar dan baterai, pilihan dibuka](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:ui-common`) | `ChoiceRow` | Baris pengaturan dengan lembar pilihan |
| Presentation (`:ui-common`) | `SwitchRow`, `RideCompTextField`, `IconSquareButton`, `OverflowMenu`, `ic_home` | Garis bawah, teks contoh saat kosong, titik tiga tanpa kotak di dalam baris |
| Presentation (`:ui-common`) | `ListRow` | Dihapus, tidak dipakai lagi |
| Presentation (`:feature-ride`) | `ActivityProfilesScreen` | Daftar dan ubah profil |
| Presentation (`:feature-settings`) | `RideSettingsScreen` | Ride, layar & baterai |
| App | `RideCompNavHost` | Tombol kembali |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource berat baru.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. ViewModel dan data yang disimpan tidak berubah.

## 6. Hasil testing
- Tidak ada test baru: perubahannya hanya tampilan. Aturan "memilih km menghapus menit" sudah diuji di `SettingsViewModelsTest`.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL pada kode akhir.
- realme RMX3830: duplikat, ubah, dan hapus profil; halaman data khusus lalu kembali ke umum; pengingat 5 km tetap ada setelah aplikasi ditutup; tema terang; 320 dp huruf 130%; layar diputar saat lembar terbuka. Tidak ada crash.
- Code review: 4 catatan kecil. Satu dibetulkan: keterangan ramalan cuaca kembali menyebut peringatan hujan. Sisanya tidak diubah: nilai di luar daftar tidak bisa dipilih dari aplikasi, dan tiap pilihan pengingat sudah memakai satuan (mnt atau km).

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru. Keterangan ramalan cuaca tetap menyebut lokasi ±1 km dikirim ke Open-Meteo dan kapan.

## 8. Penyimpangan
- Keterangan di bawah sakelar lebih lengkap daripada di mockup (GPS, jeda otomatis, cuaca, garis rute), jadi halamannya sedikit lebih panjang.
- Nama profil bawaan yang belum diganti tampil abu-abu sebagai contoh.

## 9. Risiko & bug yang diketahui
Tidak ada.

## 10. Cara menguji
1. Setelan, Profil aktivitas, titik tiga di Road, Duplikat. Buka salinannya, ubah Lap otomatis, kembali, lalu hapus.
2. Setelan, Ride, layar & baterai, Pengingat minum, pilih 5 km.
