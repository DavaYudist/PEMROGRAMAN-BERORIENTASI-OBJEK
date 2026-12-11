package model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * P4 (Association + Composition) + P6: Kontrak sewa satu unit untuk satu penyewa.
 *
 * Alur status: DIPESAN -> BERJALAN (kunci diserahkan) -> SELESAI (unit kembali),
 * atau DIPESAN -> DIBATALKAN.
 *
 * Aturan biaya tambahan:
 * - Terlambat 1-3 jam: denda per jam sesuai kelas mobil.
 * - Terlambat lebih dari 3 jam: ditagih tarif satu hari penuh per 24 jam keterlambatan.
 * - Lepas kunci: BBM dikembalikan setara saat diambil, kekurangannya ditagih per liter.
 */
public class KontrakSewa {

    public enum Status {
        DIPESAN("Dipesan"),
        BERJALAN("Berjalan"),
        SELESAI("Selesai"),
        DIBATALKAN("Dibatalkan");

        public final String label;
        Status(String label) { this.label = label; }
    }

    /** Batas keterlambatan yang masih dihitung per jam. */
    public static final int BATAS_DENDA_PER_JAM = 3;
    /** Harga BBM per liter untuk menagih kekurangan bensin. Sesuaikan dengan harga SPBU terbaru. */
    public static final double HARGA_BBM_PER_LITER = 10_000;

    private final String id;
    private final Pelanggan pelanggan;
    private final Kendaraan kendaraan;
    private final LocalDateTime mulai;
    private final LocalDateTime selesai;
    private final boolean denganSopir;
    private final String tujuan;
    private final String jaminan;
    private final double tarifHarianSaatPesan;
    private final double tarifSopirSaatPesan;
    private final double uangMuka;
    private final LocalDateTime dibuat;

    private Status status = Status.DIPESAN;
    private CatatanSerahTerima keluar;
    private CatatanSerahTerima masuk;

    public KontrakSewa(String id, Pelanggan pelanggan, Kendaraan kendaraan, LocalDateTime mulai, LocalDateTime selesai,
                       boolean denganSopir, String tujuan, String jaminan, double uangMuka, LocalDateTime dibuat) {
        if (pelanggan == null || kendaraan == null) throw new IllegalArgumentException("Pelanggan dan unit wajib dipilih.");
        if (mulai == null || selesai == null || !selesai.isAfter(mulai)) {
            throw new IllegalArgumentException("Waktu kembali harus setelah waktu ambil.");
        }
        if (tujuan == null || tujuan.isBlank()) throw new IllegalArgumentException("Tujuan perjalanan wajib diisi.");
        if (tujuan.contains("|") || (jaminan != null && jaminan.contains("|"))) {
            throw new IllegalArgumentException("Isian tidak boleh mengandung karakter |");
        }
        this.id = id;
        this.pelanggan = pelanggan;
        this.kendaraan = kendaraan;
        this.mulai = mulai;
        this.selesai = selesai;
        this.denganSopir = denganSopir;
        this.tujuan = tujuan.trim();
        this.jaminan = (jaminan == null || jaminan.isBlank()) ? "-" : jaminan.trim();
        this.tarifHarianSaatPesan = kendaraan.getTarifHarian();
        this.tarifSopirSaatPesan = denganSopir ? kendaraan.getTarifSopirHarian() : 0;
        double dasar = getBiayaDasar();
        if (uangMuka < 0 || uangMuka > dasar) {
            throw new IllegalArgumentException(String.format(Locale.US,
                "Uang muka harus antara Rp 0 dan Rp %,.0f.", dasar));
        }
        this.uangMuka = uangMuka;
        this.dibuat = dibuat;
    }

    // ---------- Durasi & biaya ----------
    /** Jumlah hari sewa, dibulatkan ke atas per 24 jam. */
    public int getHariSewa() {
        long jam = Duration.between(mulai, selesai).toMinutes();
        return (int) Math.max(1, Math.ceil(jam / (24.0 * 60)));
    }

    public double getBiayaDasar() {
        return getHariSewa() * (tarifHarianSaatPesan + tarifSopirSaatPesan);
    }

    /** Jam keterlambatan (dibulatkan ke atas) bila dikembalikan pada waktu tertentu. */
    public long jamTerlambat(LocalDateTime waktuKembali) {
        long menit = Duration.between(selesai, waktuKembali).toMinutes();
        return menit <= 0 ? 0 : (long) Math.ceil(menit / 60.0);
    }

    public double hitungDenda(LocalDateTime waktuKembali) {
        long jam = jamTerlambat(waktuKembali);
        if (jam <= 0) return 0;
        if (jam <= BATAS_DENDA_PER_JAM) return jam * kendaraan.getDendaPerJam();
        long hari = (long) Math.ceil(jam / 24.0);
        return hari * (tarifHarianSaatPesan + tarifSopirSaatPesan);
    }

    /** Overload: denda bila dikembalikan sekarang (estimasi untuk unit yang masih di jalan). */
    public double hitungDenda() {
        return hitungDenda(LocalDateTime.now());
    }

    public double hitungBiayaBbm(int bbmKembali) {
        if (denganSopir || keluar == null) return 0;
        int kurang = keluar.getBbmPersen() - bbmKembali;
        if (kurang <= 0) return 0;
        double liter = kurang / 100.0 * kendaraan.getKapasitasTangkiLiter();
        return Math.round(liter) * HARGA_BBM_PER_LITER;
    }

