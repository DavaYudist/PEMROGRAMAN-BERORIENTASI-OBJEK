package model;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * P12-P13: Repository Penyimpanan State Simulasi Game ke File Teks / JSON.
 */
public class GameSaveRepository {

    private static String sanitizeField(String s) {
        if (s == null) return "";
        return s.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    public void simpan(Path path, PerusahaanRental rental) throws IOException {
        if (path.getParent() != null && !Files.exists(path.getParent())) {
            Files.createDirectories(path.getParent());
        }

        StringBuilder sb = new StringBuilder();
        sb.append("# FLEETSUMENEP TYCOON SAVEGAME STATE (P12)\n");
        sb.append(String.format(Locale.US, "METADATA|%s|%.0f|%d|%d|%d|%d|%d|%.1f\n",
            sanitizeField(rental.getNamaGarasi()),
            rental.getKas().getSaldo(),
            rental.getKapasitasGarasi(),
            rental.getJumlahSupir(),
            rental.getWaktu().getHari(),
            rental.getWaktu().getJam(),
            rental.getWaktu().getMenit(),
            rental.getWaktu().getKecepatan()
        ));

        sb.append(String.format(Locale.US, "FASILITAS|%b|%b|%b|%b|%d|%s|%d\n",
            rental.isBadanUsahaCV(),
            rental.isMemberAsosiasi(),
            rental.isBengkelMekanik(),
            rental.isCarWashInhouse(),
            rental.getLevelIklan(),
            rental.getEventAktif().name(),
            rental.getSisaHariEvent()
        ));

        for (Kendaraan k : rental.getArmada()) {
            sb.append(String.format(Locale.US, "ARMADA|%s|%s|%s|%.0f|%.0f|%d|%.1f|%b|%s|%s|%s|%.6f|%.6f|%b\n",
                sanitizeField(k.getKategori()),
                sanitizeField(k.getPlatNomor()),
                sanitizeField(k.getMerk()),
                k.getHargaBeliRealistis(),
                k.getTarifHarian(),
                k.getOdoMeterKm(),
                k.getKondisiMesin(),
                k.isGPSInstalled(),
                k.getStatusSewa().name(),
                sanitizeField(k.getPenyewaSaatIni()),
                sanitizeField(k.getSlotGarasi()),
                k.getLatitude(),
                k.getLongitude(),
                k.isBekas()
            ));
        }

        Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
    }

    public void muat(Path path, PerusahaanRental target) throws IOException {
        if (!Files.exists(path)) {
            throw new FileNotFoundException("File savegame tidak ditemukan: " + path);
        }

        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        Set<String> loadedPlats = new HashSet<>();
        boolean hasArmadaSection = false;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            String[] p = line.split("\\|", -1);
            if (p[0].equals("METADATA") && p.length >= 9) {
                target.setNamaGarasi(p[1]);
                target.getKas().setSaldoSync(Double.parseDouble(p[2]));
                target.setKapasitasGarasi(Integer.parseInt(p[3]));
                target.setJumlahSupir(Integer.parseInt(p[4]));
                target.getWaktu().setWaktu(
                    Integer.parseInt(p[5]),
                    Integer.parseInt(p[6]),
                    Integer.parseInt(p[7]),
                    Double.parseDouble(p[8])
                );
            } else if (p[0].equals("FASILITAS") && p.length >= 8) {
                target.setFasilitasFlags(
                    Boolean.parseBoolean(p[1]),
                    Boolean.parseBoolean(p[2]),
                    Boolean.parseBoolean(p[3]),
                    Boolean.parseBoolean(p[4]),
                    Integer.parseInt(p[5])
                );
                PerusahaanRental.EventMusiman event = PerusahaanRental.EventMusiman.NORMAL;
                try {
                    event = PerusahaanRental.EventMusiman.valueOf(p[6]);
                } catch (IllegalArgumentException ignored) {}
                target.setEventState(event, Integer.parseInt(p[7]));
            } else if (p[0].equals("ARMADA") && p.length >= 14) {
                hasArmadaSection = true;
                String kategori = p[1];
                String plat = p[2].toUpperCase().trim();
                String merk = p[3];
                double hargaBeli = Double.parseDouble(p[4]);
                double tarifHarian = Double.parseDouble(p[5]);
                int odoMeter = Integer.parseInt(p[6]);
                double kondisiMesin = Double.parseDouble(p[7]);
                boolean gps = Boolean.parseBoolean(p[8]);
                Kendaraan.StatusSewa status = Kendaraan.StatusSewa.valueOf(p[9]);
                String penyewa = p[10];
                String slotGarasi = p[11];
                double lat = Double.parseDouble(p[12]);
                double lng = Double.parseDouble(p[13]);
                boolean isBekas = (p.length >= 15) && Boolean.parseBoolean(p[14]);

                loadedPlats.add(plat);
                Kendaraan k = target.findKendaraan(plat);
                if (k == null) {
                    switch (kategori.toUpperCase()) {
                        case "LCGC":
                            k = new MobilLCGC(plat, merk, hargaBeli, tarifHarian, odoMeter);
                            break;
                        case "MEDIUM_SUV":
                            k = new MobilMediumSUV(plat, merk, hargaBeli, tarifHarian, odoMeter);
                            break;
                        case "MEWAH_VIP":
                            k = new MobilMewah(plat, merk, hargaBeli, tarifHarian, odoMeter);
                            break;
                        case "KELUARGA":
                        default:
                            k = new MobilKeluarga(plat, merk, hargaBeli, tarifHarian, odoMeter);
                            break;
                    }
                    target.tambahKendaraanFromLoad(k);
                }

                k.setMerk(merk);
                k.setTarifHarian(tarifHarian);
                k.setOdoMeterKm(odoMeter);
                k.setBekas(isBekas);
                k.setKondisiMesin(kondisiMesin);
                k.setGPSInstalled(gps);
                k.setStatusSewa(status);
                if (status != Kendaraan.StatusSewa.HILANG) {
                    k.hidupkanMesinRemote();
                }
                k.setPenyewaSaatIni(penyewa);
                k.setSlotGarasi(slotGarasi);
                k.updateKoordinat(lat, lng);
            }
        }

        if (hasArmadaSection) {
            for (Kendaraan existing : new ArrayList<>(target.getArmada())) {
                if (!loadedPlats.contains(existing.getPlatNomor())) {
                    target.hapusKendaraan(existing.getPlatNomor());
                }
            }
        }
    }
}

