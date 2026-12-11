package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * P4 + P11: Agregasi kunjungan tamu di meja depan (Aggregation 1 ke 0..*).
 * Antrean dilayani berurutan sesuai jam datang.
 */
public class BukuTamu {

    private final List<KunjunganTamu> daftar = new ArrayList<>();
    private long nextId = 1;

    public synchronized KunjunganTamu catatKedatangan(String nama, String noHp, KunjunganTamu.Keperluan keperluan,
                                                     String platKendaraan, LocalDateTime waktu) {
        KunjunganTamu k = new KunjunganTamu(nextId, nama, noHp, keperluan, waktu, platKendaraan);
        nextId++;
        daftar.add(k);
        return k;
    }

    synchronized void pulihkan(KunjunganTamu k) {
        daftar.add(k);
        nextId = Math.max(nextId, k.getId() + 1);
    }

    public synchronized KunjunganTamu cari(long id) {
        for (KunjunganTamu k : daftar) if (k.getId() == id) return k;
        throw new IllegalArgumentException("Kunjungan #" + id + " tidak ditemukan.");
    }

    /** Tamu yang belum selesai, urut jam datang. */
    public synchronized List<KunjunganTamu> antreanAktif() {
        return daftar.stream()
            .filter(k -> k.getStatus() != KunjunganTamu.Status.SELESAI)
            .sorted((a, b) -> a.getWaktuDatang().compareTo(b.getWaktuDatang()))
            .collect(Collectors.toList());
    }

    public synchronized List<KunjunganTamu> kunjunganTanggal(LocalDate tanggal) {
        return daftar.stream()
            .filter(k -> k.getWaktuDatang().toLocalDate().equals(tanggal))
            .collect(Collectors.toList());
    }

    public synchronized List<KunjunganTamu> semua() {
        return Collections.unmodifiableList(new ArrayList<>(daftar));
    }
}
