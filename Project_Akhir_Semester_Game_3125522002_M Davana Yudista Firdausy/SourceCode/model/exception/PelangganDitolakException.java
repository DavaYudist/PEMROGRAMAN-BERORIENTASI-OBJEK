package model.exception;

/**
 * P10: Dilempar saat penyewa tidak memenuhi syarat untuk jenis sewa yang diminta,
 * misalnya masuk daftar hitam atau belum menyerahkan SIM A untuk lepas kunci.
 */
public class PelangganDitolakException extends Exception {
    private final String idPelanggan;

    public PelangganDitolakException(String message, String idPelanggan) {
        super(message);
        this.idPelanggan = idPelanggan;
    }

    public String getIdPelanggan() {
        return idPelanggan;
    }
}
