package model;

import java.time.LocalDateTime;

/**
 * P3: Satu bay parkir di area rental. Kode slot tidak bisa diubah,
 * isi slot hanya berubah lewat isi() dan kosongkan().
 */
public class SlotParkir {

    public enum Zona {
        ARMADA("A", "Armada siap jalan"),
        TAMU("B", "Kendaraan tamu dan jaminan"),
        PERAWATAN("C", "Cuci dan perawatan");

        public final String prefix;
        public final String label;
        Zona(String prefix, String label) { this.prefix = prefix; this.label = label; }
    }

    /** Siapa yang menempati slot. */
    public enum Penghuni { ARMADA, TAMU, JAMINAN }

    private final String kode;
    private final Zona zona;
    private String plat;
    private Penghuni penghuni;
    private String keterangan = "";
    private LocalDateTime waktuMasuk;

    public SlotParkir(String kode, Zona zona) {
        this.kode = kode;
        this.zona = zona;
    }

    public boolean isKosong() { return plat == null; }

    public void isi(String plat, Penghuni penghuni, String keterangan, LocalDateTime waktu) {
        if (!isKosong()) throw new IllegalStateException("Slot " + kode + " sudah terisi " + this.plat);
        if (plat == null || plat.isBlank()) throw new IllegalArgumentException("Plat kendaraan wajib diisi.");
        this.plat = plat.trim().toUpperCase();
        this.penghuni = penghuni;
        this.keterangan = keterangan == null ? "" : keterangan.replace("|", "/").trim();
        this.waktuMasuk = waktu;
    }

    public void kosongkan() {
        plat = null;
        penghuni = null;
        keterangan = "";
        waktuMasuk = null;
    }

    public String getKode() { return kode; }
    public Zona getZona() { return zona; }
    public String getPlat() { return plat; }
    public Penghuni getPenghuni() { return penghuni; }
    public String getKeterangan() { return keterangan; }
    public LocalDateTime getWaktuMasuk() { return waktuMasuk; }

    public String toJson() {
        return "{\"kode\":" + Json.str(kode) + ",\"zona\":\"" + zona.name() + "\",\"plat\":"
            + (plat == null ? "null" : Json.str(plat)) + ",\"penghuni\":"
            + (penghuni == null ? "null" : "\"" + penghuni.name() + "\"") + ",\"keterangan\":" + Json.str(keterangan)
            + ",\"masuk\":" + Json.waktu(waktuMasuk) + "}";
    }
}
