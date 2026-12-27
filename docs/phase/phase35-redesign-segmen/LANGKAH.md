# Langkah pengerjaan Fase 35

Rencana: [PHASE-PLAN.md](PHASE-PLAN.md). Dikerjakan langsung di satu sesi, satu branch per task, test ditulis lebih dulu.

## Yang paling mungkin salah
- Segmen dilewati dua kali dalam satu ride: yang terakhir adalah putaran terakhir.
- Waktu terakhir sama persis dengan rekor lama: tulis "+0:00", tanpa "Rekor baru".
- Ride lama yang lebih cepat diimpor belakangan: tanda rekor pada ride terakhir tidak berlaku lagi.
- Selisih harus cocok dengan dua waktu yang tampil, karena waktu dipotong ke detik penuh.
- Isi paling bawah halaman utama tertutup tombol Ride.

## T35.1 Daftar segmen (`feature/T35.1-daftar-segmen`)
- [x] `:core` `SegmentSummary` ditambah `lastElapsedS`, `lastRiddenAtMs`, `isLastPr`, serta `lastGapS` dan `isNewRecord`. Test di `SegmentSummaryTest`.
- [x] `:data` query daftar membawa effort terakhir dan urutan baru. Test di `RankedEffortsTest` (perangkat).
- [x] `:ui-common` `relativeDay` dipakai bersama Riwayat dan Segmen.
- [x] `:feature-training` `SegmentShapeViewModel` dan kartu segmen baru, dengan preview terang dan gelap.

## T35.2 Detail segmen (`feature/T35.2-detail-segmen`)
- [ ] State detail ditambah sumber peta dan effort terakhir. Test di `SegmentViewModelsTest`.
- [ ] Peta atau garis jalur, kartu rekor, tiga angka, grafik dengan garis rekor, lima waktu tercepat.
- [ ] Menu titik tiga berisi "Hapus segmen".

## T35.3 Bottom nav (`feature/T35.3-bottom-nav`)
- [ ] Ikon baru: kalender, batang, pin, slider (garis dan penuh), speedometer.
- [ ] `RideCompBottomNav` jadi kartu dengan tombol Ride menonjol.
- [ ] Ruang bawah di lima halaman utama. Uji di 320 dp dan font besar.

Setiap task: `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug`, uji emulator, `REPORT.md`, `STATUS.md`, `MEMORY.md`.
