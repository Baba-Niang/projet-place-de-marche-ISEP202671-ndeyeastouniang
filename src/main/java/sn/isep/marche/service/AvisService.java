package sn.isep.marche.service;

import java.time.LocalDateTime;
import sn.isep.marche.dao.AvisDao;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.jdbc.AvisDaoJdbc;
import sn.isep.marche.dao.jdbc.CommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.LigneCommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Avis;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.Utilisateur;

/** EF-28 + RG-14 : avis du client sur un article reçu. */
public class AvisService {

    private final AvisDao avisDao = new AvisDaoJdbc();
    private final LigneCommandeDao ligneDao = new LigneCommandeDaoJdbc();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final CommandeDao commandeDao = new CommandeDaoJdbc();

    public Avis laisserAvis(Utilisateur client, Long ligneCommandeId, int note, String commentaire) {
        Controle.exigerRole(client, "CLIENT");
        if (note < 1 || note > 5) {
            throw new DonneeInvalideException("La note doit être entre 1 et 5.");
        }
        return Transaction.executer(cnx -> {
            LigneCommande l = ligneDao.trouverParId(cnx, ligneCommandeId)
                    .orElseThrow(() -> new IntrouvableException("Article introuvable."));
            SousCommande sc = sousCommandeDao.trouverParId(cnx, l.getSousCommandeId()).orElseThrow();
            Commande c = commandeDao.trouverParId(cnx, sc.getCommandeId()).orElseThrow();
            if (!client.getId().equals(c.getClientId())) {
                throw new AccesRefuseException("Vous n'avez pas acheté cet article.");
            }
            if (sc.getStatut() != StatutSousCommande.LIVREE) {                        // RG-14
                throw new TransitionInterditeException("Vous pourrez donner un avis après la livraison.");
            }
            if (avisDao.existePourLigne(cnx, ligneCommandeId)) {                      // RG-14
                throw new ServiceException("Vous avez déjà donné un avis sur cet article.");
            }
            Avis a = new Avis(null, ligneCommandeId, client.getId(), note, commentaire, LocalDateTime.now());
            avisDao.creer(cnx, a);
            return a;
        });
    }
}
