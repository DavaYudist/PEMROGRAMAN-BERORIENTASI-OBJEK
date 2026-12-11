package model;

import model.exception.GarasiPenuhException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * P4 (Composition) + P10 (Exception) + P11 (Collection):
 * Denah parkir rental dibagi tiga zona. Slot dibuat dan dimiliki oleh ManajemenParkir,
 * sehingga siklus hidup slot terikat pada objek ini (komposisi).
 */
public class ManajemenParkir {

    private final Map<String, SlotParkir> slot = new LinkedHashMap<>();

    public ManajemenParkir(int slotArmada, int slotTamu, int slotPerawatan) {
        tambahSlot(SlotParkir.Zona.ARMADA, slotArmada);
        tambahSlot(SlotParkir.Zona.TAMU, slotTamu);
        tambahSlot(SlotParkir.Zona.PERAWATAN, slotPerawatan);
    }

    public final synchronized void tambahSlot(SlotParkir.Zona zona, int jumlah) {
        if (jumlah < 0) throw new IllegalArgumentException("Jumlah slot tidak boleh negatif.");
        int mulai = kapasitas(zona) + 1;
        for (int i = 0; i < jumlah; i++) {
            String kode = String.format("%s-%02d", zona.prefix, mulai + i);
            slot.put(kode, new SlotParkir(kode, zona));
        }
    }

    /** Menaruh kendaraan di slot kosong pertama pada zona yang diminta. */
    public synchronized SlotParkir tempatkan(String plat, SlotParkir.Zona zona, SlotParkir.Penghuni penghuni,
                                             String keterangan, LocalDateTime waktu) throws GarasiPenuhException {
        if (cariSlot(plat) != null) {
            throw new IllegalStateException(plat + " sudah terparkir di slot " + cariSlot(plat).getKode());
        }
        for (SlotParkir s : slot.values()) {
            if (s.getZona() == zona && s.isKosong()) {
                s.isi(plat, penghuni, keterangan, waktu);
                return s;
            }
        }
        throw new GarasiPenuhException("Zona " + zona.prefix + " (" + zona.label.toLowerCase() + ") penuh, "
            + kapasitas(zona) + " slot terisi semua.", kapasitas(zona), kapasitas(zona));
    }

    /** Menaruh kendaraan di slot tertentu, misalnya saat petugas memilih bay di denah. */
    public synchronized SlotParkir tempatkanDi(String kode, String plat, SlotParkir.Penghuni penghuni,
                                               String keterangan, LocalDateTime waktu) {
        SlotParkir s = slot.get(kode);
        if (s == null) throw new IllegalArgumentException("Slot " + kode + " tidak ada.");
        if (cariSlot(plat) != null) throw new IllegalStateException(plat + " sudah terparkir di " + cariSlot(plat).getKode());
        s.isi(plat, penghuni, keterangan, waktu);
        return s;
    }

    /** Memindahkan kendaraan ke zona lain, misalnya dari armada ke perawatan. */
    public synchronized SlotParkir pindahkan(String plat, SlotParkir.Zona zonaTujuan, LocalDateTime waktu)
            throws GarasiPenuhException {
        SlotParkir lama = cariSlot(plat);
        if (lama == null) throw new IllegalArgumentException(plat + " tidak sedang terparkir.");
        if (lama.getZona() == zonaTujuan) return lama;
        SlotParkir.Penghuni p = lama.getPenghuni();
        String ket = lama.getKeterangan();
        lama.kosongkan();
        try {
            return tempatkan(plat, zonaTujuan, p, ket, waktu);
        } catch (GarasiPenuhException e) {
            lama.isi(plat, p, ket, waktu); // batalkan perpindahan agar state tetap konsisten
            throw e;
        }
    }

    public synchronized boolean kosongkanPlat(String plat) {
        SlotParkir s = cariSlot(plat);
        if (s == null) return false;
        s.kosongkan();
        return true;
    }

    public synchronized SlotParkir cariSlot(String plat) {
        if (plat == null) return null;
        String p = plat.trim().toUpperCase();
        for (SlotParkir s : slot.values()) if (p.equals(s.getPlat())) return s;
        return null;
    }

    public synchronized SlotParkir getSlot(String kode) { return slot.get(kode); }

    public synchronized int kapasitas(SlotParkir.Zona zona) {
        int n = 0;
        for (SlotParkir s : slot.values()) if (s.getZona() == zona) n++;
        return n;
    }

    public synchronized int terisi(SlotParkir.Zona zona) {
        int n = 0;
        for (SlotParkir s : slot.values()) if (s.getZona() == zona && !s.isKosong()) n++;
        return n;
    }

    public synchronized List<SlotParkir> semua() {
        return Collections.unmodifiableList(new ArrayList<>(slot.values()));
    }

    public synchronized String toJson() {
        StringBuilder sb = new StringBuilder("{\"slot\":[");
        boolean first = true;
        for (SlotParkir s : slot.values()) {
            if (!first) sb.append(',');
            sb.append(s.toJson());
            first = false;
        }
        sb.append("],\"zona\":[");
        first = true;
        for (SlotParkir.Zona z : SlotParkir.Zona.values()) {
            if (!first) sb.append(',');
            sb.append("{\"zona\":\"").append(z.name()).append("\",\"prefix\":\"").append(z.prefix)
              .append("\",\"label\":").append(Json.str(z.label)).append(",\"kapasitas\":").append(kapasitas(z))
              .append(",\"terisi\":").append(terisi(z)).append('}');
            first = false;
        }
        return sb.append("]}").toString();
    }
}
