package model.exception;

/**
 * P10: Dilempar saat unit diminta untuk jadwal yang bentrok dengan kontrak lain,
 * atau unit sedang dalam perawatan. Mencegah double booking.
 */
public class KendaraanTidakTersediaException extends Exception {
    private final String plat;

    public KendaraanTidakTersediaException(String message, String plat) {
        super(message);
        this.plat = plat;
    }

    public String getPlat() {
        return plat;
    }
}
