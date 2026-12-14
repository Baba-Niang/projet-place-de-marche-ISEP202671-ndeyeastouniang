package sn.isep.marche.ui.vues;

import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Session;

/** EF-04 (adresses) et EF-02 (demande d'ouverture de boutique). */
public class VueClientCompte extends VBox {

    private final TableView<Adresse> table = Ui.tableau();
    private final VBox zoneBoutique = new VBox(8);

    public VueClientCompte(Fenetre fenetre) {
        table.getColumns().add(Ui.colonne("Rue", Adresse::getRue));
        table.getColumns().add(Ui.colonne("Ville", Adresse::getVille));
        table.getColumns().add(Ui.colonne("Pays", Adresse::getPays));
        table.getColumns().add(Ui.colonne("Par défaut", a -> a.isParDefaut() ? "✔" : ""));
        table.setPrefHeight(170);
        VBox.setVgrow(table, javafx.scene.layout.Priority.NEVER);

        TextField rue = Ui.champ("Rue, quartier"), ville = Ui.champ("Ville"), pays = Ui.champ("Pays");
        pays.setText("Sénégal");
        CheckBox defaut = new CheckBox("Adresse par défaut");
        Label e1 = Ui.erreur(), e2 = Ui.erreur(), e3 = Ui.erreur(), err = Ui.erreur();
        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "Rue", rue, e1);
        Ui.ajouter(g, "Ville", ville, e2);
        Ui.ajouter(g, "Pays", pays, e3);
        g.add(defaut, 1, g.getRowCount());

        var ajouter = Ui.boutonPrincipal("Ajouter l'adresse", () -> {
            if (Ui.exigerTexte(rue, e1) & Ui.exigerTexte(ville, e2) & Ui.exigerTexte(pays, e3)) {
                Ui.tache(() -> Services.ADRESSES.ajouter(Session.getUtilisateur(), pays.getText(), ville.getText(),
                        rue.getText(), defaut.isSelected()), a -> {
                            rue.clear();
                            ville.clear();
                            charger();
                        }, err);
            }
        });
        var parDefaut = Ui.bouton("Mettre par défaut", () -> {
            Adresse a = table.getSelectionModel().getSelectedItem();
            if (a != null) {
                Ui.tache(() -> {
                    Services.ADRESSES.definirParDefaut(Session.getUtilisateur(), a.getId());
                    return null;
                }, r -> charger(), err);
            }
        });

        getChildren().add(Ui.page("Mon compte", Ui.sousTitre("Mes adresses de livraison"), table, parDefaut,
                g, ajouter, err, Ui.sousTitre("Vendre sur la plateforme"), zoneBoutique));
        charger();
    }

    private void charger() {
        Ui.tache(() -> Services.ADRESSES.lister(Session.getUtilisateur()),
                l -> table.setItems(FXCollections.observableArrayList(l)));
        Ui.tache(() -> Services.BOUTIQUES.maBoutique(Session.getUtilisateur()), b -> {
            zoneBoutique.getChildren().clear();
            if (b.isPresent()) {
                zoneBoutique.getChildren().add(new Label("Votre boutique « " + b.get().getNom() + " » : "
                        + b.get().getStatut() + ". Après validation par l'administrateur, reconnectez-vous "
                        + "pour accéder à l'espace vendeur."));
            } else {
                formulaireBoutique();
            }
        });
    }

    /** EF-02 : nom, description, coordonnées de reversement. */
    private void formulaireBoutique() {
        TextField nom = Ui.champ("Nom de la boutique"), desc = Ui.champ("Ce que vous vendez");
        TextField type = Ui.champ("Wave, Orange Money…"), coord = Ui.champ("Numéro de reversement");
        Label e1 = Ui.erreur(), e2 = Ui.erreur(), e3 = Ui.erreur(), err = Ui.erreur();
        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "Nom", nom, e1);
        Ui.ajouter(g, "Description", desc, null);
        Ui.ajouter(g, "Reversement", type, e2);
        Ui.ajouter(g, "Coordonnées", coord, e3);
        zoneBoutique.getChildren().addAll(new Label("Demandez l'ouverture de votre boutique :"), g,
                Ui.boutonPrincipal("Envoyer la demande", () -> {
                    if (Ui.exigerTexte(nom, e1) & Ui.exigerTexte(type, e2) & Ui.exigerTexte(coord, e3)) {
                        Ui.tache(() -> Services.BOUTIQUES.demanderOuverture(Session.getUtilisateur(), nom.getText(),
                                desc.getText(), type.getText(), coord.getText()), b -> charger(), err);
                    }
                }), err);
    }
}
