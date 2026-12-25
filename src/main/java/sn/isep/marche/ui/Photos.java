package sn.isep.marche.ui;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/**
 * La photo d'un produit. On la cherche dans cet ordre :
 *   1. photos/{id du produit}.jpg, à côté de l'application (photos ajoutées par les vendeurs)
 *   2. images/produits/{id du produit}.jpg, dans l'application (photos de démonstration)
 * Si on ne trouve rien, on affiche « Photo à venir ».
 */
public final class Photos {

    private static final Path DOSSIER = Path.of("photos");

    /** Les photos déjà lues : on ne relit pas le fichier à chaque affichage. */
    private static final Map<Long, Image> LUES = new ConcurrentHashMap<>();

    private Photos() {
    }

    public static StackPane carree(Long produitId, double cote) {
        StackPane cadre = new StackPane();
        cadre.getStyleClass().add("photo");
        cadre.setMinSize(cote, cote);
        cadre.setMaxSize(cote, cote);
        Image image = LUES.computeIfAbsent(produitId, Photos::lire);
        if (image == null) {
            Label l = new Label("Photo à venir");
            l.getStyleClass().add("discret");
            cadre.getChildren().add(l);
        } else {
            ImageView v = new ImageView(image);
            v.setFitWidth(cote);
            v.setFitHeight(cote);
            double c = Math.min(image.getWidth(), image.getHeight());
            v.setViewport(new Rectangle2D((image.getWidth() - c) / 2, (image.getHeight() - c) / 2, c, c));
            v.setSmooth(true);
            cadre.getChildren().add(v);
        }
        Rectangle coins = new Rectangle(cote, cote);       // coins arrondis
        coins.setArcWidth(16);
        coins.setArcHeight(16);
        cadre.setClip(coins);
        return cadre;
    }

    /** Le vendeur choisit une image sur son ordinateur ; rend null s'il ferme la fenêtre. */
    public static File choisir(Window fenetre) {
        FileChooser c = new FileChooser();
        c.setTitle("Choisir une photo");
        c.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.jpg", "*.jpeg", "*.png"));
        return c.showOpenDialog(fenetre);
    }

    /** Copie l'image choisie dans le dossier photos/. */
    public static void enregistrer(Long produitId, File image) throws IOException {
        Files.createDirectories(DOSSIER);
        Files.copy(image.toPath(), DOSSIER.resolve(produitId + ".jpg"), StandardCopyOption.REPLACE_EXISTING);
        LUES.remove(produitId);                            // la nouvelle photo sera relue
    }

    private static Image lire(Long produitId) {
        Path ajoutee = DOSSIER.resolve(produitId + ".jpg");
        if (Files.exists(ajoutee)) {
            return new Image(ajoutee.toUri().toString());
        }
        InputStream f = Photos.class.getResourceAsStream("/images/produits/" + produitId + ".jpg");
        return f == null ? null : new Image(f);
    }
}
