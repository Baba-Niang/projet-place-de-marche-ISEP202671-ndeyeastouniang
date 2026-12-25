package sn.isep.marche.ui.vues;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** La moitié gauche de l'écran de connexion : le nom du projet et 3 diapos qui défilent. */
public class Couverture extends VBox {

    private static final int NB = 3;

    /** 0 = diapo 1, 1 = diapo 2, 2 = diapo 3, 3 = de nouveau la diapo 1. */
    private final DoubleProperty position = new SimpleDoubleProperty(0);
    private final Timeline defilement = new Timeline();

    public Couverture() {
        getStyleClass().add("couverture");
        setPadding(new Insets(52, 0, 36, 0));
        setMinWidth(0);

        Label nom = new Label("Place de marché\nmulti-vendeurs");
        nom.getStyleClass().add("couverture-nom");
        VBox.setMargin(nom, new Insets(0, 48, 0, 48));

        // La 1re diapo est répétée à la fin : le retour au début ne se voit pas.
        Pane piste = new Pane(
                diapo("Plusieurs vendeurs, un seul panier", "accueil-catalogue.png"),
                diapo("Filtrez, comparez, choisissez", "accueil-filtres.png"),
                diapo("Suivez les ventes de votre boutique", "accueil-vendeur.png"),
                diapo("Plusieurs vendeurs, un seul panier", "accueil-catalogue.png"));
        piste.setMinSize(0, 0);
        for (int i = 0; i < piste.getChildren().size(); i++) {
            Region d = (Region) piste.getChildren().get(i);
            d.prefWidthProperty().bind(piste.widthProperty());
            d.prefHeightProperty().bind(piste.heightProperty());
            d.layoutXProperty().bind(piste.widthProperty().multiply(position.negate().add(i)));
        }
        Rectangle cadre = new Rectangle();          // cache les diapos qui sont hors du cadre
        cadre.widthProperty().bind(piste.widthProperty());
        cadre.heightProperty().bind(piste.heightProperty());
        piste.setClip(cadre);
        VBox.setVgrow(piste, Priority.ALWAYS);

        getChildren().addAll(nom, piste, points());
        animer();
    }

    private VBox diapo(String phrase, String image) {
        Label l = new Label(phrase);
        l.getStyleClass().add("couverture-phrase");
        l.setWrapText(true);

        ImageView vue = new ImageView(new Image(getClass().getResourceAsStream("/images/" + image)));
        vue.setPreserveRatio(true);
        vue.setSmooth(true);
        StackPane zone = new StackPane();
        zone.setMinSize(0, 0);
        StackPane carte = new StackPane(vue);
        carte.getStyleClass().add("couverture-image");
        carte.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        zone.getChildren().add(carte);
        zone.setAlignment(Pos.TOP_LEFT);
        vue.fitWidthProperty().bind(zone.widthProperty().subtract(20));
        vue.fitHeightProperty().bind(zone.heightProperty().subtract(20));
        VBox.setVgrow(zone, Priority.ALWAYS);

        VBox v = new VBox(18, l, zone);
        v.setPadding(new Insets(30, 48, 10, 48));
        return v;
    }

    /** Les 3 petits points : le point de la diapo visible est plus clair. */
    private HBox points() {
        HBox h = new HBox(8);
        h.setPadding(new Insets(0, 48, 0, 48));
        for (int i = 0; i < NB; i++) {
            int numero = i;
            Circle c = new Circle(4.5);
            c.getStyleClass().add("couverture-point");
            c.setOpacity(i == 0 ? 1 : 0.35);
            position.addListener((o, avant, p) ->
                    c.setOpacity(Math.round(p.doubleValue()) % NB == numero ? 1 : 0.35));
            h.getChildren().add(c);
        }
        return h;
    }

    /** Chaque diapo reste 4 s, puis glisse en 0,8 s vers la suivante. */
    private void animer() {
        double t = 0;
        for (int i = 0; i < NB; i++) {
            t += 4;
            defilement.getKeyFrames().add(new KeyFrame(Duration.seconds(t), new KeyValue(position, i)));
            t += 0.8;
            defilement.getKeyFrames().add(new KeyFrame(Duration.seconds(t),
                    new KeyValue(position, i + 1, Interpolator.EASE_BOTH)));
        }
        defilement.setCycleCount(Timeline.INDEFINITE);
        // Quand on quitte l'écran de connexion, l'animation s'arrête.
        sceneProperty().addListener((o, avant, scene) -> {
            if (scene == null) {
                defilement.stop();
            } else {
                defilement.play();
            }
        });
    }
}
