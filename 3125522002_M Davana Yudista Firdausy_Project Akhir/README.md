# Sistem Manajemen Rental Mobil

Proyek Akhir Semester Pemrograman Berorientasi Objek
Politeknik Elektronika Negeri Surabaya, PSDKU Sumenep

- Nama: M. Davana Yudista Firdausy
- NRP: 3125522002
- Kelas: A D3 Teknik Informatika
- Semester 3, 2025/2026

## Ringkasan

Sistem untuk menjalankan rental mobil kecil sehari-hari, sekaligus bahan belajar bagi orang yang ingin memulai usaha rental. Proyek ini awalnya game simulasi (FleetSumenep Tycoon) dan dirombak menjadi sistem manajemen. Alasan dan pemetaan ke modul P1–P15 ada di [docs/ANALISA_KESESUAIAN_DAN_PEROMBAKAN.md](docs/ANALISA_KESESUAIAN_DAN_PEROMBAKAN.md).

| Bagian | Isi |
| --- | --- |
| Ringkasan | Unit siap jalan, tamu menunggu, jadwal keluar dan kembali hari ini, unit terlambat, denah parkir |
| Meja depan | Buku tamu dan antrean: catat kedatangan, layani, selesai. Kendaraan tamu otomatis diparkir di zona B |
| Kontrak sewa | Buat kontrak dengan cek jadwal bentrok, serah terima kunci (odometer, BBM, STNK, kondisi), terima kembali dengan hitungan denda, BBM, dan kerusakan |
| Pelanggan | Data penyewa perorangan atau instansi, daftar periksa dokumen (KTP, SIM A, KK, ID kerja atau NPWP, survei), skor risiko, daftar hitam |
| Denah parkir | Zona A armada, zona B tamu dan jaminan, zona C perawatan |
| Armada | Status unit, jadwal servis per 10.000 km, BBM terakhir, GPS dan pemutus mesin |
| Buku kas | Uang muka, pelunasan, dan biaya perawatan tercatat otomatis |

## Aturan bisnis utama

- Lepas kunci hanya untuk penyewa dengan KTP dan SIM A yang sudah diperiksa, tidak di daftar hitam, dan skor risiko di bawah 60. Selain itu wajib dengan sopir.
- Satu unit tidak bisa dipesan pada jadwal yang tumpang tindih.
- Terlambat 1–3 jam didenda per jam (Rp 50.000 di bawah 2.000 cc, Rp 75.000 untuk 2.000 cc ke atas). Lebih dari 3 jam ditagih satu hari per 24 jam.
- Lepas kunci: BBM dikembalikan setara saat ambil, kekurangannya ditagih per liter.
- Unit yang lewat jadwal servis langsung dipindah ke zona perawatan saat kembali.

Sumber setiap aturan dan daftar angka yang masih asumsi ada di dokumen analisa.

## Struktur kode

```
SourceCode/
  Launcher.java, Main.java      jendela desktop JavaFX (WebView)
  TestSistemRental.java         19 kasus uji regresi
  server/ServerRental.java      server HTTP lokal: halaman web dan API JSON
  model/
    SistemRental.java           pusat aturan bisnis (facade)
    Kendaraan.java + 4 kelas    LCGC, MPV keluarga, MPV menengah, premium
    Pelanggan.java + 2 kelas    perorangan, instansi
    KontrakSewa.java            kontrak, denda, BBM, tagihan
    CatatanSerahTerima.java     lembar serah terima (komposisi kontrak)
    BukuTamu.java, KunjunganTamu.java
    ManajemenParkir.java, SlotParkir.java
    KasPerusahaan.java, RepositoriData.java, DataContoh.java, Json.java
    PelacakTelemetri.java, RemoteEngineControl.java   interface
    exception/                  4 exception buatan sendiri
  web/                          index.html, style.css, app.js
Arsip_Versi_Game/               kode versi game, tidak ikut dikompilasi
data/rental_data.txt            dibuat saat menekan Simpan data
```

## Menjalankan

Butuh JDK 17. JavaFX SDK sudah ada di `lib/`.

```powershell
.\run.ps1
```

Pilih mode:

1. Jendela desktop JavaFX
2. Uji regresi otomatis
3. Server saja, lalu buka http://localhost:8080 di browser

Saat pertama dibuka, sistem memakai data contoh (6 unit, 5 pelanggan, 5 kontrak, 4 tamu). Tekan Simpan data atau Ctrl+S untuk menyimpannya ke `data/rental_data.txt`. Data contoh bisa dipasang ulang dengan menghapus berkas itu.

## Alur demo

1. Meja depan: catat tamu yang datang untuk booking.
2. Layani, lalu Daftarkan sebagai pelanggan. Isi NIK 16 digit.
3. Pelanggan: centang dokumen yang sudah diperiksa, lihat skor risiko berubah.
4. Kontrak baru: pilih unit dan jadwal. Coba lepas kunci untuk penyewa yang skornya tinggi, sistem menolak.
5. Serahkan kunci: catat odometer dan BBM. Unit hilang dari denah parkir.
6. Terima kembali: turunkan BBM, lihat rincian tagihan dan meter BBM. Unit kembali ke zona A dan pelunasan masuk buku kas.

Tampilan disusun dengan metode unslop oleh Damir Sokolovsky ([@heydamir](https://x.com/heydamir)), lisensi CC BY 4.0.
