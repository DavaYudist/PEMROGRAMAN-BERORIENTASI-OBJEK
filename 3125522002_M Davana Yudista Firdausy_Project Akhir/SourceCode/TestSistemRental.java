package SourceCode;

import model.*;
import model.exception.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * P14: Uji regresi otomatis Sistem Manajemen Rental.
 * Setiap kasus membuat data baru, sehingga hasil satu kasus tidak memengaruhi kasus lain.
 * Jalankan: java -cp SourceCode/bin SourceCode.TestSistemRental
 */
public class TestSistemRental {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 11, 9, 0);
    private static final List<String> gagal = new ArrayList<>();
    private static int lulus = 0;

    interface Uji { void jalan() throws Exception; }

    public static void main(String[] args) {
        System.out.println("Uji regresi Sistem Manajemen Rental");
        System.out.println("-----------------------------------");
        uji("Kas menolak pengeluaran melebihi saldo", TestSistemRental::kasSaldoTidakCukup);
        uji("Plat nomor divalidasi dan tidak bisa diubah", TestSistemRental::validasiPlat);
        uji("Polimorfisme denda per jam per kelas mobil", TestSistemRental::polimorfismeDenda);
        uji("Overloading biaya sewa lepas kunci dan dengan sopir", TestSistemRental::overloadingBiaya);
        uji("NIK 16 digit dan nomor HP divalidasi", TestSistemRental::validasiPelanggan);
        uji("Skor risiko perorangan turun saat dokumen lengkap", TestSistemRental::skorRisiko);
        uji("Daftar hitam ditolak untuk semua jenis sewa", TestSistemRental::daftarHitamDitolak);
        uji("Skor tinggi hanya boleh sewa dengan sopir", TestSistemRental::wajibSopir);
        uji("Jadwal bentrok ditolak (double booking)", TestSistemRental::jadwalBentrok);
        uji("Serah terima mengosongkan slot parkir", TestSistemRental::serahTerimaParkir);
        uji("Denda terlambat 2 jam dihitung per jam", TestSistemRental::dendaPerJam);
        uji("Terlambat lebih dari 3 jam ditagih satu hari", TestSistemRental::dendaHarian);
        uji("Kekurangan BBM lepas kunci ditagih per liter", TestSistemRental::biayaBbm);
        uji("Odometer kembali tidak boleh mundur", TestSistemRental::odometerMundur);
        uji("Zona parkir penuh melempar GarasiPenuhException", TestSistemRental::parkirPenuh);
        uji("Kendaraan tamu keluar parkir saat kunjungan selesai", TestSistemRental::tamuParkir);
        uji("Unit lewat jadwal servis masuk zona perawatan", TestSistemRental::servisOtomatis);
        uji("Simpan lalu muat menghasilkan data yang sama", TestSistemRental::simpanMuat);
        uji("Berkas rusak tidak mengganti data aktif", TestSistemRental::muatBerkasRusak);

        System.out.println("-----------------------------------");
        System.out.println(lulus + " lulus, " + gagal.size() + " gagal");
        for (String g : gagal) System.out.println("  GAGAL " + g);
        if (!gagal.isEmpty()) System.exit(1);
    }

    private static void uji(String nama, Uji u) {
        try {
            u.jalan();
            lulus++;
            System.out.println("LULUS  " + nama);
        } catch (Throwable e) {
            gagal.add(nama + " -> " + e);
            System.out.println("GAGAL  " + nama + " -> " + e.getMessage());
        }
    }

    private static void cek(boolean kondisi, String pesan) {
        if (!kondisi) throw new AssertionError(pesan);
    }

    private static <E extends Throwable> void harusGagal(Class<E> jenis, Uji u) throws Exception {
        try {
            u.jalan();
        } catch (Throwable e) {
            if (jenis.isInstance(e)) return;
            throw new AssertionError("Harusnya " + jenis.getSimpleName() + ", tapi " + e);
        }
        throw new AssertionError("Harusnya melempar " + jenis.getSimpleName());
    }

    // ---------- Penyusun data uji ----------
    private static SistemRental sistemKosong() throws Exception {
        SistemRental s = new SistemRental("Uji", 1_000_000, 3, 2, 1);
        s.tambahKendaraan(s.buatKendaraan("KELUARGA", "M 2233 SM", "Toyota Avanza", 2023, 400_000, 10_000), T0);
        s.tambahKendaraan(s.buatKendaraan("MEDIUM", "M 3344 SM", "Toyota Innova", 2021, 750_000, 50_000), T0);
        return s;
    }

    private static Pelanggan pelangganLengkap(SistemRental s) {
        Pelanggan p = s.daftarPelanggan("PERORANGAN", "Ahmad Fauzi", "3529011203880004", "081233457810", "Sumenep", "");
        s.perbaruiDokumen(p.getId(), true, true, true, true, true, false);
        return p;
    }

    private static KontrakSewa kontrakBerjalan(SistemRental s) throws Exception {
        Pelanggan p = pelangganLengkap(s);
        KontrakSewa k = s.buatKontrak(p.getId(), "M 2233 SM", T0, T0.plusDays(1), false, "Pamekasan", "KTP", 100_000, T0);
        s.serahkanUnit(k.getId(), 10_000, 100, true, true, "", T0);
        return k;
    }

    // ---------- Kasus uji ----------
    private static void kasSaldoTidakCukup() throws Exception {
        KasPerusahaan kas = new KasPerusahaan(500_000);
        harusGagal(SaldoKasTidakCukupException.class, () -> kas.catatPengeluaran(600_000, "Servis", T0));
        cek(kas.getSaldo() == 500_000, "Saldo berubah setelah transaksi ditolak");
        cek(kas.getRiwayat().isEmpty(), "Transaksi gagal ikut tercatat");
    }

    private static void validasiPlat() throws Exception {
        harusGagal(IllegalArgumentException.class, () -> new MobilLCGC("1234", "Sigra", 2022, 300_000, 0));
        Kendaraan k = new MobilLCGC("m  1122   sm", "Sigra", 2022, 300_000, 0);
        cek(k.getPlatNomor().equals("M 1122 SM"), "Plat tidak dinormalisasi: " + k.getPlatNomor());
    }

    private static void polimorfismeDenda() {
        Kendaraan[] semua = {
            new MobilLCGC("M 1 A", "Sigra", 2022, 300_000, 0),
            new MobilKeluarga("M 2 A", "Avanza", 2022, 400_000, 0),
            new MobilMediumSUV("M 3 A", "Innova", 2022, 750_000, 0),
            new MobilMewah("M 4 A", "Alphard", 2022, 2_500_000, 0)
        };
        double[] harap = {50_000, 50_000, 75_000, 75_000};
        for (int i = 0; i < semua.length; i++) {
            cek(semua[i].getDendaPerJam() == harap[i], semua[i].getLabelKategori() + " denda salah");
        }
    }

    private static void overloadingBiaya() {
        Kendaraan k = new MobilMediumSUV("M 3 A", "Innova", 2022, 750_000, 0);
        cek(k.hitungBiayaSewa(2) == 1_500_000, "Lepas kunci 2 hari salah");
        cek(k.hitungBiayaSewa(2, true) == 1_900_000, "Dengan sopir 2 hari salah");
    }

    private static void validasiPelanggan() throws Exception {
        harusGagal(IllegalArgumentException.class,
            () -> new PelangganPerorangan("P-1", "Budi", "12345", "081234567890", "Sumenep"));
        harusGagal(IllegalArgumentException.class,
            () -> new PelangganPerorangan("P-1", "Budi", "3529011203880004", "12345", "Sumenep"));
    }

    private static void skorRisiko() {
        PelangganPerorangan p = new PelangganPerorangan("P-1", "Budi Santoso", "3529011203880004", "081234567890", "Sumenep");
        p.setAdaKtp(true);
        p.setAdaSimA(true);
        int awal = p.hitungSkorRisiko();
        p.setAdaKk(true);
        p.setAdaIdKerjaAtauNpwp(true);
        p.setSudahSurvei(true);
        cek(p.hitungSkorRisiko() < awal, "Skor tidak turun");
        cek(p.bolehLepasKunci(), "Dokumen lengkap tapi tidak boleh lepas kunci");
    }

    private static void daftarHitamDitolak() throws Exception {
        SistemRental s = sistemKosong();
        Pelanggan p = pelangganLengkap(s);
        s.setDaftarHitam(p.getId(), true, "Unit telat 4 hari");
        harusGagal(PelangganDitolakException.class,
            () -> s.buatKontrak(p.getId(), "M 2233 SM", T0, T0.plusDays(1), true, "Kota", "", 0, T0));
    }

    private static void wajibSopir() throws Exception {
        SistemRental s = sistemKosong();
        Pelanggan p = s.daftarPelanggan("PERORANGAN", "Siti Aminah", "3529024507990002", "087850112234", "Sumenep", "");
        s.perbaruiDokumen(p.getId(), true, true, false, false, false, false);
        harusGagal(PelangganDitolakException.class,
            () -> s.buatKontrak(p.getId(), "M 2233 SM", T0, T0.plusDays(1), false, "Kota", "", 0, T0));
        KontrakSewa k = s.buatKontrak(p.getId(), "M 2233 SM", T0, T0.plusDays(1), true, "Kota", "", 0, T0);
        cek(k.isDenganSopir(), "Kontrak dengan sopir gagal dibuat");
    }

    private static void jadwalBentrok() throws Exception {
        SistemRental s = sistemKosong();
        Pelanggan p = pelangganLengkap(s);
        s.buatKontrak(p.getId(), "M 2233 SM", T0, T0.plusDays(2), false, "Kota", "", 0, T0);
        harusGagal(KendaraanTidakTersediaException.class,
            () -> s.buatKontrak(p.getId(), "M 2233 SM", T0.plusDays(1), T0.plusDays(3), false, "Kota", "", 0, T0));
        s.buatKontrak(p.getId(), "M 2233 SM", T0.plusDays(2), T0.plusDays(3), false, "Kota", "", 0, T0);
    }

    private static void serahTerimaParkir() throws Exception {
        SistemRental s = sistemKosong();
        cek(s.getParkir().cariSlot("M 2233 SM") != null, "Unit baru tidak terparkir");
        kontrakBerjalan(s);
        cek(s.getParkir().cariSlot("M 2233 SM") == null, "Unit disewa masih tercatat di parkir");
        cek(s.kendaraan("M 2233 SM").getStatus() == Kendaraan.Status.DISEWA, "Status unit bukan disewa");
    }

    private static void dendaPerJam() throws Exception {
        SistemRental s = sistemKosong();
        KontrakSewa k = kontrakBerjalan(s);
        cek(k.hitungDenda(k.getSelesai().plusMinutes(90)) == 100_000, "Telat 90 menit = 2 jam x Rp 50.000");
    }

    private static void dendaHarian() throws Exception {
        SistemRental s = sistemKosong();
        KontrakSewa k = kontrakBerjalan(s);
        cek(k.hitungDenda(k.getSelesai().plusHours(5)) == 400_000, "Telat 5 jam = 1 hari tarif");
    }

    private static void biayaBbm() throws Exception {
        SistemRental s = sistemKosong();
        KontrakSewa k = kontrakBerjalan(s);
        // Avanza tangki 43 liter, kurang 50% = 21,5 -> 22 liter x Rp 10.000
        cek(k.hitungBiayaBbm(50) == 220_000, "Biaya BBM salah: " + k.hitungBiayaBbm(50));
        s.terimaPengembalian(k.getId(), 10_300, 50, true, true, "", 0, k.getSelesai());
        cek(k.getTotalTagihan() == 400_000 + 220_000, "Total tagihan salah: " + k.getTotalTagihan());
        cek(s.getKas().getSaldo() == 1_000_000 + 620_000, "Kas tidak menerima pelunasan");
    }

    private static void odometerMundur() throws Exception {
        SistemRental s = sistemKosong();
        KontrakSewa k = kontrakBerjalan(s);
        harusGagal(IllegalArgumentException.class,
            () -> s.terimaPengembalian(k.getId(), 9_000, 100, true, true, "", 0, k.getSelesai()));
        cek(k.getStatus() == KontrakSewa.Status.BERJALAN, "Kontrak berubah walau pengembalian ditolak");
        cek(s.getParkir().cariSlot("M 2233 SM") == null, "Slot parkir tidak dikembalikan");
    }

    private static void parkirPenuh() throws Exception {
        SistemRental s = sistemKosong();
        s.tambahKendaraan(s.buatKendaraan("LCGC", "M 1122 SM", "Sigra", 2022, 300_000, 0), T0);
        harusGagal(GarasiPenuhException.class,
            () -> s.tambahKendaraan(s.buatKendaraan("LCGC", "M 1123 SM", "Sigra", 2022, 300_000, 0), T0));
        cek(s.getArmada().size() == 3, "Unit tetap masuk walau zona penuh");
    }

    private static void tamuParkir() throws Exception {
        SistemRental s = sistemKosong();
        KunjunganTamu t = s.catatTamu("Bu Rahma", "085233009871", "BOOKING", "M 6672 QB", T0);
        cek(s.getParkir().cariSlot("M 6672 QB").getZona() == SlotParkir.Zona.TAMU, "Kendaraan tamu tidak di zona B");
        s.layaniTamu(t.getId(), T0.plusMinutes(5));
        s.selesaikanTamu(t.getId(), "Booking Avanza", T0.plusMinutes(20));
        cek(s.getParkir().cariSlot("M 6672 QB") == null, "Kendaraan tamu masih terparkir");
        cek(t.menitMenunggu(T0.plusHours(1)) == 5, "Waktu tunggu salah");
    }

    private static void servisOtomatis() throws Exception {
        SistemRental s = sistemKosong();
        KontrakSewa k = kontrakBerjalan(s);
        s.terimaPengembalian(k.getId(), 20_500, 100, true, true, "", 0, k.getSelesai());
        Kendaraan av = s.kendaraan("M 2233 SM");
        cek(av.getStatus() == Kendaraan.Status.PERAWATAN, "Unit lewat 20.000 km tidak dikirim perawatan");
        cek(s.getParkir().cariSlot("M 2233 SM").getZona() == SlotParkir.Zona.PERAWATAN, "Unit tidak di zona C");
        s.selesaiPerawatan("M 2233 SM", 650_000, k.getSelesai().plusHours(4));
        cek(!av.perluServis() && av.getStatus() == Kendaraan.Status.TERSEDIA, "Servis tidak tercatat");
    }

    private static void simpanMuat() throws Exception {
        SistemRental s = DataContoh.buat(T0);
        Path p = Paths.get("data", "uji_rental.txt");
        RepositoriData repo = new RepositoriData();
        repo.simpan(p, s);
        SistemRental hasil = repo.muat(p);
        Files.deleteIfExists(p);
        cek(hasil.toJson(T0).equals(s.toJson(T0)), "Data hasil muat berbeda dengan data yang disimpan");
    }

    private static void muatBerkasRusak() throws Exception {
        Path p = Paths.get("data", "uji_rusak.txt");
        Files.createDirectories(p.getParent());
        Files.write(p, List.of("META|Uji|0", "PARKIR|2|1|1", "KENDARAAN|LCGC|BUKAN PLAT|Sigra|2022|1|0|100|10000|TERSEDIA|false|false"));
        harusGagal(java.io.IOException.class, () -> new RepositoriData().muat(p));
        Files.deleteIfExists(p);
    }
}
