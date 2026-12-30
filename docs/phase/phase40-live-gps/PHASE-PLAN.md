# Rencana Fase 40 — Live GPS lewat web

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 40 — Live GPS lewat web

**Hasil/tujuan:** Berbagi posisi lewat tautan sementara dengan data terenkripsi.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai. Urutan fase disetujui pemilik 2026-12-28 (D-314). Rencana ini menunggu persetujuan pemilik.

**Terkait:** [11-SECURITY-RULES](../../core/11-SECURITY-RULES.md), [server token Strava](../phase05-strava/PHASE-PLAN.md) (D-82), SMS darurat ([12-FEATURE-SPECS](../../core/12-FEATURE-SPECS.md) §5).


## Belum boleh dikerjakan
[PRD](../../core/01-PRD.md) §4.4 menolak LiveTrack lewat server dan server untuk data pengguna. **T40.1 menghasilkan dokumen ancaman, lalu pemilik memutuskan apakah batas itu dicabut.** Tidak ada kode sebelum keputusan itu.

## Yang dilihat pengguna
1. Saat ride, pengendara menekan **Bagikan posisi**, membaca peringatan singkat, memilih durasi, lalu mengirim tautan lewat WhatsApp atau app lain.
2. Penerima membuka tautan di browser tanpa akun dan melihat titik posisi serta kapan terakhir diperbarui.
3. Selama berbagi, layar ride dan notifikasi menampilkan tanda **Posisi dibagikan**, jumlah penonton, dan tombol **Hentikan**.
4. Tautan mati saat ride disimpan, dihentikan, atau durasinya habis.

## Siapa yang bisa menyalahgunakan
| # | Ancaman | Pengaman |
|---|---|---|
| 1 | Penguntit menebak tautan | Id acak 128 bit, batas percobaan, dan jawaban yang sama untuk id salah atau mati |
| 2 | Tautan diteruskan ke orang jahat | Jumlah penonton terlihat, cabut seketika, tautan baru tiap ride. **Tidak bisa dicegah penuh** |
| 3 | Orang mencari rumah pengendara | Posisi tidak dikirim di sekitar titik mulai dan tempat yang ditandai. Pusat area digeser acak supaya rumah tidak bisa dihitung dari tepinya |
| 4 | Pencuri mengincar sepeda atau tempat sepi | Tanpa nama, foto, merek sepeda, rute tujuan, dan jejak. Pilihan tunda posisi |
| 5 | Server diretas atau penyedia mengintip | Posisi dienkripsi di HP. Kunci hanya di bagian tautan setelah `#`, yang tidak dikirim browser ke server |
| 6 | Orang lain mengirim posisi palsu | Kunci tulis terpisah, hanya ada di HP pengendara. Server menyimpan hash-nya |
| 7 | Data lama bocor | Hanya posisi terakhir yang disimpan, dihapus saat sesi berakhir |
| 8 | Pasangan atau orang lain memantau diam-diam lewat HP korban | Mati secara bawaan, tidak bisa mulai otomatis, notifikasi tidak bisa disembunyikan, berhenti bersama ride |
| 9 | Server dibanjiri permintaan | Batas ukuran, batas laju, batas sesi, dan tombol mati global |
| 10 | Halaman web disusupi | Tanpa skrip pihak ketiga, CSP ketat, `no-referrer`, `noindex` |

Ini mengurangi risiko, tidak menghapusnya. Peringatan sebelum berbagi harus mengatakan hal yang sama.

**Yang masih terlihat pihak lain:** Cloudflare melihat IP dan waktu akses. Penyedia peta melihat IP penonton dan area peta yang dibuka. Ini ditulis di kebijakan privasi.

## Rancangan teknis
- **Server:** Cloudflare Worker terpisah dari server Strava, satu Durable Object per sesi. Paket gratis 100.000 permintaan per hari, cukup untuk kira-kira 200 jam ride per hari dengan satu penonton. Angka ini diverifikasi di T40.1.
- **Enkripsi:** AES-256-GCM bawaan Android dan browser. Waktu dan nomor urut ikut dienkripsi, jadi posisi lama tidak bisa diputar ulang. Tanpa dependency baru di app.
- **Pengiriman:** posisi terbaru tiap 15 detik, 60 detik saat baterai rendah. Tanpa sinyal, posisi lama tidak diantre. Kegagalan jaringan tidak pernah mengganggu rekaman.
- **Pemilik resource:** `RecordingService`. Saat tidak merekam, tidak ada pengiriman.
- **Halaman web:** satu halaman statis dengan MapLibre yang ikut dipaketkan. Kalau posisi lebih lama dari 2 menit, halaman menulis "Terakhir terlihat ..." dan tidak menampilkannya seolah langsung.

