package model;

/**
 * P5: Kelas MPV keluarga (Toyota Avanza, Honda Mobilio). Paling banyak dicari untuk acara keluarga dan mudik.
 * Denda per jam mengikuti pola tarif rental umum: Rp 50.000 untuk mesin di bawah 2.000 cc,
 * Rp 75.000 untuk 2.000 cc ke atas. Tarif sopir dan biaya servis adalah contoh dan dapat disesuaikan.
 */
public class MobilKeluarga extends Kendaraan {

    public MobilKeluarga(String platNomor, String merk, int tahun, double tarifHarian, int odometerKm) {
        super(platNomor, merk, tahun, tarifHarian, odometerKm);
    }

    @Override public String getKategori() { return "KELUARGA"; }
    @Override public String getLabelKategori() { return "MPV keluarga"; }
    @Override public double getTarifSopirHarian() { return 150_000; }
    @Override public double getDendaPerJam() { return 50_000; }
    @Override public int getKapasitasTangkiLiter() { return 43; }
    @Override public int getKapasitasPenumpang() { return 7; }
    @Override public double getBiayaServisRutin() { return 650_000; }
}
