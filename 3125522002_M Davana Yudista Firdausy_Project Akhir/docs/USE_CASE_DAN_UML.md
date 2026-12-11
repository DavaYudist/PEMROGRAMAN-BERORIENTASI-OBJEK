# Dokumentasi Use Case & Arsitektur UML — FleetSumenep Tycoon

Dokumen ini memodelkan kebutuhan fungsional (Use Case) dan arsitektur berorientasi objek (UML) dari proyek **FleetSumenep Tycoon (Indonesian Car Rental Management Simulation)** berdasarkan implementasi aktual pada direktori `SourceCode/`.

---

## 1. Daftar Aktor & Use Case

### 1.1 Identifikasi Aktor

| Kode Aktor | Nama Aktor | Tipe | Deskripsi |
| :--- | :--- | :--- | :--- |
| **ACT-01** | **Pemilik Rental / Pemain** | Aktor Utama (Human) | Pengguna aplikasi yang mengelola garasi, menyaring risiko pesanan masuk, mengalokasikan unit, membeli armada, melakukan upgrade bisnis, serta menangani krisis penggelapan mobil melalui antarmuka JavaFX WebView (`DesktopBridge`). |
| **ACT-02** | **Sistem Simulasi Waktu** | Aktor Sekunder (System/Timer) | Engine waktu (`Timer` di `Main` & `WaktuSimulasi`) yang memajukan jam operasional setiap detik, memicu pembuatan pesanan otomatis (`generatePesananOtomatis`), mengevaluasi event musiman (`EventMusiman`), serta memeriksa jatuh tempo sewa (`evaluasiWaktu`). |
| **ACT-03** | **Sistem Telemetri GPS** | Aktor Sekunder (External/Hardware Contract) | Subsistem pelacakan koordinat spasial dan pemutus arus mesin jarak jauh (`PelacakTelemetri` & `RemoteEngineControl`) yang terpasang pada unit `Kendaraan` untuk memantau posisi (`lat`, `lng`) dan mengeksekusi `matikanMesinRemote()`. |

### 1.2 Spesifikasi Lengkap Use Case

