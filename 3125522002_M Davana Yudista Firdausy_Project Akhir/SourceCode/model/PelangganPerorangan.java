package model;

import java.util.List;

/**
 * P5-P6: Penyewa perorangan. Pengusaha rental menilai penyewa perorangan lebih berisiko,
 * sehingga kelengkapan data pribadi dan survei tempat tinggal paling berpengaruh pada skor.
 *
 * Bobot skor di bawah adalah aturan internal sistem ini, bukan standar resmi.
 */
public class PelangganPerorangan extends Pelanggan {

    public PelangganPerorangan(String id, String nama, String nik, String noHp, String alamat) {
        super(id, nama, nik, noHp, alamat);
    }

    @Override public String getJenis() { return "PERORANGAN"; }
    @Override public String getLabelJenis() { return "Perorangan"; }

    @Override
    public int hitungSkorRisiko() {
        int skor = 10;
        if (!isAdaKk()) skor += 20;
        if (!isAdaIdKerjaAtauNpwp()) skor += 15;
        if (!isSudahSurvei()) skor += 25;
        if (getJumlahSewaSelesai() == 0) skor += 15;
        if (getJumlahSewaSelesai() >= 3) skor -= 10;
        if (isDaftarHitam()) skor = 100;
        return batasi(skor);
    }

    @Override
    public List<String> alasanRisiko() {
        List<String> a = alasanDasar();
        if (!isAdaIdKerjaAtauNpwp()) a.add(Math.min(1, a.size()), "ID kerja atau NPWP belum ada");
        if (getJumlahSewaSelesai() >= 3) a.add("Langganan, " + getJumlahSewaSelesai() + " sewa selesai");
        return a;
    }
}
