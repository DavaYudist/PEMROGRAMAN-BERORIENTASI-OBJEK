package model;

import model.exception.GarasiPenuhException;
import model.exception.KendaraanTidakTersediaException;
import model.exception.PelangganDitolakException;
import model.exception.SaldoKasTidakCukupException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * P4 + P8-P11: Pusat sistem manajemen rental (facade).
 *
 * Mengagregasi armada, pelanggan, kontrak sewa, buku tamu, denah parkir, dan kas.
 * Semua perubahan data lewat method di kelas ini, sehingga aturan bisnis lintas objek
 * (misalnya unit yang diserahkan harus keluar dari slot parkir) selalu dijalankan bersama.
 */
public class SistemRental {

    private String namaUsaha;
    private final KasPerusahaan kas;
    private final BukuTamu bukuTamu = new BukuTamu();
    private final ManajemenParkir parkir;
    private final Map<String, Kendaraan> armada = new LinkedHashMap<>();
    private final Map<String, Pelanggan> pelanggan = new LinkedHashMap<>();
    private final Map<String, KontrakSewa> kontrak = new LinkedHashMap<>();
    private int nextPelanggan = 1;
    private int nextKontrak = 1;

    public SistemRental(String namaUsaha, double saldoAwal, int slotArmada, int slotTamu, int slotPerawatan) {
        setNamaUsaha(namaUsaha);
        this.kas = new KasPerusahaan(saldoAwal);
        this.parkir = new ManajemenParkir(slotArmada, slotTamu, slotPerawatan);
    }

    // =====================================================================
    // ARMADA
    // =====================================================================

    public synchronized void tambahKendaraan(Kendaraan k, LocalDateTime waktu) throws GarasiPenuhException {
        if (armada.containsKey(k.getPlatNomor())) {
            throw new IllegalArgumentException("Plat " + k.getPlatNomor() + " sudah terdaftar.");
        }
        int cap = parkir.kapasitas(SlotParkir.Zona.ARMADA);
        if (armada.size() >= cap) {
            throw new GarasiPenuhException("Zona A hanya " + cap + " bay dan semuanya sudah dialokasikan untuk armada. "
                + "Tambah bay dulu sebelum menambah unit.", cap, armada.size());
        }
        parkir.tempatkan(k.getPlatNomor(), SlotParkir.Zona.ARMADA, SlotParkir.Penghuni.ARMADA, k.getMerk(), waktu);
        armada.put(k.getPlatNomor(), k);
    }

    public synchronized Kendaraan buatKendaraan(String kategori, String plat, String merk, int tahun, double tarif, int odo) {
        switch (kategori) {
            case "LCGC": return new MobilLCGC(plat, merk, tahun, tarif, odo);
            case "KELUARGA": return new MobilKeluarga(plat, merk, tahun, tarif, odo);
            case "MEDIUM": return new MobilMediumSUV(plat, merk, tahun, tarif, odo);
            case "PREMIUM": return new MobilMewah(plat, merk, tahun, tarif, odo);
            default: throw new IllegalArgumentException("Kelas mobil tidak dikenal: " + kategori);
        }
    }

    public synchronized void hapusKendaraan(String plat) {
        Kendaraan k = kendaraan(plat);
        for (KontrakSewa ks : kontrak.values()) {
            if (ks.getKendaraan() == k && ks.memakaiJadwal()) {
                throw new IllegalStateException(plat + " masih terikat kontrak " + ks.getId() + ".");
            }
        }
        parkir.kosongkanPlat(plat);
        armada.remove(k.getPlatNomor());
    }

    public synchronized void kirimPerawatan(String plat, LocalDateTime waktu) throws GarasiPenuhException {
        Kendaraan k = kendaraan(plat);
        if (k.getStatus() != Kendaraan.Status.TERSEDIA) {
            throw new IllegalStateException(plat + " sedang " + k.getStatus().label.toLowerCase() + ".");
        }
        parkir.pindahkan(k.getPlatNomor(), SlotParkir.Zona.PERAWATAN, waktu);
        k.setStatus(Kendaraan.Status.PERAWATAN);
    }