| ID | Nama Use Case | Aktor | Pre-condition | Main Flow | Alternative / Exception Flow | Post-condition |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **UC-01** | **Skrining Risiko & Mitigasi Pesanan** | Pemilik Rental / Pemain | Terdapat `PesananMasuk` berstatus `PENDING` di `ManajerPesanan.antrianPesanan`. | 1. Pemain melihat profil penyewa dan badge risiko (`dokumenLengkap`, `nomorHpLama`, `transferBank`, `blacklistAsosiasi`).<br>2. Sistem menghitung `hitungSkorRisiko()` (0–100) dan `getTingkatBahaya()`.<br>3. Pemain memilih aksi mitigasi: `mintaJaminan(id)` (reduksi skor 40%) atau `tawarkanSopir(id)` (skor menjadi 0). | **A1 (Tolak Pesanan):** Pemain memanggil `tolakPesanan(id)`, status pesanan berubah menjadi `DITOLAK`. | Skor risiko pesanan diperbarui atau pesanan ditolak secara resmi. |
| **UC-02** | **Alokasi Unit & Konfirmasi Sewa (Pilih Unit)** | Pemilik Rental / Pemain | Pesanan berstatus `PENDING`; tersedia unit `Kendaraan` di `PerusahaanRental.armada` dengan status bukan `HILANG` atau `SERVIS`. | 1. Pemain membuka modal "Pilih Unit" dan memilih `platNomor`.<br>2. `ManajerPesanan.konfirmasiSewaDenganUnit()` memvalidasi kesesuaian kelas (`getTierLevel` unit $\ge$ pesanan; mendukung upgrade gratis).<br>3. Sistem menjalankan *Collision Check* melalui `cekJadwalBentrok()` (termasuk buffer 6 jam jika belum punya Car Wash In-House).<br>4. Sistem menghitung `totalBiaya` (dikalikan `EventMusiman.multiplierTarif`), mengubah status `Kendaraan` menjadi `DISEWA`, mengubah status `PesananMasuk` menjadi `DISEWA`, mencatat pemasukan ke `KasPerusahaan.tambahPemasukan()`, dan menambahkan `SesiSewa` baru ke Gantt Timeline. | **E1 (Downgrade Ditolak):** `carTier < orderTier` melempar `IllegalStateException`.<br>**E2 (Jadwal Bentrok):** `cekJadwalBentrok()` bernilai `true`, melempar `IllegalStateException`.<br>**E3 (Unit Tidak Siap):** Status `HILANG`/`SERVIS` melempar `IllegalStateException`. | Unit berstatus `DISEWA`, kas bertambah, dan `SesiSewa` aktif tercatat di `daftarSesiSewa`. |
| **UC-03** | **Simulasi Waktu & Evaluasi Jatuh Tempo Sewa** | Sistem Simulasi Waktu | Simulasi tidak dalam kondisi `isPaused` dan `kecepatan > 0`. | 1. `Timer` di `Main` memanggil `PerusahaanRental.stepSimulation(deltaMenit)`.<br>2. `WaktuSimulasi.majuMenit()` memperbarui menit, jam, dan hari.<br>3. Jika hari berganti, `evaluasiEventMusiman()` memperbarui `eventAktif`.<br>4. Secara berkala (~12 jam in-game), `generatePesananOtomatis()` menambah `PesananMasuk` baru (maks. antrian 8).<br>5. `ManajerPesanan.evaluasiWaktu()` memeriksa `SesiSewa` yang mencapai jam selesai dan mengembalikan unit menjadi `SIAP` (mengurangi `kondisiMesin` 5–10% dan menambah `odoMeterKm`). | **E1 (Mobil Dibawa Kabur):** Jika `!sesi.isDenganSopir()` dan `risiko >= 50` serta undian acak terpenuhi, `SesiSewa.setDibawaKabur(true)`, `Kendaraan` menjadi `HILANG`, `PesananMasuk` menjadi `KABUR_HILANG`, `EventKrisis` dibuat, dan `MobilDibawaKaburException` dilempar. | Waktu simulasi maju, pesanan baru tersedia, sewa selesai atau krisis penggelapan terpicu. |
| **UC-04** | **Penanganan Krisis Penggelapan Mobil** | Pemilik Rental / Pemain, Sistem Telemetri GPS | Terdapat `krisisAktif` (`EventKrisis`) dengan unit `Kendaraan` berstatus `HILANG`. | 1. Pemain memicu `aksiTelepon(plat)` (`aksiTeleponPenyewa`).<br>2. Jika gagal/dialihkan (`tahap = "ESKALASI"`), pemain memilih `aksiMatikanMesin(plat)` (`aksiMatikanMesinRemote`).<br>3. Sistem memeriksa `k.isGPSInstalled()`, memanggil `k.matikanMesinRemote()`, memotong kas Rp 500.000 untuk tim recovery, mengembalikan status `Kendaraan` ke `SIAP`, memanggil `k.hidupkanMesinRemote()`, dan menutup `krisisAktif`. | **A1 (Telepon Terhubung):** Jika `risiko < 70` dan peluang 45% terpenuhi, penyewa kooperatif, denda Rp 100.000 masuk ke `KasPerusahaan`, unit kembali `SIAP`.<br>**A2 (Lapor Polisi):** `aksiLaporPolisi` biaya Rp 5.000.000 (peluang 35% kembali).<br>**A3 (By One Akamsi):** `aksiByOneAkamsi` biaya Rp 2.500.000 jika sukses (65%) atau Rp 1.000.000 jika ricuh.<br>**A4 (Ikhlas):** `aksiIkhlas` menghapus unit dari armada (`hapusKendaraan`).<br>**E1 (Tanpa GPS / Saldo Kurang):** Tidak ada GPS mengembalikan `"GAGAL:..."`; saldo kurang melempar `SaldoKasTidakCukupException`. | Krisis terselesaikan (`krisisAktif = null`), unit kembali `SIAP` atau dihapus dari pembukuan. |
| **UC-05** | **Pembelian Armada Baru & Bursa Bekas** | Pemilik Rental / Pemain | Saldo `KasPerusahaan` mencukupi dan jumlah armada $<$ `kapasitasGarasi`. | 1. Pemain memilih kategori (`LCGC`, `KELUARGA`, `MEDIUM_SUV`, `MEWAH_VIP`), plat, merk, harga, dan tarif.<br>2. `beliMobilBaru()` atau `beliMobilBekas()` (harga 60%, `setBekas(true)` kondisi awal 72%, odometer +45.000–70.000 km) memanggil `kas.kurangiPengeluaran()`.<br>3. Instansiasi subclass `Kendaraan` dan `tambahKendaraan()` untuk penetapan `slotGarasi`. | **E1 (Garasi Penuh):** Melempar `GarasiPenuhException`.<br>**E2 (Saldo Kurang):** Melempar `SaldoKasTidakCukupException`.<br>**E3 (Plat Duplikat):** Melempar `IllegalArgumentException`. | Unit baru terdaftar di `armada` dan `mapArmada`, saldo kas berkurang. |
| **UC-06** | **Servis Berkala & Pemasangan Modul GPS** | Pemilik Rental / Pemain, Sistem Telemetri GPS | Unit `Kendaraan` terdaftar di armada; saldo kas mencukupi. | 1. **Servis:** `servisKendaraan(plat)` menghitung `k.getBiayaServisRutin()` (diskon 50% jika `isBengkelMekanik`), memotong kas, lalu `k.perbaikiMesin()` mengembalikan kondisi ke 100% dan status `SERVIS` ke `SIAP`.<br>2. **Pasang GPS:** `pasangModulGPS(plat)` memotong kas Rp 1.500.000 lalu memanggil `k.pasangGPS()`. | **E1 (Sudah Ada GPS):** Melempar `IllegalStateException`.<br>**E2 (Saldo Kurang):** Melempar `SaldoKasTidakCukupException`. | Kondisi mesin 100% / status `SIAP`, atau modul GPS aktif pada kendaraan. |
| **UC-07** | **Upgrade Fasilitas, Legalitas & SDM** | Pemilik Rental / Pemain | Saldo `KasPerusahaan` mencukupi untuk biaya upgrade terkait. | Pemain memilih upgrade pada menu usaha:<br>- `upgradeBadanUsahaCV()` (Rp 15 jt)<br>- `upgradeMemberAsosiasi()` (Rp 5 jt)<br>- `upgradeBengkelMekanik()` (Rp 8 jt)<br>- `upgradeCarWash()` (Rp 6 jt)<br>- `upgradeIklanDigital()` (Level 1–3)<br>- `perluasKapasitasGarasi()` (+4 slot, Rp 15 jt)<br>- `rekrutSupirBaru()` (+1 supir, Rp 1 jt). | **E1 (Saldo Kurang):** Melempar `SaldoKasTidakCukupException`. | Flag fasilitas/kapasitas di `PerusahaanRental` aktif dan transaksi pengeluaran tercatat di `KasPerusahaan`. |
| **UC-08** | **Simpan & Muat State Permainan** | Pemilik Rental / Pemain | Aplikasi berjalan dengan instance `PerusahaanRental` aktif. | 1. **Simpan:** `DesktopBridge.simpanKeFile()` memanggil `GameSaveRepository.simpan(path, rental)` untuk menulis baris `METADATA` dan `ARMADA` ke `data/gamestate.txt`.<br>2. **Muat:** `DesktopBridge.muatDariFile()` memanggil `GameSaveRepository.muat(path, rental)` untuk membaca file, menyinkronkan saldo kas, tarif, status sewa, penyewa, dan status GPS tiap unit. | **E1 (File Tidak Ada):** `muat()` melempar `FileNotFoundException`.<br>**E2 (Gagal I/O):** Melempar `IOException`. | State permainan tersimpan ke berkas teks atau dipulihkan ke objek `PerusahaanRental`. |

