package sn.isep.marche.ui.vues;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.ui.ApercuImpression;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Session;

/** EF-18 (vendeur), EF-25, EF-26, RG-13 : traiter ses sous-commandes, imprimer bon et étiquette. */
public class VueVendeurSousCommandes extends VBox {

    private final TableView<SousCommande> table = Ui.tableau();
    private final TableView<LigneCommande> lignes = Ui.tableau();
    private final Label erreur = Ui.erreur();
    private Map<Long, String> noms = Map.of();

    public VueVendeurSousCommandes(Fenetre fenetre) {
        table.getColumns().add(Ui.colonne("Colis n°", SousCommande::getId));
        table.getColumns().add(Ui.colonne("Commande n°", SousCommande::getCommandeId));
        table.getColumns().add(Ui.colonne("Statut", SousCommande::getStatut));
        table.getColumns().add(Ui.colonne("Articles", sc -> sc.getLignesCommande().size()));
        table.getColumns().add(Ui.colonneMontant("Montant", SousCommande::getMontantTotal));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, sc) ->
                lignes.setItems(sc == null ? null : FXCollections.observableArrayList(sc.getLignesCommande())));

        lignes.getColumns().add(Ui.colonne("Article", l -> noms.getOrDefault(l.getOffreId(), "?")));
        lignes.getColumns().add(Ui.colonne("Qté", LigneCommande::getQuantite));
        lignes.getColumns().add(Ui.colonneMontant("Prix unitaire", LigneCommande::getPrixUnitaire));
        lignes.getColumns().add(Ui.colonneMontant("Commission", LigneCommande::getMontantCommission));
        lignes.getColumns().add(Ui.colonneMontant("Net pour vous", LigneCommande::getMontantNet));
        lignes.setPrefHeight(170);
        VBox.setVgrow(lignes, Priority.NEVER);

        // Un seul bouton est actif : celui de la prochaine étape du colis choisi.
        Button preparer = Ui.boutonPrincipal("1. Commencer la préparation", () -> action(sc -> Services.LIVRAISON.commencerPreparation(Session.getUtilisateur(), sc.getId())));
        Button expedier = Ui.boutonPrincipal("2. Expédier", this::expedier);
        Button livrer = Ui.boutonPrincipal("3. Simuler la livraison", () -> action(sc -> Services.LIVRAISON.simulerSuiteDuTrajet(Session.getUtilisateur(), sc.getId())));
        activer(preparer, StatutSousCommande.PAYEE);
        activer(expedier, StatutSousCommande.EN_PREPARATION);
        activer(livrer, StatutSousCommande.EXPEDIEE);
        var actions = Ui.ligne(preparer, expedier, livrer, Ui.espace(),
                Ui.bouton("Bon de préparation", () -> imprimer(true)),
                Ui.bouton("Étiquette", () -> imprimer(false)));
        VBox page = Ui.page("Commandes à traiter", table, actions, erreur, Ui.sousTitre("Articles du colis"), lignes);
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        charger();
    }

    private void activer(Button b, StatutSousCommande statut) {
        b.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            SousCommande sc = table.getSelectionModel().getSelectedItem();
            return sc == null || sc.getStatut() != statut;
        }, table.getSelectionModel().selectedItemProperty()));
    }

    private void charger() {
        SousCommande avant = table.getSelectionModel().getSelectedItem();
        Ui.tache(() -> {
            List<SousCommande> scs = Services.COMMANDES.sousCommandesDeMaBoutique(Session.getUtilisateur());
            List<Long> offres = new ArrayList<>();
            scs.forEach(sc -> sc.getLignesCommande().forEach(l -> offres.add(l.getOffreId())));
            noms = Services.CATALOGUE.nomsProduits(offres);
            return scs;
        }, l -> {
            table.setItems(FXCollections.observableArrayList(l));
            table.refresh();                 // sinon l'ancien statut reste affiché
            // on garde le même colis choisi (le premier à l'ouverture)
            SousCommande suivant = l.stream().filter(x -> avant != null && x.getId().equals(avant.getId()))
                    .findFirst().orElse(l.isEmpty() ? null : l.get(0));
            table.getSelectionModel().select(suivant);
        }, erreur);
    }

    private SousCommande choisie() {
        SousCommande sc = table.getSelectionModel().getSelectedItem();
        erreur.setText(sc == null ? "Choisissez un colis dans le tableau." : "");
        return sc;
    }

    private interface Action {
        void faire(SousCommande sc);
    }

    private void action(Action a) {
        SousCommande sc = choisie();
        if (sc != null) {
            Ui.tache(() -> {
                a.faire(sc);
                return null;
            }, r -> charger(), erreur);
        }
    }

    /** EF-25 : transporteur + numéro de suivi. */
    private void expedier() {
        SousCommande sc = choisie();
        if (sc == null) {
            return;
        }
        TextField transporteur = Ui.champ("ex. DHL, La Poste");
        TextField numero = Ui.champ("ex. DHL-000123");
        numero.setText("SN-" + sc.getId() + "-" + (System.currentTimeMillis() % 100000));
        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "Transporteur", transporteur, null);
        Ui.ajouter(g, "Numéro de suivi", numero, null);
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Expédier le colis n° " + sc.getId());
        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b ->
                Ui.tache(() -> Services.LIVRAISON.expedier(Session.getUtilisateur(), sc.getId(),
                        transporteur.getText(), numero.getText()), e -> charger(), erreur));
    }

    private void imprimer(boolean bon) {
        SousCommande sc = choisie();
        if (sc != null) {
            Ui.tache(() -> bon ? Services.DOCUMENTS.bonPreparation(Session.getUtilisateur(), sc.getId())
                    : Services.DOCUMENTS.etiquette(Session.getUtilisateur(), sc.getId()), ApercuImpression::ouvrir, erreur);
        }
    }
}
