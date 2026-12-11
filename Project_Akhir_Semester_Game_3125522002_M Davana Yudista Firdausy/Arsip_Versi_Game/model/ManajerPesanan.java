package model;

import model.exception.MobilDibawaKaburException;
import model.exception.SaldoKasTidakCukupException;

import java.io.Serializable;
import java.util.*;

/**
 * P8-P11: Pengelola Antrian Pemesanan & Krisis Penggelapan Mobil (Indonesian Rental Dynamics).
 */
public class ManajerPesanan implements Serializable {
    private static final long serialVersionUID = 1L;

    private final List<PesananMasuk> antrianPesanan;
    private final List<SesiSewa> daftarSesiSewa;
    private long autoIncrementId = 1;
    private long autoIncrementSesiId = 1;
    private int totalSewaSelesaiArsip = 0;
    private final Random random = new Random();

    // Event Krisis Terkini
    public static class EventKrisis implements Serializable {
        private static final long serialVersionUID = 1L;
        public final String plat;
        public final String penyewa;
        public final String pesan;
        public final int skorRisiko;
        public final boolean butuhTindakan;
        public String hasilTindakan;
        public String tahap; // "AWAL", "TERHUBUNG", "ESKALASI"

        public EventKrisis(String plat, String penyewa, String pesan, int skorRisiko, boolean butuhTindakan) {
            this.plat = plat;
            this.penyewa = penyewa;
            this.pesan = pesan;
            this.skorRisiko = skorRisiko;
            this.butuhTindakan = butuhTindakan;
            this.hasilTindakan = "";
            this.tahap = "AWAL";
        }

        public String toJson() {
            return String.format(Locale.US,
                "{\"plat\":\"%s\",\"penyewa\":\"%s\",\"pesan\":\"%s\",\"skorRisiko\":%d,\"butuhTindakan\":%b,\"hasil\":\"%s\",\"tahap\":\"%s\"}",
                PesananMasuk.escapeJson(plat), PesananMasuk.escapeJson(penyewa), PesananMasuk.escapeJson(pesan),
                skorRisiko, butuhTindakan, PesananMasuk.escapeJson(hasilTindakan), PesananMasuk.escapeJson(tahap));
        }
    }

    private final List<EventKrisis> riwayatKrisis;
    private EventKrisis krisisAktif;

    public ManajerPesanan() {
        this.antrianPesanan = new ArrayList<>();
        this.daftarSesiSewa = new ArrayList<>();
        this.riwayatKrisis = new ArrayList<>();
        this.krisisAktif = null;
    }

    /**
     * Generator Otomatis Pesanan Pelanggan Domestik Indonesia
     */
    public PesananMasuk generatePesananOtomatis(int hari, int jam) {
        return generatePesananOtomatis(hari, jam, null);
    }