**Alternatif yang ditolak:** mengirim SMS berkala (berbayar dan tidak realtime), Firebase (dilarang DEP-03), dan server yang menyimpan posisi tanpa enkripsi (satu kebocoran membuka semua pengguna).

## Daftar task
- [ ] T40.1 Dokumen ancaman, perhitungan biaya, dan usulan perubahan PRD serta aturan keamanan. **Gerbang: keputusan pemilik.**
- [ ] T40.2 Mockup: berbagi, peringatan, tanda di layar ride, area tersembunyi, dan halaman web.
- [ ] T40.3 Server: sesi, kedaluwarsa, pencabutan, pembatasan, tombol mati, dan test.
- [ ] T40.4 `:core`: enkripsi, area tersembunyi, tunda posisi, dan aturan sesi.
- [ ] T40.5 Pengiriman dari `RecordingService`.
- [ ] T40.6 Halaman web.
- [ ] T40.7 Layar berbagi, notifikasi, dan Setelan.
- [ ] T40.8 Uji serangan sesuai tabel ancaman, uji baterai, dan kebijakan privasi. **Gerbang: temuan High atau Critical menahan rilis.**
- [ ] T40.9 Uji terbatas dengan beberapa orang, lalu laporan dan panduan pengguna.

## Kasus yang harus benar
| # | Kasus | Yang terjadi |
|---|---|---|
| 1 | Tautan dibuka setelah ride selesai, dicabut, atau kedaluwarsa | Halaman "Tautan tidak berlaku", tanpa posisi. |
| 2 | App mati saat berbagi | Server menghapus sesi saat durasi habis. |
| 3 | App pulih setelah mati | Berbagi tidak menyala lagi sendiri. Pengendara ditanya. |
| 4 | Ride mulai dan berakhir di rumah | Posisi di sekitar rumah tidak pernah keluar dari HP. |
| 5 | Isi database server dibaca | Tidak ada koordinat yang terbaca. |
| 6 | WhatsApp membuat pratinjau tautan | Tidak ada posisi yang bocor, dan tidak dihitung penonton. |
| 7 | Tanpa sinyal 10 menit | Halaman menulis kapan terakhir terlihat. Rekaman utuh. |
| 8 | Kuota server habis | Pengendara diberi tahu bahwa berbagi berhenti. Rekaman utuh. |
| 9 | Kirim posisi dengan kunci tulis salah | Ditolak. |
| 10 | Fase 37: ride dilanjutkan setelah selesai | Tautan lama tetap mati. Perlu tautan baru. |
| 11 | Insiden terdeteksi | SMS darurat tetap jalan sendiri, tidak bergantung pada fitur ini. |
| 12 | Log app dan server | Tanpa koordinat, tautan, atau kunci. |

## Di luar lingkup
Peta grup, daftar pengguna di sekitar, profil publik, obrolan, riwayat posisi, berbagi di luar ride.

## Keputusan yang ditunggu
Semua diputuskan setelah T40.1:
1. Cabut batas PRD §4.4 atau tidak.
2. Durasi terlama: usulan 12 jam.
3. Radius area tersembunyi: usulan 500 m.
4. Pilihan tunda posisi 0, 5, atau 15 menit: usulan ada, bawaan 0.
5. Alamat web: subdomain gratis `workers.dev` atau domain sendiri.

## DoD
- Semua kasus di atas punya unit test atau bukti uji, dicatat per nomor di laporan task.
- `./gradlew ktlintCheck detekt lint test koverVerify` lulus.
- Test server lulus.
- Semua ancaman di tabel punya hasil uji. Risiko sisa ditulis dan diterima pemilik.
- Kebijakan privasi, SEC-NET-03, dan threat model diperbarui sebelum dibuka ke pengguna.
