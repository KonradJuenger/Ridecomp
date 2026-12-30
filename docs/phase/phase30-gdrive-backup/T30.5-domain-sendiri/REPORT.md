---
Phase: phase30-gdrive-backup
Status: done
Depends on: [T30.0](../T30.0-pembuktian-drive/REPORT.md)
Related: [Panduan Google Cloud](../PANDUAN-GOOGLE-CLOUD.md), [Fase 39](../../phase39-event-aplikasi/PHASE-PLAN.md)
---

# Feature Report — T30.5: Situs di domain sendiri

**Tanggal:** 2026-12-30
**Branch:** `feature/T30.5-domain-sendiri`
**Status:** Diterima pemilik 2026-12-30

## Ringkasan
Halaman depan dan kebijakan privasi sekarang ada di https://ridecomp.ai.id/. Alamat lama `wahyurama-creator.github.io/Ridecomp/` dialihkan ke sana. Isi halamannya tidak berubah. Kode app tidak disentuh, tidak ada dependency baru.

## Pengaturan
| Tempat | Isi |
|---|---|
| Rumahweb, Manajemen DNS | A `ridecomp.ai.id` → `185.199.108.153`, `.109.153`, `.110.153`, `.111.153` |
| Rumahweb, Manajemen DNS | CNAME `www` → `wahyurama-creator.github.io` |
| Rumahweb, Manajemen DNS | TXT `_github-pages-challenge-wahyurama-creator`, bukti kepemilikan untuk GitHub. Jangan dihapus. |
| GitHub, akun → Pages | `ridecomp.ai.id` terverifikasi |
| GitHub, repo → Pages | Custom domain `ridecomp.ai.id`, HTTPS diwajibkan. GitHub menambah file `CNAME` di `gh-pages`. |

Nameserver tetap bawaan Rumahweb. Domain habis 30 Desember 2027 dan perpanjangan otomatisnya nonaktif.

## Bukti uji (2026-12-30)
| Dibuka | Hasil | Berakhir di |
|---|---|---|
| `https://ridecomp.ai.id/` | 200 | `https://ridecomp.ai.id/` |
| `http://ridecomp.ai.id/` | 200 | `https://ridecomp.ai.id/` |
| `http://www.ridecomp.ai.id/` | 200 | `https://ridecomp.ai.id/` |
| `https://www.ridecomp.ai.id/` | 200 | `https://ridecomp.ai.id/` |
| `https://ridecomp.ai.id/privacy.html` | 200 | `https://ridecomp.ai.id/privacy.html` |
| `https://ridecomp.ai.id/ride-map.webp` | 200 | `https://ridecomp.ai.id/ride-map.webp` |
| `https://ridecomp.ai.id/google9307168e3a509132.html` | 200 | `https://ridecomp.ai.id/google9307168e3a509132.html` |
| `https://wahyurama-creator.github.io/Ridecomp/` | 200 | `https://ridecomp.ai.id/` |
| `https://wahyurama-creator.github.io/Ridecomp/privacy.html` | 200 | `https://ridecomp.ai.id/privacy.html` |

Sertifikat mencakup `ridecomp.ai.id` dan `www.ridecomp.ai.id`, berlaku sampai 30 Maret 2027 dan diperpanjang GitHub.

## Verifikasi merek Google (2026-12-30)
Penolakan pertama: "Your home page website is not registered to you." Langkah kebijakan privasi ikut error, tanpa keterangan. Keduanya ditinjau Google 2026-12-29.

| Langkah | Hasil |
|---|---|
| Search Console, properti Domain `ridecomp.ai.id` | "Kepemilikan telah diverifikasi", lewat TXT `google-site-verification=…` di Rumahweb. Jangan dihapus. |
| Google Cloud, Branding | Home page, privacy policy, dan authorized domain diganti ke `ridecomp.ai.id`. Tetap sama setelah dimuat ulang. |
| Google Cloud, Verification Center | Permintaan diperbarui. Homepage, privacy policy, dan branding: "in progress". |

Menurut Google, email pertama datang dalam 3 sampai 5 hari dan peninjauan bisa sampai 4 sampai 6 minggu.

## Menunggu
Hasil peninjauan Google, lewat email kontak proyek. Backup Google Drive tetap jalan selama menunggu.