    public PesananMasuk generatePesananOtomatis(int hari, int jam, PerusahaanRental rental) {
        boolean isCV = (rental != null && rental.isBadanUsahaCV());
        boolean instansiResmi = isCV && (random.nextDouble() < 0.25);

        String nama;
        String keperluan;
        int durasi;
        boolean dokumen;
        boolean noHpLama;
        boolean transfer;
        boolean blacklist;
        boolean luarKota;

        String[] kategoriList = {"LCGC", "KELUARGA", "MEDIUM_SUV", "MEWAH_VIP"};
        String kategori = kategoriList[random.nextInt(kategoriList.length)];

        if (instansiResmi) {
            String[] namaInstansi = {
                "Pemkab Sumenep", "Dinas PU Jawa Timur", "PT Garam Persero",
                "Kampus PENS PSDKU", "Bank Jatim Cab. Sumenep", "PLN UP3 Madura"
            };
            nama = namaInstansi[random.nextInt(namaInstansi.length)];
            keperluan = "Kontrak Dinas & Operasional Instansi Resmi";
            int[] durasiInstansi = {48, 72, 168};
            durasi = durasiInstansi[random.nextInt(durasiInstansi.length)];
            dokumen = true;
            noHpLama = true;
            transfer = true;
            blacklist = false;
            luarKota = false;
        } else {
            String[] namaDepan = {"Bpk. Sugeng", "Ibu Sri Wahyuni", "Mas Rian", "Bpk. Bambang", "Pemuda Madura", "Tamu Hotel", "Bpk. Hendra", "Ibu Maya"};
            String[] namaBelakang = {"Sumenep", "Pamekasan", "Surabaya", "Jakarta", "Malang", "Bangkalan"};
            nama = namaDepan[random.nextInt(namaDepan.length)] + " " + namaBelakang[random.nextInt(namaBelakang.length)];

            String[] keperluanList = {
                "Wisuda Putra di Kampus PENS",
                "Wisata Keluarga ke Pantai Lombang & Keraton",
                "Kunjungan Kerja Dinas Pemkab Sumenep",
                "Pernikahan Saudara di Kalianget",
                "Proyek Konstruksi Luar Kota",
                "Acara Mendesak Keluarga (Malam Hari)"
            };
            keperluan = keperluanList[random.nextInt(keperluanList.length)];

            int[] durasiOpsi = {12, 24, 24, 48, 72, 168}; // Jam
            durasi = durasiOpsi[random.nextInt(durasiOpsi.length)];

            dokumen = random.nextDouble() > 0.35; // 65% lengkap, 35% cuma KTP
            noHpLama = random.nextDouble() > 0.40; // 60% no lama, 40% no baru
            transfer = random.nextDouble() > 0.45; // 55% transfer, 45% tunai
            blacklist = random.nextDouble() < 0.15; // 15% suspect blacklist
            luarKota = keperluan.contains("Luar Kota") || (random.nextDouble() < 0.30);
        }

        boolean supir = (kategori.equals("MEWAH_VIP")) || (random.nextDouble() < 0.25);
        int hariMulai = (random.nextDouble() < 0.70) ? hari : (hari + 1 + random.nextInt(2));

        PesananMasuk p = new PesananMasuk(autoIncrementId++, nama, keperluan, kategori, durasi,
                supir, dokumen, noHpLama, transfer, blacklist, luarKota, instansiResmi);
        p.setHariMulai(hariMulai);
        p.setJamMulai(jam);

        antrianPesanan.add(p);
        pangkasAntrianPesanan();
        return p;
    }

    public static int getTierLevel(String kategori) {
        if (kategori == null) return 0;
        switch (kategori.toUpperCase()) {
            case "LCGC": return 0;
            case "KELUARGA": return 1;
            case "MEDIUM_SUV": return 2;
            case "MEWAH_VIP": return 3;
            default: return 1;
        }
    }

    public static double getTarifDasarKategori(String kategori) {
        if (kategori == null) return 350000.0;
        switch (kategori.toUpperCase()) {
            case "LCGC": return 350000.0;
            case "KELUARGA": return 550000.0;
            case "MEDIUM_SUV": return 900000.0;
            case "MEWAH_VIP": return 2800000.0;
            default: return 550000.0;
        }
    }

    /**
     * Memeriksa apakah jadwal sewa untuk kendaraan tertentu bentrok dengan sewa aktif atau reservasi yang sudah ada.
     */
    public boolean cekJadwalBentrok(String platNomor, int jamMulai, int durasiJam) {
        return cekJadwalBentrok(platNomor, 0, jamMulai, durasiJam, false);
    }

    public boolean cekJadwalBentrok(String platNomor, int hariMulai, int jamMulai, int durasiJam, boolean isCarWashInhouse) {
        int targetMulai = (hariMulai > 0) ? ((hariMulai - 1) * 24 + jamMulai) : jamMulai;
        int targetSelesai = targetMulai + durasiJam + (isCarWashInhouse ? 0 : 6);

        for (SesiSewa sesi : daftarSesiSewa) {
            if (!sesi.getPlatNomor().equalsIgnoreCase(platNomor)) continue;
            if (sesi.isSelesai() || sesi.isDibawaKabur()) continue;

            int sesiMulai = (sesi.getHariMulai() - 1) * 24 + sesi.getJamMulai();
            int sesiSelesai = sesiMulai + sesi.getDurasiJam() + (isCarWashInhouse ? 0 : 6);

            if (targetMulai < sesiSelesai && sesiMulai < targetSelesai) {
                return true; // Bentrok jadwal
            }
        }
        return false; // Kosong
    }

