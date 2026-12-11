package model.exception;

/**
 * P10: Exception saat zona parkir yang dituju sudah penuh,
 * misalnya menambah unit armada baru melebihi jumlah bay zona A.
 */
public class GarasiPenuhException extends Exception {
    private final int kapasitasMaksimal;
    private final int totalArmada;

    public GarasiPenuhException(String message, int kapasitasMaksimal, int totalArmada) {
        super(message);
        this.kapasitasMaksimal = kapasitasMaksimal;
        this.totalArmada = totalArmada;
    }

    public int getKapasitasMaksimal() {
        return kapasitasMaksimal;
    }

    public int getTotalArmada() {
        return totalArmada;
    }
}

