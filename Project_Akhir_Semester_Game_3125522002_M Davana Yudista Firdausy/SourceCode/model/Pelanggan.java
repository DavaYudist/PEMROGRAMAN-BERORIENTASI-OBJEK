package model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * P5-P7: Superclass abstrak penyewa.
 *
 * Menyimpan identitas dan kelengkapan dokumen yang lazim diminta rental di Indonesia
 * (KTP, SIM A, KK, ID kerja atau NPWP, survei tempat tinggal atau kantor).
 * Cara menilai risiko berbeda antara penyewa perorangan dan instansi, sehingga
 * hitungSkorRisiko() dibuat abstrak dan diisi oleh subclass.
 */
public abstract class Pelanggan {

    /** Batas skor: di atas ini penyewa hanya boleh sewa dengan sopir. */
    public static final int BATAS_LEPAS_KUNCI = 60;

    private final String id;
    private String nama;
    private final String nik;
    private String noHp;
    private String alamat;

    private boolean adaKtp;
    private boolean adaSimA;
    private boolean adaKk;
    private boolean adaIdKerjaAtauNpwp;
    private boolean sudahSurvei;

    private boolean daftarHitam;
    private String alasanDaftarHitam = "";
    private int jumlahSewaSelesai;

    protected Pelanggan(String id, String nama, String nik, String noHp, String alamat) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("ID pelanggan wajib ada.");
        if (nik == null || !nik.matches("\\d{16}")) throw new IllegalArgumentException("NIK harus 16 digit angka.");
        this.id = id;
        this.nik = nik;
        setNama(nama);
        setNoHp(noHp);
        setAlamat(alamat);
    }

    // ---------- Polimorfisme ----------
    public abstract String getJenis();
    public abstract String getLabelJenis();

    /** Skor 0-100. Makin tinggi makin berisiko unit tidak kembali. */
    public abstract int hitungSkorRisiko();

    /** Daftar alasan yang menaikkan skor, ditampilkan ke petugas. */
    public abstract List<String> alasanRisiko();

    protected static int batasi(int skor) {
        return Math.max(0, Math.min(100, skor));
    }

    /** Lepas kunci butuh KTP, SIM A, tidak di daftar hitam, dan skor di bawah batas. */
    public boolean bolehLepasKunci() {
        return !daftarHitam && adaKtp && adaSimA && hitungSkorRisiko() < BATAS_LEPAS_KUNCI;
    }

    /** Sewa dengan sopir cukup KTP dan tidak di daftar hitam. */
    public boolean bolehDenganSopir() {
        return !daftarHitam && adaKtp;
    }

    /** Kalimat singkat kenapa lepas kunci ditolak, atau string kosong. */
    public String alasanTolakLepasKunci() {
        if (daftarHitam) return "Masuk daftar hitam: " + alasanDaftarHitam;
        if (!adaKtp) return "KTP asli belum diperiksa";
        if (!adaSimA) return "SIM A belum diperiksa";
        if (hitungSkorRisiko() >= BATAS_LEPAS_KUNCI) return "Skor risiko " + hitungSkorRisiko() + ", wajib pakai sopir";
        return "";
    }

    protected List<String> alasanDasar() {
        List<String> a = new ArrayList<>();
        if (!adaKk) a.add("KK belum ada");
        if (!sudahSurvei) a.add("Belum disurvei");
        if (jumlahSewaSelesai == 0) a.add("Pelanggan baru");
        return a;
    }

    public void tambahSewaSelesai() { jumlahSewaSelesai++; }
    void setJumlahSewaSelesai(int n) { jumlahSewaSelesai = Math.max(0, n); }

    public void masukkanDaftarHitam(String alasan) {
        if (alasan == null || alasan.isBlank()) throw new IllegalArgumentException("Alasan daftar hitam wajib diisi.");
        if (alasan.contains("|")) throw new IllegalArgumentException("Alasan tidak boleh mengandung karakter |");
        daftarHitam = true;
        alasanDaftarHitam = alasan.trim();
    }

    public void keluarkanDariDaftarHitam() {
        daftarHitam = false;
        alasanDaftarHitam = "";
    }

    // ---------- Getter & setter tervalidasi ----------
    public String getId() { return id; }
    public String getNama() { return nama; }
    public void setNama(String nama) {
        if (nama == null || nama.trim().length() < 3) throw new IllegalArgumentException("Nama minimal 3 huruf.");
        if (nama.contains("|")) throw new IllegalArgumentException("Nama tidak boleh mengandung karakter |");
        this.nama = nama.trim();
    }
    public String getNik() { return nik; }
    public String getNoHp() { return noHp; }
    public void setNoHp(String noHp) {
        if (noHp == null || !noHp.replaceAll("[\\s-]", "").matches("(\\+62|62|0)8\\d{7,11}")) {
            throw new IllegalArgumentException("Nomor HP tidak valid, contoh: 0812 3456 7890");
        }
        this.noHp = noHp.replaceAll("[\\s-]", "");
    }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) {
        if (alamat == null || alamat.isBlank()) throw new IllegalArgumentException("Alamat wajib diisi.");
        if (alamat.contains("|")) throw new IllegalArgumentException("Alamat tidak boleh mengandung karakter |");
        this.alamat = alamat.trim();
    }
    public boolean isAdaKtp() { return adaKtp; }
    public void setAdaKtp(boolean v) { adaKtp = v; }
    public boolean isAdaSimA() { return adaSimA; }
    public void setAdaSimA(boolean v) { adaSimA = v; }
    public boolean isAdaKk() { return adaKk; }
    public void setAdaKk(boolean v) { adaKk = v; }
    public boolean isAdaIdKerjaAtauNpwp() { return adaIdKerjaAtauNpwp; }
    public void setAdaIdKerjaAtauNpwp(boolean v) { adaIdKerjaAtauNpwp = v; }
    public boolean isSudahSurvei() { return sudahSurvei; }
    public void setSudahSurvei(boolean v) { sudahSurvei = v; }
    public boolean isDaftarHitam() { return daftarHitam; }
    public String getAlasanDaftarHitam() { return alasanDaftarHitam; }
    public int getJumlahSewaSelesai() { return jumlahSewaSelesai; }

    /** Field tambahan subclass untuk JSON, diawali koma. */
    protected String jsonTambahan() { return ""; }

    public String toJson() {
        StringBuilder alasan = new StringBuilder("[");
        List<String> list = alasanRisiko();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) alasan.append(',');
            alasan.append(Json.str(list.get(i)));
        }
        alasan.append(']');
        return String.format(Locale.US,
            "{\"id\":%s,\"jenis\":\"%s\",\"labelJenis\":%s,\"nama\":%s,\"nik\":%s,\"hp\":%s,\"alamat\":%s," +
            "\"ktp\":%b,\"simA\":%b,\"kk\":%b,\"idKerja\":%b,\"survei\":%b,\"daftarHitam\":%b,\"alasanHitam\":%s," +
            "\"sewaSelesai\":%d,\"skor\":%d,\"alasanRisiko\":%s,\"bolehLepasKunci\":%b,\"bolehSopir\":%b,\"alasanTolak\":%s%s}",
            Json.str(id), getJenis(), Json.str(getLabelJenis()), Json.str(nama), Json.str(nik), Json.str(noHp),
            Json.str(alamat), adaKtp, adaSimA, adaKk, adaIdKerjaAtauNpwp, sudahSurvei, daftarHitam,
            Json.str(alasanDaftarHitam), jumlahSewaSelesai, hitungSkorRisiko(), alasan, bolehLepasKunci(),
            bolehDenganSopir(), Json.str(alasanTolakLepasKunci()), jsonTambahan());
    }
}
