---
Phase: phase36-modernisasi-halaman
Status: done
Depends on: T36.4-bantuan
Related: -
---

# Bug T36.4

| ID | Bug | Status |
|---|---|---|
| B1 | Judul halaman Strava di setelan berubah jadi "Paling mudah: hubungkan Strava". Sebab: `strava_connect_title` dan `strava_connect` dipakai di dua modul, dan Android menggabungkan nama yang sama. Terlihat di emulator sebelum commit. Teks baru memakai awalan `strava_help_`. Pemindaian semua modul hanya menemukan tiga nama ganda lain (`unit_kg`, `unit_bpm`, `unit_watt`) yang teks Inggrisnya sama. | fixed |