    /**
     * Konfirmasi Alokasi Unit Kendaraan Spesifik untuk Pesanan (Taploka "Pilih Unit").
     * Mendukung upgrade gratis jika dialokasikan kendaraan dengan kelas lebih tinggi.
     */
    public synchronized boolean konfirmasiSewaDenganUnit(long idPesanan, String platNomor, WaktuSimulasi waktu,
                                                        KasPerusahaan kas, PerusahaanRental rental)
            throws Exception {
        PesananMasuk target = cariPesanan(idPesanan);
        if (target == null) throw new IllegalArgumentException("Pesanan ID " + idPesanan + " tidak ditemukan.");
        if (target.getStatus() != PesananMasuk.StatusPesanan.PENDING) {
            throw new IllegalStateException("Pesanan ID " + idPesanan + " sudah diproses (Status: " + target.getStatus() + ").");
        }

        Kendaraan k = rental.findKendaraan(platNomor);
        if (k == null) throw new IllegalArgumentException("Kendaraan plat " + platNomor + " tidak ditemukan di armada.");
        if (k.getStatusSewa() == Kendaraan.StatusSewa.HILANG || k.getStatusSewa() == Kendaraan.StatusSewa.SERVIS) {
            throw new IllegalStateException("Kendaraan " + platNomor + " sedang tidak dapat disewa (Status: " + k.getStatusSewa() + ").");
        }

        // 1. Invariant: Validasi Kompatibilitas Kelas (Upgrade gratis diperbolehkan, downgrade ditolak)
        int orderTier = getTierLevel(target.getKategoriDiminta());
        int carTier = getTierLevel(k.getKategori());
        if (carTier < orderTier) {
            throw new IllegalStateException("Kelas unit " + k.getKategori() + " lebih rendah dari permintaan pelanggan (" + target.getKategoriDiminta() + ").");
        }

        // 2. Invariant: Validasi Tabrakan Jadwal (Collision Check)
        boolean bentrok = cekJadwalBentrok(platNomor, target.getHariMulai(), target.getJamMulai(), target.getDurasiJam(), rental.isCarWashInhouse());
        if (bentrok) {
            throw new IllegalStateException("Jadwal bentrok dengan sewa aktif untuk unit " + platNomor + ".");
        }

        // 2b. Invariant: Validasi Ketersediaan Supir Aktif
        if (target.isDenganSopir()) {
            int supirAktif = 0;
            for (SesiSewa s : daftarSesiSewa) {
                if (!s.isSelesai() && !s.isDibawaKabur() && s.isDenganSopir()) {
                    supirAktif++;
                }
            }
            if (supirAktif >= rental.getJumlahSupir()) {
                throw new IllegalStateException(
                    "Semua supir sedang bertugas (" + supirAktif + "/" + rental.getJumlahSupir() + "). Silakan rekrut supir baru!");
            }
        }

        // 3. Kalkulasi Biaya: Jika upgrade gratis, tarif dasar dihitung berdasarkan kelas yang diminta
        double totalBiaya;
        if (carTier > orderTier) {
            double tarifDasar = getTarifDasarKategori(target.getKategoriDiminta());
            totalBiaya = (tarifDasar / 24.0) * target.getDurasiJam();
            if (target.isDenganSopir()) {
                totalBiaya += (150000.0 / 24.0) * target.getDurasiJam();
            }
        } else {
            totalBiaya = k.hitungBiayaSewa(target.getDurasiJam(), target.isDenganSopir());
        }

        if (rental.getEventAktif() != null) {
            totalBiaya *= rental.getEventAktif().multiplierTarif;
        }

        // 4. Mutasi State Kendaraan
        k.setStatusSewa(Kendaraan.StatusSewa.DISEWA);
        k.setPenyewaSaatIni(target.getNamaPenyewa());
        k.setDurasiJamSewa(target.getDurasiJam());
        k.setJamMulaiSewa(waktu.getJam());
        k.setDenganSopir(target.isDenganSopir());

        // 5. Mutasi State Pesanan
        target.setStatus(PesananMasuk.StatusPesanan.DISEWA);
        target.setPlatDialokasikan(k.getPlatNomor());

        // 6. Catat Transaksi Finansial
        String upgradeNote = (carTier > orderTier) ? " (Upgrade Gratis dari " + target.getKategoriDiminta() + ")" : "";
        kas.tambahPemasukan(totalBiaya, "Sewa " + k.getMerk() + " [" + k.getPlatNomor() + "] oleh " + target.getNamaPenyewa() + upgradeNote);

        if (carTier > orderTier) {
            rental.ubahRating(0.10);
        }

        // 7. Buat Sesi Sewa untuk Gantt Timeline
        SesiSewa sesi = new SesiSewa(autoIncrementSesiId++, k.getPlatNomor(), target.getNamaPenyewa(),
                target.getHariMulai(), target.getJamMulai(), target.getDurasiJam(), totalBiaya, target.isDenganSopir());
        daftarSesiSewa.add(sesi);
        pangkasDaftarSesiSewa();

        return true;
    }

