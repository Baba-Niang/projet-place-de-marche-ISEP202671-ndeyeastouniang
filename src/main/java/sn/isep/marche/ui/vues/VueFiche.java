package sn.isep.marche.ui.vues;

import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.service.CatalogueService.FicheProduit;
import sn.isep.marche.ui.Photos;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;

/** La fiche d'un produit : grande photo, description, et le prix de chaque vendeur. */
public class VueFiche extends ScrollPane {

    /** « ajouter » vaut null si l'utilisateur ne peut pas acheter (visiteur, vendeur, admin). */
    public VueFiche(FicheProduit f, Runnable retour, Consumer<OffreVue> ajouter) {
        Label nom = new Label(f.produit().getNom());
        nom.getStyleClass().add("grand-titre");
        nom.setWrapText(true);
        Label marque = new Label(f.produit().getMarque() + "  ·  " + f.nomCategorie());
        marque.getStyleClass().add("discret");
        Label description = new Label(f.produit().getDescription());
        description.getStyleClass().add("texte");
        description.setWrapText(true);

        HBox details = new HBox(8);
        for (AttributProduit a : f.attributs()) {
            Label l = new Label(a.getNom() + " : " + a.getValeur());
            l.getStyleClass().add("etiquette");
            details.getChildren().add(l);
        }

        int n = f.offres().size();
        VBox vendeurs = new VBox(10, Ui.sousTitre(n > 1 ? n + " vendeurs proposent ce produit" : "Vendu par"));
        for (int i = 0; i < n; i++) {                       // les offres arrivent déjà triées par prix
            vendeurs.getChildren().add(ligneVendeur(f.offres().get(i), i == 0 && n > 1, ajouter));
        }

        VBox droite = new VBox(12, nom, marque, description, details, vendeurs);
        HBox.setHgrow(droite, Priority.ALWAYS);
        HBox contenu = new HBox(32, Photos.carree(f.produit().getId(), 400), droite);
        VBox page = new VBox(14, Ui.bouton("←  Retour aux produits", retour), contenu);
        page.setPadding(new Insets(20, 28, 28, 28));
        setContent(page);
        setFitToWidth(true);
        getStyleClass().add("page-defilante");
    }

    private HBox ligneVendeur(OffreVue v, boolean moinsCher, Consumer<OffreVue> ajouter) {
        Label boutique = new Label(v.nomBoutique());
        boutique.getStyleClass().add("carte-nom");
        VBox gauche = new VBox(2, boutique, VueCatalogue.stock(v.offre()));
        Label prix = new Label(Format.fcfa(v.offre().getPrix()));
        prix.getStyleClass().add("carte-prix");
        HBox h = new HBox(16, gauche, Ui.espace());
        if (moinsCher) {
            Label l = new Label("Le moins cher");
            l.getStyleClass().addAll("etiquette", "bonne-affaire");
            h.getChildren().add(l);
        }
        h.getChildren().add(prix);
        if (ajouter != null) {
            Button b = Ui.boutonPrincipal("Ajouter au panier", () -> ajouter.accept(v));
            b.setDisable(v.offre().calculerStockDisponible() <= 0);
            h.getChildren().add(b);
        }
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("bloc");
        return h;
    }
}
