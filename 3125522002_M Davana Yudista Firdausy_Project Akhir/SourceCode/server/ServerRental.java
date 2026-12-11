package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import model.DataContoh;
import model.Kendaraan;
import model.RepositoriData;
import model.SistemRental;

import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

/**
 * P13: Lapisan antarmuka. Server HTTP lokal yang menyajikan halaman web (SourceCode/web)
 * dan API JSON. Kelas ini hanya membaca input dan meneruskannya ke SistemRental;
 * aturan bisnis tetap di kelas domain (separation of concerns).
 *
 * Jalankan langsung untuk membuka sistem di browser:  java -cp SourceCode/bin server.ServerRental
 */
public class ServerRental {

    public static final Path BERKAS_DATA = Paths.get("data", "rental_data.txt");
    private static final Path FOLDER_WEB = Paths.get("SourceCode", "web");

    private final RepositoriData repo = new RepositoriData();
    private volatile SistemRental sistem;
    private volatile boolean belumDisimpan;
    private HttpServer http;

    public ServerRental() {
        LocalDateTime now = sekarang();
        if (Files.exists(BERKAS_DATA)) {
            try {
                sistem = repo.muat(BERKAS_DATA);
                System.out.println("Data dimuat dari " + BERKAS_DATA);
            } catch (IOException e) {
                System.err.println("Data gagal dimuat, memakai data contoh: " + e.getMessage());
            }
        }
        if (sistem == null) {
            sistem = DataContoh.buat(now);
            belumDisimpan = true;
        }
    }

    /** Menyalakan server. Port 0 berarti pilih port kosong. Mengembalikan port yang dipakai. */
    public int mulai(int port) throws IOException {
        try {
            http = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        } catch (BindException e) {
            http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        }
        http.createContext("/api/", this::tanganiApi);
        http.createContext("/", this::tanganiBerkas);
        http.start();
        return http.getAddress().getPort();
    }

    public void berhenti() {
        if (http != null) http.stop(0);
    }

