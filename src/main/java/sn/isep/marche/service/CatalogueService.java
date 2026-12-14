package sn.isep.marche.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.CategorieDao;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.dao.ProduitDao;
import sn.isep.marche.dao.jdbc.CategorieDaoJdbc;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.ProduitDaoJdbc;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.modele.Utilisateur;

/** Modules B et C : catégories, fiches produit, recherche dans le catalogue. */
public class CatalogueService {

    private final CategorieDao categorieDao = new CategorieDaoJdbc();
    private final ProduitDao produitDao = new ProduitDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();

    /** EF-09 + EF-12 : ouvert à tous, même sans compte. page commence à 1. */
    public List<OffreVue> rechercher(String motCle, int page, int taillePage) {
        if (page < 1 || taillePage < 1 || taillePage > 100) {
            throw new ServiceException("Pagination invalide.");
        }
        return Transaction.executer(cnx -> offreDao.rechercher(cnx, motCle, page, taillePage));
    }

    public List<Categorie> listerCategories() {
        return Transaction.executer(categorieDao::listerToutes);
    }

    /** EF-05 : l'admin crée une catégorie (parentId null = premier niveau). */
    public Categorie creerCategorie(Utilisateur admin, String nom, String description,
                                    Long parentId, BigDecimal taux) {
        Controle.exigerRole(admin, "ADMIN");
        Controle.exigerTexte(nom, "Nom");
        if (taux != null && (taux.signum() < 0 || taux.compareTo(BigDecimal.ONE) > 0)) {
            throw new ServiceException("Le taux doit être entre 0 et 1 (ex. 0.08 pour 8 %).");
        }
        return Transaction.executer(cnx -> {
            if (parentId != null && categorieDao.trouverParId(cnx, parentId).isEmpty()) {
                throw new ServiceException("Catégorie parente introuvable.");
            }
            Categorie c = new Categorie(null, nom.trim(), description, parentId, taux);
            categorieDao.creer(cnx, c);
            return c;
        });
    }

    /** EF-06 : fiche produit + attributs (couleur, taille…). Vendeur ou admin. */
    public Produit creerProduit(Utilisateur u, Long categorieId, String nom, String description,
                                String marque, Map<String, String> attributs) {
        if (u == null || !("VENDEUR".equals(u.getRole()) || "ADMIN".equals(u.getRole()))) {
            throw new ServiceException("Seul un vendeur ou un administrateur peut créer un produit.");
        }
        Controle.exigerTexte(nom, "Nom du produit");
        return Transaction.executer(cnx -> {
            if (categorieId == null || categorieDao.trouverParId(cnx, categorieId).isEmpty()) {
                throw new ServiceException("Catégorie introuvable.");
            }
            Produit p = new Produit(null, categorieId, nom.trim(), description, marque);
            produitDao.creer(cnx, p);
            if (attributs != null) {
                for (Map.Entry<String, String> a : attributs.entrySet()) {
                    produitDao.ajouterAttribut(cnx, p.getId(), a.getKey(), a.getValue());
                }
            }
            return p;
        });
    }

    public List<Produit> listerProduits() {
        return Transaction.executer(produitDao::listerTous);
    }

    public List<AttributProduit> attributsDuProduit(Long produitId) {
        return Transaction.executer(cnx -> produitDao.listerAttributs(cnx, produitId));
    }
}