---

## 2. Use Case Diagram

```mermaid
flowchart LR
    ACT_Pemain(["Pemilik Rental / Pemain"])
    ACT_Waktu(["Sistem Simulasi Waktu"])
    ACT_GPS(["Sistem Telemetri GPS"])

    subgraph Sistem["FleetSumenep Tycoon - Sistem Manajemen Rental"]
        UC1("UC-01: Skrining Risiko & Mitigasi Pesanan")
        UC2("UC-02: Alokasi Unit & Konfirmasi Sewa")
        UC3("UC-03: Simulasi Waktu & Evaluasi Jatuh Tempo")
        UC4("UC-04: Penanganan Krisis Penggelapan Mobil")
        UC5("UC-05: Pembelian Armada Baru & Bursa Bekas")
        UC6("UC-06: Servis Berkala & Pemasangan GPS")
        UC7("UC-07: Upgrade Fasilitas, Legalitas & SDM")
        UC8("UC-08: Simpan & Muat State Permainan")
    end

    ACT_Pemain --> UC1
    ACT_Pemain --> UC2
    ACT_Pemain --> UC4
    ACT_Pemain --> UC5
    ACT_Pemain --> UC6
    ACT_Pemain --> UC7
    ACT_Pemain --> UC8

    ACT_Waktu --> UC3
    UC3 -. "memicu krisis" .-> UC4

    UC4 --> ACT_GPS
    UC6 --> ACT_GPS
```

---

## 3. Class Diagram (UML)

Diagram berikut merepresentasikan struktur lengkap kelas, antarmuka, kelas abstrak, enumerasi, inner class, exception, serta relasi pada `SourceCode/`.