    public synchronized void selesaiPerawatan(String plat, double biaya, LocalDateTime waktu)
            throws SaldoKasTidakCukupException, GarasiPenuhException {
        Kendaraan k = kendaraan(plat);
        if (k.getStatus() != Kendaraan.Status.PERAWATAN) throw new IllegalStateException(plat + " tidak sedang dirawat.");
        if (biaya < 0) throw new IllegalArgumentException("Biaya perawatan tidak boleh negatif.");
        parkir.pindahkan(k.getPlatNomor(), SlotParkir.Zona.ARMADA, waktu);
        if (biaya > 0) {
            try {
                kas.catatPengeluaran(biaya, "Perawatan " + k.getMerk() + " " + k.getPlatNomor(), waktu);
            } catch (SaldoKasTidakCukupException e) {
                parkir.pindahkan(k.getPlatNomor(), SlotParkir.Zona.PERAWATAN, waktu);
                throw e;
            }
        }
        k.selesaiServis();
    }

    public synchronized void pasangGps(String plat) {
        kendaraan(plat).pasangGps();
    }

    public synchronized boolean putusMesin(String plat, boolean putus) {
        Kendaraan k = kendaraan(plat);
        return putus ? k.matikanMesinRemote() : k.hidupkanMesinRemote();
    }

    public synchronized void tambahBayParkir(String zona, int jumlah) {
        if (jumlah < 1 || jumlah > 20) throw new IllegalArgumentException("Tambah 1 sampai 20 bay sekali jalan.");
        parkir.tambahSlot(SlotParkir.Zona.valueOf(zona), jumlah);
    }

    // =====================================================================
    // PELANGGAN
    // =====================================================================

    public synchronized Pelanggan daftarPelanggan(String jenis, String nama, String nik, String hp, String alamat,
                                                 String instansi) {
        for (Pelanggan p : pelanggan.values()) {
            if (p.getNik().equals(nik)) throw new IllegalArgumentException("NIK ini sudah terdaftar atas nama " + p.getNama() + ".");
        }
        String id = String.format("P-%04d", nextPelanggan);
        Pelanggan p = "KORPORAT".equals(jenis)
            ? new PelangganKorporat(id, nama, nik, hp, alamat, instansi)
            : new PelangganPerorangan(id, nama, nik, hp, alamat);
        nextPelanggan++;
        pelanggan.put(id, p);
        return p;
    }

    public synchronized void perbaruiDokumen(String id, boolean ktp, boolean simA, boolean kk, boolean idKerja,
                                             boolean survei, boolean suratTugas) {
        Pelanggan p = pelanggan(id);
        p.setAdaKtp(ktp);
        p.setAdaSimA(simA);
        p.setAdaKk(kk);
        p.setAdaIdKerjaAtauNpwp(idKerja);
        p.setSudahSurvei(survei);
        if (p instanceof PelangganKorporat) ((PelangganKorporat) p).setAdaSuratTugas(suratTugas);
    }

    public synchronized void setDaftarHitam(String id, boolean masuk, String alasan) {
        Pelanggan p = pelanggan(id);
        if (masuk) p.masukkanDaftarHitam(alasan);
        else p.keluarkanDariDaftarHitam();
    }

    // =====================================================================
    // PENERIMAAN TAMU
    // =====================================================================

    public synchronized KunjunganTamu catatTamu(String nama, String hp, String keperluan, String platKendaraan,
                                               LocalDateTime waktu) throws GarasiPenuhException {
        KunjunganTamu.Keperluan kp = KunjunganTamu.Keperluan.valueOf(keperluan);
        boolean bawaKendaraan = platKendaraan != null && !platKendaraan.isBlank();
        if (bawaKendaraan) {
            parkir.tempatkan(platKendaraan, SlotParkir.Zona.TAMU, SlotParkir.Penghuni.TAMU, "Tamu: " + nama, waktu);
        }
        try {
            return bukuTamu.catatKedatangan(nama, hp, kp, platKendaraan, waktu);
        } catch (RuntimeException e) {
            if (bawaKendaraan) parkir.kosongkanPlat(platKendaraan);
            throw e;
        }
    }

    public synchronized void layaniTamu(long id, LocalDateTime waktu) {
        bukuTamu.cari(id).mulaiLayani(waktu);
    }

    public synchronized void selesaikanTamu(long id, String catatan, LocalDateTime waktu) {
        KunjunganTamu k = bukuTamu.cari(id);
        k.selesai(waktu, catatan);
        if (k.adaKendaraanTamu()) {
            SlotParkir s = parkir.cariSlot(k.getPlatKendaraanTamu());
            if (s != null && s.getPenghuni() == SlotParkir.Penghuni.TAMU) s.kosongkan();
        }
    }

