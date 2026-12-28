---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.1-beranda
Related: -
---

# Feature Report — T36.2: Latihan dan Rencana latihan

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.2-latihan`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Tab Latihan langsung menampilkan empat tujuan yang bisa diketuk. Rencana latihan dan workout jadi baris berikon. Jam pengingat muncul hanya saat pengingat menyala. Tiap rencana punya grafik waktu latihan per minggu.

![Latihan dan rencana](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `PlanWeek.totalMin` | Jumlah menit satu minggu |
| Presentation (`:feature-training`) | `GoalUi` (baru), `TrainingUi` | Ubin tujuan, bagian Program dan Lainnya |
| Presentation (`:feature-training`) | `PlansUi` | Grafik per minggu, satu skala untuk semua rencana |
| Presentation (`:ui-common`) | `SwitchRow` | Bisa diberi ikon di depan |
| Presentation (`:ui-common`) | `FutureDatePicker` | Tanggal yang sudah lewat tidak dipilih otomatis |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource berat.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Sembilan teks yang tidak dipakai lagi dihapus. Ada preview untuk keadaan tanpa tujuan.

## 6. Hasil testing
- Test baru: 1 di `PlanUseCasesTest` (menit per minggu dari rencana asli). Lulus.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL.
- Emulator Android 17: 360 dp gelap dan terang, 320 dp gelap dengan huruf 130%. Alur yang dicoba: buka dan batal pilih tanggal event, pilih tujuan, ganti tujuan, nyalakan dan matikan pengingat, ikuti rencana.
- Code review: 5 temuan. Dua diperbaiki: tanggal event yang tersimpan sekarang muncul lagi saat mengganti tujuan (dicek di emulator), dan tiga import tak terpakai dibuang. Tiga ditolak: ikon panah turun dan hilangnya teks pembuka rencana sesuai mockup yang disetujui; grafik tanpa label pembaca layar karena keterangan minggu dan jumlah ride ada sebagai teks.
- Setelah perbaikan review, yang diulang hanya ktlint, detekt, test `:ui-common` dan `:feature-training`, serta build debug. Semua lulus.
- Belum dilihat di layar: analisis beban latihan dengan data, HP fisik.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru.

## 8. Penyimpangan dari mockup
- Baris Rencana latihan tidak menyebut jumlah rencana, supaya teksnya tidak salah kalau rencana bertambah.
- Grafik rencana yang sedang diikuti berwarna hijau sampai minggu ini dan abu-abu sesudahnya. Ini menggantikan titik-titik kemajuan yang lama.

## 9. Risiko & bug yang diketahui
- Pemilih tanggal dan jam masih bergaya lama. Dikerjakan di T36.9.

## 10. Cara menguji
1. Buka Latihan tanpa tujuan, ketuk satu ubin.
2. Buka Rencana latihan, ikuti satu rencana, lalu kembali.
