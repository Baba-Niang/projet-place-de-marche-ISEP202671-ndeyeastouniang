package sn.isep.marche.ui.vues;

import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-03 : valider, suspendre (avec confirmation), réactiver les boutiques. */
public class VueAdminBoutiques extends VBox {

    private final ComboBox<StatutBoutique> filtre = new ComboBox<>(FXCollections.observableArrayList(StatutBoutique.values()));
    private final TableView<Boutique> table = Ui.tableau();
    private final Label erreur = Ui.erreur();

    /** Depuis le menu : toutes les boutiques, filtrées par statut. */
    public VueAdminBoutiques(Fenetre fenetre) {
        this(fenetre, StatutBoutique.EN_ATTENTE, true);
    }

    /** Dans le tableau de bord : seulement un statut, sans titre. */
    public VueAdminBoutiques(Fenetre fenetre, StatutBoutique statut) {
        this(fenetre, statut, false);
    }

    private VueAdminBoutiques(Fenetre fenetre, StatutBoutique statut, boolean pageComplete) {
        Ui.afficherAvec(filtre, Ui::libelle);
        filtre.setValue(statut);
        filtre.setOnAction(e -> charger());
        table.getColumns().add(Ui.colonne("Boutique", Boutique::getNom));
        table.getColumns().add(Ui.colonne("Description", Boutique::getDescription));
        table.getColumns().add(Ui.colonne("Reversement", b -> b.getTypeReversement() + " " + b.getCoordonneesReversement()));
        table.getColumns().add(Ui.colonne("Commission propre", b -> Format.pourcent(b.getTauxCommission())));
        table.getColumns().add(Ui.colonne("Statut", Boutique::getStatut));

        var valider = Ui.boutonPrincipal("Valider", () -> action("valider"));
        var suspendre = Ui.bouton("Suspendre", () -> action("suspendre"));
        suspendre.getStyleClass().add("danger");
        var reactiver = Ui.bouton("Réactiver", () -> action("reactiver"));
        var actions = Ui.ligne(valider, suspendre, reactiver);
        if (pageComplete) {
            VBox page = Ui.page("Boutiques", Ui.ligne(new Label("Statut :"), filtre), table, actions, erreur);
            VBox.setVgrow(page, Priority.ALWAYS);
            getChildren().add(page);
        } else {
            getChildren().addAll(table, actions, erreur);
        }
        VBox.setVgrow(this, Priority.ALWAYS);
        charger();
    }

    private void charger() {
        Ui.tache(() -> Services.BOUTIQUES.listerParStatut(Session.getUtilisateur(), filtre.getValue()),
                l -> table.setItems(FXCollections.observableArrayList(l)), erreur);
    }

    private void action(String quoi) {
        Boutique b = table.getSelectionModel().getSelectedItem();
        if (b == null) {
            erreur.setText("Choisissez une boutique dans le tableau.");
            return;
        }
        if (quoi.equals("suspendre") && !Ui.confirmer("Suspendre « " + b.getNom()
                + " » ? Toutes ses offres seront retirées du catalogue.")) {
            return;
        }
        Ui.tache(() -> {
            switch (quoi) {
                case "valider" -> Services.BOUTIQUES.valider(Session.getUtilisateur(), b.getId());
                case "suspendre" -> Services.BOUTIQUES.suspendre(Session.getUtilisateur(), b.getId());
                default -> Services.BOUTIQUES.reactiver(Session.getUtilisateur(), b.getId());
            }
            return null;
        }, r -> charger(), erreur);
    }
}
