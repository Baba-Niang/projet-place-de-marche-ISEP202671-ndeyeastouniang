package sn.isep.marche.ui.vues;

import java.time.LocalDate;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.service.ReleveService.Releve;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-31 : sous-commandes à traiter, offres sous le seuil d'alerte, chiffre d'affaires du mois. */
public class VueVendeurTableauBord extends VBox {

    private final FlowPane tuiles = new FlowPane(14, 14);
    private final TableView<OffreVue> alertes = Ui.tableau();

    public VueVendeurTableauBord(Fenetre fenetre) {
        alertes.getColumns().add(Ui.colonne("Produit", OffreVue::nomProduit));
        alertes.getColumns().add(Ui.colonne("Disponible", v -> v.offre().calculerStockDisponible()));
        alertes.getColumns().add(Ui.colonne("Seuil d'alerte", v -> v.offre().getSeuilAlerte()));
        Label boutique = new Label();
        getChildren().add(Ui.page("Tableau de bord", boutique, tuiles,
                Ui.sousTitre("⚠ Offres sous le seuil d'alerte"), alertes));

        Ui.tache(() -> Services.BOUTIQUES.maBoutique(Session.getUtilisateur()), b -> boutique.setText(
                b.map(x -> "Boutique « " + x.getNom() + " » — " + x.getStatut()).orElse("Vous n'avez pas encore de boutique.")));
        Ui.tache(() -> {
            LocalDate auj = LocalDate.now();
            List<SousCommande> scs = Services.COMMANDES.sousCommandesDeMaBoutique(Session.getUtilisateur());
            List<OffreVue> sousSeuil = Services.OFFRES.offresSousSeuil(Session.getUtilisateur());
            Releve mois = Services.RELEVES.monReleve(Session.getUtilisateur(), auj.withDayOfMonth(1), auj);
            return new Object[] {scs, sousSeuil, mois};
        }, r -> afficher(r));
    }

    @SuppressWarnings("unchecked")
    private void afficher(Object[] r) {
        List<SousCommande> scs = (List<SousCommande>) r[0];
        List<OffreVue> sousSeuil = (List<OffreVue>) r[1];
        Releve mois = (Releve) r[2];
        long aTraiter = scs.stream().filter(s -> s.getStatut() == StatutSousCommande.PAYEE
                || s.getStatut() == StatutSousCommande.EN_PREPARATION).count();
        tuiles.getChildren().setAll(
                Ui.tuile(String.valueOf(aTraiter), "sous-commande(s) à préparer ou expédier", "bleu"),
                Ui.tuile(String.valueOf(sousSeuil.size()), "offre(s) sous le seuil d'alerte", "orange"),
                Ui.tuile(Format.fcfa(mois.chiffreAffairesBrut()), "chiffre d'affaires du mois", "vert"),
                Ui.tuile(Format.fcfa(mois.netAReverser()), "net à vous reverser ce mois", "violet"));
        alertes.setItems(FXCollections.observableArrayList(sousSeuil));
    }
}
