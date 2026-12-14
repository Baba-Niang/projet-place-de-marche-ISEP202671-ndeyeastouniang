package sn.isep.marche.ui.vues;

import java.time.LocalDate;
import javafx.collections.FXCollections;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.dao.LigneReleve;
import sn.isep.marche.ui.ApercuImpression;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-23 : relevé par période (brut, commissions, net à reverser) + impression. */
public class VueVendeurReleve extends VBox {

    private final DatePicker debut = Ui.choixDate(LocalDate.now().withDayOfMonth(1));
    private final DatePicker fin = Ui.choixDate(LocalDate.now());
    private final FlowPane tuiles = new FlowPane(14, 14);
    private final TableView<LigneReleve> table = Ui.tableau();
    private final Label erreur = Ui.erreur();

    public VueVendeurReleve(Fenetre fenetre) {
        table.getColumns().add(Ui.colonne("Commande", LigneReleve::numeroCommande));
        table.getColumns().add(Ui.colonne("Date", l -> Format.date(l.date())));
        table.getColumns().add(Ui.colonne("Article", LigneReleve::produit));
        table.getColumns().add(Ui.colonne("Qté", LigneReleve::quantite));
        table.getColumns().add(Ui.colonneMontant("Brut", LigneReleve::sousTotal));
        table.getColumns().add(Ui.colonneMontant("Commission", LigneReleve::commission));
        table.getColumns().add(Ui.colonneMontant("Net", LigneReleve::net));
        VBox page = Ui.page("Relevé vendeur",
                Ui.ligne(new Label("Du"), debut, new Label("au"), fin,
                        Ui.boutonPrincipal("Calculer", this::calculer),
                        Ui.bouton("Imprimer le relevé", () -> Ui.tache(() -> Services.DOCUMENTS.releve(
                                Session.getUtilisateur(), debut.getValue(), fin.getValue()), ApercuImpression::ouvrir, erreur))),
                erreur, tuiles, table);
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        calculer();
    }

    private void calculer() {
        Ui.tache(() -> Services.RELEVES.monReleve(Session.getUtilisateur(), debut.getValue(), fin.getValue()),
                r -> tuiles.getChildren().setAll(
                        Ui.tuile(Format.fcfa(r.chiffreAffairesBrut()), "chiffre d'affaires brut", "bleu"),
                        Ui.tuile(Format.fcfa(r.commissions()), "commissions de la plateforme", "orange"),
                        Ui.tuile(Format.fcfa(r.netAReverser()), "net à reverser", "vert")), erreur);
        Ui.tache(() -> Services.RELEVES.lignesDeMonReleve(Session.getUtilisateur(), debut.getValue(), fin.getValue()),
                l -> table.setItems(FXCollections.observableArrayList(l)));
    }
}
