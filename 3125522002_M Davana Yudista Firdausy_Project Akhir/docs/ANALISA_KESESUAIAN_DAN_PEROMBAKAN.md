# Analisa kesesuaian proyek dan perombakan ke sistem manajemen rental

Proyek: FleetSumenep Tycoon (game) → Sistem Manajemen Rental Mobil
Mahasiswa: M. Davana Yudista Firdausy · 3125522002 · A D3 TI-SM
Bahan acuan: laporan praktikum P1–P15 di folder `PRAKTIKUM`, kode proyek versi game, dan riset bisnis rental (sumber di bagian 3)

---

## 1. Apakah proyek versi game tidak berguna?

Tidak. Versi game sudah punya dua hal yang bernilai:

- **Domainnya nyata.** Profil penyewa (KTP saja atau lengkap, nomor HP baru, tunai atau transfer), jaminan, pilihan pakai sopir, GPS dan pemutus mesin, serta penggelapan unit memang masalah yang dibahas pengusaha rental di media (lihat bagian 3).
- **Cakupan OOP-nya lengkap.** Kelas abstrak, interface, pewarisan, polimorfisme, exception buatan sendiri, koleksi, penyimpanan file, dan uji regresi sudah ada.

Tapi sebagai **media belajar untuk orang yang mau mulai usaha rental**, bentuk game punya kelemahan:

| Masalah di versi game | Akibatnya bagi orang yang belajar |
| --- | --- |
| Waktu dipercepat (1 detik = 15 menit) dan pesanan muncul acak | Tidak melatih alur kerja harian: menerima tamu, memeriksa dokumen, serah terima kunci, menghitung denda |
| Upgrade usaha (CV, iklan level 1–3, car wash) berbentuk angka pengali | Menggambarkan keputusan bisnis, tapi tidak bisa dipakai di dunia nyata |
| Pilihan krisis "By One dengan Akamsi/Ormas" | Mengajarkan jalan di luar hukum. Sumber yang ditemukan justru menyarankan verifikasi, GPS, asuransi, jaringan sesama rental, dan lapor polisi |
| Tidak ada kontrak, odometer, BBM, atau catatan kondisi saat unit keluar dan kembali | Hal yang paling sering jadi sengketa di rental tidak dilatih sama sekali |

Selain itu, semua modul praktikum P1–P15 membingkai tugas sebagai **sistem informasi** (inventaris toko, perpustakaan, pengiriman barang, pemantauan armada) dengan aktor, user story, validasi, penyimpanan file, dan aplikasi berbasis menu. Sistem manajemen lebih tepat dengan bentuk itu dibanding game.

**Kesimpulan:** idenya berguna, bentuknya yang kurang tepat. Karena itu proyek dirombak menjadi sistem manajemen rental yang bisa dipakai menjalankan rental kecil sungguhan. Orang yang belajar memakai alat yang sama dengan yang akan dipakai saat usahanya berjalan.

---

## 2. Kesesuaian dengan modul P1–P15

### Aktor dan user story (P1)

| Aktor | Peran |
| --- | --- |
| Petugas meja depan | Mencatat tamu, mendaftarkan pelanggan, memeriksa dokumen, membuat kontrak, serah terima kunci |
| Admin armada | Menambah unit, mengatur perawatan, memasang GPS, mengatur bay parkir |
| Pemilik | Memantau ringkasan harian, buku kas, daftar hitam |

