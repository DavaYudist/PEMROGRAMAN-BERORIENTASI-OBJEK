package model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * P12: Penyimpanan seluruh data rental ke berkas teks berpemisah "|" (UTF-8).
 *
 * - simpan(): ditulis ke berkas sementara dulu, lalu dipindah menimpa berkas lama,
 *   sehingga berkas tidak setengah jadi bila aplikasi berhenti di tengah penulisan.
 * - muat(): membangun SistemRental baru dari awal. Bila ada satu baris rusak,
 *   IOException dilempar dan data yang sedang dipakai tidak tersentuh (atomic loading).
 */
public class RepositoriData {

    private static String f(String s) {
        if (s == null) return "";
        return s.replace("|", "/").replace("\r", " ").replace("\n", " ");
    }

    private static String t(LocalDateTime w) {
        return w == null ? "-" : w.toString();
    }

    private static LocalDateTime w(String s) {
        return "-".equals(s) || s.isEmpty() ? null : LocalDateTime.parse(s);
    }

    public void simpan(Path path, SistemRental s) throws IOException {
        List<String> baris = new ArrayList<>();
        baris.add("# Data sistem manajemen rental · format v2");
        baris.add("META|" + f(s.getNamaUsaha()) + "|" + String.format(Locale.US, "%.0f", s.getKas().getSaldo()));
        ManajemenParkir p = s.getParkir();
        baris.add("PARKIR|" + p.kapasitas(SlotParkir.Zona.ARMADA) + "|" + p.kapasitas(SlotParkir.Zona.TAMU) + "|"
            + p.kapasitas(SlotParkir.Zona.PERAWATAN));

        for (Kendaraan k : s.getArmada()) {
            baris.add(String.format(Locale.US, "KENDARAAN|%s|%s|%s|%d|%.0f|%d|%d|%d|%s|%b|%b",
                k.getKategori(), f(k.getPlatNomor()), f(k.getMerk()), k.getTahun(), k.getTarifHarian(),
                k.getOdometerKm(), k.getLevelBbmPersen(), k.getKmServisBerikut(), k.getStatus().name(),
                k.isGpsTerpasang(), k.isMesinDimatikanRemote()));
        }
        for (Pelanggan pl : s.getDaftarPelanggan()) {
            String instansi = "", surat = "false";
            if (pl instanceof PelangganKorporat) {
                instansi = ((PelangganKorporat) pl).getNamaInstansi();
                surat = String.valueOf(((PelangganKorporat) pl).isAdaSuratTugas());
            }
            baris.add(String.join("|", "PELANGGAN", pl.getJenis(), pl.getId(), f(pl.getNama()), pl.getNik(),
                pl.getNoHp(), f(pl.getAlamat()), "" + pl.isAdaKtp(), "" + pl.isAdaSimA(), "" + pl.isAdaKk(),
                "" + pl.isAdaIdKerjaAtauNpwp(), "" + pl.isSudahSurvei(), "" + pl.isDaftarHitam(),
                f(pl.getAlasanDaftarHitam()), "" + pl.getJumlahSewaSelesai(), f(instansi), surat));
        }
        for (KontrakSewa k : s.getDaftarKontrak()) {
            baris.add(String.join("|", "KONTRAK", k.getId(), k.getPelanggan().getId(), f(k.getKendaraan().getPlatNomor()),
                t(k.getMulai()), t(k.getSelesai()), "" + k.isDenganSopir(), f(k.getTujuan()), f(k.getJaminan()),
                String.format(Locale.US, "%.0f", k.getUangMuka()), t(k.getDibuat()), k.getStatus().name()));
            tulisCatatan(baris, "KELUAR", k.getId(), k.getKeluar());
            tulisCatatan(baris, "MASUK", k.getId(), k.getMasuk());
        }
        for (KunjunganTamu kt : s.getBukuTamu().semua()) {
            baris.add(String.join("|", "TAMU", "" + kt.getId(), f(kt.getNama()), f(kt.getNoHp()), kt.getKeperluan().name(),
                t(kt.getWaktuDatang()), f(kt.getPlatKendaraanTamu()), kt.getStatus().name(), t(kt.getWaktuDilayani()),
                t(kt.getWaktuSelesai()), f(kt.getCatatan())));
        }
        for (SlotParkir sp : p.semua()) {
            if (sp.isKosong()) continue;
            baris.add(String.join("|", "SLOT", sp.getKode(), f(sp.getPlat()), sp.getPenghuni().name(),
                f(sp.getKeterangan()), t(sp.getWaktuMasuk())));
        }
        for (KasPerusahaan.Transaksi tr : s.getKas().getRiwayat()) {
            baris.add(String.format(Locale.US, "KAS|%d|%s|%s|%.0f|%s|%.0f", tr.getId(), t(tr.getWaktu()),
                tr.getJenis().name(), tr.getJumlah(), f(tr.getKeterangan()), tr.getSaldoSetelah()));
        }

        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Path sementara = path.resolveSibling(path.getFileName() + ".tmp");
        Files.write(sementara, baris, StandardCharsets.UTF_8);
        Files.move(sementara, path, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void tulisCatatan(List<String> baris, String jenis, String id, CatatanSerahTerima c) {
        if (c == null) return;
        baris.add(String.format(Locale.US, "%s|%s|%s|%d|%d|%b|%b|%s|%.0f", jenis, id, t(c.getWaktu()), c.getOdometer(),
            c.getBbmPersen(), c.isStnkAda(), c.isBanSerepAda(), f(c.getCatatanKondisi()), c.getBiayaKerusakan()));
    }

    public SistemRental muat(Path path) throws IOException {
        List<String> baris = Files.readAllLines(path, StandardCharsets.UTF_8);
        SistemRental s = null;
        // Data kontrak disimpan sementara karena catatan KELUAR/MASUK menyusul di baris berikutnya.
        java.util.Map<String, String[]> kontrakMentah = new java.util.LinkedHashMap<>();
        java.util.Map<String, CatatanSerahTerima> keluar = new java.util.HashMap<>();
        java.util.Map<String, CatatanSerahTerima> masuk = new java.util.HashMap<>();
        double saldoMeta = 0;
        String nama = null;

        int no = 0;
        try {
            for (String b : baris) {
                no++;
                if (b.isBlank() || b.startsWith("#")) continue;
                String[] x = b.split("\\|", -1);
                switch (x[0]) {
                    case "META":
                        nama = x[1];
                        saldoMeta = Double.parseDouble(x[2]);
                        break;
                    case "PARKIR":
                        s = new SistemRental(nama == null ? "Rental" : nama, saldoMeta,
                            Integer.parseInt(x[1]), Integer.parseInt(x[2]), Integer.parseInt(x[3]));
                        break;
                    case "KENDARAAN": {
                        butuh(s);
                        Kendaraan k = s.buatKendaraan(x[1], x[2], x[3], Integer.parseInt(x[4]),
                            Double.parseDouble(x[5]), Integer.parseInt(x[6]));
                        k.setLevelBbmPersen(Integer.parseInt(x[7]));
                        k.setKmServisBerikut(Integer.parseInt(x[8]));
                        k.setStatus(Kendaraan.Status.valueOf(x[9]));
                        if (Boolean.parseBoolean(x[10])) k.pasangGps();
                        if (Boolean.parseBoolean(x[11])) k.matikanMesinRemote();
                        s.pulihkanKendaraan(k);
                        break;
                    }
                    case "PELANGGAN": {
                        butuh(s);
                        Pelanggan p = "KORPORAT".equals(x[1])
                            ? new PelangganKorporat(x[2], x[3], x[4], x[5], x[6], x[15])
                            : new PelangganPerorangan(x[2], x[3], x[4], x[5], x[6]);
                        p.setAdaKtp(Boolean.parseBoolean(x[7]));
                        p.setAdaSimA(Boolean.parseBoolean(x[8]));
                        p.setAdaKk(Boolean.parseBoolean(x[9]));
                        p.setAdaIdKerjaAtauNpwp(Boolean.parseBoolean(x[10]));
                        p.setSudahSurvei(Boolean.parseBoolean(x[11]));
                        if (Boolean.parseBoolean(x[12])) p.masukkanDaftarHitam(x[13]);
                        p.setJumlahSewaSelesai(Integer.parseInt(x[14]));
                        if (p instanceof PelangganKorporat) ((PelangganKorporat) p).setAdaSuratTugas(Boolean.parseBoolean(x[16]));
                        s.pulihkanPelanggan(p);
                        break;
                    }
                    case "KONTRAK":
                        kontrakMentah.put(x[1], x);
                        break;
                    case "KELUAR":
                    case "MASUK": {
                        CatatanSerahTerima c = new CatatanSerahTerima(w(x[2]), Integer.parseInt(x[3]),
                            Integer.parseInt(x[4]), Boolean.parseBoolean(x[5]), Boolean.parseBoolean(x[6]), x[7],
                            Double.parseDouble(x[8]));
                        ("KELUAR".equals(x[0]) ? keluar : masuk).put(x[1], c);
                        break;
                    }
                    case "TAMU": {
                        butuh(s);
                        KunjunganTamu kt = new KunjunganTamu(Long.parseLong(x[1]), x[2], x[3],
                            KunjunganTamu.Keperluan.valueOf(x[4]), w(x[5]), x[6]);
                        kt.pulihkan(KunjunganTamu.Status.valueOf(x[7]), w(x[8]), w(x[9]), x[10]);
                        s.getBukuTamu().pulihkan(kt);
                        break;
                    }
                    case "SLOT":
                        butuh(s);
                        s.getParkir().tempatkanDi(x[1], x[2], SlotParkir.Penghuni.valueOf(x[3]), x[4], w(x[5]));
                        break;
                    case "KAS":
                        butuh(s);
                        s.getKas().pulihkan(new KasPerusahaan.Transaksi(Long.parseLong(x[1]), w(x[2]),
                            KasPerusahaan.Jenis.valueOf(x[3]), Double.parseDouble(x[4]), x[5], Double.parseDouble(x[6])));
                        break;
                    default:
                        throw new IllegalArgumentException("jenis baris tidak dikenal: " + x[0]);
                }
            }
            butuh(s);
            for (String[] x : kontrakMentah.values()) {
                KontrakSewa k = new KontrakSewa(x[1], s.pelanggan(x[2]), s.kendaraan(x[3]), w(x[4]), w(x[5]),
                    Boolean.parseBoolean(x[6]), x[7], x[8], Double.parseDouble(x[9]), w(x[10]));
                k.pulihkan(KontrakSewa.Status.valueOf(x[11]), keluar.get(x[1]), masuk.get(x[1]));
                s.pulihkanKontrak(k);
            }
        } catch (RuntimeException e) {
            throw new IOException("Berkas data rusak di baris " + no + ": " + e.getMessage(), e);
        }
        return s;
    }

    private static void butuh(SistemRental s) {
        if (s == null) throw new IllegalArgumentException("baris PARKIR harus ada sebelum data lain");
    }
}