```mermaid
classDiagram
    direction TB

    class Launcher {
        +main(args: String[]) void
    }

    class Main {
        -rental: PerusahaanRental
        -webView: WebView
        -webEngine: WebEngine
        -gameTimer: Timer
        -saveRepo: GameSaveRepository
        +start(primaryStage: Stage) void
        -startGameSimulationLoop() void
        -pushGameState() void
        +main(args: String[]) void
    }

    class DesktopBridge {
        +getGameState() String
        +konfirmasiSewa(id: long, plat: String) void
        +tolakPesanan(id: long) void
        +mintaJaminan(id: long) void
        +tawarkanSopir(id: long) void
        +beliMobil(kategori: String, plat: String, merk: String, harga: double, tarif: double) void
        +beliMobilBekas(kategori: String, plat: String, merk: String, harga: double, tarif: double) void
        +pasangGPS(plat: String) void
        +servisMobil(plat: String) void
        +perluasGarasi() void
        +rekrutSupir() void
        +aksiTelepon(plat: String) void
        +aksiMatikanMesin(plat: String) void
        +aksiLaporPolisi(plat: String) void
        +aksiByOne(plat: String) void
        +aksiIkhlas(plat: String) void
        +simpanKeFile() void
        +muatDariFile() void
    }

    class PelacakTelemetri {
        <<interface>>
        +getLatitude() double
        +getLongitude() double
        +getSinyalGpsPersen() int
        +updateKoordinat(lat: double, lng: double) void
        +isGpsAktif() boolean
    }

    class RemoteEngineControl {
        <<interface>>
        +matikanMesinRemote() boolean
        +hidupkanMesinRemote() boolean
        +isMesinDimatikanRemote() boolean
    }

    class Kendaraan {
        <<abstract>>
        -platNomor: String
        -merk: String
        -hargaBeliRealistis: double
        -tarifHarian: double
        -odoMeterKm: int
        -kondisiMesin: double
        -isGPSInstalled: boolean
        -isBekas: boolean
        -statusSewa: StatusSewa
        -lat: double
        -lng: double
        -sinyalGps: int
        -isEngineCutoff: boolean
        -penyewaSaatIni: String
        -jamMulaiSewa: int
        -durasiJamSewa: int
        -denganSopir: boolean
        -slotGarasi: String
        +getKategori()* String
        +getBiayaServisRutin()* double
        +hitungBiayaSewa(durasiJam: int, denganSopir: boolean)* double
        +pasangGPS() void
        +kurangiKondisi(wearPercent: double) void
        +perbaikiMesin() void
        +tambahOdometer(km: int) void
        +toJson() String
    }

    class StatusSewa {
        <<enumeration>>
        SIAP
        DISEWA
        HILANG
        SERVIS
    }

    class MobilLCGC {
        +getKategori() String
        +getBiayaServisRutin() double
        +hitungBiayaSewa(durasiJam: int, denganSopir: boolean) double
    }

    class MobilKeluarga {
        +getKategori() String
        +getBiayaServisRutin() double
        +hitungBiayaSewa(durasiJam: int, denganSopir: boolean) double
    }

    class MobilMediumSUV {
        +getKategori() String
        +getBiayaServisRutin() double
        +hitungBiayaSewa(durasiJam: int, denganSopir: boolean) double
    }

    class MobilMewah {
        +getKategori() String
        +getBiayaServisRutin() double
        +hitungBiayaSewa(durasiJam: int, denganSopir: boolean) double
    }

    class PerusahaanRental {
        -namaGarasi: String
        -kas: KasPerusahaan
        -waktu: WaktuSimulasi
        -manajerPesanan: ManajerPesanan
        -armada: List~Kendaraan~
        -mapArmada: Map~String, Kendaraan~
        -kapasitasGarasi: int
        -jumlahSupir: int
        -isBadanUsahaCV: boolean
        -isMemberAsosiasi: boolean
        -isBengkelMekanik: boolean
        -isCarWashInhouse: boolean
        -levelIklan: int
        -eventAktif: EventMusiman
        -sisaHariEvent: int
        +tambahKendaraan(k: Kendaraan) void
        +hapusKendaraan(plat: String) void
        +findKendaraan(plat: String) Kendaraan
        +beliMobilBaru(...) void
        +beliMobilBekas(...) void
        +upgradeBadanUsahaCV() void
        +upgradeMemberAsosiasi() void
        +upgradeBengkelMekanik() void
        +upgradeCarWash() void
        +upgradeIklanDigital() void
        +pasangModulGPS(plat: String) void
        +servisKendaraan(plat: String) void
        +perluasKapasitasGarasi() void
        +rekrutSupirBaru() void
        +konfirmasiSewaDenganUnit(idPesanan: long, platNomor: String) boolean
        +cekJadwalBentrok(platNomor: String, hariMulai: int, jamMulai: int, durasiJam: int) boolean
        +stepSimulation(deltaMenit: int) void
        +getGameStateJson() String
    }

    class EventMusiman {
        <<enumeration>>
        NORMAL
        MUDIK
        LIBUR_SEKOLAH
        NATARU
        BULAN_PUASA
        KENAIKAN_BBM
        +judul: String
        +multiplierOrder: double
        +multiplierTarif: double
        +durasiHari: int
    }

    class KasPerusahaan {
        -saldo: double
        -riwayatTransaksi: List~Transaksi~
        -autoIncrementId: long
        +tambahPemasukan(jumlah: double, keterangan: String) void
        +kurangiPengeluaran(jumlah: double, keterangan: String) void
        +getSaldo() double
        +getSaldoFormatted() String
        +getRiwayatJson(limit: int) String
    }

    class Transaksi {
        -id: long
        -tipe: String
        -jumlah: double
        -keterangan: String
        -saldoSetelah: double
        +toJson() String
    }

    class WaktuSimulasi {
        -hari: int
        -jam: int
        -menit: int
        -kecepatan: double
        -isPaused: boolean
        +majuMenit(deltaMenit: int) void
        +majuJam(deltaJam: int) void
        +setKecepatan(kecepatan: double) void
        +togglePause() void
        +getNamaHari() String
        +getWaktuString() String
        +toJson() String
    }

    class ManajerPesanan {
        -antrianPesanan: List~PesananMasuk~
        -daftarSesiSewa: List~SesiSewa~
        -riwayatKrisis: List~EventKrisis~
        -krisisAktif: EventKrisis
        +generatePesananOtomatis(hari: int, jam: int) PesananMasuk
        +cekJadwalBentrok(platNomor: String, hariMulai: int, jamMulai: int, durasiJam: int, isCarWashInhouse: boolean) boolean
        +konfirmasiSewaDenganUnit(idPesanan: long, platNomor: String, waktu: WaktuSimulasi, kas: KasPerusahaan, rental: PerusahaanRental) boolean
        +tolakPesanan(idPesanan: long) void
        +mintaJaminan(idPesanan: long) void
        +tawarkanSopir(idPesanan: long) void
        +evaluasiWaktu(waktu: WaktuSimulasi, kas: KasPerusahaan, rental: PerusahaanRental) void
        +aksiTeleponPenyewa(plat: String, rental: PerusahaanRental) String
        +aksiMatikanMesinRemote(plat: String, rental: PerusahaanRental) String
        +aksiLaporPolisi(plat: String, kas: KasPerusahaan, rental: PerusahaanRental) String
        +aksiByOneAkamsi(plat: String, kas: KasPerusahaan, rental: PerusahaanRental) String
        +aksiIkhlas(plat: String, rental: PerusahaanRental) String
    }

    class EventKrisis {
        +plat: String
        +penyewa: String
        +pesan: String
        +skorRisiko: int
        +butuhTindakan: boolean
        +hasilTindakan: String
        +tahap: String
        +toJson() String
    }

    class PesananMasuk {
        -id: long
        -namaPenyewa: String
        -keperluan: String
        -kategoriDiminta: String
        -durasiJam: int
        -denganSopir: boolean
        -jaminanTambahan: boolean
        -dokumenLengkap: boolean
        -nomorHpLama: boolean
        -transferBank: boolean
        -blacklistAsosiasi: boolean
        -status: StatusPesanan
        -platDialokasikan: String
        -hariMulai: int
        -jamMulai: int
        +hitungSkorRisiko() int
        +getTingkatBahaya() String
        +mintaJaminan() void
        +tawarkanSopir() void
        +toJson() String
    }

    class StatusPesanan {
        <<enumeration>>
        PENDING
        DITERIMA
        DITOLAK
        DISEWA
        KABUR_HILANG
        SELESAI
    }

    class SesiSewa {
        -id: long
        -platNomor: String
        -namaPenyewa: String
        -hariMulai: int
        -jamMulai: int
        -durasiJam: int
        -totalBiaya: double
        -denganSopir: boolean
        -isSelesai: boolean
        -isDibawaKabur: boolean
        +getHariSelesai() int
        +toJson() String
    }

    class GameSaveRepository {
        +simpan(path: Path, rental: PerusahaanRental) void
        +muat(path: Path, target: PerusahaanRental) void
    }

    class GarasiPenuhException {
        <<exception>>
        -kapasitasMaksimal: int
        -totalArmada: int
        +getKapasitasMaksimal() int
        +getTotalArmada() int
    }

    class MobilDibawaKaburException {
        <<exception>>
        -platNomor: String
        -namaPenyewa: String
        +getPlatNomor() String
        +getNamaPenyewa() String
    }

    class SaldoKasTidakCukupException {
        <<exception>>
        -saldoTersedia: double
        -biayaDibutuhkan: double
        +getSaldoTersedia() double
        +getBiayaDibutuhkan() double
    }

    %% Relasi Entry Point & Bridge
    Launcher ..> Main : launches
    Main *-- DesktopBridge : inner class
    Main *-- PerusahaanRental : manages
    Main *-- GameSaveRepository : uses

    %% Realization & Inheritance Kendaraan
    PelacakTelemetri <|.. Kendaraan : implements
    RemoteEngineControl <|.. Kendaraan : implements
    Kendaraan <|-- MobilLCGC
    Kendaraan <|-- MobilKeluarga
    Kendaraan <|-- MobilMediumSUV
    Kendaraan <|-- MobilMewah
    Kendaraan *-- StatusSewa

    %% Composition & Aggregation PerusahaanRental
    PerusahaanRental *-- KasPerusahaan
    PerusahaanRental *-- WaktuSimulasi
    PerusahaanRental *-- ManajerPesanan
    PerusahaanRental o-- Kendaraan : armada
    PerusahaanRental *-- EventMusiman

    %% Composition & Aggregation Sub-Model
    KasPerusahaan *-- Transaksi
    ManajerPesanan o-- PesananMasuk : antrianPesanan
    ManajerPesanan o-- SesiSewa : daftarSesiSewa
    ManajerPesanan *-- EventKrisis
    PesananMasuk *-- StatusPesanan

    %% Persistence & Exceptions
    GameSaveRepository ..> PerusahaanRental : reads/writes
    PerusahaanRental ..> GarasiPenuhException : throws
    PerusahaanRental ..> SaldoKasTidakCukupException : throws
    KasPerusahaan ..> SaldoKasTidakCukupException : throws
    ManajerPesanan ..> MobilDibawaKaburException : throws
    ManajerPesanan ..> SaldoKasTidakCukupException : throws
```

