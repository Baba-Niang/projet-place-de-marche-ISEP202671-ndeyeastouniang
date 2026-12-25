package sn.isep.marche;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.util.ConnexionBD;

public class App extends Application {

    /** Tâche de fond : toutes les minutes, les commandes non payées depuis 15 min expirent (RG-06). */
    private final ScheduledExecutorService minuterie = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "expiration-commandes");
        t.setDaemon(true);
        return t;
    });

    @Override
    public void start(Stage stage) {
        Fenetre fenetre = new Fenetre();
        Scene scene = new Scene(fenetre.getRacine(), 1100, 620);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle("Place de marché multi-vendeurs");
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(600);
        stage.setMaximized(true);          // la fenêtre prend tout l'écran, la barre du haut (✕) reste visible
        stage.show();

        minuterie.scheduleAtFixedRate(() -> {
            try {
                Services.COMMANDES.expirerCommandesEnRetard();
            } catch (RuntimeException e) {
                System.err.println("Expiration des commandes : " + e.getMessage());
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    @Override
    public void stop() {
        minuterie.shutdownNow();
        ConnexionBD.fermerPool();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
