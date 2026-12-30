---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.2, T34.3
Related: T34.5, T34.6, T34.7, D-297, D-298, D-302, D-303
---

# Laporan — T34.4: Delapan desain Kartu dan font Outfit

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.4-kartu-baru`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
Delapan desain Kartu sudah bisa digambar dalam ukuran Story dan Kotak. Halaman share di aplikasi belum berubah, desain ini dipasang di T34.7.

## Perubahan
| Bagian | Isi |
|---|---|
| `CardPieces`, `CardBuilder`, `CardScene` | Mesin gambar: teks, baris, rute, foto, sudut, posisi elemen. Koordinat kartu selalu 360 satuan lebar. |
| `CardDesigns`, `CardCharts` | Garis jalur, Puncak, Nomor lomba, Kartu jalan, Warna kecepatan, Grafik, Papan split, Rekor. Rute datar memakai grafik cermin. |
| `CardRenderer` | Membuat gambar di luar layar. Thumbnail, pratinjau, dan PNG memakai kode yang sama. |
| Font | `outfit.ttf` 111 KB, lisensi OFL masuk layar lisensi. |
| `ShareColors.fill` | Bidang di latar tua sekarang mempertahankan rona warnanya. Sebelumnya jadi keabu-abuan. |

## Bug yang ditemukan saat uji
Compose tidak merapatkan baris di bawah tinggi asli font, jadi semua teks duduk terlalu rendah dibanding mockup. Tinggi teks sekarang dihitung sendiri di `CardType.text`.

## Test
`CardRenderTest` di emulator Android 8: 5 test lulus. Isinya 8 desain × 2 ukuran, rute 1.234 km dengan judul 69 huruf, rute datar, foto dengan blend, latar putih, dan sudut transparan. Setiap elemen dicek berada di dalam kartu dan logo selalu ada. Hasilnya dilihat satu per satu dan dibandingkan dengan `mockup/kartu.png`.

`CardRenderTest` ditulis setelah kode gambarnya, karena yang dinilai adalah tampilannya. Test lisensi ditulis lebih dulu.

`./gradlew ktlintCheck detekt test lint`: BUILD SUCCESSFUL.

## Keamanan
Tidak ada izin, komponen, atau dependency baru. Kartu tidak memuat koordinat atau nama lokasi dari GPS.

## Belum diuji
Bahasa Indonesia, mil, dan font selain Outfit di gambar kartu. Dikerjakan di T34.9.