---

## 4. Sequence Diagram (3 Alur Utama)

### 4.1 Alur Skrining Risiko & Alokasi Unit (Modal "Pilih Unit" + Collision Check)

```mermaid
sequenceDiagram
    actor Pemain as Pemilik Rental / Pemain
    participant UI as WebView (index.html)
    participant Bridge as Main.DesktopBridge
    participant Rental as PerusahaanRental
    participant Manajer as ManajerPesanan
    participant Pesanan as PesananMasuk
    participant Unit as Kendaraan
    participant Kas as KasPerusahaan

    Pemain->>UI: Klik "Minta Jaminan" / "Tawarkan Sopir" (opsional)
    UI->>Bridge: mintaJaminan(id) / tawarkanSopir(id)
    Bridge->>Manajer: mintaJaminan(id) / tawarkanSopir(id)
    Manajer->>Pesanan: mintaJaminan() / tawarkanSopir()
    Pesanan-->>UI: Skor risiko terbarui via pushGameState()

    Pemain->>UI: Buka modal "Pilih Unit" & pilih platNomor
    UI->>Bridge: konfirmasiSewa(id, platNomor)
    Bridge->>Rental: konfirmasiSewaDenganUnit(id, platNomor)
    Rental->>Manajer: konfirmasiSewaDenganUnit(id, platNomor, waktu, kas, rental)
    Manajer->>Manajer: cariPesanan(id) & findKendaraan(platNomor)
    Manajer->>Manajer: Validasi tier (carTier >= orderTier)
    Manajer->>Manajer: cekJadwalBentrok(platNomor, hariMulai, jamMulai, durasiJam, isCarWashInhouse)

    alt Jadwal Bentrok atau Unit Tidak Valid
        Manajer-->>Bridge: throw IllegalStateException
        Bridge-->>UI: showToast(error, false)
    else Jadwal Tersedia & Valid
        Manajer->>Unit: hitungBiayaSewa(durasiJam, denganSopir)
        Unit-->>Manajer: totalBiaya
        Manajer->>Unit: setStatusSewa(DISEWA), setPenyewaSaatIni(...)
        Manajer->>Pesanan: setStatus(DISEWA), setPlatDialokasikan(platNomor)
        Manajer->>Kas: tambahPemasukan(totalBiaya, keterangan)
        Manajer->>Manajer: Buat SesiSewa & tambah ke daftarSesiSewa
        Manajer-->>Rental: return true
        Rental-->>Bridge: return true
        Bridge-->>UI: showToast("Unit berhasil dialokasikan!", true) & pushGameState()
    end
```

