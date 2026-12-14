package sn.isep.marche.ui.vues;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.ui.ApercuImpression;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-18, EF-19, EF-27, EF-28 : historique, détail, paiement, annulation, suivi, avis, facture. */
public class VueClientCommandes extends VBox {

    private final Fenetre fenetre;
    private final TableView<Commande> table = Ui.tableau();
    private final VBox detail = new VBox(8);
    private final Label erreur = Ui.erreur();

    public VueClientCommandes(Fenetre fenetre) {
        this.fenetre = fenetre;
        table.getColumns().add(Ui.colonne("Numéro", Commande::getNumero));
        table.getColumns().add(Ui.colonne("Date", c -> Format.dateHeure(c.getDateCreation())));
        table.getColumns().add(Ui.colonne("Statut", Commande::getStatut));
        table.getColumns().add(Ui.colonneMontant("Montant", Commande::getMontantTotal));
        table.setPrefHeight(220);
        VBox.setVgrow(table, Priority.NEVER);
        table.getSelectionModel().selectedItemProperty().addListener((o, a, c) -> {
            if (c != null) {
                chargerDetail(c.getId());
            }
        });
        ScrollPane defile = new ScrollPane(detail);
        defile.setFitToWidth(true);
        VBox.setVgrow(defile, Priority.ALWAYS);
        VBox page = Ui.page("Mes commandes", table, erreur, defile);
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        Ui.tache(() -> Services.COMMANDES.mesCommandes(Session.getUtilisateur()),
                liste -> table.setItems(FXCollections.observableArrayList(liste)));
    }

    private void recharger() {
        fenetre.ouvrirEntree(2);
    }

    private void chargerDetail(Long commandeId) {
        Ui.tache(() -> {
            Commande c = Services.COMMANDES.detail(Session.getUtilisateur(), commandeId);
            List<Long> offres = new ArrayList<>();
            c.getSousCommandes().forEach(sc -> sc.getLignesCommande().forEach(l -> offres.add(l.getOffreId())));
            return new Object[] {c, Services.CATALOGUE.nomsProduits(offres), Services.CATALOGUE.nomsBoutiques()};
        }, r -> afficherDetail((Commande) r[0], cast(r[1]), cast(r[2])));
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, String> cast(Object o) {
        return (Map<Long, String>) o;
    }

    private void afficherDetail(Commande c, Map<Long, String> noms, Map<Long, String> boutiques) {
        detail.getChildren().clear();
        detail.getChildren().add(Ui.sousTitre("Commande " + c.getNumero() + " — " + c.getStatut()
                + " — " + Format.fcfa(c.getMontantTotal())));

        var actions = Ui.ligne(Ui.bouton("Imprimer la facture", () -> Ui.tache(
                () -> Services.DOCUMENTS.facture(Session.getUtilisateur(), c.getId()), ApercuImpression::ouvrir)));
        if (c.getStatut() == StatutCommande.EN_ATTENTE) {
            actions.getChildren().add(0, Ui.boutonPrincipal("Payer", () -> VueClientPanier.payer(c.getId(), fenetre)));
        }
        if (c.getStatut() == StatutCommande.EN_ATTENTE || c.getStatut() == StatutCommande.PAYEE) {
            var annuler = Ui.bouton("Annuler la commande", () -> {
                String texte = "Annuler la commande " + c.getNumero() + " ?"
                        + (c.getStatut() == StatutCommande.PAYEE ? "\nVous serez remboursé." : "");
                if (Ui.confirmer(texte)) {
                    Ui.tache(() -> {
                        Services.COMMANDES.annuler(Session.getUtilisateur(), c.getId());
                        return null;
                    }, r -> {
                        Ui.info("Commande annulée.");
                        recharger();
                    }, erreur);
                }
            });
            annuler.getStyleClass().add("danger");
            actions.getChildren().add(annuler);
        }
        detail.getChildren().add(actions);

        for (SousCommande sc : c.getSousCommandes()) {
            VBox bloc = new VBox(6);
            bloc.getStyleClass().add("panneau");
            Label t = new Label("Colis n° " + sc.getId() + " — " + boutiques.getOrDefault(sc.getBoutiqueId(), "?")
                    + " — " + sc.getStatut() + " — " + Format.fcfa(sc.getMontantTotal()));
            t.setStyle("-fx-font-weight: bold;");
            TableView<LigneCommande> lignes = Ui.tableau();
            lignes.setPrefHeight(40 + 28 * sc.getLignesCommande().size());
            lignes.getColumns().add(Ui.colonne("Article", l -> noms.getOrDefault(l.getOffreId(), "?")));
            lignes.getColumns().add(Ui.colonneMontant("Prix unitaire", LigneCommande::getPrixUnitaire));
            lignes.getColumns().add(Ui.colonne("Qté", LigneCommande::getQuantite));
            lignes.getColumns().add(Ui.colonneMontant("Sous-total", LigneCommande::getSousTotal));
            lignes.setItems(FXCollections.observableArrayList(sc.getLignesCommande()));

            var boutons = Ui.ligne(Ui.bouton("Suivre le colis", () -> suivi(sc.getId())));
            if (sc.getStatut() == StatutSousCommande.LIVREE) {
                boutons.getChildren().add(Ui.bouton("★ Donner un avis", () -> avis(sc, noms)));
            }
            bloc.getChildren().addAll(t, lignes, boutons);
            detail.getChildren().add(bloc);
        }
    }

    private void suivi(Long sousCommandeId) {
        Ui.tache(() -> Services.LIVRAISON.suivi(Session.getUtilisateur(), sousCommandeId), evenements -> {
            if (evenements.isEmpty()) {
                Ui.info("Le colis n'a pas encore été expédié.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (EvenementSuivi e : evenements) {
                sb.append(Format.dateHeure(e.getDate())).append("  —  ").append(e.getType())
                  .append("  —  ").append(e.getLieu()).append("\n      ").append(e.getDescription()).append("\n");
            }
            Ui.info(sb.toString());
        });
    }

    /** EF-28 : choisir l'article, la note (1 à 5), puis le commentaire. */
    private void avis(SousCommande sc, Map<Long, String> noms) {
        List<String> articles = new ArrayList<>();
        sc.getLignesCommande().forEach(l -> articles.add(l.getId() + " - " + noms.getOrDefault(l.getOffreId(), "?")));
        ChoiceDialog<String> choix = new ChoiceDialog<>(articles.get(0), articles);
        choix.setHeaderText("Quel article voulez-vous noter ?");
        choix.showAndWait().ifPresent(article -> {
            ChoiceDialog<Integer> note = new ChoiceDialog<>(5, List.of(1, 2, 3, 4, 5));
            note.setHeaderText("Votre note (1 à 5)");
            note.showAndWait().ifPresent(n -> {
                TextInputDialog com = new TextInputDialog();
                com.setHeaderText("Votre commentaire");
                String commentaire = com.showAndWait().orElse("");
                Long ligneId = Long.valueOf(article.substring(0, article.indexOf(" - ")));
                Ui.tache(() -> Services.AVIS.laisserAvis(Session.getUtilisateur(), ligneId, n, commentaire),
                        a -> Ui.info("Merci pour votre avis !"), erreur);
            });
        });
    }
}
