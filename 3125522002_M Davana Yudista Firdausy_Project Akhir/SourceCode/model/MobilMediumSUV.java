package model;

/**
 * P5: Kelas MPV menengah (Toyota Innova Reborn diesel 2.4). Untuk perjalanan jauh dan tamu dinas.
 * Denda per jam mengikuti pola tarif rental umum: Rp 50.000 untuk mesin di bawah 2.000 cc,
 * Rp 75.000 untuk 2.000 cc ke atas. Tarif sopir dan biaya servis adalah contoh dan dapat disesuaikan.
 */
public class MobilMediumSUV extends Kendaraan {

    public MobilMediumSUV(String platNomor, String merk, int tahun, double tarifHarian, int odometerKm) {
        super(platNomor, merk, tahun, tarifHarian, odometerKm);
    }

    @Override public String getKategori() { return "MEDIUM"; }
    @Override public String getLabelKategori() { return "MPV menengah"; }
    @Override public double getTarifSopirHarian() { return 200_000; }
    @Override public double getDendaPerJam() { return 75_000; }
    @Override public int getKapasitasTangkiLiter() { return 55; }
    @Override public int getKapasitasPenumpang() { return 8; }
    @Override public double getBiayaServisRutin() { return 1_200_000; }
}