| ID | User story | Prioritas |
| --- | --- | --- |
| US-01 | Sebagai petugas meja depan, saya ingin mencatat setiap tamu yang datang beserta keperluannya, sehingga tamu dilayani sesuai urutan | Tinggi |
| US-02 | Sebagai petugas, saya ingin mencentang dokumen penyewa dan melihat skor risikonya, sehingga saya tahu boleh lepas kunci atau wajib sopir | Tinggi |
| US-03 | Sebagai petugas, saya ingin sistem menolak jadwal yang bentrok, sehingga satu unit tidak dipesan dua orang | Tinggi |
| US-04 | Sebagai petugas, saya ingin mencatat odometer, BBM, dan kondisi saat serah terima, sehingga tagihan saat unit kembali bisa dihitung adil | Tinggi |
| US-05 | Sebagai admin, saya ingin melihat denah parkir, sehingga saya tahu bay mana yang kosong untuk unit, tamu, dan jaminan | Sedang |
| US-06 | Sebagai pemilik, saya ingin uang muka dan pelunasan tercatat otomatis di buku kas | Sedang |

### Pemetaan modul ke kode

| Modul | Materi | Penerapan di proyek |
| --- | --- | --- |
| P2 | Class, constructor, method | `Kendaraan`, `Pelanggan`, `KontrakSewa`, `KunjunganTamu`, `SlotParkir`, `KasPerusahaan` |
| P3 | Enkapsulasi dan validasi | Semua atribut `private`. Validasi: NIK 16 digit, format HP, format plat, BBM 0–100, odometer tidak boleh mundur, tidak boleh ada karakter pemisah `|` |
| P4 | Asosiasi, agregasi, komposisi | Asosiasi: `KontrakSewa` → `Pelanggan` dan `Kendaraan`. Agregasi: `SistemRental` → armada, pelanggan, kontrak; `BukuTamu` → `KunjunganTamu`. Komposisi: `KontrakSewa` → `CatatanSerahTerima`; `ManajemenParkir` → `SlotParkir` |
| P5 | Inheritance, `super()` | `Kendaraan` → `MobilLCGC`, `MobilKeluarga`, `MobilMediumSUV`, `MobilMewah`. `Pelanggan` → `PelangganPerorangan`, `PelangganKorporat` |
| P6 | Polimorfisme | Overriding: `getDendaPerJam()`, `getTarifSopirHarian()`, `hitungSkorRisiko()`. Overloading: `hitungBiayaSewa(hari)` dan `hitungBiayaSewa(hari, sopir)`, `hitungDenda()` dan `hitungDenda(waktu)` |
| P7 | Abstract class, interface | `Kendaraan` dan `Pelanggan` abstrak. Interface `PelacakTelemetri` dan `RemoteEngineControl` |
| P9 | UML dan server web | `server/ServerRental.java`: server HTTP lokal yang menyajikan halaman dan API JSON |
| P10 | Exception | `GarasiPenuhException`, `KendaraanTidakTersediaException`, `PelangganDitolakException`, `SaldoKasTidakCukupException`. Bila langkah kedua gagal, langkah pertama dibatalkan (misalnya slot parkir dikembalikan) |
| P11 | Collection | `List`, `LinkedHashMap`, `Collections.unmodifiableList`, `stream().filter()` |
| P12 | File | `RepositoriData`: format berpemisah `|`, UTF-8, ditulis ke berkas sementara lalu dipindah, dan pemuatan atomik (data aktif tidak berubah bila berkas rusak) |
| P13 | Integrasi menu | `ServerRental` hanya meneruskan input, aturan ada di kelas domain. Penanda "belum disimpan", konfirmasi sebelum memuat ulang, Ctrl+S, error ditampilkan tanpa aplikasi berhenti |
| P14 | Uji regresi dan refactoring | `TestSistemRental`: 19 kasus uji, semua lulus. Satu bug ditemukan dan diperbaiki: plat dengan spasi ganda (`m  1122   sm`) ditolak padahal seharusnya dinormalisasi |
| P15 | Demonstrasi | Alur demo di README: catat tamu → daftar pelanggan → kontrak → serah kunci → terima kembali dengan denda dan BBM |

---

## 3. Riset bisnis rental yang dipakai

Hanya hal yang ditemukan sumbernya yang dijadikan aturan. Angka yang merupakan asumsi ditandai di tabel kedua.