### 4.2 Alur Krisis Penggelapan Mobil (Branching Telepon -> GPS Remote Cutoff)

```mermaid
sequenceDiagram
    actor Waktu as Timer Simulasi
    actor Pemain as Pemilik Rental / Pemain
    participant UI as WebView (index.html)
    participant Bridge as Main.DesktopBridge
    participant Manajer as ManajerPesanan
    participant Unit as Kendaraan
    participant Kas as KasPerusahaan

    Waktu->>Manajer: evaluasiWaktu(waktu, kas, rental)
    Manajer->>Unit: setStatusSewa(HILANG)
    Manajer->>Manajer: Buat krisisAktif (EventKrisis, tahap="AWAL")
    Manajer-->>UI: MobilDibawaKaburException / pushGameState() tampilkan Modal Krisis

    Pemain->>UI: Klik "Telepon Penyewa"
    UI->>Bridge: aksiTelepon(plat)
    Bridge->>Manajer: aksiTeleponPenyewa(plat, rental)

    alt Risiko < 70 dan Peluang 45% Terhubung
        Manajer->>Kas: tambahPemasukan(100000, "Denda Keterlambatan")
        Manajer->>Unit: setStatusSewa(SIAP)
        Manajer->>Manajer: krisisAktif = null (tahap="TERHUBUNG")
        Manajer-->>Bridge: "TERHUBUNG:..."
        Bridge-->>UI: onTeleponResult(msg, true)
    else Panggilan Gagal / Dialihkan
        Manajer->>Manajer: krisisAktif.tahap = "ESKALASI"
        Manajer-->>Bridge: "GAGAL:..."
        Bridge-->>UI: onTeleponResult(msg, false)

        Pemain->>UI: Klik "Matikan Mesin Remote (GPS)"
        UI->>Bridge: aksiMatikanMesin(plat)
        Bridge->>Manajer: aksiMatikanMesinRemote(plat, rental)
        Manajer->>Unit: isGPSInstalled()

        alt GPS Terpasang
            Manajer->>Unit: matikanMesinRemote()
            Manajer->>Kas: kurangiPengeluaran(500000, "Biaya Tim Recovery & Derek GPS")
            Manajer->>Unit: setStatusSewa(SIAP), kurangiKondisi(5.0), hidupkanMesinRemote()
            Manajer->>Manajer: Tutup SesiSewa & krisisAktif = null
            Manajer-->>Bridge: "SUKSES:..."
            Bridge-->>UI: onEscalationResult(msg, true)
        else GPS Belum Terpasang
            Manajer-->>Bridge: "GAGAL:Modul GPS Tracker belum terpasang"
            Bridge-->>UI: onEscalationResult(msg, false)
        end
    end
```