    public synchronized boolean konfirmasiSewaDenganUnit(String idPesanan, String platNomor, WaktuSimulasi waktu,
                                                        KasPerusahaan kas, PerusahaanRental rental)
            throws Exception {
        return konfirmasiSewaDenganUnit(Long.parseLong(idPesanan.trim()), platNomor, waktu, kas, rental);
    }

    public synchronized void terimaPesanan(long idPesanan, String platNomor, WaktuSimulasi waktu,
                                          KasPerusahaan kas, PerusahaanRental rental)
            throws Exception {
        konfirmasiSewaDenganUnit(idPesanan, platNomor, waktu, kas, rental);
    }

    public synchronized void tolakPesanan(long idPesanan) {
        tolakPesanan(idPesanan, null);
    }

    public synchronized void tolakPesanan(long idPesanan, PerusahaanRental rental) {
        PesananMasuk target = cariPesanan(idPesanan);
        if (target != null) {
            target.setStatus(PesananMasuk.StatusPesanan.DITOLAK);
            if (rental != null) {
                rental.ubahRating(-0.02);
            }
        }
    }

    public synchronized void mintaJaminan(long idPesanan) {
        PesananMasuk target = cariPesanan(idPesanan);
        if (target != null) {
            target.mintaJaminan();
        }
    }

    public synchronized void tawarkanSopir(long idPesanan) {
        PesananMasuk target = cariPesanan(idPesanan);
        if (target != null) {
            target.tawarkanSopir();
        }
    }

