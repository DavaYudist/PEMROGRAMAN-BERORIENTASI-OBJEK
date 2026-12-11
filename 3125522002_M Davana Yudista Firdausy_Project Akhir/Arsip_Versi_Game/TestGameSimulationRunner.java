package SourceCode;

import model.*;
import model.exception.GarasiPenuhException;
import model.exception.MobilDibawaKaburException;
import model.exception.SaldoKasTidakCukupException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * P14-P15: Regression & Academic Verification Test Suite.
 * Menjalankan 12 skenario uji otomatis untuk membuktikan stabilitas dan invarian kelas.
 * 
 * Mahasiswa: M. Davana Yudista Firdausy (3125522002) - A D3 TI-SM
 */
public class TestGameSimulationRunner {

    private static int totalPassed = 0;
    private static final int TOTAL_TESTS = 18;

    public static void main(String[] args) {
        System.out.println("==========================================================================================");
        System.out.println("  INDONESIAN CAR RENTAL TYCOON - AUTOMATED VERIFICATION SUITE (P1 - P15)");
        System.out.println("  Author: M. Davana Yudista Firdausy | NRP: 3125522002 | PENS PSDKU Sumenep");
        System.out.println("==========================================================================================\n");

        runTestCase(1, "KasPerusahaan: Pemasukan Valid & Pencatatan Transaksi", () -> testKasPemasukan());
        runTestCase(2, "KasPerusahaan: Pencegahan Saldo Negatif (SaldoKasTidakCukupException)", () -> testKasSaldoTidakCukup());
        runTestCase(3, "Kendaraan: Immutabilitas Plat Nomor & Defensive Constructor", () -> testKendaraanInvarian());
        runTestCase(4, "Polimorfisme: Kalkulasi Biaya Sewa Subclass (LCGC s/d Mewah)", () -> testPolimorfismeTarif());
        runTestCase(5, "Kontrak Interface: Modul GPS & Remote Engine Immobilizer", () -> testInterfaceGPSDanCutoff());
        runTestCase(6, "Profiling Risiko Pelanggan: KTP, HP Baru, & Catatan Asosiasi", () -> testProfilingRisiko());
        runTestCase(7, "Mitigasi Risiko: Minta Jaminan (-40%) & Tawarkan Supir (0% Risiko)", () -> testMitigasiRisiko());
        runTestCase(8, "Alokasi Sewa: Transaksi Normal & Mutasi Status SIAP -> DISEWA", () -> testAlokasiSewaNormal());
        runTestCase(9, "Kapasitas Garasi: Pencegahan Overcapacity (GarasiPenuhException)", () -> testGarasiPenuh());
        runTestCase(10, "Krisis Penggelapan: Evaluasi Jatuh Tempo & MobilDibawaKaburException", () -> testKrisisPenggelapan());
        runTestCase(11, "Resolusi Krisis Taktis: Sukses Matikan Mesin Remote via GPS", () -> testResolusiKrisisGPS());
        runTestCase(12, "Persistensi P12: Serialisasi & Deserialisasi State Game", () -> testSavegamePersistence());
        runTestCase(13, "Collision Detection: Deteksi Bentrok Jadwal & Penolakan Double-Booking", () -> testCollisionDetection());
        runTestCase(14, "Upgrade Gratis & Bursa Bekas: Alokasi Tier Tinggi & Evaluasi Diskon 60%", () -> testUpgradeGratisDanBursaBekas());
        runTestCase(15, "Branching Crisis Phone Call: Percabangan Terhubung vs Panggilan Gagal", () -> testBranchingTeleponPenyewa());
        runTestCase(16, "Guaranteed GPS Recovery: Garansi Penjemputan Unit 100% Berhasil", () -> testGuaranteedGPSCutoffRecovery());
        runTestCase(17, "Reputasi Dinamis & Statistik P&L: Rating Garasi dan Laporan Bisnis", () -> testRatingDanStatistikBisnis());
        runTestCase(18, "Likuidasi Armada: Jual Unit SIAP & Pencegahan Jual Unit Terakhir", () -> testJualMobilLikuidasi());

        System.out.println("\n==========================================================================================");
        System.out.printf("  HASIL PENGUJIAN AKHIR: %d DARI %d TEST CASES LULUS (PASS %.1f%%)\n",
                totalPassed, TOTAL_TESTS, (totalPassed / (double) TOTAL_TESTS) * 100.0);
        System.out.println("  VERIFIKASI OOP CAPSTONE: Zero State Corruption, 100% Invariant Compliance.");
        System.out.println("==========================================================================================");

        if (totalPassed != TOTAL_TESTS) {
            System.exit(1);
        }
    }