    public double getTotalTagihan() {
        if (masuk == null) return getBiayaDasar();
        return getBiayaDasar() + hitungDenda(masuk.getWaktu()) + hitungBiayaBbm(masuk.getBbmPersen())
            + masuk.getBiayaKerusakan();
    }

    public double getSisaTagihan() {
        return getTotalTagihan() - uangMuka;
    }

    // ---------- Transisi status ----------
    void serahkan(CatatanSerahTerima c) {
        if (status != Status.DIPESAN) throw new IllegalStateException("Kontrak " + id + " tidak dalam status dipesan.");
        this.keluar = c;
        this.status = Status.BERJALAN;
    }

    void terimaKembali(CatatanSerahTerima c) {
        if (status != Status.BERJALAN) throw new IllegalStateException("Kontrak " + id + " belum berjalan.");
        if (c.getOdometer() < keluar.getOdometer()) {
            throw new IllegalArgumentException("Odometer kembali lebih kecil dari odometer saat keluar ("
                + keluar.getOdometer() + " km).");
        }
        if (c.getWaktu().isBefore(keluar.getWaktu())) {
            throw new IllegalArgumentException("Waktu kembali lebih awal dari waktu serah terima.");
        }
        this.masuk = c;
        this.status = Status.SELESAI;
    }

    void batalkan() {
        if (status != Status.DIPESAN) throw new IllegalStateException("Hanya kontrak yang belum jalan yang bisa dibatalkan.");
        status = Status.DIBATALKAN;
    }

    void pulihkan(Status s, CatatanSerahTerima keluar, CatatanSerahTerima masuk) {
        this.status = s;
        this.keluar = keluar;
        this.masuk = masuk;
    }

    /** Kontrak aktif yang memakai jadwal unit (untuk cek bentrok). */
    public boolean memakaiJadwal() {
        return status == Status.DIPESAN || status == Status.BERJALAN;
    }

    public boolean bentrokDengan(LocalDateTime m, LocalDateTime s) {
        return memakaiJadwal() && m.isBefore(selesai) && s.isAfter(mulai);
    }

    public boolean isTerlambat(LocalDateTime sekarang) {
        return status == Status.BERJALAN && sekarang.isAfter(selesai);
    }

    // ---------- Getter ----------
    public String getId() { return id; }
    public Pelanggan getPelanggan() { return pelanggan; }
    public Kendaraan getKendaraan() { return kendaraan; }
    public LocalDateTime getMulai() { return mulai; }
    public LocalDateTime getSelesai() { return selesai; }
    public boolean isDenganSopir() { return denganSopir; }
    public String getTujuan() { return tujuan; }
    public String getJaminan() { return jaminan; }
    public double getUangMuka() { return uangMuka; }
    public double getTarifHarianSaatPesan() { return tarifHarianSaatPesan; }
    public LocalDateTime getDibuat() { return dibuat; }
    public Status getStatus() { return status; }
    public CatatanSerahTerima getKeluar() { return keluar; }
    public CatatanSerahTerima getMasuk() { return masuk; }

    public String toJson(LocalDateTime sekarang) {
        double denda = masuk != null ? hitungDenda(masuk.getWaktu()) : (isTerlambat(sekarang) ? hitungDenda(sekarang) : 0);
        double bbm = masuk != null ? hitungBiayaBbm(masuk.getBbmPersen()) : 0;
        long telat = masuk != null ? jamTerlambat(masuk.getWaktu()) : (status == Status.BERJALAN ? jamTerlambat(sekarang) : 0);
        return String.format(Locale.US,
            "{\"id\":%s,\"pelangganId\":%s,\"pelanggan\":%s,\"hp\":%s,\"plat\":%s,\"merk\":%s,\"kategori\":%s," +
            "\"mulai\":%s,\"selesai\":%s,\"hari\":%d,\"sopir\":%b,\"tujuan\":%s,\"jaminan\":%s," +
            "\"tarifHarian\":%.0f,\"tarifSopir\":%.0f,\"biayaDasar\":%.0f,\"uangMuka\":%.0f,\"denda\":%.0f,\"biayaBbm\":%.0f," +
            "\"total\":%.0f,\"sisa\":%.0f,\"jamTelat\":%d,\"dendaPerJam\":%.0f,\"tangki\":%d,\"status\":\"%s\",\"labelStatus\":%s," +
            "\"terlambat\":%b,\"keluar\":%s,\"masuk\":%s,\"dibuat\":%s}",
            Json.str(id), Json.str(pelanggan.getId()), Json.str(pelanggan.getNama()), Json.str(pelanggan.getNoHp()),
            Json.str(kendaraan.getPlatNomor()), Json.str(kendaraan.getMerk()), Json.str(kendaraan.getLabelKategori()),
            Json.waktu(mulai), Json.waktu(selesai), getHariSewa(), denganSopir, Json.str(tujuan), Json.str(jaminan),
            tarifHarianSaatPesan, tarifSopirSaatPesan, getBiayaDasar(), uangMuka, denda, bbm,
            getBiayaDasar() + denda + bbm + (masuk != null ? masuk.getBiayaKerusakan() : 0),
            getBiayaDasar() + denda + bbm + (masuk != null ? masuk.getBiayaKerusakan() : 0) - uangMuka,
            telat, kendaraan.getDendaPerJam(), kendaraan.getKapasitasTangkiLiter(), status.name(), Json.str(status.label),
            isTerlambat(sekarang), keluar == null ? "null" : keluar.toJson(), masuk == null ? "null" : masuk.toJson(),
            Json.waktu(dibuat));
    }
}