    /**
     * Evaluasi Waktu: Memeriksa apakah ada mobil sewa yang jatuh tempo atau dibawa kabur!
     */
    public synchronized void evaluasiWaktu(WaktuSimulasi waktu, KasPerusahaan kas, PerusahaanRental rental)
            throws MobilDibawaKaburException {
        int currentTotalJam = (waktu.getHari() - 1) * 24 + waktu.getJam();

        for (SesiSewa sesi : daftarSesiSewa) {
            if (sesi.isSelesai() || sesi.isDibawaKabur()) continue;

            int selesaiTotalJam = (sesi.getHariMulai() - 1) * 24 + sesi.getJamMulai() + sesi.getDurasiJam();
            if (currentTotalJam >= selesaiTotalJam) {
                Kendaraan k = rental.findKendaraan(sesi.getPlatNomor());
                if (k == null) continue;

                // Cek kemungkinan dibawa kabur berdasarkan skor risiko pesanan
                PesananMasuk refPesanan = null;
                for (PesananMasuk p : antrianPesanan) {
                    if (p.getPlatDialokasikan().equalsIgnoreCase(k.getPlatNomor()) && p.getStatus() == PesananMasuk.StatusPesanan.DISEWA) {
                        refPesanan = p;
                        break;
                    }
                }

                int risiko = (refPesanan != null) ? refPesanan.hitungSkorRisiko() : 20;

                // Jika risiko tinggi dan random trigger kena -> Mobil Dibawa Kabur!
                if (!sesi.isDenganSopir() && risiko >= 50 && (random.nextInt(100) < (risiko - 25))) {
                    sesi.setDibawaKabur(true);
                    k.setStatusSewa(Kendaraan.StatusSewa.HILANG);
                    if (refPesanan != null) refPesanan.setStatus(PesananMasuk.StatusPesanan.KABUR_HILANG);

                    String pesan = String.format("%s %s belum kembali dan diduga digelapkan oleh %s. Skor risiko penyewa %d%%.",
                            k.getMerk(), k.getPlatNomor(), sesi.getNamaPenyewa(), risiko);

                    EventKrisis krisis = new EventKrisis(k.getPlatNomor(), sesi.getNamaPenyewa(), pesan, risiko, true);
                    this.krisisAktif = krisis;
                    this.riwayatKrisis.add(krisis);
                    rental.ubahRating(-0.25);

                    throw new MobilDibawaKaburException(pesan, k.getPlatNomor(), sesi.getNamaPenyewa());
                } else {
                    // Pengembalian Normal Berhasil
                    sesi.setSelesai(true);
                    k.setStatusSewa(Kendaraan.StatusSewa.SIAP);
                    k.setPenyewaSaatIni("-");
                    double keausan = k.isBekas() ? (8.0 + random.nextInt(6)) : (5.0 + random.nextInt(5));
                    k.kurangiKondisi(keausan); // Unit bekas aus lebih cepat (8-13% vs 5-9%)
                    k.tambahOdometer(sesi.getDurasiJam() * 25); // Tambah km
                    if (refPesanan != null) refPesanan.setStatus(PesananMasuk.StatusPesanan.SELESAI);
                    rental.ubahRating(0.05);
                }
            }
        }
        pangkasAntrianPesanan();
        pangkasDaftarSesiSewa();
    }

    // ==========================================================
    // TINDAKAN RESOLUSI KRISIS & BRANCHING ENGINE (SUB-AGENT 1)
    // ==========================================================

