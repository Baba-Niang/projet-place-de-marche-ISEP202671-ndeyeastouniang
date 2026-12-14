package sn.isep.marche.ui;

import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import sn.isep.marche.service.DocumentImprimable;
import sn.isep.marche.util.Format;

/**
 * EF-32 / EF-33 : aperçu avant impression, puis impression.
 * Pour obtenir un PDF : choisir l'imprimante « Microsoft Print to PDF ».
 * Chaque document a : en-tête de la plateforme, numéro, date, tableau des lignes, totaux.
 */
public final class ApercuImpression {

    private static final double LARGEUR_PAGE = 595;        // format A4 en points (1/72 de pouce)

    private ApercuImpression() {
    }

    public static void ouvrir(DocumentImprimable doc) {
        VBox page = dessiner(doc);
        ScrollPane defile = new ScrollPane(new HBox(page));
        defile.setStyle("-fx-background: #7F8C8D;");
        ((HBox) defile.getContent()).setAlignment(Pos.CENTER);
        ((HBox) defile.getContent()).setPadding(new Insets(20));
        defile.setFitToWidth(true);

        Stage fenetre = new Stage();
        Button imprimer = new Button("Imprimer…");
        imprimer.getStyleClass().add("principal");
        imprimer.setOnAction(e -> imprimer(page, fenetre));
        Button fermer = new Button("Fermer");
        fermer.setOnAction(e -> fenetre.close());
        Label astuce = new Label("Pour un PDF : choisissez l'imprimante « Microsoft Print to PDF ».");
        HBox barre = new HBox(10, imprimer, fermer, astuce);
        barre.setAlignment(Pos.CENTER_LEFT);
        barre.setPadding(new Insets(10));

        BorderPane racine = new BorderPane(defile, barre, null, null, null);
        Scene scene = new Scene(racine, 720, 820);
        scene.getStylesheets().add(ApercuImpression.class.getResource("/style.css").toExternalForm());
        fenetre.setTitle("Aperçu — " + doc.titre() + " " + doc.numero());
        fenetre.setScene(scene);
        fenetre.show();
    }

