package model;

/**
 * P5: Kelas premium (Toyota Alphard 2.5). Umumnya disewa untuk pernikahan dan tamu VIP.
 * Denda per jam mengikuti pola tarif rental umum: Rp 50.000 untuk mesin di bawah 2.000 cc,
 * Rp 75.000 untuk 2.000 cc ke atas. Tarif sopir dan biaya servis adalah contoh dan dapat disesuaikan.
 */
public class MobilMewah extends Kendaraan {

    public MobilMewah(String platNomor, String merk, int tahun, double tarifHarian, int odometerKm) {
        super(platNomor, merk, tahun, tarifHarian, odometerKm);
    }

    @Override public String getKategori() { return "PREMIUM"; }
    @Override public String getLabelKategori() { return "Premium"; }
    @Override public double getTarifSopirHarian() { return 300_000; }
    @Override public double getDendaPerJam() { return 75_000; }
    @Override public int getKapasitasTangkiLiter() { return 75; }
    @Override public int getKapasitasPenumpang() { return 7; }
    @Override public double getBiayaServisRutin() { return 3_500_000; }
}
