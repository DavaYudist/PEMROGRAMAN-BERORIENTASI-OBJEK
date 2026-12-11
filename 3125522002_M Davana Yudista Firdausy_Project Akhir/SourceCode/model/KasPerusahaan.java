package model;

import model.exception.SaldoKasTidakCukupException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * P3 (Enkapsulasi) + P11 (Collection): Buku kas operasional rental.
 * Saldo hanya bisa berubah lewat tambahPemasukan() dan catatPengeluaran(),
 * dan setiap perubahan tercatat sebagai Transaksi yang tidak bisa diubah.
 */
public class KasPerusahaan {

    public enum Jenis { MASUK, KELUAR }

    /** Satu baris buku kas. Immutable setelah dibuat. */
    public static final class Transaksi {
        private final long id;
        private final LocalDateTime waktu;
        private final Jenis jenis;
        private final double jumlah;
        private final String keterangan;
        private final double saldoSetelah;

        public Transaksi(long id, LocalDateTime waktu, Jenis jenis, double jumlah, String keterangan, double saldoSetelah) {
            this.id = id;
            this.waktu = waktu;
            this.jenis = jenis;
            this.jumlah = jumlah;
            this.keterangan = keterangan;
            this.saldoSetelah = saldoSetelah;
        }

        public long getId() { return id; }
        public LocalDateTime getWaktu() { return waktu; }
        public Jenis getJenis() { return jenis; }
        public double getJumlah() { return jumlah; }
        public String getKeterangan() { return keterangan; }
        public double getSaldoSetelah() { return saldoSetelah; }

        public String toJson() {
            return String.format(Locale.US,
                "{\"id\":%d,\"waktu\":%s,\"jenis\":\"%s\",\"jumlah\":%.0f,\"keterangan\":%s,\"saldoSetelah\":%.0f}",
                id, Json.waktu(waktu), jenis.name(), jumlah, Json.str(keterangan), saldoSetelah);
        }
    }

    private double saldo;
    private final List<Transaksi> riwayat = new ArrayList<>();
    private long nextId = 1;

    public KasPerusahaan(double saldoAwal) {
        if (saldoAwal < 0) throw new IllegalArgumentException("Saldo awal kas tidak boleh negatif.");
        this.saldo = saldoAwal;
    }

    public synchronized void tambahPemasukan(double jumlah, String keterangan, LocalDateTime waktu) {
        if (jumlah <= 0) throw new IllegalArgumentException("Jumlah pemasukan harus lebih dari Rp 0.");
        saldo += jumlah;
        riwayat.add(new Transaksi(nextId++, waktu, Jenis.MASUK, jumlah, keterangan, saldo));
    }

    public synchronized void catatPengeluaran(double jumlah, String keterangan, LocalDateTime waktu)
            throws SaldoKasTidakCukupException {
        if (jumlah <= 0) throw new IllegalArgumentException("Jumlah pengeluaran harus lebih dari Rp 0.");
        if (saldo < jumlah) {
            throw new SaldoKasTidakCukupException(String.format(Locale.US,
                "Saldo kas Rp %,.0f tidak cukup untuk %s (Rp %,.0f)", saldo, keterangan, jumlah), saldo, jumlah);
        }
        saldo -= jumlah;
        riwayat.add(new Transaksi(nextId++, waktu, Jenis.KELUAR, jumlah, keterangan, saldo));
    }

    /** Dipakai repositori saat memuat file: mengembalikan transaksi lama apa adanya. */
    synchronized void pulihkan(Transaksi t) {
        riwayat.add(t);
        saldo = t.getSaldoSetelah();
        nextId = Math.max(nextId, t.getId() + 1);
    }

    public synchronized double getSaldo() { return saldo; }

    public synchronized double totalMasuk() {
        return riwayat.stream().filter(t -> t.getJenis() == Jenis.MASUK).mapToDouble(Transaksi::getJumlah).sum();
    }

    public synchronized double totalKeluar() {
        return riwayat.stream().filter(t -> t.getJenis() == Jenis.KELUAR).mapToDouble(Transaksi::getJumlah).sum();
    }

    public synchronized List<Transaksi> getRiwayat() {
        return Collections.unmodifiableList(new ArrayList<>(riwayat));
    }

    public synchronized String toJson(int batas) {
        StringBuilder sb = new StringBuilder("[");
        int awal = Math.max(0, riwayat.size() - batas);
        for (int i = riwayat.size() - 1; i >= awal; i--) {
            sb.append(riwayat.get(i).toJson());
            if (i > awal) sb.append(',');
        }
        return sb.append(']').toString();
    }
}