### Dari sumber

| Temuan | Dipakai sebagai | Sumber |
| --- | --- | --- |
| Lepas kunci umumnya meminta KTP dan SIM A, sering ditambah KK, NPWP, ID karyawan, dan jaminan (motor, BPKB, uang) | Daftar periksa dokumen dan isian jaminan | [TRAC Astra](https://www.trac.astra.co.id/blog/en-tips/essential-documents-for-renting-a-car-from-trac/664), [Carmudi](https://www.carmudi.co.id/journal/tips-sewa-mobil/), [Gridoto](https://www.gridoto.com/amp/224360575/mau-mudik-lebaran-pakai-mobil-rental-simak-harga-dan-syaratnya?page=all) |
| SOP rental besar: periksa dokumen, lalu survei rumah atau kantor | Kolom "survei" di pelanggan | [Gridoto, Sembodo Rent Car](https://www.gridoto.com/amp/224103748/cara-sembodo-rent-car-minimalisir-penggelapan-mobil-rental) |
| Penyewa perorangan dinilai lebih berisiko, untuk perusahaan diminta data penanggung jawab | Dua jenis pelanggan dengan cara hitung skor berbeda | [CNN Indonesia](https://www.cnnindonesia.com/otomotif/20250106175656-584-1184313/viral-bos-rental-didor-bisnis-sewa-mobil-harus-lebih-jeli) |
| Polisi dan pengusaha menyarankan GPS, tapi GPS bisa dicopot, jadi seleksi penyewa dan jaringan sesama rental tetap penting | GPS per unit, daftar hitam internal, peringatan keselamatan saat memutus mesin | [detik](https://news.detik.com/berita/d-5731883/mobil-rental-rawan-digelapkan-kapolda-metro-sarankan-pasang-gps), [CNN Indonesia](https://www.cnnindonesia.com/otomotif/20250108134109-579-1185017/pengusaha-ungkap-lokasi-rawan-penggelapan-mobil-rental), [detik, Buser Rentcar](https://oto.detik.com/komunitas/d-7387940/pengusaha-rental-bentuk-tim-buser-bisa-bantu-cari-unit-bermasalah-gratis) |
| Modus yang sering terjadi: unit disewa lalu digadaikan atau dijual | Alasan verifikasi sebelum lepas kunci | [JPNN](https://m.jpnn.com/news/modus-sewa-22-mobil-rental-digadaikan) |
| Telat 1–3 jam didenda per jam, lebih dari itu ditagih satu hari | Aturan `hitungDenda()` | [Carmudi](https://www.carmudi.co.id/journal/29-harga-rental-mobil-jakarta-bandung-surabaya/) |
| Denda per jam Rp 50.000 untuk di bawah 2.000 cc, Rp 75.000 untuk 2.000 cc ke atas | Nilai `getDendaPerJam()` per kelas | [tiket.com](https://www.tiket.com/info/sewa-mobil-faq) |
| Saat ambil dan kembali, catat odometer, level BBM, dan kondisi bodi dengan foto | `CatatanSerahTerima` | [Discovercars](https://www.discovercars.com/id/help/articles/picking-up-your-car/resolving-problems-at-pick-up/what-to-do-once-i-get-to-my-car), [EconomyBookings](https://www.economybookings.com/id/help-center/planning-to-rent/important-checklist) |
| Tarif indikatif: Avanza sekitar Rp 300–450 ribu per hari lepas kunci, Innova sekitar Rp 600–750 ribu per 12 jam, Alphard sekitar Rp 2,3–2,5 juta per 12 jam | Tarif data contoh | [Carmudi Lampung](https://www.carmudi.co.id/journal/rental-mobil-lampung-terdekat-lepas-kunci-atau-dengan-sopir/), [Carmudi Alphard](https://www.carmudi.co.id/journal/harga-sewa-alphard-per-hari-cocok-buat-mobil-pengantin-atau-si-bos/) |
| Rental tanpa sopir memakai KBLI 77100 lewat OSS. Rental dengan sopir masuk angkutan sewa khusus (PM 118/2018) | Dicatat untuk materi belajar, tidak dimodelkan di kode | [OSS](https://oss.go.id/en/kbli/detail/50c3657b-144c-4d30-8f13-b24fbbca0e5b), [prolegal.id](https://prolegal.id/punya-rental-mobil-atau-motor-jangan-lupa-urus-izin-usahanya/), [PM 118/2018](https://www.peraturan.go.id/files/bn1675-2018.pdf) |

### Asumsi sistem (bukan dari sumber, sesuaikan dengan usaha masing-masing)

| Nilai | Letak di kode |
| --- | --- |
| Bobot skor risiko dan batas 60 untuk wajib sopir | `PelangganPerorangan`, `PelangganKorporat`, `Pelanggan.BATAS_LEPAS_KUNCI` |
| Tarif sopir per hari (Rp 150–300 ribu) | Subclass `Kendaraan` |
| Biaya servis berkala per kelas | Subclass `Kendaraan` |
| Harga BBM Rp 10.000 per liter | `KontrakSewa.HARGA_BBM_PER_LITER` |
| Servis tiap 10.000 km | `Kendaraan.INTERVAL_SERVIS_KM` |
| Kapasitas tangki per kelas (36, 43, 55, 75 liter) | Subclass `Kendaraan`, dari spesifikasi umum tiap model |

Kewajiban plat kuning untuk rental dengan sopir tidak ditemukan sumber yang jelas, jadi tidak dimasukkan.

---

## 4. Yang berubah dari versi game

- **Diarsipkan** ke `Arsip_Versi_Game/` (tidak ikut dikompilasi): `PerusahaanRental`, `ManajerPesanan`, `PesananMasuk`, `SesiSewa`, `WaktuSimulasi`, `GameSaveRepository`, `MobilDibawaKaburException`, `TestGameSimulationRunner`, `Main` lama, dan UI web lama.
- **Dipertahankan dan dirapikan**: hierarki `Kendaraan`, interface GPS dan pemutus mesin, `KasPerusahaan`, `GarasiPenuhException`, `SaldoKasTidakCukupException`.
- **Baru**: `Pelanggan` dan dua turunannya, `KunjunganTamu`, `BukuTamu`, `SlotParkir`, `ManajemenParkir`, `KontrakSewa`, `CatatanSerahTerima`, `SistemRental`, `RepositoriData`, `DataContoh`, `ServerRental`, `TestSistemRental`, dua exception baru.

## 5. Arah desain tampilan (metode unslop)

- **Produk**: operasional harian rental mobil kecil, dari meja depan sampai buku kas
- **Karakter**: teliti, tenang, sigap
- **Dunia**: meja depan garasi rental: buku tamu, map kontrak, papan kunci, plat nomor hitam
- **Momen**: denah parkir dengan plat di setiap bay, dan lembar pengembalian dengan meter BBM serta rincian tagihan
- **Signature**: plat nomor hitam untuk setiap identitas kendaraan

Warna dasar abu netral, satu aksen hijau `#047857` untuk aksi utama. Ikon garis lucide, tanpa emoji. Huruf Segoe UI untuk antarmuka dan Cascadia Mono untuk plat, angka, dan waktu.

## 6. Yang belum dikerjakan

- Tampilan sudah diperiksa di browser, tetapi belum dicoba di jendela JavaFX (`run.ps1` mode 1).
- Dokumen lama masih menggambarkan versi game: `docs/USE_CASE_DAN_UML.md`, `docs/ANALISA_DESAIN_UI.md`, `presentation_game_capstone.pptx`, dan gambar di `Screenshot/`.
- Belum ada login per petugas, unggah foto kondisi mobil, atau cetak kontrak.
