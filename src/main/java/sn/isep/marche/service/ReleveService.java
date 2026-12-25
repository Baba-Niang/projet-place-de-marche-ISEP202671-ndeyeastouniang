package sn.isep.marche.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import sn.isep.marche.dao.LigneReleve;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marche.dao.jdbc.LigneCommandeDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Utilisateur;

/** EF-23 : relevé d'une boutique sur une période. */
public class ReleveService {

    /** Le résultat : ce que la boutique a vendu, ce que garde la plateforme, ce qu'on lui reverse. */
    public record Releve(Long boutiqueId, LocalDate debut, LocalDate fin,
                         BigDecimal chiffreAffairesBrut, BigDecimal commissions, BigDecimal netAReverser) {
    }

    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final LigneCommandeDao ligneDao = new LigneCommandeDaoJdbc();

    /** Le vendeur demande le relevé de sa boutique. */
    public Releve monReleve(Utilisateur vendeur, LocalDate debut, LocalDate fin) {
        Controle.exigerRole(vendeur, "VENDEUR");
        verifierPeriode(debut, fin);
        return Transaction.executer(cnx -> {
            Boutique b = boutiqueDao.trouverParVendeur(cnx, vendeur.getId())
                    .orElseThrow(() -> new ServiceException("Vous n'avez pas de boutique."));
            BigDecimal[] t = ligneDao.totauxBoutique(cnx, b.getId(), debut, fin);
            return new Releve(b.getId(), debut, fin, t[0], t[1], t[2]);
        });
    }

    /** L'admin consulte le relevé de n'importe quelle boutique. */
    public Releve releveBoutique(Utilisateur admin, Long boutiqueId, LocalDate debut, LocalDate fin) {
        Controle.exigerRole(admin, "ADMIN");
        verifierPeriode(debut, fin);
        return Transaction.executer(cnx -> {
            BigDecimal[] t = ligneDao.totauxBoutique(cnx, boutiqueId, debut, fin);
            return new Releve(boutiqueId, debut, fin, t[0], t[1], t[2]);
        });
    }

    /** Le détail ligne par ligne, pour le relevé imprimé. */
    public List<LigneReleve> lignesDeMonReleve(Utilisateur vendeur, LocalDate debut, LocalDate fin) {
        Controle.exigerRole(vendeur, "VENDEUR");
        verifierPeriode(debut, fin);
        return Transaction.executer(cnx -> {
            Boutique b = boutiqueDao.trouverParVendeur(cnx, vendeur.getId())
                    .orElseThrow(() -> new ServiceException("Vous n'avez pas de boutique."));
            return ligneDao.lignesBoutique(cnx, b.getId(), debut, fin);
        });
    }

    /** EF-31 : commissions perçues par la plateforme (tableau de bord admin). */
    public BigDecimal commissionsPlateforme(Utilisateur admin, LocalDate debut, LocalDate fin) {
        Controle.exigerRole(admin, "ADMIN");
        verifierPeriode(debut, fin);
        return Transaction.executer(cnx -> ligneDao.commissionsPlateforme(cnx, debut, fin));
    }

    private void verifierPeriode(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new DonneeInvalideException("Période invalide.");
        }
    }
}