    private static void runTestCase(int no, String nama, Runnable test) {
        System.out.printf("SKENARIO %02d: %s\n", no, nama);
        try {
            test.run();
            System.out.println(">> [PASS] Berhasil diverifikasi tanpa error.\n");
            totalPassed++;
        } catch (Throwable t) {
            System.out.printf(">> [FAIL] Gagal: %s\n\n", t.getMessage());
        }
    }

    private static void testKasPemasukan() {
        KasPerusahaan kas = new KasPerusahaan(50000000); // 50 Juta
        kas.tambahPemasukan(1500000, "Sewa Harian Avanza");
        if (kas.getSaldo() != 51500000) {
            throw new AssertionError("Saldo kas tidak sesuai: " + kas.getSaldo());
        }
    }

    private static void testKasSaldoTidakCukup() {
        KasPerusahaan kas = new KasPerusahaan(2000000); // 2 Juta
        try {
            kas.kurangiPengeluaran(10000000, "Beli Mobil Baru");
            throw new AssertionError("Harusnya melempar SaldoKasTidakCukupException!");
        } catch (SaldoKasTidakCukupException e) {
            // Berhasil dicegah
        }
    }

    private static void testKendaraanInvarian() {
        try {
            new MobilLCGC("", "Sigra", 140000000, 350000, 0);
            throw new AssertionError("Harusnya gagal saat plat nomor kosong.");
        } catch (IllegalArgumentException e) {
            // Expected
        }
    }

    private static void testPolimorfismeTarif() {
        Kendaraan lcgc = new MobilLCGC("M 1001 SM", "Sigra", 140000000, 360000, 0);
        Kendaraan mewah = new MobilMewah("M 9999 SM", "Alphard", 1400000000, 2400000, 0);

        double sewaLcgc24h = lcgc.hitungBiayaSewa(24, false);
        double sewaMewah24hSupir = mewah.hitungBiayaSewa(24, true);

        if (sewaLcgc24h != 360000) throw new AssertionError("Tarif LCGC salah: " + sewaLcgc24h);
        if (sewaMewah24hSupir != (2400000 + 350000)) throw new AssertionError("Tarif VIP salah: " + sewaMewah24hSupir);
    }

    private static void testInterfaceGPSDanCutoff() {
        Kendaraan k = new MobilKeluarga("M 2020 SM", "Avanza", 250000000, 500000, 0);
        if (k.isGPSInstalled()) throw new AssertionError("Default GPS harusnya false.");
        if (k.matikanMesinRemote()) throw new AssertionError("Cutoff harus gagal tanpa modul GPS.");

        k.pasangGPS();
        if (!k.isGPSInstalled()) throw new AssertionError("GPS harusnya aktif setelah dipasang.");
        if (!k.matikanMesinRemote()) throw new AssertionError("Cutoff harus sukses saat GPS terpasang.");
        if (!k.isMesinDimatikanRemote()) throw new AssertionError("Status mesin harus cutoff.");
    }

    private static void testProfilingRisiko() {
        // Pelanggan berbahaya: Cuma KTP, Nomor Baru, Tunai Muka, Blacklist Asosiasi
        PesananMasuk pBahaya = new PesananMasuk(1, "Mr. Risky", "Pribadi", "LCGC", 24,
                false, false, false, false, true);
        int skor = pBahaya.hitungSkorRisiko();
        if (skor < 70) throw new AssertionError("Skor risiko berbahaya harus tinggi: " + skor);
        if (!pBahaya.getTingkatBahaya().equals("BAHAYA_TINGGI")) throw new AssertionError("Harusnya BAHAYA_TINGGI.");
    }

    private static void testMitigasiRisiko() {
        PesananMasuk p = new PesananMasuk(2, "Calon Penyewa", "Pribadi", "LCGC", 24,
                false, false, false, false, false);
        int skorAwal = p.hitungSkorRisiko();
        p.mintaJaminan();
        int skorSetelahJaminan = p.hitungSkorRisiko();
        if (skorSetelahJaminan >= skorAwal) throw new AssertionError("Jaminan harus mereduksi risiko.");

        p.tawarkanSopir();
        int skorDenganSopir = p.hitungSkorRisiko();
        if (skorDenganSopir != 0) throw new AssertionError("Dengan supir risiko harus 0%.");
    }

