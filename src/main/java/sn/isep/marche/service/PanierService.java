package sn.isep.marche.service;

import java.math.BigDecimal;
import java.util.List;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.PanierDao;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.PanierDaoJdbc;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Utilisateur;

/** EF-16 + RG-04 : le panier du client (plusieurs vendeurs possibles). */
public class PanierService {

    private final PanierDao panierDao = new PanierDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();

    /** Ajoute des unités ; si l'offre est déjà dans le panier, la quantité s'additionne. */
    public void ajouter(Utilisateur client, Long offreId, int quantite) {
        Controle.exigerRole(client, "CLIENT");
        Controle.exigerPositif(quantite, "Quantité");
        Transaction.executer(cnx -> {
            Offre o = offreDao.trouverParId(cnx, offreId)
                    .orElseThrow(() -> new IntrouvableException("Offre introuvable."));
            if (!o.isActif()) {
                throw new ServiceException("Cette offre n'est plus disponible.");
            }
            Long panierId = panierDao.idPanierDuClient(cnx, client.getId());
            var ligne = panierDao.trouverLigne(cnx, panierId, offreId);
            int total = quantite + ligne.map(LignePanier::getQuantite).orElse(0);
            verifierStock(o, total);                                        // RG-04
            if (ligne.isPresent()) {
                panierDao.changerQuantite(cnx, ligne.get().getId(), total);
            } else {
                panierDao.ajouterLigne(cnx, panierId, offreId, quantite);
            }
            return null;
        });
    }

    /** Remplace la quantité ; 0 retire la ligne. */
    public void modifier(Utilisateur client, Long offreId, int quantite) {
        Controle.exigerRole(client, "CLIENT");
        if (quantite < 0) {
            throw new DonneeInvalideException("La quantité ne peut pas être négative.");
        }
        Transaction.executer(cnx -> {
            Long panierId = panierDao.idPanierDuClient(cnx, client.getId());
            LignePanier ligne = panierDao.trouverLigne(cnx, panierId, offreId)
                    .orElseThrow(() -> new ServiceException("Cette offre n'est pas dans votre panier."));
            if (quantite == 0) {
                panierDao.supprimerLigne(cnx, panierId, offreId);
            } else {
                verifierStock(offreDao.trouverParId(cnx, offreId).orElseThrow(), quantite);   // RG-04
                panierDao.changerQuantite(cnx, ligne.getId(), quantite);
            }
            return null;
        });
    }

    public void retirer(Utilisateur client, Long offreId) {
        Controle.exigerRole(client, "CLIENT");
        Transaction.executer(cnx -> {
            panierDao.supprimerLigne(cnx, panierDao.idPanierDuClient(cnx, client.getId()), offreId);
            return null;
        });
    }

    /** Les lignes du panier, chacune avec son offre (prix, stock). */
    public List<LignePanier> contenu(Utilisateur client) {
        Controle.exigerRole(client, "CLIENT");
        return Transaction.executer(cnx ->
                panierDao.listerLignes(cnx, panierDao.idPanierDuClient(cnx, client.getId())));
    }

    public BigDecimal total(List<LignePanier> lignes) {
        BigDecimal total = BigDecimal.ZERO;
        for (LignePanier l : lignes) {
            total = total.add(l.getOffre().getPrix().multiply(BigDecimal.valueOf(l.getQuantite())));
        }
        return total;
    }

    private void verifierStock(Offre o, int quantiteVoulue) {
        int dispo = o.calculerStockDisponible();
        if (quantiteVoulue > dispo) {
            throw new StockInsuffisantException("Stock insuffisant : il reste " + dispo + " unité(s).");
        }
    }
}
