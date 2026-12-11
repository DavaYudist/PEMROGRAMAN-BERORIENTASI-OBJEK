package model;

import java.util.Locale;

/**
 * P5-P7: Superclass abstrak untuk setiap unit armada rental.
 *
 * Kelas turunan wajib menentukan aturan yang berbeda per kelas mobil
 * (tarif sopir, denda keterlambatan per jam, kapasitas tangki, biaya servis).
 * Kendaraan juga merealisasikan dua kontrak interface: pelacakan GPS dan
 * pemutus mesin jarak jauh (immobilizer) yang umum dipasang pengusaha rental.
 */
public abstract class Kendaraan implements PelacakTelemetri, RemoteEngineControl {

    /** Siklus status unit di garasi. */
    public enum Status {
        TERSEDIA("Tersedia"),
        DISEWA("Sedang disewa"),
        PERAWATAN("Perawatan");

        public final String label;
        Status(String label) { this.label = label; }
    }

    /** Interval servis berkala dalam km (ganti oli dan pemeriksaan rutin). */
    public static final int INTERVAL_SERVIS_KM = 10_000;

    private final String platNomor;
    private String merk;
    private int tahun;
    private double tarifHarian;
    private int odometerKm;
    private int levelBbmPersen;
    private int kmServisBerikut;
    private Status status;
    private boolean gpsTerpasang;
    private boolean mesinDiputus;
    private double lat = -7.0108;
    private double lng = 113.8603;

    protected Kendaraan(String platNomor, String merk, int tahun, double tarifHarian, int odometerKm) {
        String plat = platNomor == null ? "" : platNomor.trim().toUpperCase().replaceAll("\\s+", " ");
        if (!plat.matches("[A-Z]{1,2} ?\\d{1,4} ?[A-Z]{0,3}")) {
            throw new IllegalArgumentException("Format plat nomor tidak valid, contoh: M 1234 SM");
        }
        this.platNomor = plat;
        setMerk(merk);
        setTahun(tahun);
        setTarifHarian(tarifHarian);
        if (odometerKm < 0) throw new IllegalArgumentException("Odometer tidak boleh negatif.");
        this.odometerKm = odometerKm;
        this.kmServisBerikut = ((odometerKm / INTERVAL_SERVIS_KM) + 1) * INTERVAL_SERVIS_KM;
        this.levelBbmPersen = 100;
        this.status = Status.TERSEDIA;
    }

    // ---------- Kontrak per kelas mobil (diisi subclass) ----------
    public abstract String getKategori();
    public abstract String getLabelKategori();
    public abstract double getTarifSopirHarian();
    /** Denda per jam untuk keterlambatan 1-3 jam. */
    public abstract double getDendaPerJam();
    public abstract int getKapasitasTangkiLiter();
    public abstract int getKapasitasPenumpang();
    public abstract double getBiayaServisRutin();

    // ---------- Perhitungan biaya (P6: overloading) ----------
    /** Biaya sewa untuk sejumlah hari (paket 24 jam), dengan atau tanpa sopir. */
    public double hitungBiayaSewa(int hari, boolean denganSopir) {
        if (hari <= 0) throw new IllegalArgumentException("Lama sewa minimal 1 hari.");
        return hari * (tarifHarian + (denganSopir ? getTarifSopirHarian() : 0));
    }

    /** Overload: sewa lepas kunci. */
    public double hitungBiayaSewa(int hari) {
        return hitungBiayaSewa(hari, false);
    }

    public boolean perluServis() {
        return odometerKm >= kmServisBerikut;
    }

    /** Dipanggil saat unit kembali dari bengkel. */
    public void selesaiServis() {
        kmServisBerikut = ((odometerKm / INTERVAL_SERVIS_KM) + 1) * INTERVAL_SERVIS_KM;
        status = Status.TERSEDIA;
    }

