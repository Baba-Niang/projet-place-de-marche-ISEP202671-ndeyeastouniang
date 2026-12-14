package sn.isep.marche.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.ui.vues.VueAdminBoutiques;
import sn.isep.marche.ui.vues.VueAdminCategories;
import sn.isep.marche.ui.vues.VueAdminTableauBord;
import sn.isep.marche.ui.vues.VueCatalogue;
import sn.isep.marche.ui.vues.VueClientCommandes;
import sn.isep.marche.ui.vues.VueClientCompte;
import sn.isep.marche.ui.vues.VueClientPanier;
import sn.isep.marche.ui.vues.VueConnexion;
import sn.isep.marche.ui.vues.VueVendeurOffres;
import sn.isep.marche.ui.vues.VueVendeurReleve;
import sn.isep.marche.ui.vues.VueVendeurSousCommandes;
import sn.isep.marche.ui.vues.VueVendeurTableauBord;
import sn.isep.marche.util.Session;

/**
 * La fenêtre principale : bandeau en haut, menu à gauche (toujours au même endroit),
 * la vue choisie au centre. Le menu dépend du rôle (EF-29).
 */
public class Fenetre {

    private final BorderPane racine = new BorderPane();
    private final List<Button> boutonsMenu = new ArrayList<>();

    public Fenetre() {
        afficherConnexion();
    }

    public BorderPane getRacine() {
        return racine;
    }

    /** Écran de connexion, sans menu. */
    public void afficherConnexion() {
        Session.fermer();
        racine.setTop(null);
        racine.setLeft(null);
        racine.setCenter(new VueConnexion(this));
    }

    /** Après connexion (ou visite sans compte) : bandeau + menu selon le rôle. */
    public void ouvrirEspace() {
        Utilisateur u = Session.getUtilisateur();
        racine.setTop(bandeau(u));
        VBox menu = new VBox(4);
        menu.getStyleClass().add("menu");
        menu.setPadding(new Insets(16, 10, 16, 10));
        menu.setPrefWidth(210);
        boutonsMenu.clear();

        String role = (u == null) ? "VISITEUR" : u.getRole();
        switch (role) {
            case "CLIENT" -> {
                entree(menu, "Catalogue", () -> new VueCatalogue(this));
                entree(menu, "Mon panier", () -> new VueClientPanier(this));
                entree(menu, "Mes commandes", () -> new VueClientCommandes(this));
                entree(menu, "Mon compte", () -> new VueClientCompte(this));
            }
            case "VENDEUR" -> {
                entree(menu, "Tableau de bord", () -> new VueVendeurTableauBord(this));
                entree(menu, "Mes offres", () -> new VueVendeurOffres(this));
                entree(menu, "Commandes à traiter", () -> new VueVendeurSousCommandes(this));
                entree(menu, "Relevé", () -> new VueVendeurReleve(this));
                entree(menu, "Catalogue", () -> new VueCatalogue(this));
            }
            case "ADMIN" -> {
                entree(menu, "Tableau de bord", () -> new VueAdminTableauBord(this));
                entree(menu, "Boutiques", () -> new VueAdminBoutiques(this));
                entree(menu, "Catégories", () -> new VueAdminCategories(this));
                entree(menu, "Catalogue", () -> new VueCatalogue(this));
            }
            default -> entree(menu, "Catalogue", () -> new VueCatalogue(this));
        }
        racine.setLeft(menu);
        boutonsMenu.get(0).fire();                 // première entrée ouverte par défaut
    }

    /** Ajoute une entrée de menu ; la vue est créée à chaque clic (données fraîches). */
    private void entree(VBox menu, String texte, Supplier<Node> vue) {
        Button b = new Button(texte);
        b.getStyleClass().add("entree-menu");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setOnAction(e -> {
            boutonsMenu.forEach(x -> x.getStyleClass().remove("actif"));
            b.getStyleClass().add("actif");
            racine.setCenter(vue.get());
        });
        boutonsMenu.add(b);
        menu.getChildren().add(b);
    }

    /** Ouvre directement une entrée du menu par son numéro (ex. après une commande). */
    public void ouvrirEntree(int numero) {
        if (numero < boutonsMenu.size()) {
            boutonsMenu.get(numero).fire();
        }
    }

    private HBox bandeau(Utilisateur u) {
        Label logo = new Label("Place de marché ISEP");
        logo.getStyleClass().add("logo");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label qui = new Label(u == null ? "Visiteur" : u.getNomComplet() + "  ·  " + libelleRole(u.getRole()));
        qui.getStyleClass().add("utilisateur");
        Button sortir = new Button(u == null ? "Se connecter" : "Déconnexion");
        sortir.getStyleClass().add("bouton-bandeau");
        sortir.setOnAction(e -> afficherConnexion());
        HBox h = new HBox(16, logo, espace, qui, sortir);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(10, 20, 10, 20));
        h.getStyleClass().add("bandeau");
        return h;
    }

    private static String libelleRole(String role) {
        return switch (role) {
            case "ADMIN" -> "Administrateur";
            case "VENDEUR" -> "Vendeur";
            default -> "Client";
        };
    }
}
