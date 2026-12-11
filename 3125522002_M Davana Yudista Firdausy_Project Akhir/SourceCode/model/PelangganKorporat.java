package model;

import java.util.List;

/**
 * P5-P6: Penyewa dari instansi atau perusahaan. Selain data penanggung jawab,
 * rental biasanya meminta surat tugas atau surat permohonan sewa dari instansi.
 */
public class PelangganKorporat extends Pelanggan {

    private String namaInstansi;
    private boolean adaSuratTugas;

    public PelangganKorporat(String id, String namaPenanggungJawab, String nik, String noHp, String alamat,
                             String namaInstansi) {
        super(id, namaPenanggungJawab, nik, noHp, alamat);
        setNamaInstansi(namaInstansi);
    }

    @Override public String getJenis() { return "KORPORAT"; }
    @Override public String getLabelJenis() { return "Instansi"; }

    @Override
    public int hitungSkorRisiko() {
        if (isDaftarHitam()) return 100;
        int skor = 5;
        if (!adaSuratTugas) skor += 30;
        if (!isSudahSurvei()) skor += 15;
        if (!isAdaKk()) skor += 5;
        return batasi(skor);
    }

    @Override
    public List<String> alasanRisiko() {
        List<String> a = alasanDasar();
        a.remove("Pelanggan baru");
        if (!adaSuratTugas) a.add(0, "Surat tugas instansi belum ada");
        return a;
    }

    public String getNamaInstansi() { return namaInstansi; }
    public void setNamaInstansi(String namaInstansi) {
        if (namaInstansi == null || namaInstansi.isBlank()) throw new IllegalArgumentException("Nama instansi wajib diisi.");
        if (namaInstansi.contains("|")) throw new IllegalArgumentException("Nama instansi tidak boleh mengandung |");
        this.namaInstansi = namaInstansi.trim();
    }
    public boolean isAdaSuratTugas() { return adaSuratTugas; }
    public void setAdaSuratTugas(boolean v) { adaSuratTugas = v; }

    @Override
    protected String jsonTambahan() {
        return ",\"instansi\":" + Json.str(namaInstansi) + ",\"suratTugas\":" + adaSuratTugas;
    }
}
