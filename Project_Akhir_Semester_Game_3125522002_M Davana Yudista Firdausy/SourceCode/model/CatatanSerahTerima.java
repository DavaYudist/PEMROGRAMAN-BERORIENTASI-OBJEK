package model;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * P4 (Composition): Lembar serah terima kunci. Dibuat oleh KontrakSewa saat unit keluar
 * dan saat unit kembali, dan tidak pernah berdiri sendiri tanpa kontraknya.
 *
 * Isi mengikuti kebiasaan pemeriksaan unit rental: odometer, level BBM,
 * kelengkapan STNK dan ban serep, serta catatan kondisi bodi.
 */
public final class CatatanSerahTerima {

    private final LocalDateTime waktu;
    private final int odometer;
    private final int bbmPersen;
    private final boolean stnkAda;
    private final boolean banSerepAda;
    private final String catatanKondisi;
    private final double biayaKerusakan;

    CatatanSerahTerima(LocalDateTime waktu, int odometer, int bbmPersen, boolean stnkAda, boolean banSerepAda,
                       String catatanKondisi, double biayaKerusakan) {
        if (waktu == null) throw new IllegalArgumentException("Waktu serah terima wajib ada.");
        if (odometer < 0) throw new IllegalArgumentException("Odometer tidak boleh negatif.");
        if (bbmPersen < 0 || bbmPersen > 100) throw new IllegalArgumentException("Level BBM harus 0 sampai 100 persen.");
        if (biayaKerusakan < 0) throw new IllegalArgumentException("Biaya kerusakan tidak boleh negatif.");
        this.waktu = waktu;
        this.odometer = odometer;
        this.bbmPersen = bbmPersen;
        this.stnkAda = stnkAda;
        this.banSerepAda = banSerepAda;
        this.catatanKondisi = catatanKondisi == null ? "" : catatanKondisi.replace("|", "/").trim();
        this.biayaKerusakan = biayaKerusakan;
    }

    public LocalDateTime getWaktu() { return waktu; }
    public int getOdometer() { return odometer; }
    public int getBbmPersen() { return bbmPersen; }
    public boolean isStnkAda() { return stnkAda; }
    public boolean isBanSerepAda() { return banSerepAda; }
    public String getCatatanKondisi() { return catatanKondisi; }
    public double getBiayaKerusakan() { return biayaKerusakan; }

    public String toJson() {
        return String.format(Locale.US,
            "{\"waktu\":%s,\"odometer\":%d,\"bbm\":%d,\"stnk\":%b,\"banSerep\":%b,\"catatan\":%s,\"kerusakan\":%.0f}",
            Json.waktu(waktu), odometer, bbmPersen, stnkAda, banSerepAda, Json.str(catatanKondisi), biayaKerusakan);
    }
}