    /** Menitipkan barang jaminan berupa kendaraan (umumnya sepeda motor) di zona B. */
    public synchronized void titipJaminan(String plat, String keterangan, LocalDateTime waktu) throws GarasiPenuhException {
        parkir.tempatkan(plat, SlotParkir.Zona.TAMU, SlotParkir.Penghuni.JAMINAN, keterangan, waktu);
    }

    public synchronized void keluarkanParkir(String plat) {
        SlotParkir s = parkir.cariSlot(plat);
        if (s == null) throw new IllegalArgumentException(plat + " tidak ada di area parkir.");
        if (s.getPenghuni() == SlotParkir.Penghuni.ARMADA) {
            throw new IllegalStateException("Unit armada keluar lewat serah terima kontrak, bukan dari denah parkir.");
        }
        s.kosongkan();
    }

    // =====================================================================
    // KONTRAK SEWA
    // =====================================================================

    public synchronized KontrakSewa buatKontrak(String idPelanggan, String plat, LocalDateTime mulai, LocalDateTime selesai,
                                               boolean denganSopir, String tujuan, String jaminan, double uangMuka,
                                               LocalDateTime waktu)
            throws PelangganDitolakException, KendaraanTidakTersediaException {
        Pelanggan p = pelanggan(idPelanggan);
        Kendaraan k = kendaraan(plat);

        if (denganSopir && !p.bolehDenganSopir()) {
            throw new PelangganDitolakException(p.isDaftarHitam()
                ? p.getNama() + " ada di daftar hitam: " + p.getAlasanDaftarHitam()
                : "KTP " + p.getNama() + " belum diperiksa.", p.getId());
        }
        if (!denganSopir && !p.bolehLepasKunci()) {
            throw new PelangganDitolakException("Lepas kunci ditolak. " + p.alasanTolakLepasKunci() + ".", p.getId());
        }
        if (k.getStatus() == Kendaraan.Status.PERAWATAN) {
            throw new KendaraanTidakTersediaException(plat + " sedang dalam perawatan.", plat);
        }
        for (KontrakSewa ks : kontrak.values()) {
            if (ks.getKendaraan() == k && ks.bentrokDengan(mulai, selesai)) {
                throw new KendaraanTidakTersediaException(String.format(Locale.US,
                    "%s sudah dipakai kontrak %s (%s) pada jadwal tersebut.", k.getPlatNomor(), ks.getId(),
                    ks.getPelanggan().getNama()), plat);
            }
        }

        String id = String.format("SW-%04d", nextKontrak);
        KontrakSewa ks = new KontrakSewa(id, p, k, mulai, selesai, denganSopir, tujuan, jaminan, uangMuka, waktu);
        nextKontrak++;
        kontrak.put(id, ks);
        if (uangMuka > 0) kas.tambahPemasukan(uangMuka, "Uang muka " + id + " · " + p.getNama(), waktu);
        return ks;
    }

    public synchronized void serahkanUnit(String idKontrak, int odometer, int bbm, boolean stnk, boolean banSerep,
                                          String catatan, LocalDateTime waktu) throws KendaraanTidakTersediaException {
        KontrakSewa ks = kontrak(idKontrak);
        Kendaraan k = ks.getKendaraan();
        if (ks.getStatus() != KontrakSewa.Status.DIPESAN) {
            throw new IllegalStateException("Kontrak " + idKontrak + " berstatus " + ks.getStatus().label.toLowerCase() + ".");
        }
        if (k.getStatus() != Kendaraan.Status.TERSEDIA) {
            throw new KendaraanTidakTersediaException(k.getPlatNomor() + " masih " + k.getStatus().label.toLowerCase()
                + ", belum bisa diserahkan.", k.getPlatNomor());
        }
        if (odometer < k.getOdometerKm()) {
            throw new IllegalArgumentException("Odometer " + odometer + " km lebih kecil dari catatan terakhir "
                + k.getOdometerKm() + " km.");
        }
        CatatanSerahTerima c = new CatatanSerahTerima(waktu, odometer, bbm, stnk, banSerep, catatan, 0);
        k.catatSerahTerima(odometer, bbm);
        ks.serahkan(c);
        k.setStatus(Kendaraan.Status.DISEWA);
        parkir.kosongkanPlat(k.getPlatNomor());
    }