### 4.3 Alur Simpan & Muat State Game (P12 Persistence)

```mermaid
sequenceDiagram
    actor Pemain as Pemilik Rental / Pemain
    participant UI as WebView (index.html)
    participant Bridge as Main.DesktopBridge
    participant Repo as GameSaveRepository
    participant Rental as PerusahaanRental
    participant FS as File System (data/gamestate.txt)

    Note over Pemain,FS: Alur Simpan State Game
    Pemain->>UI: Klik tombol "Simpan Game"
    UI->>Bridge: simpanKeFile()
    Bridge->>Repo: simpan(Paths.get("data", "gamestate.txt"), rental)
    Repo->>Rental: Baca metadata (kas, kapasitas, supir, waktu) & list armada
    Repo->>FS: Files.writeString(path, format METADATA & ARMADA)
    FS-->>Repo: Sukses tulis berkas
    Repo-->>Bridge: Selesai
    Bridge-->>UI: showToast("State permainan berhasil disimpan...", true)

    Note over Pemain,FS: Alur Muat State Game
    Pemain->>UI: Klik tombol "Muat Game"
    UI->>Bridge: muatDariFile()
    Bridge->>Repo: muat(Paths.get("data", "gamestate.txt"), rental)
    Repo->>FS: Files.readAllLines(path)

    alt File Tidak Ditemukan
        FS-->>Repo: throw FileNotFoundException
        Repo-->>Bridge: Propagasi IOException
        Bridge-->>UI: showToast("Gagal memuat game: ...", false)
    else File Ditemukan
        FS-->>Repo: Baris METADATA & ARMADA
        Repo->>Rental: Sinkronisasi saldo KasPerusahaan & findKendaraan(plat)
        Repo->>Rental: Pulihkan tarifHarian, statusSewa, penyewaSaatIni, isGPSInstalled
        Repo-->>Bridge: Selesai
        Bridge-->>UI: showToast("State permainan berhasil dimuat!", true) & pushGameState()
    end
```

---

## 5. Activity Diagram (Siklus Sewa Harian hingga Penyelesaian Krisis)