    /**
     * Skenario Percabangan 1: Telepon Nomor Penyewa.
     * Evaluasi skor risiko:
     * - Skenario A (45% peluang jika risiko < 70%): Panggilan terjawab & kooperatif, berikan toleransi (grace period), denda keterlambatan +Rp 100.000, batalkan krisis.
     * - Skenario B (55% base atau 100% jika risiko >= 70%): Nomor tidak aktif, eskalasi ke tindakan darurat lanjutan.
     */
    public synchronized String aksiTeleponPenyewa(String plat, PerusahaanRental rental) {
        Kendaraan k = rental.findKendaraan(plat);
        PesananMasuk refPesanan = null;
        for (PesananMasuk p : antrianPesanan) {
            if (p.getPlatDialokasikan().equalsIgnoreCase(plat) && (p.getStatus() == PesananMasuk.StatusPesanan.KABUR_HILANG || p.getStatus() == PesananMasuk.StatusPesanan.DISEWA)) {
                refPesanan = p;
                break;
            }
        }

        int risiko = (refPesanan != null) ? refPesanan.hitungSkorRisiko() : (krisisAktif != null ? krisisAktif.skorRisiko : 50);
        String namaPenyewa = (refPesanan != null) ? refPesanan.getNamaPenyewa() : (krisisAktif != null ? krisisAktif.penyewa : "Penyewa");

        // Scenario A: Panggilan Terhubung & Konfirmasi Lokasi (45% chance jika risk < 70%)
        boolean isAnswered = (risiko < 70) && (random.nextDouble() < 0.45);

        if (isAnswered) {
            String pesan = String.format("Telepon tersambung. %s kooperatif: 'Maaf Mas, ban bocor di Arosbaya, sekitar 2 jam lagi sampai.' Denda keterlambatan Rp 100.000 masuk kas.", namaPenyewa);
            // Tambahkan denda keterlambatan Rp 100.000 ke kas perusahaan
            rental.getKas().tambahPemasukan(100000.0, "Denda Keterlambatan Sewa [" + plat + "] - " + namaPenyewa);
            if (k != null) {
                k.setStatusSewa(Kendaraan.StatusSewa.SIAP);
                k.setPenyewaSaatIni("-");
                k.kurangiKondisi(3.0);
            }
            for (SesiSewa s : daftarSesiSewa) {
                if (s.getPlatNomor().equalsIgnoreCase(plat) && !s.isSelesai()) {
                    s.setSelesai(true);
                    s.setDibawaKabur(false);
                }
            }
            if (refPesanan != null) {
                refPesanan.setStatus(PesananMasuk.StatusPesanan.SELESAI);
            }
            if (krisisAktif != null && krisisAktif.plat.equalsIgnoreCase(plat)) {
                krisisAktif.tahap = "TERHUBUNG";
                krisisAktif.hasilTindakan = pesan;
                krisisAktif = null;
            }
            return "TERHUBUNG:" + pesan;
        } else {
            // Scenario B: Nomor Tidak Aktif / Dialihkan (Indikasi Penggelapan)
            String pesan = "Nomor penyewa tidak aktif atau dialihkan. Kuat dugaan unit digelapkan, pilih tindakan lanjutan.";
            if (krisisAktif != null && krisisAktif.plat.equalsIgnoreCase(plat)) {
                krisisAktif.tahap = "ESKALASI";
                krisisAktif.hasilTindakan = pesan;
            }
            return "GAGAL:" + pesan;
        }
    }

    public synchronized String aksiTeleponPenyewa(String plat) {
        return "Nomor penyewa tidak aktif atau dialihkan. Kuat dugaan unit digelapkan.";
    }

    /**
     * Skenario Percabangan 2: Matikan Mesin Remote & Kirim Tim Penjemput (Wajib GPS).
     * Jika GPS terpasang: 100% GARANSI UNIT KEMBALI dengan potongan biaya operasional tim Rp 500.000.
     */
    public synchronized String aksiMatikanMesinRemote(String plat, PerusahaanRental rental)
            throws SaldoKasTidakCukupException {
        Kendaraan k = rental.findKendaraan(plat);
        if (k == null) return "GAGAL:Armada tidak ditemukan.";

        if (!k.isGPSInstalled()) {
            return "GAGAL:Unit ini belum memakai GPS, mesin tidak bisa dimatikan dari jauh. Pasang GPS lewat tab Armada.";
        }

        // 1. Eksekusi remote engine cutoff contract
        k.matikanMesinRemote();

        // 2. Dispatch recovery towing & driver crew (deducts Rp 500.000)
        rental.getKas().kurangiPengeluaran(500000.0, "Biaya Operasional Tim Recovery & Derek GPS [" + plat + "]");

        // 3. Guaranteed recovery: unit kembali ke garasi
        k.setStatusSewa(Kendaraan.StatusSewa.SIAP);
        k.setPenyewaSaatIni("-");
        k.kurangiKondisi(5.0); // Minor wear
        k.hidupkanMesinRemote(); // Reset relai agar siap disewakan kembali

        for (SesiSewa s : daftarSesiSewa) {
            if (s.getPlatNomor().equalsIgnoreCase(plat) && !s.isSelesai()) {
                s.setSelesai(true);
                s.setDibawaKabur(false);
            }
        }
        for (PesananMasuk p : antrianPesanan) {
            if (p.getPlatDialokasikan().equalsIgnoreCase(plat) && p.getStatus() == PesananMasuk.StatusPesanan.KABUR_HILANG) {
                p.setStatus(PesananMasuk.StatusPesanan.SELESAI);
            }
        }

        String hasil = String.format("SUKSES:Mesin diputus di titik GPS terakhir (%.6f, %.6f). Tim penjemput membawa %s %s kembali ke garasi, biaya tim Rp 500.000.",
                k.getLatitude(), k.getLongitude(), k.getMerk(), plat);

        if (krisisAktif != null && krisisAktif.plat.equalsIgnoreCase(plat)) {
            krisisAktif.hasilTindakan = hasil;
            krisisAktif = null;
        }

        return hasil;
    }