    /** Mencatat odometer dan BBM saat serah terima. Odometer tidak boleh mundur. */
    public void catatSerahTerima(int odometerBaru, int bbmPersen) {
        if (odometerBaru < odometerKm) {
            throw new IllegalArgumentException("Odometer " + odometerBaru + " km lebih kecil dari catatan terakhir " + odometerKm + " km.");
        }
        setLevelBbmPersen(bbmPersen);
        this.odometerKm = odometerBaru;
    }

    // ---------- PelacakTelemetri ----------
    @Override public double getLatitude() { return lat; }
    @Override public double getLongitude() { return lng; }
    @Override public int getSinyalGpsPersen() { return gpsTerpasang ? 100 : 0; }
    @Override public void updateKoordinat(double lat, double lng) { this.lat = lat; this.lng = lng; }
    @Override public boolean isGpsAktif() { return gpsTerpasang; }

    // ---------- RemoteEngineControl ----------
    @Override
    public boolean matikanMesinRemote() {
        if (!gpsTerpasang) return false;
        mesinDiputus = true;
        return true;
    }

    @Override
    public boolean hidupkanMesinRemote() {
        if (!gpsTerpasang) return false;
        mesinDiputus = false;
        return true;
    }

    @Override public boolean isMesinDimatikanRemote() { return mesinDiputus; }

    // ---------- Getter & setter tervalidasi ----------
    public String getPlatNomor() { return platNomor; }
    public String getMerk() { return merk; }
    public void setMerk(String merk) {
        if (merk == null || merk.isBlank()) throw new IllegalArgumentException("Merk dan tipe mobil wajib diisi.");
        if (merk.contains("|")) throw new IllegalArgumentException("Merk tidak boleh mengandung karakter |");
        this.merk = merk.trim();
    }
    public int getTahun() { return tahun; }
    public void setTahun(int tahun) {
        if (tahun < 1990 || tahun > 2100) throw new IllegalArgumentException("Tahun kendaraan tidak masuk akal: " + tahun);
        this.tahun = tahun;
    }
    public double getTarifHarian() { return tarifHarian; }
    public void setTarifHarian(double tarifHarian) {
        if (tarifHarian <= 0) throw new IllegalArgumentException("Tarif harian harus lebih dari Rp 0.");
        this.tarifHarian = tarifHarian;
    }
    public int getOdometerKm() { return odometerKm; }
    public int getLevelBbmPersen() { return levelBbmPersen; }
    public void setLevelBbmPersen(int persen) {
        if (persen < 0 || persen > 100) throw new IllegalArgumentException("Level BBM harus 0 sampai 100 persen.");
        this.levelBbmPersen = persen;
    }
    public int getKmServisBerikut() { return kmServisBerikut; }
    void setKmServisBerikut(int km) { this.kmServisBerikut = km; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public boolean isGpsTerpasang() { return gpsTerpasang; }
    public void pasangGps() { this.gpsTerpasang = true; }

    public String toJson() {
        return String.format(Locale.US,
            "{\"plat\":%s,\"merk\":%s,\"tahun\":%d,\"kategori\":\"%s\",\"labelKategori\":%s," +
            "\"tarifHarian\":%.0f,\"tarifSopir\":%.0f,\"dendaPerJam\":%.0f,\"penumpang\":%d,\"tangki\":%d," +
            "\"odometer\":%d,\"bbm\":%d,\"kmServis\":%d,\"perluServis\":%b,\"status\":\"%s\",\"labelStatus\":%s," +
            "\"gps\":%b,\"mesinDiputus\":%b,\"biayaServis\":%.0f}",
            Json.str(platNomor), Json.str(merk), tahun, getKategori(), Json.str(getLabelKategori()),
            tarifHarian, getTarifSopirHarian(), getDendaPerJam(), getKapasitasPenumpang(), getKapasitasTangkiLiter(),
            odometerKm, levelBbmPersen, kmServisBerikut, perluServis(), status.name(), Json.str(status.label),
            gpsTerpasang, mesinDiputus, getBiayaServisRutin());
    }
}