    /** Envoie la page à l'imprimante choisie, réduite si besoin à la largeur imprimable. */
    private static void imprimer(VBox page, Stage proprietaire) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            Ui.alerte("Aucune imprimante n'est installée sur cet ordinateur.");
            return;
        }
        if (!job.showPrintDialog(proprietaire)) {
            return;                                           // l'utilisateur a annulé
        }
        PageLayout mise = job.getJobSettings().getPageLayout();
        double echelle = Math.min(1.0, mise.getPrintableWidth() / page.getBoundsInParent().getWidth());
        Scale reduction = new Scale(echelle, echelle);
        page.getTransforms().add(reduction);
        boolean ok = job.printPage(page);
        page.getTransforms().remove(reduction);
        if (ok) {
            job.endJob();
        } else {
            Ui.alerte("L'impression a échoué.");
        }
    }

    /** La page blanche du document, avec des styles écrits ici pour être identiques à l'impression. */
    private static VBox dessiner(DocumentImprimable doc) {
        // ---- en-tête : plateforme à gauche, titre + numéro + date à droite ----
        VBox plateforme = new VBox(2, texte("PLACE DE MARCHÉ ISEP", 18, true, "#1F6FB2"),
                texte("ISEP Amadou Trawaré — Diamniadio, Sénégal", 10, false, "#566573"),
                texte("contact@marche.sn", 10, false, "#566573"));
        VBox titre = new VBox(2, texte(doc.titre(), 16, true, "#1C2833"),
                texte("N° " + doc.numero(), 11, true, "#1C2833"),
                texte("Date : " + Format.date(doc.date()), 11, false, "#1C2833"));
        titre.setAlignment(Pos.TOP_RIGHT);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox entete = new HBox(plateforme, espace, titre);
        entete.setPadding(new Insets(0, 0, 10, 0));
        entete.setStyle("-fx-border-color: #1F6FB2; -fx-border-width: 0 0 2 0;");

        // ---- deux blocs : destinataire / informations ----
        HBox blocs = new HBox(16, bloc("Destinataire", doc.destinataire()), bloc("Informations", doc.informations()));

        VBox page = new VBox(16, entete, blocs);
        if (!doc.colonnes().isEmpty()) {
            page.getChildren().add(tableau(doc.colonnes(), doc.lignes()));
        }
        if (!doc.totaux().isEmpty()) {
            VBox totaux = new VBox(4);
            totaux.setAlignment(Pos.CENTER_RIGHT);
            for (int i = 0; i < doc.totaux().size(); i++) {
                String[] t = doc.totaux().get(i);
                boolean dernier = i == doc.totaux().size() - 1;
                HBox l = new HBox(20, texte(t[0], 12, dernier, "#1C2833"), texte(t[1], 12, true, "#1C2833"));
                l.setAlignment(Pos.CENTER_RIGHT);
                if (dernier) {
                    l.setStyle("-fx-background-color: #DCEBF7; -fx-padding: 6;");
                }
                totaux.getChildren().add(l);
            }
            page.getChildren().add(totaux);
        }
        Region bas = new Region();
        VBox.setVgrow(bas, Priority.ALWAYS);
        Label pied = texte("Document généré par la Place de marché ISEP — merci de votre confiance.", 9, false, "#7F8C8D");
        page.getChildren().addAll(bas, pied);

        page.setPadding(new Insets(36));
        page.setPrefWidth(LARGEUR_PAGE);
        page.setMinHeight(LARGEUR_PAGE * 1.414);              // proportions A4
        page.setStyle("-fx-background-color: white;");
        return page;
    }

    private static VBox bloc(String titre, List<String> lignes) {
        VBox b = new VBox(2);
        b.getChildren().add(texte(titre.toUpperCase(), 9, true, "#1F6FB2"));
        for (String l : lignes) {
            b.getChildren().add(texte(l, 11, false, "#1C2833"));
        }
        b.setPadding(new Insets(8));
        b.setStyle("-fx-border-color: #D5D8DC; -fx-border-radius: 4;");
        b.setPrefWidth(250);
        return b;
    }

    private static GridPane tableau(List<String> colonnes, List<List<String>> lignes) {
        GridPane g = new GridPane();
        for (int c = 0; c < colonnes.size(); c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setHgrow(c == 0 ? Priority.ALWAYS : Priority.SOMETIMES);
            g.getColumnConstraints().add(cc);
            Label h = texte(colonnes.get(c), 10, true, "white");
            h.setMaxWidth(Double.MAX_VALUE);
            h.setStyle(h.getStyle() + "-fx-background-color: #1F6FB2; -fx-padding: 5;");
            g.add(h, c, 0);
        }
        for (int r = 0; r < lignes.size(); r++) {
            for (int c = 0; c < lignes.get(r).size(); c++) {
                Label l = texte(lignes.get(r).get(c), 10, false, "#1C2833");
                l.setMaxWidth(Double.MAX_VALUE);
                l.setStyle(l.getStyle() + "-fx-padding: 5; -fx-background-color: " + (r % 2 == 0 ? "white" : "#F4F6F7") + ";");
                g.add(l, c, r + 1);
            }
        }
        if (lignes.isEmpty()) {
            g.add(texte("Aucune ligne sur cette période.", 10, false, "#7F8C8D"), 0, 1, colonnes.size(), 1);
        }
        return g;
    }

    private static Label texte(String t, int taille, boolean gras, String couleur) {
        Label l = new Label(t);
        l.setWrapText(true);
        l.setStyle("-fx-font-size: " + taille + "px; -fx-text-fill: " + couleur + ";"
                + (gras ? "-fx-font-weight: bold;" : ""));
        return l;
    }
}
