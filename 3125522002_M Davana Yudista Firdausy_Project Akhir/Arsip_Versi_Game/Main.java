package SourceCode;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import model.*;
import netscape.javascript.JSObject;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Main JavaFX WebView Application Host untuk Indonesian Car Rental Tycoon.
 * Menghubungkan Backend Java OOP murni ke Web UI responsif via DesktopBridge.
 */
public class Main extends Application {

    private PerusahaanRental rental;
    private WebView webView;
    private WebEngine webEngine;
    private Timer gameTimer;
    private final GameSaveRepository saveRepo = new GameSaveRepository();

    @Override
    public void start(Stage primaryStage) {
        // Inisialisasi Perusahaan Rental Tycoon (Modal awal Rp 250.000.000)
        rental = new PerusahaanRental("Garasi Magang Sumenep", 250000000.0);

        webView = new WebView();
        webEngine = webView.getEngine();
        webEngine.setJavaScriptEnabled(true);
        webEngine.setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");

        // Setup Desktop Bridge
        DesktopBridge bridge = new DesktopBridge();
        webEngine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == Worker.State.SUCCEEDED) {
                try {
                    JSObject win = (JSObject) webEngine.executeScript("window");
                    win.setMember("javaBridge", bridge);
                    pushGameState();
                } catch (Exception e) {
                    System.err.println("Gagal menghubungkan javaBridge: " + e.getMessage());
                }
            }
        });

        // Load local index.html
        File htmlFile = new File("SourceCode/web/index.html");
        if (htmlFile.exists()) {
            webEngine.load(htmlFile.toURI().toString());
        } else {
            webEngine.loadContent("<html><body style='font-family:sans-serif;'><h2>Berkas index.html tidak ditemukan di SourceCode/web/</h2></body></html>");
        }

        StackPane root = new StackPane(webView);
        Scene scene = new Scene(root, 1200, 800);

        primaryStage.setTitle("FleetSumenep Tycoon - Indonesian Car Rental Management Simulation");
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(e -> {
            if (gameTimer != null) gameTimer.cancel();
            Platform.exit();
            System.exit(0);
        });

        primaryStage.show();

        // Start In-Game Simulation Clock Loop
        startGameSimulationLoop();
    }

    private void startGameSimulationLoop() {
        gameTimer = new Timer(true);
        gameTimer.scheduleAtFixedRate(new TimerTask() {
            private int orderCounter = 0;

            @Override
            public void run() {
                if (!rental.getWaktu().isPaused() && rental.getWaktu().getKecepatan() > 0) {
                    int deltaMenit = (int) (15 * rental.getWaktu().getKecepatan());
                    rental.stepSimulation(deltaMenit);

                    orderCounter++;
                    // Interval dinamis berdasarkan level iklan & event musiman (min 2 tick)
                    double iklanMult = 1.0 + (rental.getLevelIklan() * 0.22);
                    double eventMult = (rental.getEventAktif() != null) ? rental.getEventAktif().multiplierOrder : 1.0;
                    int intervalTicks = Math.max(2, (int) Math.round(6.0 / Math.max(0.5, iklanMult * eventMult)));
                    int maxAntrian = Math.min(14, 8 + rental.getLevelIklan() * 2);

                    if (orderCounter >= intervalTicks) {
                        orderCounter = 0;
                        if (rental.getManajerPesanan().getAntrianPesanan().size() < maxAntrian) {
                            rental.getManajerPesanan().generatePesananOtomatis(
                                rental.getWaktu().getHari(), rental.getWaktu().getJam(), rental);
                        }
                    }

                    pushGameState();
                }
            }
        }, 1000, 1000);
    }

    private void pushGameState() {
        String json = rental.getGameStateJson();
        Platform.runLater(() -> {
            try {
                webEngine.executeScript("if (typeof updateGameState === 'function') { updateGameState(" + json + "); }");
            } catch (Exception ignored) {}
        });
    }

    /**
     * Bridge Object untuk interaksi dua arah JavaScript ke Java
     */
    public class DesktopBridge {

        public String getGameState() {
            return rental.getGameStateJson();
        }

        public void konfirmasiSewa(long id, String plat) {
            Platform.runLater(() -> {
                try {
                    rental.konfirmasiSewaDenganUnit(id, plat);
                    showToast("Unit " + plat + " diserahkan ke penyewa", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Unit gagal diserahkan: " + e.getMessage(), false);
                }
            });
        }

        public void konfirmasiSewa(String id, String plat) {
            try {
                konfirmasiSewa(Long.parseLong(id.trim()), plat);
            } catch (Exception e) {
                showToast("ID pesanan tidak dikenal: " + id, false);
            }
        }

        public void terimaPesanan(long id, String plat) {
            konfirmasiSewa(id, plat);
        }

        public void terimaPesanan(String id, String plat) {
            konfirmasiSewa(id, plat);
        }

        public void upgradeCV() {
            Platform.runLater(() -> {
                try {
                    rental.upgradeBadanUsahaCV();
                    showToast("CV terdaftar. Pesanan dari instansi mulai masuk", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("CV gagal didaftarkan: " + e.getMessage(), false);
                }
            });
        }

        public void upgradeAsosiasi() {
            Platform.runLater(() -> {
                try {
                    rental.upgradeMemberAsosiasi();
                    showToast("Bergabung dengan asosiasi. Daftar hitam penyewa kini terlihat", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Gagal bergabung dengan asosiasi: " + e.getMessage(), false);
                }
            });
        }

        public void upgradeBengkel() {
            Platform.runLater(() -> {
                try {
                    rental.upgradeBengkelMekanik();
                    showToast("Bengkel sendiri aktif. Biaya servis turun 50%", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Bengkel gagal dibuka: " + e.getMessage(), false);
                }
            });
        }

        public void upgradeCarWash() {
            Platform.runLater(() -> {
                try {
                    rental.upgradeCarWash();
                    showToast("Car wash aktif. Unit siap disewa lagi tanpa jeda cuci", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Car wash gagal dipasang: " + e.getMessage(), false);
                }
            });
        }

        public void upgradeIklan() {
            Platform.runLater(() -> {
                try {
                    rental.upgradeIklanDigital();
                    showToast("Iklan digital naik ke level " + rental.getLevelIklan() + " dari 3", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Iklan gagal dipasang: " + e.getMessage(), false);
                }
            });
        }

        public void beliMobilBekas(String kategori, String plat, String merk, double harga, double tarif) {
            Platform.runLater(() -> {
                try {
                    rental.beliMobilBekas(kategori, plat, merk, harga, tarif);
                    showToast("Unit bekas " + merk + " " + plat + " masuk garasi", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Unit bekas gagal dibeli: " + e.getMessage(), false);
                }
            });
        }

        public void tolakPesanan(long id) {
            Platform.runLater(() -> {
                rental.getManajerPesanan().tolakPesanan(id, rental);
                pushGameState();
            });
        }

        public void mintaJaminan(long id) {
            Platform.runLater(() -> {
                rental.getManajerPesanan().mintaJaminan(id);
                pushGameState();
            });
        }

        public void tawarkanSopir(long id) {
            Platform.runLater(() -> {
                rental.getManajerPesanan().tawarkanSopir(id);
                pushGameState();
            });
        }

        public void beliMobil(String kategori, String plat, String merk, double harga, double tarif) {
            Platform.runLater(() -> {
                try {
                    rental.beliMobilBaru(kategori, plat, merk, harga, tarif);
                    showToast("Unit baru " + merk + " " + plat + " masuk garasi", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Unit gagal dibeli: " + e.getMessage(), false);
                }
            });
        }

        public void jualMobil(String plat) {
            Platform.runLater(() -> {
                try {
                    double nilaiJual = rental.jualMobil(plat);
                    showToast(String.format(java.util.Locale.US, "Unit %s terjual Rp %,.0f", plat, nilaiJual), true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Unit gagal dijual: " + e.getMessage(), false);
                }
            });
        }

        public void pasangGPS(String plat) {
            Platform.runLater(() -> {
                try {
                    rental.pasangModulGPS(plat);
                    showToast("GPS dan pemutus mesin terpasang di " + plat, true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("GPS gagal dipasang: " + e.getMessage(), false);
                }
            });
        }

        public void servisMobil(String plat) {
            Platform.runLater(() -> {
                try {
                    rental.servisKendaraan(plat);
                    showToast("Servis dan ganti oli " + plat + " selesai", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Servis gagal: " + e.getMessage(), false);
                }
            });
        }

        public void perluasGarasi() {
            Platform.runLater(() -> {
                try {
                    rental.perluasKapasitasGarasi();
                    showToast("Garasi bertambah 4 bay", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Garasi gagal diperluas: " + e.getMessage(), false);
                }
            });
        }

        public void rekrutSupir() {
            Platform.runLater(() -> {
                try {
                    rental.rekrutSupirBaru();
                    showToast("Satu supir tetap bergabung", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Supir gagal direkrut: " + e.getMessage(), false);
                }
            });
        }

        public void setKecepatan(double speed) {
            Platform.runLater(() -> {
                rental.getWaktu().setKecepatan(speed);
                pushGameState();
            });
        }

        public void togglePause() {
            Platform.runLater(() -> {
                rental.getWaktu().togglePause();
                pushGameState();
            });
        }

        // Resolusi Krisis & Branching Engine (Sub-Agent 1)
        public void aksiTelepon(String plat) {
            Platform.runLater(() -> {
                String raw = rental.getManajerPesanan().aksiTeleponPenyewa(plat, rental);
                boolean isConnected = raw.startsWith("TERHUBUNG:");
                String cleanMsg = raw.replace("TERHUBUNG:", "").replace("GAGAL:", "");
                showToast(cleanMsg, isConnected);
                try {
                    String sanitized = cleanMsg.replace("'", "\\'").replace("\n", " ");
                    webEngine.executeScript("if (typeof onTeleponResult === 'function') { onTeleponResult('" + sanitized + "', " + isConnected + "); }");
                } catch (Exception ignored) {}
                pushGameState();
            });
        }

        public void aksiMatikanMesin(String plat) {
            Platform.runLater(() -> {
                try {
                    String raw = rental.getManajerPesanan().aksiMatikanMesinRemote(plat, rental);
                    boolean isSuccess = raw.startsWith("SUKSES:");
                    String cleanMsg = raw.replace("SUKSES:", "").replace("GAGAL:", "");
                    showToast(cleanMsg, isSuccess);
                    try {
                        String sanitized = cleanMsg.replace("'", "\\'").replace("\n", " ");
                        webEngine.executeScript("if (typeof onEscalationResult === 'function') { onEscalationResult('" + sanitized + "', " + isSuccess + "); }");
                    } catch (Exception ignored) {}
                    pushGameState();
                } catch (Exception e) {
                    showToast("Mesin gagal diputus: " + e.getMessage(), false);
                }
            });
        }

        public void aksiLaporPolisi(String plat) {
            Platform.runLater(() -> {
                try {
                    String raw = rental.getManajerPesanan().aksiLaporPolisi(plat, rental.getKas(), rental);
                    boolean isSuccess = raw.startsWith("SUKSES:");
                    String cleanMsg = raw.replace("SUKSES:", "").replace("GAGAL:", "");
                    showToast(cleanMsg, isSuccess);
                    try {
                        String sanitized = cleanMsg.replace("'", "\\'").replace("\n", " ");
                        webEngine.executeScript("if (typeof onEscalationResult === 'function') { onEscalationResult('" + sanitized + "', " + isSuccess + "); }");
                    } catch (Exception ignored) {}
                    pushGameState();
                } catch (Exception e) {
                    showToast("Laporan polisi gagal dibuat: " + e.getMessage(), false);
                }
            });
        }

        public void aksiByOne(String plat) {
            Platform.runLater(() -> {
                try {
                    String raw = rental.getManajerPesanan().aksiByOneAkamsi(plat, rental.getKas(), rental);
                    boolean isSuccess = raw.startsWith("SUKSES:");
                    String cleanMsg = raw.replace("SUKSES:", "").replace("GAGAL:", "");
                    showToast(cleanMsg, isSuccess);
                    try {
                        String sanitized = cleanMsg.replace("'", "\\'").replace("\n", " ");
                        webEngine.executeScript("if (typeof onEscalationResult === 'function') { onEscalationResult('" + sanitized + "', " + isSuccess + "); }");
                    } catch (Exception ignored) {}
                    pushGameState();
                } catch (Exception e) {
                    showToast("Mediasi gagal dijalankan: " + e.getMessage(), false);
                }
            });
        }

        public void aksiIkhlas(String plat) {
            Platform.runLater(() -> {
                String raw = rental.getManajerPesanan().aksiIkhlas(plat, rental);
                String cleanMsg = raw.replace("SUKSES:", "");
                showToast(cleanMsg, true);
                try {
                    String sanitized = cleanMsg.replace("'", "\\'").replace("\n", " ");
                    webEngine.executeScript("if (typeof onEscalationResult === 'function') { onEscalationResult('" + sanitized + "', true); }");
                } catch (Exception ignored) {}
                pushGameState();
            });
        }

        public void simpanKeFile() {
            Platform.runLater(() -> {
                try {
                    Path p = Paths.get("data", "gamestate.txt");
                    saveRepo.simpan(p, rental);
                    showToast("Permainan disimpan ke " + p.toString(), true);
                } catch (Exception e) {
                    showToast("Permainan gagal disimpan: " + e.getMessage(), false);
                }
            });
        }

        public void muatDariFile() {
            Platform.runLater(() -> {
                try {
                    Path p = Paths.get("data", "gamestate.txt");
                    saveRepo.muat(p, rental);
                    showToast("Permainan dimuat dari file", true);
                    pushGameState();
                } catch (Exception e) {
                    showToast("Permainan gagal dimuat: " + e.getMessage(), false);
                }
            });
        }

        private String sanitizeJs(String msg) {
            if (msg == null) return "";
            return msg.replace("\\", "\\\\").replace("'", "\\'").replace("\r", "").replace("\n", " ");
        }

        private void showToast(String msg, boolean isSuccess) {
            String sanitized = sanitizeJs(msg);
            webEngine.executeScript("if (typeof showToastAlert === 'function') { showToastAlert('" + sanitized + "', " + isSuccess + "); }");
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

