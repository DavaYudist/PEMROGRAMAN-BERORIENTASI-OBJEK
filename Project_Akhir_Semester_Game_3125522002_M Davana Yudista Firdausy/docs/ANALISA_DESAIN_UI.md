# Analisa dan Perbaikan Desain UI — FleetSumenep Tycoon

Ruang lingkup: `SourceCode/web/` (index.html, app.js, style.css, design-components.css, design-modals.css).
Model Java dan bridge `javaBridge` tidak diubah. Semua ID elemen dan nama fungsi yang dipanggil Java
(`updateGameState`, `onTeleponResult`, `onEscalationResult`, `showToastAlert`) tetap sama.

Metode: skill **unslop** oleh Damir Sokolovsky ([@heydamir](https://x.com/heydamir)), lisensi CC BY 4.0,
dipasang lewat `claude plugin install unslop@heydamir`.

## 1. Temuan audit (sebelum perbaikan)

Tingkat: slop sedang. Struktur dan tema hijau-putih sudah baik, tetapi detailnya membuat tampilan ramai dan informasi sulit dibaca.

| Kelompok | Temuan | Lokasi |
| --- | --- | --- |
| Ikon | Emoji sebagai ikon di hampir semua label (📋 📅 🚗 💼 ⚙️ 🚨 📡 🔧 💰 ⚠️ 👨✈️), sebagian rusak (`👨✈️` tanpa ZWJ) | index.html, app.js |
| Tipografi | Ketebalan 800, 850, 900 di judul, angka, tombol | ketiga file CSS |
| Tipografi | Label UPPERCASE dengan letter-spacing (`KAS OPERASIONAL`, `TOTAL ARMADA`, status `DISEWA`) | style.css, design-components.css |
| Tipografi | Ukuran tidak beraturan: 8.5, 9, 9.5, 10.5, 11.5, 12.5, 17.5, 19 px | seluruh CSS dan inline style |
| Warna | Gradien hijau di tombol, filter aktif, batang Gantt, banner event, header hari ini | design-components.css |
| Warna | Bayangan berwarna hijau (`rgba(5,150,105,.25)`) di tombol dan pil | design-components.css, style.css |
| Warna | Tombol Terima kuning `#eab308` yang menabrak tema hijau | app.js renderOrders |
| Warna | Lebih dari 10 warna pastel per kartu (badge hijau, kuning, merah, biru) sehingga tidak ada yang menonjol | risk badges, fleet tag |
| Kode | Tiga file CSS saling menimpa dengan `!important` dan selector rapuh `[style*="fee2e2"]`, `:has()` (tidak didukung WebKit JavaFX 17) | design-components.css, design-modals.css |
| Kode | Puluhan inline style di HTML dan template JS | index.html, app.js |
| Informasi | Skor risiko, angka terpenting pesanan, tersembunyi di ujung deretan badge sebagai teks `Skor Risiko: 100% (BAHAYA_TINGGI)` | app.js renderOrders |
| Informasi | Nilai enum mentah tampil ke pemain: `MEDIUM_SUV`, `BAHAYA_TINGGI`, `[PEMASUKAN]`, `● DISEWA` | app.js |
| Informasi | Gantt mengulang pil yang sama di setiap hari sehingga satu sewa 7 hari terlihat seperti 7 sewa | app.js renderGantt |
| Salinan | Tanda seru, campuran bahasa (`Ready`), plat dalam kurung `[ M 1122 SM ]` | app.js |
| Gerak | `transition: all`, kartu naik 2px saat hover, tombol naik saat hover | CSS |
| Gerak | Animasi hanya pada modal, tidak ada umpan balik saat angka kas berubah | — |

## 2. Arah desain

- **Produk** — simulasi mengelola rental mobil di Sumenep: menyaring penyewa, mengirim unit, mengembangkan usaha.
- **Karakter** — tenang, teliti, sedikit hangat.
- **Dunia** — garasi rental kecil di Madura: buku kas, papan jadwal, plat nomor hitam.
- **Momen** — (1) meter skor risiko di setiap kartu pesanan, (2) batang sewa yang menyambung di jadwal 7 hari.
- **Signature** — plat nomor hitam Indonesia (huruf mono putih di atas hitam) untuk setiap identitas unit, termasuk logo `M SMP`.

## 3. Perubahan per lapisan

**Spasi** — semua nilai di grid 4px. Kartu sejenis berpadding sama (20px), jarak antar kartu 12px, jarak antar bagian 24–32px. Tinggi kontrol seragam: tombol 36px, filter 32px, dock 40px.

**Warna** — satu ramp netral bernuansa hijau sangat tipis (`--bg #f5f6f4`, `--ink #171a18`, tiga peran teks). Satu aksen hijau brand `#047857` (kontras 5,5:1 dengan teks putih) hanya untuk aksi utama, angka "Sedang disewa", tab aktif. Warna semantik hanya muncul sebagai titik status kecil. Semua gradien dan bayangan berwarna dihapus.

**Ikon** — semua emoji diganti satu set ikon garis (path lucide) dalam sprite SVG di index.html, 16px, stroke 1.5, warna mengikuti teks. Sinyal risiko memakai titik status, bukan ikon.

**Salinan** — sentence case, tanpa tanda seru, tanpa titik di label. Enum diterjemahkan: `MEDIUM_SUV` → Medium SUV, `BAHAYA_TINGGI` → Risiko tinggi, `[PEMASUKAN]` → Pemasukan. Perubahan disertai pembanding: "67% armada sedang di jalan", "3 terisi · 5 kosong".

**Tipografi** — Segoe UI Variable (bawaan Windows, tanpa unduhan) untuk antarmuka, Cascadia Mono/Consolas untuk plat, koordinat GPS dan nominal buku kas. Bobot 400/500/600 saja. Skala: 12, 13, 14, 15, 16, 20, 24, 28. Semua angka `tabular-nums`.

**Tata letak**
- HUD: merek di kiri, kas dan waktu sebagai dua angka besar, kontrol kecepatan sebagai segmented control.
- Kartu pesanan: kiri berisi nama, keperluan, kelas, durasi, jadwal; kanan berisi **meter skor risiko** yang besar. Sinyal risiko sebagai chip bertitik. Aksi di bawah garis tipis, Tolak di kanan sebagai teks merah.
- Jadwal: satu sesi sewa = satu batang menyambung (`grid-column: span N`). Servis dan hilang tampil sebagai batang satu minggu. Kolom hari ini ditandai garis aksen. Ditambah legenda.
- Armada: plat hitam dan status bertitik di atas, meter kondisi mesin (kuning < 60%, merah < 40%), daftar spesifikasi dua kolom, telemetri GPS mono.
- Usaha: kartu fasilitas dengan harga sebagai angka, tombol sekunder agar tujuh tombol tidak berebut perhatian. Buku kas berbentuk tabel dengan nominal rata kanan.

**Detail** — radius bersarang (kontrol 10, kartu 14, panel 18, tag 6). Badge pesanan di dock menjadi angka mono, disembunyikan saat 0, merah saat antrean ≥ 8. Fokus keyboard terlihat.

**Visual** — tidak ada gambar dekoratif. Kekayaan visual berasal dari meter risiko dan batang jadwal.

**Gerak (dinamis)** — satu kurva `cubic-bezier(0.22, 1, 0.36, 1)`.
- Pindah tab: konten muncul dengan fade dan naik 8px (360ms).
- Meter risiko, meter kondisi, dan batang Gantt tumbuh dari kiri saat tab pertama dibuka, tidak berulang setiap tick simulasi.
- Pesanan baru yang masuk muncul dengan fade dan meternya tumbuh.
- Angka kas berpindah halus (tween 480ms) dan berkedip hijau saat naik, merah saat turun.
- Modal dan sheet: fade dan naik. Hover hanya mengubah warna, tekan mengecil 2%.

## 4. Kompatibilitas JavaFX WebView

- Tidak memakai `:has()`; pilihan radio di modal beli ditandai lewat kelas `is-checked` dari JS.
- Sprite ikon memakai `href` dan `xlink:href` sekaligus.
- Tidak ada font eksternal atau CDN, semua bekerja offline.

## 5. Hasil

Tangkapan layar ada di folder `Screenshot/`:
`redesign_1_pesanan.png`, `redesign_2_jadwal.png`, `redesign_3_armada.png`,
`redesign_4_usaha.png`, `redesign_5_pilih_unit.png`, `redesign_6_krisis.png`.

Diverifikasi di Chrome dengan data nyata dari `PerusahaanRental.getGameStateJson()`: tidak ada error konsol,
tidak ada overflow horizontal di lebar 375px, update tick (kas berubah, pesanan baru) berjalan benar.
Belum diverifikasi langsung di jendela JavaFX.

## 6. Pesan notifikasi dan krisis

Pesan toast di `Main.java` dan pesan krisis di `model/ManajerPesanan.java` ditulis ulang dengan gaya yang sama:
kalimat biasa, tanpa emoji, tanpa tanda seru, tanpa huruf kapital berteriak, dan menyebut angka yang relevan.
Contoh: `"Kapasitas garasi diperluas +4 Bay Slot!"` menjadi `"Garasi bertambah 4 bay"`,
`"SUKSES:ALHAMDULILLAH! Tim kepolisian berhasil menggerebek ..."` menjadi
`"SUKSES:Polisi menemukan unit M 1122 SM di lokasi penadah dan mengembalikannya ke garasi."`.
Awalan `SUKSES:`, `GAGAL:` dan `TERHUBUNG:` tidak diubah karena dipakai `Main.java` dan uji regresi.
Hasil uji: 18 dari 18 skenario `TestGameSimulationRunner` lulus.

## 7. Saran lanjutan (belum diterapkan)

- Logika "bentrok" di sheet Pilih unit menandai unit berstatus DISEWA sebagai bentrok walaupun sewanya baru mulai di hari lain. Ini perilaku lama, bukan bagian dari perbaikan desain.

---
Desain dikerjakan dengan panduan unslop oleh Damir Sokolovsky ([@heydamir](https://x.com/heydamir)), CC BY 4.0.
