package sn.isep.marche.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Logger;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.dao.ProduitDao;
import sn.isep.marche.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marche.dao.jdbc.MouvementStockDaoJdbc;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.ProduitDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;

/** EF-07, EF-08, EF-13, EF-15 ; RG-01, RG-02, RG-03, RG-15 : les offres d'un vendeur. */
public class OffreService {

    private static final Logger JOURNAL = Logger.getLogger(OffreService.class.getName());

    private final OffreDao offreDao = new OffreDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final ProduitDao produitDao = new ProduitDaoJdbc();
    private final MouvementStockDao mouvementDao = new MouvementStockDaoJdbc();

    /** EF-07 : le vendeur publie une offre pour un produit existant. */
    public Offre publier(Utilisateur vendeur, Long produitId, BigDecimal prix, int stockInitial,
                         int seuilAlerte, EtatOffre etat) {
        Controle.exigerRole(vendeur, "VENDEUR");
        if (prix == null || prix.signum() <= 0) {
            throw new DonneeInvalideException("Le prix doit être supérieur à 0.");
        }
        if (stockInitial < 0 || seuilAlerte < 0) {
            throw new DonneeInvalideException("Le stock et le seuil ne peuvent pas être négatifs.");
        }
        EtatOffre etatChoisi = (etat == null) ? EtatOffre.NEUF : etat;

        return Transaction.executer(cnx -> {
            Boutique b = boutiqueDuVendeur(cnx, vendeur);
            if (!b.peutPublierOffres()) {                                   // RG-01
                throw new ServiceException("Votre boutique doit être validée pour publier des offres.");
            }
            if (produitDao.trouverParId(cnx, produitId).isEmpty()) {
                throw new IntrouvableException("Produit introuvable.");
            }
            if (offreDao.existe(cnx, b.getId(), produitId, etatChoisi)) {    // RG-02
                throw new ServiceException("Vous avez déjà une offre « " + etatChoisi + " » pour ce produit.");
            }
            Offre o = new Offre(null, produitId, b.getId(), prix, stockInitial, 0, seuilAlerte,
                    etatChoisi, true, 0, null);
            offreDao.creer(cnx, o);
            if (stockInitial > 0) {
                mouvementDao.enregistrer(cnx, o.getId(), TypeMouvement.ENTREE, stockInitial, "Stock initial");
            }
            CacheCatalogue.offresModifiees();
            return o;
        });
    }

    public List<OffreVue> mesOffres(Utilisateur vendeur) {
        Controle.exigerRole(vendeur, "VENDEUR");
        return Transaction.executer(cnx -> offreDao.listerParBoutique(cnx, boutiqueDuVendeur(cnx, vendeur).getId()));
    }

    /** EF-31 : offres sous le seuil d'alerte (tableau de bord vendeur). */
    public List<OffreVue> offresSousSeuil(Utilisateur vendeur) {
        return mesOffres(vendeur).stream().filter(v -> v.offre().estSousSeuil()).toList();
    }

    /**
     * EF-13 : le vendeur ajoute (delta > 0) ou retire (delta < 0) des unités.
     * Chaque changement est écrit dans l'historique.
     */
    public Offre ajusterStock(Utilisateur vendeur, Long offreId, int delta, String motif) {
        Controle.exigerRole(vendeur, "VENDEUR");
        if (delta == 0) {
            throw new DonneeInvalideException("La quantité ne peut pas être 0.");
        }
        return Transaction.executer(cnx -> {
            offreDuVendeur(cnx, vendeur, offreId);                           // RG-15
            if (!offreDao.ajusterStockPhysique(cnx, offreId, delta)) {       // RG-03
                throw new StockInsuffisantException("Impossible : le stock deviendrait inférieur au stock réservé.");
            }
            TypeMouvement type = (delta > 0) ? TypeMouvement.ENTREE : TypeMouvement.AJUSTEMENT;
            mouvementDao.enregistrer(cnx, offreId, type, Math.abs(delta), motif);
            Offre apres = offreDao.trouverParId(cnx, offreId).orElseThrow();
            alerterSiSousSeuil(apres);
            return apres;
        });
    }

    /** EF-08 : activer / désactiver une de ses offres. */
    public void changerActivation(Utilisateur vendeur, Long offreId, boolean actif) {
        Controle.exigerRole(vendeur, "VENDEUR");
        Transaction.executer(cnx -> {
            offreDuVendeur(cnx, vendeur, offreId);
            if (actif && !boutiqueDuVendeur(cnx, vendeur).peutPublierOffres()) {   // RG-01
                throw new ServiceException("Boutique non validée : impossible d'activer l'offre.");
            }
            offreDao.changerActif(cnx, offreId, actif);
            CacheCatalogue.offresModifiees();
            return null;
        });
    }

    /** Le nouveau prix ne touche pas les commandes déjà passées (RG-05). */
    public void changerPrix(Utilisateur vendeur, Long offreId, BigDecimal prix) {
        Controle.exigerRole(vendeur, "VENDEUR");
        if (prix == null || prix.signum() <= 0) {
            throw new DonneeInvalideException("Le prix doit être supérieur à 0.");
        }
        Transaction.executer(cnx -> {
            offreDuVendeur(cnx, vendeur, offreId);
            offreDao.changerPrix(cnx, offreId, prix);
            CacheCatalogue.offresModifiees();
            return null;
        });
    }

    public List<MouvementStock> historique(Utilisateur vendeur, Long offreId) {
        Controle.exigerRole(vendeur, "VENDEUR");
        return Transaction.executer(cnx -> {
            offreDuVendeur(cnx, vendeur, offreId);
            return mouvementDao.listerParOffre(cnx, offreId);
        });
    }

    /** EF-15 : trace quand le stock disponible passe sous le seuil. */
    static void alerterSiSousSeuil(Offre o) {
        if (o.estSousSeuil()) {
            JOURNAL.warning("ALERTE STOCK : offre " + o.getId() + " — disponible "
                    + o.calculerStockDisponible() + " (seuil " + o.getSeuilAlerte() + ")");
        }
    }

    private Boutique boutiqueDuVendeur(Connection cnx, Utilisateur vendeur) throws SQLException {
        return boutiqueDao.trouverParVendeur(cnx, vendeur.getId())
                .orElseThrow(() -> new ServiceException("Vous n'avez pas de boutique."));
    }

    /** RG-15 : un vendeur ne touche qu'à SES offres. */
    private Offre offreDuVendeur(Connection cnx, Utilisateur vendeur, Long offreId) throws SQLException {
        Offre o = offreDao.trouverParId(cnx, offreId)
                .orElseThrow(() -> new IntrouvableException("Offre introuvable."));
        if (!o.getBoutiqueId().equals(boutiqueDuVendeur(cnx, vendeur).getId())) {
            throw new AccesRefuseException("Cette offre n'appartient pas à votre boutique.");
        }
        return o;
    }
}