    private static LocalDateTime sekarang() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
    }

    // ------------------------------------------------------------------
    // Berkas statis
    // ------------------------------------------------------------------
    private void tanganiBerkas(HttpExchange ex) throws IOException {
        String p = ex.getRequestURI().getPath();
        if (p.equals("/")) p = "/index.html";
        Path file = FOLDER_WEB.resolve(p.substring(1)).normalize();
        if (!file.startsWith(FOLDER_WEB) || !Files.isRegularFile(file)) {
            kirim(ex, 404, "text/plain; charset=utf-8", "Tidak ditemukan");
            return;
        }
        String type = p.endsWith(".css") ? "text/css" : p.endsWith(".js") ? "application/javascript"
            : p.endsWith(".svg") ? "image/svg+xml" : "text/html";
        kirim(ex, 200, type + "; charset=utf-8", Files.readAllBytes(file));
    }

    // ------------------------------------------------------------------
    // API
    // ------------------------------------------------------------------
    private void tanganiApi(HttpExchange ex) throws IOException {
        String aksi = ex.getRequestURI().getPath().substring("/api/".length());
        Map<String, String> q = bacaForm(ex);
        LocalDateTime now = sekarang();
        if (aksi.equals("state")) {
            kirim(ex, 200, "application/json; charset=utf-8", state(now));
            return;
        }
        if (!"POST".equals(ex.getRequestMethod())) {
            kirim(ex, 405, "application/json; charset=utf-8", "{\"ok\":false,\"pesan\":\"Gunakan POST\"}");
            return;
        }
        String pesan;
        boolean ok = true;
        try {
            pesan = jalankan(aksi, q, now);
        } catch (Exception e) {
            ok = false;
            pesan = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
        String body = "{\"ok\":" + ok + ",\"pesan\":" + model.Json.str(pesan) + ",\"state\":" + state(now) + "}";
        kirim(ex, 200, "application/json; charset=utf-8", body);
    }

    private String state(LocalDateTime now) {
        String json = sistem.toJson(now);
        return json.substring(0, json.length() - 1) + ",\"belumDisimpan\":" + belumDisimpan + "}";
    }

    private String jalankan(String aksi, Map<String, String> q, LocalDateTime now) throws Exception {
        SistemRental s = sistem;
        String pesan;
        switch (aksi) {
            case "tamu-catat": {
                var t = s.catatTamu(q.get("nama"), q.get("hp"), q.get("keperluan"), q.get("plat"), now);
                pesan = t.getNama() + " masuk antrean" + (t.adaKendaraanTamu() ? ", kendaraan " + t.getPlatKendaraanTamu() + " diparkir di zona B" : "");
                break;
            }
            case "tamu-layani":
                s.layaniTamu(Long.parseLong(q.get("id")), now);
                pesan = "Tamu sedang dilayani";
                break;
            case "tamu-selesai":
                s.selesaikanTamu(Long.parseLong(q.get("id")), q.get("catatan"), now);
                pesan = "Kunjungan selesai";
                break;
            case "pelanggan-daftar": {
                var p = s.daftarPelanggan(q.get("jenis"), q.get("nama"), q.get("nik"), q.get("hp"), q.get("alamat"), q.get("instansi"));
                pesan = p.getNama() + " terdaftar sebagai " + p.getId();
                break;
            }
            case "pelanggan-dokumen":
                s.perbaruiDokumen(q.get("id"), b(q, "ktp"), b(q, "simA"), b(q, "kk"), b(q, "idKerja"), b(q, "survei"), b(q, "suratTugas"));
                pesan = "Dokumen " + s.pelanggan(q.get("id")).getNama() + " diperbarui";
                break;
            case "pelanggan-hitam":
                s.setDaftarHitam(q.get("id"), b(q, "masuk"), q.get("alasan"));
                pesan = b(q, "masuk") ? "Masuk daftar hitam" : "Dikeluarkan dari daftar hitam";
                break;
            case "kontrak-buat": {
                var k = s.buatKontrak(q.get("pelanggan"), q.get("plat"), LocalDateTime.parse(q.get("mulai")),
                    LocalDateTime.parse(q.get("selesai")), b(q, "sopir"), q.get("tujuan"), q.get("jaminan"), d(q, "dp"), now);
                pesan = "Kontrak " + k.getId() + " dibuat untuk " + k.getPelanggan().getNama();
                break;
            }
            case "kontrak-serah":
                s.serahkanUnit(q.get("id"), i(q, "odo"), i(q, "bbm"), b(q, "stnk"), b(q, "ban"), q.get("catatan"), now);
                pesan = "Kunci " + s.kontrak(q.get("id")).getKendaraan().getPlatNomor() + " diserahkan";
                break;
            case "kontrak-kembali": {
                var k = s.terimaPengembalian(q.get("id"), i(q, "odo"), i(q, "bbm"), b(q, "stnk"), b(q, "ban"),
                    q.get("catatan"), d(q, "kerusakan"), now);
                pesan = String.format(java.util.Locale.US, "Unit kembali. Sisa tagihan Rp %,.0f", Math.max(0, k.getSisaTagihan()))
                    .replace(',', '.');
                break;
            }
            case "kontrak-batal":
                s.batalkanKontrak(q.get("id"), b(q, "refund"), now);
                pesan = "Kontrak " + q.get("id") + " dibatalkan";
                break;
            case "parkir-jaminan":
                s.titipJaminan(q.get("plat"), q.get("keterangan"), now);
                pesan = "Jaminan " + q.get("plat").toUpperCase() + " diparkir di zona B";
                break;
            case "parkir-keluar":
                s.keluarkanParkir(q.get("plat"));
                pesan = q.get("plat").toUpperCase() + " keluar dari area parkir";
                break;
            case "parkir-tambah":
                s.tambahBayParkir(q.get("zona"), i(q, "jumlah"));
                pesan = "Bay parkir ditambah";
                break;
            case "armada-tambah": {
                Kendaraan k = s.buatKendaraan(q.get("kategori"), q.get("plat"), q.get("merk"), i(q, "tahun"), d(q, "tarif"), i(q, "odo"));
                s.tambahKendaraan(k, now);
                pesan = k.getMerk() + " " + k.getPlatNomor() + " masuk armada";
                break;
            }
            case "armada-rawat":
                s.kirimPerawatan(q.get("plat"), now);
                pesan = q.get("plat") + " dipindah ke zona perawatan";
                break;
            case "armada-selesai-rawat":
                s.selesaiPerawatan(q.get("plat"), d(q, "biaya"), now);
                pesan = q.get("plat") + " kembali siap jalan";
                break;
            case "armada-gps":
                s.pasangGps(q.get("plat"));
                pesan = "GPS terpasang di " + q.get("plat");
                break;
            case "armada-mesin": {
                boolean putus = b(q, "putus");
                if (!s.putusMesin(q.get("plat"), putus)) throw new IllegalStateException("Unit belum memakai GPS dengan pemutus mesin.");
                pesan = putus ? "Perintah putus mesin terkirim ke " + q.get("plat") : "Mesin " + q.get("plat") + " bisa dinyalakan lagi";
                break;
            }
            case "armada-hapus":
                s.hapusKendaraan(q.get("plat"));
                pesan = q.get("plat") + " dihapus dari armada";
                break;
            case "simpan":
                repo.simpan(BERKAS_DATA, sistem);
                belumDisimpan = false;
                return "Tersimpan ke " + BERKAS_DATA;
            case "muat":
                if (!Files.exists(BERKAS_DATA)) throw new IllegalStateException("Belum ada data tersimpan.");
                sistem = repo.muat(BERKAS_DATA);
                belumDisimpan = false;
                return "Data terakhir dimuat";
            case "data-contoh":
                sistem = DataContoh.buat(now);
                belumDisimpan = true;
                return "Data contoh dipasang ulang";
            default:
                throw new IllegalArgumentException("Aksi tidak dikenal: " + aksi);
        }
        belumDisimpan = true;
        return pesan;
    }

    // ------------------------------------------------------------------
    // Utilitas
    // ------------------------------------------------------------------
    private static boolean b(Map<String, String> q, String k) {
        return "true".equals(q.get(k)) || "on".equals(q.get(k)) || "1".equals(q.get(k));
    }

    private static int i(Map<String, String> q, String k) {
        String v = q.getOrDefault(k, "").replaceAll("[^0-9-]", "");
        if (v.isEmpty()) throw new IllegalArgumentException("Isian " + k + " wajib berupa angka.");
        return Integer.parseInt(v);
    }

    private static double d(Map<String, String> q, String k) {
        String v = q.getOrDefault(k, "").replaceAll("[^0-9]", "");
        return v.isEmpty() ? 0 : Double.parseDouble(v);
    }

    private static Map<String, String> bacaForm(HttpExchange ex) throws IOException {
        String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> m = new HashMap<>();
        for (String pair : raw.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String k = URLDecoder.decode(eq < 0 ? pair : pair.substring(0, eq), StandardCharsets.UTF_8);
            String v = eq < 0 ? "" : URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            m.put(k, v.trim());
        }
        return m;
    }

    private static void kirim(HttpExchange ex, int code, String type, String body) throws IOException {
        kirim(ex, code, type, body.getBytes(StandardCharsets.UTF_8));
    }

    private static void kirim(HttpExchange ex, int code, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, body.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(body);
        }
    }

    public static void main(String[] args) throws IOException {
        ServerRental s = new ServerRental();
        int port = s.mulai(8080);
        System.out.println("Sistem manajemen rental berjalan di http://localhost:" + port);
        System.out.println("Tekan Ctrl+C untuk berhenti.");
    }
}
