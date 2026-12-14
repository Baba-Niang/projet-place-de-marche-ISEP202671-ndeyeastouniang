package sn.isep.marche.ui.vues;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-16 et EF-17 : le panier du client, puis la commande et le paiement. */
public class VueClientPanier extends VBox {

    private final Fenetre fenetre;
    private final TableView<LignePanier> table = Ui.tableau();
    private final Label total = Ui.sousTitre("");
    private final ComboBox<Adresse> adresses = new ComboBox<>();
    private final Spinner<Integer> quantite = new Spinner<>(0, 99, 1);
    private final Label erreur = Ui.erreur();
    private Map<Long, String> noms = Map.of();

    public VueClientPanier(Fenetre fenetre) {
        this.fenetre = fenetre;
        table.getColumns().add(Ui.colonne("Produit", l -> noms.getOrDefault(l.getOffreId(), "?")));
        table.getColumns().add(Ui.colonne("État", l -> l.getOffre().getEtat()));
        table.getColumns().add(Ui.colonneMontant("Prix unitaire", l -> l.getOffre().getPrix()));
        table.getColumns().add(Ui.colonne("Quantité", LignePanier::getQuantite));
        table.getColumns().add(Ui.colonneMontant("Sous-total",
                l -> l.getOffre().getPrix().multiply(BigDecimal.valueOf(l.getQuantite()))));
        table.getColumns().add(Ui.colonne("Encore disponible", l -> l.getOffre().calculerStockDisponible()));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, l) -> {
            if (l != null) {
                quantite.getValueFactory().setValue(l.getQuantite());
            }
        });

        adresses.setPrefWidth(380);
        adresses.setCellFactory(c -> celluleAdresse());
        adresses.setButtonCell(celluleAdresse());
        quantite.setPrefWidth(70);

        VBox page = Ui.page("Mon panier", table,
                Ui.ligne(new Label("Nouvelle quantité"), quantite,
                        Ui.bouton("Modifier", this::modifier),
                        Ui.bouton("Retirer", this::retirer), Ui.espace(), total),
                Ui.sousTitre("Livraison"),
                Ui.ligne(new Label("Adresse"), adresses, Ui.boutonPrincipal("Valider la commande", this::commander)),
                erreur);
        getChildren().add(page);
        VBox.setVgrow(page, javafx.scene.layout.Priority.ALWAYS);
        charger();
    }

    private ListCell<Adresse> celluleAdresse() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Adresse a, boolean vide) {
                super.updateItem(a, vide);
                setText(vide || a == null ? null
                        : a.getRue() + ", " + a.getVille() + (a.isParDefaut() ? "  (par défaut)" : ""));
            }
        };
    }

    private void charger() {
        Ui.tache(() -> {
            List<LignePanier> lignes = Services.PANIER.contenu(Session.getUtilisateur());
            noms = Services.CATALOGUE.nomsProduits(lignes.stream().map(LignePanier::getOffreId).toList());
            return lignes;
        }, lignes -> {
            table.setItems(FXCollections.observableArrayList(lignes));
            total.setText("Total : " + Format.fcfa(Services.PANIER.total(lignes)));
        });
        Ui.tache(() -> Services.ADRESSES.lister(Session.getUtilisateur()), liste -> {
            adresses.setItems(FXCollections.observableArrayList(liste));
            liste.stream().filter(Adresse::isParDefaut).findFirst().ifPresent(adresses::setValue);
        });
    }

    private LignePanier choisie() {
        LignePanier l = table.getSelectionModel().getSelectedItem();
        if (l == null) {
            erreur.setText("Choisissez une ligne du panier.");
        }
        return l;
    }

    private void modifier() {
        LignePanier l = choisie();
        if (l != null) {
            Ui.tache(() -> {
                Services.PANIER.modifier(Session.getUtilisateur(), l.getOffreId(), quantite.getValue());
                return null;
            }, r -> charger(), erreur);
        }
    }

    private void retirer() {
        LignePanier l = choisie();
        if (l != null) {
            Ui.tache(() -> {
                Services.PANIER.retirer(Session.getUtilisateur(), l.getOffreId());
                return null;
            }, r -> charger(), erreur);
        }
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
                Ui.info("Paiement accepté ✔\nRéférence : " + p.getReferenceTransaction());
            } else {
                Ui.alerte("Paiement " + p.getStatut() + ". Vous pouvez réessayer depuis « Mes commandes ».");
            }
            fenetre.ouvrirEntree(2);
        });
    }
}
