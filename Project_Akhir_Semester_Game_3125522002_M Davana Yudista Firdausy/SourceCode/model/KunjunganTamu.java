package model;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * P2-P3: Satu catatan di buku tamu meja depan.
 * Setiap orang yang datang dicatat keperluannya, lalu dilayani sampai selesai.
 */
public class KunjunganTamu {

    public enum Keperluan {
        TANYA_HARGA("Tanya harga"),
        BOOKING("Booking unit"),
        AMBIL_UNIT("Ambil unit"),
        KEMBALIKAN_UNIT("Kembalikan unit"),
        SURVEI_DOKUMEN("Serahkan dokumen"),
        KOMPLAIN("Komplain");

        public final String label;
        Keperluan(String label) { this.label = label; }
    }

    public enum Status { MENUNGGU, DILAYANI, SELESAI }

    private final long id;
    private final String nama;
    private final String noHp;
    private final Keperluan keperluan;
    private final LocalDateTime waktuDatang;
    private final String platKendaraanTamu; // kendaraan yang dibawa tamu, "-" bila tidak ada
    private Status status = Status.MENUNGGU;
    private LocalDateTime waktuDilayani;
    private LocalDateTime waktuSelesai;
    private String catatan = "";

    public KunjunganTamu(long id, String nama, String noHp, Keperluan keperluan, LocalDateTime waktuDatang,
                         String platKendaraanTamu) {
        if (nama == null || nama.trim().length() < 2) throw new IllegalArgumentException("Nama tamu wajib diisi.");
        if (nama.contains("|")) throw new IllegalArgumentException("Nama tidak boleh mengandung karakter |");
        if (keperluan == null) throw new IllegalArgumentException("Keperluan tamu wajib dipilih.");
        this.id = id;
        this.nama = nama.trim();
        this.noHp = noHp == null ? "" : noHp.replaceAll("[^0-9+]", "");
        this.keperluan = keperluan;
        this.waktuDatang = waktuDatang;
        this.platKendaraanTamu = (platKendaraanTamu == null || platKendaraanTamu.isBlank())
            ? "-" : platKendaraanTamu.trim().toUpperCase();
    }

    public void mulaiLayani(LocalDateTime t) {
        if (status != Status.MENUNGGU) throw new IllegalStateException("Tamu ini sudah dilayani.");
        status = Status.DILAYANI;
        waktuDilayani = t;
    }

    public void selesai(LocalDateTime t, String catatan) {
        if (status == Status.SELESAI) throw new IllegalStateException("Kunjungan ini sudah selesai.");
        if (waktuDilayani == null) waktuDilayani = t;
        status = Status.SELESAI;
        waktuSelesai = t;
        if (catatan != null) this.catatan = catatan.replace("|", "/").trim();
    }

    /** Lama tamu menunggu sebelum dilayani, dalam menit. */
    public long menitMenunggu(LocalDateTime sekarang) {
        LocalDateTime akhir = waktuDilayani != null ? waktuDilayani : sekarang;
        return Math.max(0, java.time.Duration.between(waktuDatang, akhir).toMinutes());
    }

    void pulihkan(Status s, LocalDateTime dilayani, LocalDateTime selesai, String catatan) {
        this.status = s;
        this.waktuDilayani = dilayani;
        this.waktuSelesai = selesai;
        this.catatan = catatan == null ? "" : catatan;
    }

    public long getId() { return id; }
    public String getNama() { return nama; }
    public String getNoHp() { return noHp; }
    public Keperluan getKeperluan() { return keperluan; }
    public LocalDateTime getWaktuDatang() { return waktuDatang; }
    public String getPlatKendaraanTamu() { return platKendaraanTamu; }
    public boolean adaKendaraanTamu() { return !"-".equals(platKendaraanTamu); }
    public Status getStatus() { return status; }
    public LocalDateTime getWaktuDilayani() { return waktuDilayani; }
    public LocalDateTime getWaktuSelesai() { return waktuSelesai; }
    public String getCatatan() { return catatan; }

    public String toJson(LocalDateTime sekarang) {
        return String.format(Locale.US,
            "{\"id\":%d,\"nama\":%s,\"hp\":%s,\"keperluan\":\"%s\",\"labelKeperluan\":%s,\"datang\":%s," +
            "\"dilayani\":%s,\"selesai\":%s,\"status\":\"%s\",\"plat\":%s,\"menitTunggu\":%d,\"catatan\":%s}",
            id, Json.str(nama), Json.str(noHp), keperluan.name(), Json.str(keperluan.label), Json.waktu(waktuDatang),
            Json.waktu(waktuDilayani), Json.waktu(waktuSelesai), status.name(), Json.str(platKendaraanTamu),
            menitMenunggu(sekarang), Json.str(catatan));
    }
}
