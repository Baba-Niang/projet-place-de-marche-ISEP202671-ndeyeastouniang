package sn.isep.marche.ui.vues;

import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Photos;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-16 et EF-17 : le panier du client, puis la commande et le paiement. */
public class VueClientPanier extends HBox {

    private final Fenetre fenetre;
    private final VBox lignes = new VBox(12);
    private final Label total = new Label();
    private final ComboBox<Adresse> adresses = new ComboBox<>();
    private final Label erreur = Ui.erreur();
    private final Button commander = Ui.boutonPrincipal("Commander", this::commander);
    private Map<Long, String> noms = Map.of();
    private Map<Long, String> boutiques = Map.of();

    public VueClientPanier(Fenetre fenetre) {
        super(24);
        this.fenetre = fenetre;
        setPadding(new Insets(20, 28, 20, 28));

        ScrollPane defile = new ScrollPane(lignes);
        defile.setFitToWidth(true);
        defile.getStyleClass().add("page-defilante");
        VBox.setVgrow(defile, Priority.ALWAYS);
        VBox gauche = new VBox(14, Ui.titre("Mon panier"), defile);
        HBox.setHgrow(gauche, Priority.ALWAYS);

        Ui.afficherAvec(adresses, a -> a.getRue() + ", " + a.getVille());
        adresses.setMaxWidth(Double.MAX_VALUE);
        total.getStyleClass().add("total");
        commander.getStyleClass().add("grand-bouton");
        commander.setMaxWidth(Double.MAX_VALUE);
        Label aide = new Label("Vous aurez 15 minutes pour payer.");
        aide.getStyleClass().add("discret");
        VBox resume = new VBox(10, new Label("Total à payer"), total, new Label("Livrer à"), adresses,
                erreur, commander, aide);
        resume.getStyleClass().add("bloc");
        resume.setMinWidth(320);
        resume.setMaxWidth(320);
        resume.setMaxHeight(USE_PREF_SIZE);
        HBox.setMargin(resume, new Insets(46, 0, 0, 0));

        getChildren().addAll(gauche, resume);
        charger();
        Ui.tache(() -> Services.ADRESSES.lister(Session.getUtilisateur()), liste -> {
            adresses.setItems(FXCollections.observableArrayList(liste));
            liste.stream().filter(Adresse::isParDefaut).findFirst().ifPresent(adresses::setValue);
        });
    }

    private void charger() {
        Ui.tache(() -> {
            List<LignePanier> contenu = Services.PANIER.contenu(Session.getUtilisateur());
            noms = Services.CATALOGUE.nomsProduits(contenu.stream().map(LignePanier::getOffreId).toList());
            boutiques = Services.CATALOGUE.nomsBoutiques();
            return contenu;
        }, contenu -> {
            lignes.getChildren().clear();
            contenu.forEach(l -> lignes.getChildren().add(ligne(l)));
            if (contenu.isEmpty()) {
                lignes.getChildren().addAll(new Label("Votre panier est vide."),
                        Ui.boutonPrincipal("Voir les produits", () -> fenetre.ouvrirEntree(0)));
            }
            commander.setDisable(contenu.isEmpty());
            total.setText(Format.fcfa(Services.PANIER.total(contenu)));
            fenetre.actualiserPanier();
        });
    }

    /** Une ligne : photo, nom, boutons − et +, sous-total, « Retirer ». */
    private HBox ligne(LignePanier l) {
        Label nom = new Label(noms.getOrDefault(l.getOffreId(), "?"));
        nom.getStyleClass().add("carte-nom");
        Label detail = new Label(boutiques.getOrDefault(l.getOffre().getBoutiqueId(), "") + "  ·  "
                + Format.fcfa(l.getOffre().getPrix()) + " l'unité");
        detail.getStyleClass().add("discret");
        Label quantite = new Label(String.valueOf(l.getQuantite()));
        quantite.getStyleClass().add("quantite");
        Button moins = Ui.bouton("−", () -> changer(l, l.getQuantite() - 1));
        Button plus = Ui.bouton("+", () -> changer(l, l.getQuantite() + 1));
        moins.getStyleClass().add("rond");
        plus.getStyleClass().add("rond");
        Label prix = new Label(Format.fcfa(l.calculerSousTotal()));
        prix.getStyleClass().add("carte-prix");
        prix.setMinWidth(130);
        prix.setAlignment(Pos.CENTER_RIGHT);
        HBox h = new HBox(14, Photos.carree(l.getOffre().getProduitId(), 76), new VBox(4, nom, detail), Ui.espace(),
                Ui.ligne(moins, quantite, plus), prix, Ui.bouton("Retirer", () -> changer(l, 0)));
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("bloc");
        return h;
    }

    /** 0 retire la ligne du panier. */
    private void changer(LignePanier l, int quantite) {
        Ui.tache(() -> {
            Services.PANIER.modifier(Session.getUtilisateur(), l.getOffreId(), quantite);
            return null;
        }, r -> charger(), erreur);
    }

    /** Valide le panier (une commande, une sous-commande par vendeur) puis propose de payer. */
    private void commander() {
        if (adresses.getValue() == null) {
            erreur.setText("Ajoutez une adresse de livraison dans « Mon compte ».");
            return;
        }
        Ui.tache(() -> Services.COMMANDES.passerCommande(Session.getUtilisateur(), adresses.getValue().getId()),
                this::proposerPaiement, erreur);
    }

    private void proposerPaiement(Commande c) {
        fenetre.actualiserPanier();                  // le panier est maintenant vide
        javafx.scene.control.Alert a = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION,
                "Commande " + c.getNumero() + " créée : " + Format.fcfa(c.getMontantTotal())
                + ".\nVous avez 15 minutes pour payer. Payer maintenant ?", ButtonType.YES, ButtonType.NO);
        a.setHeaderText("Commande enregistrée");
        if (a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            payer(c.getId(), fenetre);
        } else {
            fenetre.ouvrirEntree(2);                 // « Mes commandes »
        }
    }

    /** Paiement par la passerelle simulée ; utilisé aussi depuis « Mes commandes ». */
    static void payer(Long commandeId, Fenetre fenetre) {
        Ui.tache(() -> Services.PAIEMENTS.payer(Session.getUtilisateur(), commandeId), (Paiement p) -> {
            if (p.getStatut() == StatutPaiement.REUSSI) {
                Ui.info("Paiement accepté.\nRéférence : " + p.getReferenceTransaction());
            } else {
                Ui.alerte("Paiement " + Ui.libelle(p.getStatut()).toLowerCase() + ". Vous pouvez réessayer depuis « Mes commandes ».");
            }
            fenetre.ouvrirEntree(2);
        });
    }
}
