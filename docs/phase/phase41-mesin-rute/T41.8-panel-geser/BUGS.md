# Bugs — T41.8

| No | Temuan | Dari | Status | Catatan |
|---|---|---|---|---|
| 1 | Peta bergeser 1 piksel setiap panel dibuka lalu dikecilkan, dan geserannya menumpuk. | Uji sendiri di emulator | fixed | MapLibre membulatkan ukuran peta. Titik tengah sekarang diambil dari MapLibre, tidak dihitung dari ukuran layar. Diukur 0 piksel setelah lima kali buka-tutup. |
| 2 | Geseran yang mulai dan selesai dalam satu frame bisa membuat panel berhenti di tengah. | Baca ulang kode | fixed | Setiap jari diangkat dihitung (`SheetPull.releases`). Ada tes. |
