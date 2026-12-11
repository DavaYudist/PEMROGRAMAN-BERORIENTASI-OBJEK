package model;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Data awal untuk demonstrasi: armada, pelanggan, kontrak, dan tamu yang masuk akal
 * untuk rental kecil di Sumenep. Semua data dibuat lewat method SistemRental,
 * sehingga aturan bisnisnya ikut teruji saat aplikasi pertama kali dibuka.
 *
 * Nama orang dan instansi di sini fiktif.
 */
public final class DataContoh {
    private DataContoh() { }

    public static SistemRental buat(LocalDateTime now) {
        SistemRental s = new SistemRental("Rental Mobil Sumekar", 35_000_000, 10, 6, 3);
        LocalDateTime pagiIni = now.toLocalDate().atTime(LocalTime.of(8, 0));
        try {
            Kendaraan sigra = s.buatKendaraan("LCGC", "M 1122 SM", "Daihatsu Sigra 1.2 R", 2022, 300_000, 42_180);
            Kendaraan calya = s.buatKendaraan("LCGC", "M 1407 SN", "Toyota Calya G", 2021, 300_000, 60_120);
            Kendaraan avanza = s.buatKendaraan("KELUARGA", "M 2233 SM", "Toyota Avanza 1.5 G", 2023, 400_000, 18_450);
            Kendaraan mobilio = s.buatKendaraan("KELUARGA", "M 2510 SP", "Honda Mobilio E", 2020, 350_000, 71_300);
            Kendaraan innova = s.buatKendaraan("MEDIUM", "M 3344 SM", "Toyota Innova Reborn 2.4 G Diesel", 2021, 750_000, 96_120);
            Kendaraan alphard = s.buatKendaraan("PREMIUM", "M 8801 SM", "Toyota Alphard 2.5 G", 2019, 2_500_000, 88_400);
            avanza.pasangGps();
            innova.pasangGps();
            alphard.pasangGps();
            calya.setKmServisBerikut(60_000); // sudah lewat jadwal servis
            for (Kendaraan k : new Kendaraan[]{sigra, calya, avanza, mobilio, innova, alphard}) {
                s.tambahKendaraan(k, pagiIni.minusDays(30));
            }

            Pelanggan ahmad = s.daftarPelanggan("PERORANGAN", "Ahmad Fauzi", "3529011203880004", "081233457810",
                "Jl. Trunojoyo 41, Sumenep", "");
            s.perbaruiDokumen(ahmad.getId(), true, true, true, true, true, false);
            ahmad.setJumlahSewaSelesai(4);

            Pelanggan siti = s.daftarPelanggan("PERORANGAN", "Siti Nurhaliza", "3529024507990002", "087850112234",
                "Desa Kebunagung, Sumenep", "");
            s.perbaruiDokumen(siti.getId(), true, true, true, false, false, false);

            Pelanggan cv = s.daftarPelanggan("KORPORAT", "Hendra Wijaya", "3529030911850001", "082140098812",
                "Jl. Dr. Cipto 12, Sumenep", "CV Madura Karya Konstruksi");
            s.perbaruiDokumen(cv.getId(), true, true, true, true, true, true);

            Pelanggan rudi = s.daftarPelanggan("PERORANGAN", "Rudi Hartono", "3578101506900007", "085655001290",
                "Jl. Kenjeran 220, Surabaya", "");
            s.perbaruiDokumen(rudi.getId(), true, true, false, false, false, false);
            s.setDaftarHitam(rudi.getId(), true, "Terlambat 4 hari tanpa kabar, Juni 2026");

            Pelanggan dewi = s.daftarPelanggan("PERORANGAN", "Dewi Lestari", "3529016104950003", "081335670921",
                "Perum Bumi Sumekar Blok C-7", "");
            s.perbaruiDokumen(dewi.getId(), true, true, true, true, true, false);
            dewi.setJumlahSewaSelesai(1);

            // Riwayat: sewa selesai
            KontrakSewa k1 = s.buatKontrak(ahmad.getId(), avanza.getPlatNomor(), pagiIni.minusDays(4), pagiIni.minusDays(2),
                false, "Surabaya, acara keluarga", "KTP asli", 400_000, pagiIni.minusDays(5));
            s.serahkanUnit(k1.getId(), 18_450, 100, true, true, "Baret halus pintu kiri belakang", pagiIni.minusDays(4));
            s.terimaPengembalian(k1.getId(), 18_910, 100, true, true, "Sesuai saat keluar", 0,
                pagiIni.minusDays(2).plusMinutes(40));

            // Berjalan: instansi dengan sopir
            KontrakSewa k2 = s.buatKontrak(cv.getId(), innova.getPlatNomor(), pagiIni.minusDays(2), pagiIni.plusDays(1).withHour(17),
                true, "Proyek jembatan Kalianget", "Surat tugas", 1_500_000, pagiIni.minusDays(3));
            s.serahkanUnit(k2.getId(), 96_120, 100, true, true, "", pagiIni.minusDays(2));

            // Berjalan dan sudah lewat jam kembali
            KontrakSewa k3 = s.buatKontrak(dewi.getId(), sigra.getPlatNomor(), now.minusHours(26), now.minusHours(2),
                false, "Pamekasan", "Motor Honda Beat M 4521 ZA", 150_000, now.minusHours(28));
            s.serahkanUnit(k3.getId(), 42_180, 100, true, true, "", now.minusHours(26));
            s.titipJaminan("M 4521 ZA", "Jaminan " + k3.getId() + " · Honda Beat", now.minusHours(26));

            // Dipesan: keluar hari ini dan besok
            s.buatKontrak(siti.getId(), mobilio.getPlatNomor(), now.plusHours(3), now.plusHours(27),
                true, "Bandara Trunojoyo, jemput keluarga", "-", 200_000, now.minusDays(1));
            s.buatKontrak(ahmad.getId(), alphard.getPlatNomor(), pagiIni.plusDays(1).withHour(7), pagiIni.plusDays(1).withHour(19),
                true, "Mobil pengantin, Gedung Graha Adipura", "KTP asli", 1_400_000, now.minusDays(6));

            s.kirimPerawatan(calya.getPlatNomor(), pagiIni.minusHours(1));

            // Buku tamu hari ini
            KunjunganTamu t1 = s.catatTamu("Pak Slamet", "081999120034", "TANYA_HARGA", "", now.minusMinutes(95));
            s.layaniTamu(t1.getId(), now.minusMinutes(90));
            s.selesaikanTamu(t1.getId(), "Tanya Innova ke Malang 3 hari, akan kabari lagi", now.minusMinutes(80));
            KunjunganTamu t2 = s.catatTamu("Siti Nurhaliza", "087850112234", "AMBIL_UNIT", "M 6672 QB", now.minusMinutes(25));
            s.layaniTamu(t2.getId(), now.minusMinutes(20));
            s.catatTamu("Bu Rahma", "085233009871", "BOOKING", "", now.minusMinutes(12));
            s.catatTamu("Imam Syafii", "081234765501", "SURVEI_DOKUMEN", "M 3190 AB", now.minusMinutes(4));
        } catch (Exception e) {
            throw new IllegalStateException("Data contoh gagal dibuat: " + e.getMessage(), e);
        }
        return s;
    }
}
