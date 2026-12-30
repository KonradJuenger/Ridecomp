# Bug & temuan T35.2

| ID | Status | Temuan | Rencana |
|---|---|---|---|
| B1 | fixed | StrictMode `DiskReadViolation` saat peta pertama tampil: `MapEngine.prepareView` memanggil `MapLibre.getInstance` yang membaca SharedPreferences di thread utama. Bukan dari T35.2, berlaku di semua halaman peta. Tidak terlihat oleh pengguna. | Dibetulkan di T36.8: path itu dibaca di thread IO sebelum `MapLibre.getInstance` |