```mermaid
flowchart TD
    Start(["Mulai Siklus Operasional Harian"]) --> Tick["Timer Memajukan WaktuSimulasi (stepSimulation)"]
    Tick --> GenOrder["Generate PesananMasuk Otomatis (jika antrian < 8)"]
    GenOrder --> Skrining["Pemain Melakukan Skrining Risiko (KTP, HP, Transfer, Blacklist)"]
    Skrining --> KeputusanTerima{"Terima atau Tolak Pesanan?"}

    KeputusanTerima -- "Tolak" --> Tolak["Status Pesanan = DITOLAK"]
    Tolak --> Tick

    KeputusanTerima -- "Mitigasi Dulu" --> Mitigasi["Minta Jaminan (-40% Risiko) / Tawarkan Sopir (0% Risiko)"]
    Mitigasi --> PilihUnit

    KeputusanTerima -- "Langsung Proses" --> PilihUnit["Buka Modal Pilih Unit & Cek Kompatibilitas Kelas"]
    PilihUnit --> CekBentrok{"Jadwal Bentrok (Collision Check)?"}

    CekBentrok -- "Ya" --> PilihLain["Pilih Unit Lain / Tunda"]
    PilihLain --> PilihUnit

    CekBentrok -- "Tidak" --> MulaiSewa["Status Unit = DISEWA, Tambah Pemasukan Kas, Buat SesiSewa"]
    MulaiSewa --> CekJatuhTempo{"Sudah Mencapai Jam Selesai Sewa?"}

    CekJatuhTempo -- "Belum" --> Tick
    CekJatuhTempo -- "Ya" --> CekKabur{"Tanpa Sopir & Risiko >= 50 & Trigger Kabur?"}

    CekKabur -- "Tidak (Normal)" --> KembaliNormal["Unit = SIAP, Mesin Aus 5-10%, Odometer Bertambah"]
    KembaliNormal --> CekAus{"Kondisi Mesin < 40%?"}
    CekAus -- "Ya" --> Servis["Status Unit = SERVIS (Perlu Perbaikan di Garasi)"]
    CekAus -- "Tidak" --> Selesai(["Siklus Selesai - Siap Disewa Lagi"])
    Servis --> Selesai

    CekKabur -- "Ya (Krisis Penggelapan)" --> Krisis["Status Unit = HILANG, Muncul Modal EventKrisis"]
    Krisis --> Telepon["Aksi 1: Telepon Nomor Penyewa"]
    Telepon --> Terhubung{"Panggilan Terhubung?"}

    Terhubung -- "Ya (Kooperatif)" --> Denda["Bayar Denda Rp 100.000, Unit Kembali SIAP"]
    Denda --> Selesai

    Terhubung -- "Tidak (Eskalasi)" --> PilihEskalasi{"Pilih Tindakan Eskalasi"}
    PilihEskalasi -- "Matikan Mesin GPS" --> CekGPS{"GPS Terpasang?"}
    CekGPS -- "Ya" --> Cutoff["Remote Cutoff, Biaya Tim Rp 500.000, Unit Kembali SIAP"]
    CekGPS -- "Tidak" --> PilihEskalasi
    Cutoff --> Selesai

    PilihEskalasi -- "Lapor Polisi (Rp 5 Jt)" --> HasilPolisi{"Berhasil (35%)?"}
    HasilPolisi -- "Ya" --> KembaliPolisi["Unit Kembali SIAP"]
    HasilPolisi -- "Tidak" --> PilihEskalasi
    KembaliPolisi --> Selesai

    PilihEskalasi -- "By One Akamsi" --> HasilAkamsi{"Sukses Nego (65%)?"}
    HasilAkamsi -- "Ya" --> KembaliAkamsi["Bayar Tebusan Rp 2,5 Jt, Unit Kembali SIAP"]
    HasilAkamsi -- "Tidak" --> Ricuh["Bayar Biaya Medis Rp 1 Jt, Unit Pindah Lokasi"]
    Ricuh --> PilihEskalasi
    KembaliAkamsi --> Selesai

    PilihEskalasi -- "Ikhlas (Write-off)" --> HapusAset["Hapus Unit dari Armada (Total Asset Loss)"]
    HapusAset --> Selesai
```

---

## 6. State Machine Diagram (`Kendaraan.StatusSewa`)

Diagram berikut memodelkan siklus hidup status setiap objek `Kendaraan` berdasarkan enum `Kendaraan.StatusSewa` (`SIAP`, `DISEWA`, `SERVIS`, `HILANG`).

```mermaid
stateDiagram-v2
    [*] --> SIAP : "Inisialisasi / Beli Unit Baru atau Bekas"

    SIAP --> DISEWA : "konfirmasiSewaDenganUnit() berhasil"
    SIAP --> SERVIS : "kurangiKondisi() -> kondisiMesin < 40.0%"

    DISEWA --> SIAP : "evaluasiWaktu() -> Pengembalian normal (kondisi >= 40%)"
    DISEWA --> SERVIS : "Pengembalian normal -> kurangiKondisi() < 40.0%"
    DISEWA --> HILANG : "evaluasiWaktu() -> MobilDibawaKaburException"

    SERVIS --> SIAP : "servisKendaraan() -> perbaikiMesin() (kondisi = 100%)"

    HILANG --> SIAP : "aksiTeleponPenyewa() terhubung / aksiMatikanMesinRemote() / polisi atau akamsi sukses"
    HILANG --> [*] : "aksiIkhlas() -> hapusKendaraan(plat)"
```
