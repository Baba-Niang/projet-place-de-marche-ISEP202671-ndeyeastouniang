package sn.isep.marche.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import sn.isep.marche.modele.LignePanier;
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
 * La fenêtre principale : une seule barre en haut (nom, menu, compte, quitter),
 * la vue choisie en dessous. Le menu dépend du rôle (EF-29).
 */
public class Fenetre {

    private final BorderPane racine = new BorderPane();
    private final List<Button> boutonsMenu = new ArrayList<>();
    private final HBox menu = new HBox(4);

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
        racine.setCenter(new VueConnexion(this));
    }

    /** Ferme l'application, après confirmation. */
    public static void quitter() {
        if (Ui.confirmer("Voulez-vous fermer l'application ?")) {
            Platform.exit();
        }
    }

    /** Après connexion (ou visite sans compte) : barre du haut selon le rôle. */
    public void ouvrirEspace() {
        Utilisateur u = Session.getUtilisateur();
        menu.getChildren().clear();
        menu.setAlignment(Pos.CENTER_LEFT);
        boutonsMenu.clear();

        String role = (u == null) ? "VISITEUR" : u.getRole();
        switch (role) {
            case "CLIENT" -> {
                entree("Produits", () -> new VueCatalogue(this));
                entree("Mon panier", () -> new VueClientPanier(this));
                entree("Mes commandes", () -> new VueClientCommandes(this));
                entree("Mon compte", () -> new VueClientCompte(this));
                actualiserPanier();
            }
            case "VENDEUR" -> {
                entree("Tableau de bord", () -> new VueVendeurTableauBord(this));
                entree("Mes offres", () -> new VueVendeurOffres(this));
                entree("Commandes à traiter", () -> new VueVendeurSousCommandes(this));
                entree("Relevé", () -> new VueVendeurReleve(this));
                entree("Produits", () -> new VueCatalogue(this));
            }
            case "ADMIN" -> {
                entree("Tableau de bord", () -> new VueAdminTableauBord(this));
                entree("Boutiques", () -> new VueAdminBoutiques(this));
                entree("Catégories", () -> new VueAdminCategories(this));
                entree("Produits", () -> new VueCatalogue(this));
            }
            default -> entree("Produits", () -> new VueCatalogue(this));
        }
        racine.setTop(bandeau(u));
        boutonsMenu.get(0).fire();                 // première entrée ouverte par défaut
    }

    /** Ajoute une entrée de menu ; la vue est créée à chaque clic (données fraîches). */
    private void entree(String texte, Supplier<Node> vue) {
        Button b = Ui.bouton(texte, () -> { });
        b.getStyleClass().add("entree-menu");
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

    /** Écrit le nombre d'articles dans le menu : « Mon panier (3) ». */
    public void actualiserPanier() {
        Ui.tache(() -> Services.PANIER.contenu(Session.getUtilisateur()).stream()
                .mapToInt(LignePanier::getQuantite).sum(),
                n -> boutonsMenu.get(1).setText(n == 0 ? "Mon panier" : "Mon panier (" + n + ")"));
    }

    private HBox bandeau(Utilisateur u) {
        Label logo = new Label("Place de marché");
        logo.getStyleClass().add("logo");
        logo.setMinWidth(Label.USE_PREF_SIZE);
        Label qui = new Label(u == null ? "Visiteur" : u.getNomComplet());
        qui.getStyleClass().add("utilisateur");
        Button sortir = Ui.bouton(u == null ? "Se connecter" : "Déconnexion", this::afficherConnexion);
        sortir.getStyleClass().add("bouton-bandeau");
        Button quitter = Ui.bouton("✕  Quitter", Fenetre::quitter);
        quitter.getStyleClass().add("bouton-bandeau");
        HBox h = new HBox(12, logo, menu, Ui.espace(), qui, sortir, quitter);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("bandeau");
        return h;
    }
}