    public synchronized String aksiLaporPolisi(String plat, KasPerusahaan kas, PerusahaanRental rental)
            throws SaldoKasTidakCukupException {
        double biayaPolisi = 5000000.0; // Biaya operasional penyelidikan & laporan BAP
        kas.kurangiPengeluaran(biayaPolisi, "Biaya Laporan & Penyelidikan Polisi [Unit " + plat + "]");

        Kendaraan k = rental.findKendaraan(plat);
        boolean berhasilDitemukan = random.nextDouble() < 0.35; // 35% sukses, 65% gagal/mandek

        if (berhasilDitemukan && k != null) {
            k.setStatusSewa(Kendaraan.StatusSewa.SIAP);
            k.setPenyewaSaatIni("-");
            for (SesiSewa s : daftarSesiSewa) {
                if (s.getPlatNomor().equalsIgnoreCase(plat) && !s.isSelesai()) {
                    s.setSelesai(true);
                    s.setDibawaKabur(false);
                }
            }
            for (PesananMasuk p : antrianPesanan) {
                if (p.getPlatDialokasikan().equalsIgnoreCase(plat) && p.getStatus() == PesananMasuk.StatusPesanan.KABUR_HILANG) {
                    p.setStatus(PesananMasuk.StatusPesanan.SELESAI);
                }
            }
            if (krisisAktif != null && krisisAktif.plat.equalsIgnoreCase(plat)) {
                krisisAktif.hasilTindakan = "Polisi berhasil menemukan mobil di gudang penadah. Unit dikembalikan ke garasi.";
                krisisAktif = null;
            }
            return "SUKSES:Polisi menemukan unit " + plat + " di lokasi penadah dan mengembalikannya ke garasi.";
        } else {
            return "GAGAL:Biaya laporan Rp 5.000.000 sudah dibayar, tetapi penyelidikan belum menemukan unit.";
        }
    }

    public synchronized String aksiByOneAkamsi(String plat, KasPerusahaan kas, PerusahaanRental rental)
            throws SaldoKasTidakCukupException {
        Kendaraan k = rental.findKendaraan(plat);
        boolean suksesNego = random.nextDouble() < 0.65; // 65% sukses negosiasi

        if (suksesNego && k != null) {
            double biayaTebusan = 2500000.0; // Uang rokok & mediasi ormas akamsi
            kas.kurangiPengeluaran(biayaTebusan, "Biaya Mediasi & Recovery Akamsi [Unit " + plat + "]");
            k.setStatusSewa(Kendaraan.StatusSewa.SIAP);
            k.setPenyewaSaatIni("-");
            for (SesiSewa s : daftarSesiSewa) {
                if (s.getPlatNomor().equalsIgnoreCase(plat) && !s.isSelesai()) {
                    s.setSelesai(true);
                    s.setDibawaKabur(false);
                }
            }
            for (PesananMasuk p : antrianPesanan) {
                if (p.getPlatDialokasikan().equalsIgnoreCase(plat) && p.getStatus() == PesananMasuk.StatusPesanan.KABUR_HILANG) {
                    p.setStatus(PesananMasuk.StatusPesanan.SELESAI);
                }
            }
            if (krisisAktif != null && krisisAktif.plat.equalsIgnoreCase(plat)) {
                krisisAktif.hasilTindakan = "Unit berhasil ditarik paksa dari penadah dengan uang tebusan damai Rp 2.500.000.";
                krisisAktif = null;
            }
            return "SUKSES:Mediasi berhasil. Akamsi mengamankan kunci dan unit kembali dengan tebusan Rp 2.500.000.";
        } else {
            double biayaMedis = 1000000.0;
            kas.kurangiPengeluaran(biayaMedis, "Biaya Medis & Pengamanan Bentrok Akamsi");
            return "GAGAL:Mediasi gagal dan terjadi keributan. Unit dipindahkan ke lokasi yang tidak diketahui, biaya pengamanan Rp 1.000.000.";
        }
    }