    public synchronized KontrakSewa terimaPengembalian(String idKontrak, int odometer, int bbm, boolean stnk,
                                                      boolean banSerep, String catatan, double biayaKerusakan,
                                                      LocalDateTime waktu) throws GarasiPenuhException {
        KontrakSewa ks = kontrak(idKontrak);
        Kendaraan k = ks.getKendaraan();
        if (ks.getStatus() != KontrakSewa.Status.BERJALAN) {
            throw new IllegalStateException("Kontrak " + idKontrak + " tidak sedang berjalan.");
        }
        CatatanSerahTerima c = new CatatanSerahTerima(waktu, odometer, bbm, stnk, banSerep, catatan, biayaKerusakan);

        // Siapkan slot dulu supaya kontrak tidak berubah bila parkir penuh.
        parkir.tempatkan(k.getPlatNomor(), SlotParkir.Zona.ARMADA, SlotParkir.Penghuni.ARMADA, k.getMerk(), waktu);
        try {
            ks.terimaKembali(c);
        } catch (RuntimeException e) {
            parkir.kosongkanPlat(k.getPlatNomor());
            throw e;
        }
        k.catatSerahTerima(odometer, bbm);
        k.hidupkanMesinRemote();
        k.setStatus(Kendaraan.Status.TERSEDIA);
        ks.getPelanggan().tambahSewaSelesai();
        if (ks.getSisaTagihan() > 0) {
            kas.tambahPemasukan(ks.getSisaTagihan(), "Pelunasan " + ks.getId() + " · " + ks.getPelanggan().getNama(), waktu);
        }
        if (k.perluServis()) {
            try {
                kirimPerawatan(k.getPlatNomor(), waktu);
            } catch (GarasiPenuhException ignored) {
                // Zona perawatan penuh: unit tetap di zona A, tanda "perlu servis" tetap terlihat.
            }
        }
        return ks;
    }

    public synchronized void batalkanKontrak(String idKontrak, boolean kembalikanUangMuka, LocalDateTime waktu)
            throws SaldoKasTidakCukupException {
        KontrakSewa ks = kontrak(idKontrak);
        if (ks.getStatus() != KontrakSewa.Status.DIPESAN) {
            throw new IllegalStateException("Hanya kontrak yang belum jalan yang bisa dibatalkan.");
        }
        if (kembalikanUangMuka && ks.getUangMuka() > 0) {
            kas.catatPengeluaran(ks.getUangMuka(), "Pengembalian uang muka " + ks.getId(), waktu);
        }
        ks.batalkan();
    }

    // =====================================================================
    // PENCARIAN & RINGKASAN
    // =====================================================================

    public synchronized Kendaraan kendaraan(String plat) {
        Kendaraan k = plat == null ? null : armada.get(plat.trim().toUpperCase().replaceAll("\\s+", " "));
        if (k == null) throw new IllegalArgumentException("Unit " + plat + " tidak terdaftar.");
        return k;
    }

    public synchronized Pelanggan pelanggan(String id) {
        Pelanggan p = pelanggan.get(id);
        if (p == null) throw new IllegalArgumentException("Pelanggan " + id + " tidak ditemukan.");
        return p;
    }

    public synchronized KontrakSewa kontrak(String id) {
        KontrakSewa ks = kontrak.get(id);
        if (ks == null) throw new IllegalArgumentException("Kontrak " + id + " tidak ditemukan.");
        return ks;
    }

    public synchronized List<KontrakSewa> kontrakTerlambat(LocalDateTime sekarang) {
        List<KontrakSewa> hasil = new ArrayList<>();
        for (KontrakSewa ks : kontrak.values()) if (ks.isTerlambat(sekarang)) hasil.add(ks);
        return hasil;
    }

    /** Pemasukan kas pada tanggal tertentu. */
    public synchronized double pemasukanTanggal(LocalDate t) {
        double total = 0;
        for (KasPerusahaan.Transaksi tr : kas.getRiwayat()) {
            if (tr.getJenis() == KasPerusahaan.Jenis.MASUK && tr.getWaktu().toLocalDate().equals(t)) total += tr.getJumlah();
        }
        return total;
    }

