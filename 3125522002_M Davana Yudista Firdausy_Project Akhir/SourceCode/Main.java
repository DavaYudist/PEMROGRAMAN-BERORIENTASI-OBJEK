package SourceCode;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import server.ServerRental;

/**
 * Jendela desktop JavaFX untuk Sistem Manajemen Rental.
 * Menyalakan ServerRental di localhost lalu menampilkannya di WebView,
 * sehingga tampilan desktop dan browser memakai kode yang sama.
 */
public class Main extends Application {

    private ServerRental server;

    @Override
    public void start(Stage stage) throws Exception {
        server = new ServerRental();
        int port = server.mulai(8080);

        WebView web = new WebView();
        web.getEngine().load("http://localhost:" + port + "/");

        stage.setTitle("Rental Mobil Sumekar · Sistem Manajemen Rental");
        stage.setScene(new Scene(new StackPane(web), 1360, 860));
        stage.setOnCloseRequest(e -> {
            server.berhenti();
            Platform.exit();
            System.exit(0);
        });
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