    public synchronized String aksiIkhlas(String plat, PerusahaanRental rental) {
        Kendaraan k = rental.findKendaraan(plat);
        if (k != null) {
            rental.getKas().catatCatatanAudit("Write-off Kerugian Total Penggelapan Unit " + plat + " (" + k.getMerk() + ")");
            rental.hapusKendaraan(plat);
            for (SesiSewa s : daftarSesiSewa) {
                if (s.getPlatNomor().equalsIgnoreCase(plat)) {
                    s.setSelesai(true);
                    s.setDibawaKabur(true);
                }
            }
            if (krisisAktif != null && krisisAktif.plat.equalsIgnoreCase(plat)) {
                krisisAktif.hasilTindakan = "Unit " + plat + " resmi dihapus dari pembukuan (Total Asset Loss / Ikhlas).";
                krisisAktif = null;
            }
            return "SUKSES:Unit " + plat + " dihapus dari pembukuan sebagai kerugian penggelapan.";
        }
        return "Armada tidak ditemukan.";
    }

    private PesananMasuk cariPesanan(long id) {
        for (PesananMasuk p : antrianPesanan) {
            if (p.getId() == id) return p;
        }
        return null;
    }

    public synchronized void tambahPesanan(PesananMasuk p) {
        if (p != null) {
            antrianPesanan.add(p);
            pangkasAntrianPesanan();
        }
    }

    private void pangkasAntrianPesanan() {
        if (antrianPesanan.size() <= 25) return;
        Iterator<PesananMasuk> it = antrianPesanan.iterator();
        while (antrianPesanan.size() > 25 && it.hasNext()) {
            PesananMasuk p = it.next();
            if (p.getStatus() == PesananMasuk.StatusPesanan.SELESAI
                    || p.getStatus() == PesananMasuk.StatusPesanan.DITOLAK) {
                it.remove();
            }
        }
    }

    private void pangkasDaftarSesiSewa() {
        if (daftarSesiSewa.size() <= 40) return;
        Iterator<SesiSewa> it = daftarSesiSewa.iterator();
        while (daftarSesiSewa.size() > 40 && it.hasNext()) {
            SesiSewa s = it.next();
            if (s.isSelesai() && !s.isDibawaKabur()) {
                it.remove();
                totalSewaSelesaiArsip++;
            }
        }
    }

    public List<PesananMasuk> getAntrianPesanan() {
        return Collections.unmodifiableList(antrianPesanan);
    }

    public List<SesiSewa> getDaftarSesiSewa() {
        return Collections.unmodifiableList(daftarSesiSewa);
    }

    public EventKrisis getKrisisAktif() {
        return krisisAktif;
    }

    public synchronized int getTotalSewaSelesai() {
        int count = totalSewaSelesaiArsip;
        for (SesiSewa s : daftarSesiSewa) {
            if (s.isSelesai() && !s.isDibawaKabur()) {
                count++;
            }
        }
        return count;
    }

    public synchronized int getTotalKrisis() {
        return riwayatKrisis.size();
    }

    public String getAntrianJson() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < antrianPesanan.size(); i++) {
            sb.append(antrianPesanan.get(i).toJson());
            if (i < antrianPesanan.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    public String getSesiSewaJson() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < daftarSesiSewa.size(); i++) {
            sb.append(daftarSesiSewa.get(i).toJson());
            if (i < daftarSesiSewa.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }
}