    public synchronized String toJson(LocalDateTime sekarang) {
        LocalDate hari = sekarang.toLocalDate();
        int tersedia = 0, disewa = 0, rawat = 0;
        for (Kendaraan k : armada.values()) {
            if (k.getStatus() == Kendaraan.Status.TERSEDIA) tersedia++;
            else if (k.getStatus() == Kendaraan.Status.DISEWA) disewa++;
            else rawat++;
        }
        int keluarHariIni = 0, kembaliHariIni = 0;
        for (KontrakSewa ks : kontrak.values()) {
            if (ks.getStatus() == KontrakSewa.Status.DIPESAN && ks.getMulai().toLocalDate().equals(hari)) keluarHariIni++;
            if (ks.getStatus() == KontrakSewa.Status.BERJALAN && ks.getSelesai().toLocalDate().equals(hari)) kembaliHariIni++;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"namaUsaha\":").append(Json.str(namaUsaha))
          .append(",\"sekarang\":").append(Json.waktu(sekarang))
          .append(String.format(Locale.US, ",\"ringkasan\":{\"tersedia\":%d,\"disewa\":%d,\"perawatan\":%d,\"total\":%d,"
              + "\"tamuMenunggu\":%d,\"tamuHariIni\":%d,\"keluarHariIni\":%d,\"kembaliHariIni\":%d,\"terlambat\":%d,"
              + "\"saldo\":%.0f,\"masukHariIni\":%.0f,\"batasLepasKunci\":%d,\"hargaBbm\":%.0f}",
              tersedia, disewa, rawat, armada.size(), bukuTamu.antreanAktif().size(),
              bukuTamu.kunjunganTanggal(hari).size(), keluarHariIni, kembaliHariIni, kontrakTerlambat(sekarang).size(),
              kas.getSaldo(), pemasukanTanggal(hari), Pelanggan.BATAS_LEPAS_KUNCI, KontrakSewa.HARGA_BBM_PER_LITER));

        sb.append(",\"armada\":[");
        joinTo(sb, armada.values(), k -> {
            SlotParkir s = parkir.cariSlot(k.getPlatNomor());
            String json = k.toJson();
            return json.substring(0, json.length() - 1) + ",\"slot\":" + (s == null ? "null" : Json.str(s.getKode())) + "}";
        });
        sb.append("],\"pelanggan\":[");
        joinTo(sb, pelanggan.values(), Pelanggan::toJson);
        sb.append("],\"kontrak\":[");
        List<KontrakSewa> ks = new ArrayList<>(kontrak.values());
        Collections.reverse(ks);
        joinTo(sb, ks, k -> k.toJson(sekarang));
        sb.append("],\"tamu\":[");
        List<KunjunganTamu> tamu = new ArrayList<>(bukuTamu.semua());
        Collections.reverse(tamu);
        joinTo(sb, tamu.subList(0, Math.min(60, tamu.size())), t -> t.toJson(sekarang));
        sb.append("],\"parkir\":").append(parkir.toJson());
        sb.append(",\"kas\":{\"saldo\":").append(String.format(Locale.US, "%.0f", kas.getSaldo()))
          .append(",\"masuk\":").append(String.format(Locale.US, "%.0f", kas.totalMasuk()))
          .append(",\"keluar\":").append(String.format(Locale.US, "%.0f", kas.totalKeluar()))
          .append(",\"riwayat\":").append(kas.toJson(80)).append("}}");
        return sb.toString();
    }

    private static <T> void joinTo(StringBuilder sb, Iterable<T> items, java.util.function.Function<T, String> f) {
        boolean first = true;
        for (T t : items) {
            if (!first) sb.append(',');
            sb.append(f.apply(t));
            first = false;
        }
    }

    // ---------- Akses untuk repositori dan pengujian ----------
    public String getNamaUsaha() { return namaUsaha; }
    public void setNamaUsaha(String nama) {
        if (nama == null || nama.isBlank() || nama.contains("|")) throw new IllegalArgumentException("Nama usaha tidak valid.");
        this.namaUsaha = nama.trim();
    }
    public KasPerusahaan getKas() { return kas; }
    public BukuTamu getBukuTamu() { return bukuTamu; }
    public ManajemenParkir getParkir() { return parkir; }
    public synchronized List<Kendaraan> getArmada() { return new ArrayList<>(armada.values()); }
    public synchronized List<Pelanggan> getDaftarPelanggan() { return new ArrayList<>(pelanggan.values()); }
    public synchronized List<KontrakSewa> getDaftarKontrak() { return new ArrayList<>(kontrak.values()); }

    // Dipakai RepositoriData saat memuat file
    synchronized void pulihkanKendaraan(Kendaraan k) { armada.put(k.getPlatNomor(), k); }
    synchronized void pulihkanPelanggan(Pelanggan p) {
        pelanggan.put(p.getId(), p);
        nextPelanggan = Math.max(nextPelanggan, Integer.parseInt(p.getId().substring(2)) + 1);
    }
    synchronized void pulihkanKontrak(KontrakSewa k) {
        kontrak.put(k.getId(), k);
        nextKontrak = Math.max(nextKontrak, Integer.parseInt(k.getId().substring(3)) + 1);
    }
}