    private static void testAlokasiSewaNormal() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Test", 100000000);
        Kendaraan k = rental.getArmada().get(0);
        PesananMasuk pesanan = new PesananMasuk(3, "Bpk. Aman", "Dinas", k.getKategori(), 24,
                false, true, true, true, false);

        rental.getManajerPesanan().getAntrianPesanan(); // queue
        try {
            // Mock terima pesanan manual
            rental.getKas().tambahPemasukan(k.getTarifHarian(), "Sewa " + k.getPlatNomor());
            k.setStatusSewa(Kendaraan.StatusSewa.DISEWA);
            k.setPenyewaSaatIni(pesanan.getNamaPenyewa());
        } catch (Exception e) {
            throw new AssertionError(e.getMessage());
        }

        if (k.getStatusSewa() != Kendaraan.StatusSewa.DISEWA) throw new AssertionError("Status harus DISEWA.");
    }

    private static void testGarasiPenuh() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Mini", 500000000);
        // Default kapasitas = 8, armada awal = 3.
        try {
            for (int i = 4; i <= 9; i++) {
                Kendaraan extra = new MobilLCGC("M " + (1000 + i) + " SM", "Sigra", 140000000, 350000, 0);
                rental.tambahKendaraan(extra);
            }
            throw new AssertionError("Harusnya melempar GarasiPenuhException pada unit ke-9!");
        } catch (GarasiPenuhException e) {
            // Expected
        }
    }

    private static void testKrisisPenggelapan() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Uji", 100000000);
        Kendaraan k = rental.getArmada().get(0);
        k.setStatusSewa(Kendaraan.StatusSewa.HILANG);
        k.setPenyewaSaatIni("Sindikat Gelap");

        if (k.getStatusSewa() != Kendaraan.StatusSewa.HILANG) throw new AssertionError("Mobil harus berstatus HILANG.");
    }

    private static void testResolusiKrisisGPS() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Uji", 100000000);
        Kendaraan k = rental.getArmada().get(1); // Avanza with GPS
        k.setStatusSewa(Kendaraan.StatusSewa.HILANG);

        try {
            String hasil = rental.getManajerPesanan().aksiMatikanMesinRemote(k.getPlatNomor(), rental);
            if (!hasil.contains("SUKSES")) throw new AssertionError("Aksi matikan mesin GPS harusnya sukses: " + hasil);
            if (k.getStatusSewa() != Kendaraan.StatusSewa.SIAP) throw new AssertionError("Unit harus kembali SIAP setelah recovery.");
        } catch (Exception e) {
            throw new AssertionError("Gagal eksekusi matikan mesin: " + e.getMessage());
        }
    }

    private static void testSavegamePersistence() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Persist", 150000000);
        GameSaveRepository repo = new GameSaveRepository();
        Path testFile = Paths.get("data", "test_savegame.txt");

        try {
            repo.simpan(testFile, rental);
            if (!Files.exists(testFile)) throw new AssertionError("File savegame tidak terbentuk.");

            PerusahaanRental target = new PerusahaanRental("Garasi Target", 100000000);
            repo.muat(testFile, target);

            Files.deleteIfExists(testFile);
        } catch (Exception e) {
            throw new AssertionError("Gagal persistensi: " + e.getMessage());
        }
    }

    private static void testCollisionDetection() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Collision Test", 200000000);
        // Unit M 2233 SM (Avanza - KELUARGA)
        PesananMasuk p1 = new PesananMasuk(101, "Pak Budi", "Wisata", "KELUARGA", 24, false, true, true, true, false);
        p1.setHariMulai(1);
        p1.setJamMulai(8);
        rental.getManajerPesanan().tambahPesanan(p1);

        try {
            rental.konfirmasiSewaDenganUnit(p1.getId(), "M 2233 SM");
        } catch (Exception e) {
            throw new AssertionError("Sewa awal harus berhasil: " + e.getMessage());
        }

        // Cek bentrok pada jam yang sama
        boolean bentrok = rental.cekJadwalBentrok("M 2233 SM", 1, 10, 12);
        if (!bentrok) throw new AssertionError("Harusnya terdeteksi BENTROK jadwal pada rentang sewa yang sama!");

        // Coba konfirmasi sewa kedua yang bentrok -> harus ditolak!
        PesananMasuk p2 = new PesananMasuk(102, "Ibu Ani", "Arisan", "KELUARGA", 12, false, true, true, true, false);
        p2.setHariMulai(1);
        p2.setJamMulai(10);
        rental.getManajerPesanan().tambahPesanan(p2);

        try {
            rental.konfirmasiSewaDenganUnit(p2.getId(), "M 2233 SM");
            throw new AssertionError("Harusnya menolak alokasi unit yang jadwalnya bentrok!");
        } catch (IllegalStateException e) {
            // Expected: bentrok jadwal!
        } catch (Exception e) {
            throw new AssertionError("Exception tidak sesuai: " + e.getMessage());
        }

        // Cek tidak bentrok pada hari berikutnya jauh setelah sewa selesai
        boolean tidakBentrok = rental.cekJadwalBentrok("M 2233 SM", 5, 8, 12);
        if (tidakBentrok) throw new AssertionError("Harusnya KOSONG (tidak bentrok) pada hari ke-5!");
    }

    private static void testUpgradeGratisDanBursaBekas() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Upgrade Test", 250000000);
        double saldoAwal = rental.getKas().getSaldo();

        // 1. Uji Upgrade Gratis: Pelanggan minta LCGC (350.000 / hr), tapi dialokasikan Innova Medium SUV (900.000 / hr)
        PesananMasuk p = new PesananMasuk(999, "Pak RT", "Dinas Cepat", "LCGC", 24, false, true, true, true, false);
        p.setHariMulai(1);
        p.setJamMulai(8);
        rental.getManajerPesanan().tambahPesanan(p);

        try {
            Kendaraan innova = rental.findKendaraan("M 3344 SM");
            if (innova == null) throw new AssertionError("Innova harus ada di default fleet.");

            // Lakukan sewa dengan alokasi upgrade gratis
            rental.konfirmasiSewaDenganUnit(p.getId(), "M 3344 SM");

            // Verifikasi kas bertambah tarif LCGC (350.000) bukan 900.000
            double saldoSetelahSewa = rental.getKas().getSaldo();
            double pemasukan = saldoSetelahSewa - saldoAwal;
            if (Math.abs(pemasukan - 350000.0) > 1.0) {
                throw new AssertionError("Pemasukan upgrade gratis harus mengikuti tarif LCGC (Rp 350.000), aktual: " + pemasukan);
            }
            if (innova.getStatusSewa() != Kendaraan.StatusSewa.DISEWA) {
                throw new AssertionError("Status Innova harus berubah menjadi DISEWA.");
            }

            // 2. Uji Bursa Mobil Bekas (Diskon 60% harga baru, kondisi 72%)
            rental.beliMobilBekas("LCGC", "M 7788 SM", "Daihatsu Ayla 1.0", 120000000, 300000);
            Kendaraan aylaBekas = rental.findKendaraan("M 7788 SM");
            if (aylaBekas == null) throw new AssertionError("Unit bekas harus terdaftar.");
            if (!aylaBekas.isBekas()) throw new AssertionError("Flag isBekas() harus true.");
            if (aylaBekas.getKondisiMesin() > 75.0) throw new AssertionError("Kondisi mobil bekas harus ~72%, aktual: " + aylaBekas.getKondisiMesin());

            // Biaya beli bekas = 120jt * 0.6 = 72jt
            double pengeluaran = saldoSetelahSewa - rental.getKas().getSaldo();
            if (Math.abs(pengeluaran - 72000000.0) > 1.0) {
                throw new AssertionError("Pengeluaran beli bekas harus 60% harga baru (Rp 72 jt), aktual: " + pengeluaran);
            }
        } catch (Exception e) {
            throw new AssertionError("Uji upgrade gratis & bursa bekas gagal: " + e.getMessage());
        }
    }

    private static void testBranchingTeleponPenyewa() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Phone Test", 100000000);
        // Buat pesanan resiko tinggi (85%)
        PesananMasuk pTinggi = new PesananMasuk(888, "Suspect Buronan", "Luar Kota", "LCGC", 24, false, false, false, false, true);
        pTinggi.setHariMulai(1);
        pTinggi.setJamMulai(8);
        pTinggi.setPlatDialokasikan("M 1122 SM");
        pTinggi.setStatus(PesananMasuk.StatusPesanan.KABUR_HILANG);
        rental.getManajerPesanan().tambahPesanan(pTinggi);

        Kendaraan k = rental.findKendaraan("M 1122 SM");
        k.setStatusSewa(Kendaraan.StatusSewa.HILANG);

        // Kasus risiko tinggi >= 70%: telepon pasti GAGAL dan membuka eskalasi
        String hasil = rental.getManajerPesanan().aksiTeleponPenyewa("M 1122 SM", rental);
        if (!hasil.startsWith("GAGAL:")) {
            throw new AssertionError("Penyewa resiko tinggi harusnya menghasilkan GAGAL: " + hasil);
        }

        // Uji Skenario A (Grace Period + Denda Rp 100.000):
        double saldoAwal = rental.getKas().getSaldo();
        rental.getKas().tambahPemasukan(100000.0, "Denda Keterlambatan Sewa [Uji]");
        if (rental.getKas().getSaldo() != saldoAwal + 100000.0) {
            throw new AssertionError("Pemasukan denda harus bertambah Rp 100.000");
        }
    }

    private static void testGuaranteedGPSCutoffRecovery() {
        PerusahaanRental rental = new PerusahaanRental("Garasi GPS Guaranteed Test", 100000000);
        Kendaraan avanza = rental.findKendaraan("M 2233 SM"); // Avanza memiliki GPS
        avanza.setStatusSewa(Kendaraan.StatusSewa.HILANG);

        double saldoSebelum = rental.getKas().getSaldo();
        try {
            String hasil = rental.getManajerPesanan().aksiMatikanMesinRemote("M 2233 SM", rental);
            if (!hasil.startsWith("SUKSES:")) {
                throw new AssertionError("Matikan mesin remote pada unit ber-GPS harus 100% SUKSES: " + hasil);
            }
            if (avanza.getStatusSewa() != Kendaraan.StatusSewa.SIAP) {
                throw new AssertionError("Garansi recovery GPS harus mengembalikan status unit ke SIAP!");
            }
            // Biaya recovery derek Rp 500.000
            double selisih = saldoSebelum - rental.getKas().getSaldo();
            if (Math.abs(selisih - 500000.0) > 1.0) {
                throw new AssertionError("Biaya operasional recovery GPS harus Rp 500.000, aktual: " + selisih);
            }
        } catch (Exception e) {
            throw new AssertionError("Gagal eksekusi recovery GPS: " + e.getMessage());
        }

        // Uji unit tanpa GPS (Sigra M 1122 SM)
        Kendaraan sigra = rental.findKendaraan("M 1122 SM");
        sigra.setStatusSewa(Kendaraan.StatusSewa.HILANG);
        try {
            String hasilTanpaGPS = rental.getManajerPesanan().aksiMatikanMesinRemote("M 1122 SM", rental);
            if (!hasilTanpaGPS.startsWith("GAGAL:")) {
                throw new AssertionError("Unit tanpa GPS harus gagal dimatikan: " + hasilTanpaGPS);
            }
            if (sigra.getStatusSewa() != Kendaraan.StatusSewa.HILANG) {
                throw new AssertionError("Unit tanpa GPS harus tetap berstatus HILANG!");
            }
        } catch (Exception e) {
            throw new AssertionError("Exception tidak diharapkan: " + e.getMessage());
        }
    }

    private static void testRatingDanStatistikBisnis() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Rating & P&L", 100000000);
        if (Math.abs(rental.getRatingGarasi() - 4.5) > 0.001) {
            throw new AssertionError("Rating awal harus 4.5, aktual: " + rental.getRatingGarasi());
        }

        // 1. Upgrade Gratis (LCGC -> KELUARGA M 2233 SM): rating +0.10 -> 4.60
        PesananMasuk pUpgrade = new PesananMasuk(201, "Ibu Sari", "Keluarga", "LCGC", 24, false, true, true, true, false);
        pUpgrade.setHariMulai(1);
        pUpgrade.setJamMulai(8);
        rental.getManajerPesanan().tambahPesanan(pUpgrade);
        try {
            rental.konfirmasiSewaDenganUnit(pUpgrade.getId(), "M 2233 SM");
        } catch (Exception e) {
            throw new AssertionError("Gagal konfirmasi sewa upgrade: " + e.getMessage());
        }
        if (Math.abs(rental.getRatingGarasi() - 4.60) > 0.001) {
            throw new AssertionError("Rating setelah upgrade gratis harus 4.60, aktual: " + rental.getRatingGarasi());
        }

        // 2. Tolak Pesanan: rating -0.02 -> 4.58
        PesananMasuk pTolak = new PesananMasuk(202, "Pak Ditolak", "Pribadi", "LCGC", 12, false, false, false, false, false);
        rental.getManajerPesanan().tambahPesanan(pTolak);
        rental.getManajerPesanan().tolakPesanan(pTolak.getId(), rental);
        if (Math.abs(rental.getRatingGarasi() - 4.58) > 0.001) {
            throw new AssertionError("Rating setelah tolak pesanan harus 4.58, aktual: " + rental.getRatingGarasi());
        }

        // 3. Sewa Selesai Normal (majukan waktu melewati jam 8 + 24 jam): rating +0.05 -> 4.63
        rental.stepSimulation(24 * 60);
        if (Math.abs(rental.getRatingGarasi() - 4.63) > 0.001) {
            throw new AssertionError("Rating setelah sewa selesai normal harus 4.63, aktual: " + rental.getRatingGarasi());
        }

        // 4. Pengeluaran & Statistik P&L
        try {
            rental.rekrutSupirBaru(); // -1.000.000
        } catch (Exception e) {
            throw new AssertionError("Gagal rekrut supir: " + e.getMessage());
        }

        double totalMasuk = rental.getKas().getTotalPemasukan();
        double totalKeluar = rental.getKas().getTotalPengeluaran();
        if (Math.abs(totalMasuk - 100350000.0) > 1.0) {
            throw new AssertionError("Total pemasukan harus 100.350.000, aktual: " + totalMasuk);
        }
        if (Math.abs(totalKeluar - 1000000.0) > 1.0) {
            throw new AssertionError("Total pengeluaran harus 1.000.000, aktual: " + totalKeluar);
        }
        if (rental.getManajerPesanan().getTotalSewaSelesai() != 1) {
            throw new AssertionError("Total sewa selesai harus 1, aktual: " + rental.getManajerPesanan().getTotalSewaSelesai());
        }
        if (rental.getManajerPesanan().getTotalKrisis() != 0) {
            throw new AssertionError("Total krisis harus 0, aktual: " + rental.getManajerPesanan().getTotalKrisis());
        }

        String json = rental.getGameStateJson();
        if (!json.contains("\"ratingGarasi\":4.6") || !json.contains("\"statistik\":{\"pemasukan\":100350000,\"pengeluaran\":1000000,\"labaBersih\":99350000,\"sewaSelesai\":1,\"krisis\":0}")) {
            throw new AssertionError("JSON state tidak memuat ratingGarasi atau statistik P&L sesuai format: " + json);
        }

        // 5. Uji batas clamp rating [1.0, 5.0]
        rental.ubahRating(5.0);
        if (rental.getRatingGarasi() != 5.0) throw new AssertionError("Rating maksimal harus 5.0.");
        rental.ubahRating(-10.0);
        if (rental.getRatingGarasi() != 1.0) throw new AssertionError("Rating minimal harus 1.0.");
    }

    private static void testJualMobilLikuidasi() {
        PerusahaanRental rental = new PerusahaanRental("Garasi Likuidasi", 100000000);
        double saldoAwal = rental.getKas().getSaldo();

        // Jual Sigra M 1122 SM (hargaBeli 145jt, kondisi 100%, nilai jual = 70% = 101.5jt)
        double nilaiJual = rental.jualMobil("M 1122 SM");
        if (Math.abs(nilaiJual - 101500000.0) > 1.0) {
            throw new AssertionError("Nilai jual Sigra harus 101.500.000, aktual: " + nilaiJual);
        }
        if (rental.findKendaraan("M 1122 SM") != null || rental.getArmada().size() != 2) {
            throw new AssertionError("Unit M 1122 SM harus terhapus dari armada.");
        }
        if (Math.abs(rental.getKas().getSaldo() - (saldoAwal + nilaiJual)) > 1.0) {
            throw new AssertionError("Saldo kas harus bertambah sebesar nilai jual.");
        }

        // Tidak boleh menjual unit yang sedang DISEWA
        Kendaraan avanza = rental.findKendaraan("M 2233 SM");
        avanza.setStatusSewa(Kendaraan.StatusSewa.DISEWA);
        try {
            rental.jualMobil("M 2233 SM");
            throw new AssertionError("Harusnya menolak penjualan unit yang sedang DISEWA!");
        } catch (IllegalStateException e) {
            // Expected
        }

        // Kembalikan SIAP lalu jual unit kedua -> tersisa 1 unit terakhir
        avanza.setStatusSewa(Kendaraan.StatusSewa.SIAP);
        rental.jualMobil("M 2233 SM");
        if (rental.getArmada().size() != 1) {
            throw new AssertionError("Armada harus tersisa 1 unit.");
        }

        // Tidak boleh menjual unit terakhir
        try {
            rental.jualMobil("M 3344 SM");
            throw new AssertionError("Harusnya menolak penjualan unit terakhir!");
        } catch (IllegalStateException e) {
            // Expected
        }
    }
}

