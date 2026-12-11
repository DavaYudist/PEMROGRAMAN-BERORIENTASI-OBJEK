package model;

/**
 * P5: Kelas LCGC (Daihatsu Sigra, Toyota Calya). Mesin 1.2 liter, pilihan termurah untuk dalam kota.
 * Denda per jam mengikuti pola tarif rental umum: Rp 50.000 untuk mesin di bawah 2.000 cc,
 * Rp 75.000 untuk 2.000 cc ke atas. Tarif sopir dan biaya servis adalah contoh dan dapat disesuaikan.
 */
public class MobilLCGC extends Kendaraan {

    public MobilLCGC(String platNomor, String merk, int tahun, double tarifHarian, int odometerKm) {
        super(platNomor, merk, tahun, tarifHarian, odometerKm);
    }

    @Override public String getKategori() { return "LCGC"; }
    @Override public String getLabelKategori() { return "LCGC"; }
    @Override public double getTarifSopirHarian() { return 150_000; }
    @Override public double getDendaPerJam() { return 50_000; }
    @Override public int getKapasitasTangkiLiter() { return 36; }
    @Override public int getKapasitasPenumpang() { return 7; }
    @Override public double getBiayaServisRutin() { return 450_000; }
}
