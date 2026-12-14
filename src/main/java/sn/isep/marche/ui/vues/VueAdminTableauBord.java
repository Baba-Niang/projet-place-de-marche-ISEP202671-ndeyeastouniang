package sn.isep.marche.ui.vues;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-31 : boutiques à valider et commissions perçues. */
public class VueAdminTableauBord extends VBox {

    public VueAdminTableauBord(Fenetre fenetre) {
        FlowPane tuiles = new FlowPane(14, 14);
        VBox page = Ui.page("Tableau de bord administrateur", tuiles,
                Ui.sousTitre("Boutiques en attente de validation"), new VueAdminBoutiques(fenetre, StatutBoutique.EN_ATTENTE));
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        Ui.tache(() -> {
            LocalDate auj = LocalDate.now();
            List<Boutique> attente = Services.BOUTIQUES.listerParStatut(Session.getUtilisateur(), StatutBoutique.EN_ATTENTE);
            List<Boutique> actives = Services.BOUTIQUES.listerParStatut(Session.getUtilisateur(), StatutBoutique.VALIDEE);
            BigDecimal mois = Services.RELEVES.commissionsPlateforme(Session.getUtilisateur(), auj.withDayOfMonth(1), auj);
            BigDecimal annee = Services.RELEVES.commissionsPlateforme(Session.getUtilisateur(), auj.withDayOfYear(1), auj);
            return new Object[] {attente.size(), actives.size(), mois, annee};
        }, r -> tuiles.getChildren().setAll(
                Ui.tuile(String.valueOf(r[0]), "boutique(s) à valider", "orange"),
                Ui.tuile(String.valueOf(r[1]), "boutique(s) actives", "bleu"),
                Ui.tuile(Format.fcfa((BigDecimal) r[2]), "commissions perçues ce mois", "vert"),
                Ui.tuile(Format.fcfa((BigDecimal) r[3]), "commissions perçues cette année", "violet")));
    }
}
