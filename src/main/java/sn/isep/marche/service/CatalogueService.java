package sn.isep.marche.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.CategorieDao;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.dao.ProduitDao;
import sn.isep.marche.dao.RechercheDao;
import sn.isep.marche.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marche.dao.jdbc.CategorieDaoJdbc;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.ProduitDaoJdbc;
import sn.isep.marche.dao.jdbc.RechercheDaoJdbc;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.modele.Utilisateur;

/** Modules B et C : catégories, fiches produit, recherche à facettes. Ouvert aux visiteurs. */
public class CatalogueService {

    /** Une page de résultats + les facettes (EF-11, EF-12). */
    public record PageCatalogue(List<OffreVue> offres, long total, int page, int taillePage, List<Facette> facettes) {
        public int nombrePages() {
            return (int) Math.max(1, (total + taillePage - 1) / taillePage);
        }
    }

    /** Tout ce qu'affiche la fiche d'un produit. */
    public record FicheProduit(Produit produit, String nomCategorie, List<AttributProduit> attributs,
                               List<OffreVue> offres) {
    }

    private final CategorieDao categorieDao = new CategorieDaoJdbc();
    private final ProduitDao produitDao = new ProduitDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final RechercheDao rechercheDao = new RechercheDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();

    /**
     * EF-09 à EF-12 : recherche plein texte + filtres + tri + pagination + facettes.
     * Les comptages de facettes sont gardés 1 minute en cache (même filtres = même comptages),
     * chaque page de résultats 30 secondes (mêmes filtres + même tri + même page = même page).
     */
    @SuppressWarnings("unchecked")
    public PageCatalogue rechercher(CritereRecherche c) {
        List<Long> categories = (c.getCategorieId() == null) ? List.of() : avecSousCategories(c.getCategorieId());
        String cle = cleFiltres(c);

        // total + facettes ne dépendent pas de la page : en cache
        Object[] totalEtFacettes = (Object[]) CacheCatalogue.FACETTES.obtenir(cle, () ->
                Transaction.executer(cnx -> {
                    List<Facette> facettes = rechercheDao.facettes(cnx, c, categories);
                    // le total = la somme d'une facette qui range chaque offre une seule fois (l'état)
                    long total = facettes.get(3).getValeurs().stream().mapToLong(v -> v.getNombre()).sum();
                    return new Object[] {total, facettes};
                }));
        String clePage = cle + "|" + c.getCritereTri() + "|" + c.getPage() + "|" + c.getTaillePage();
        List<OffreVue> offres = CacheCatalogue.RESULTATS.obtenir(clePage, () ->
                Transaction.executer(cnx -> rechercheDao.chercher(cnx, c, categories)));
        return new PageCatalogue(offres, (Long) totalEtFacettes[0], c.getPage(), c.getTaillePage(),
                (List<Facette>) totalEtFacettes[1]);
    }

    /** Version simple : un mot-clé et une page (20 résultats). */
    public PageCatalogue rechercher(String motCle, int page) {
        CritereRecherche c = new CritereRecherche();
        c.setMotCle(motCle);
        c.setPage(page);
        return rechercher(c);
    }

    /** Fiche produit : produit + attributs + toutes ses offres (plusieurs vendeurs, EF-07). En cache 5 min. */
    public FicheProduit ficheProduit(Long produitId) {
        return CacheCatalogue.FICHES.obtenir(produitId, () -> Transaction.executer(cnx -> {
            Produit p = produitDao.trouverParId(cnx, produitId)
                    .orElseThrow(() -> new IntrouvableException("Produit introuvable."));
            String nomCategorie = categorieDao.trouverParId(cnx, p.getCategorieId()).map(Categorie::getNom).orElse("");
            return new FicheProduit(p, nomCategorie, produitDao.listerAttributs(cnx, produitId),
                    offreDao.listerParProduit(cnx, produitId));
        }));
    }

    /** Arbre des catégories : en cache 10 min (il change rarement). */
    public List<Categorie> listerCategories() {
        return CacheCatalogue.CATEGORIES.obtenir("toutes", () -> Transaction.executer(categorieDao::listerToutes));
    }

    /** EF-05 : l'admin crée une catégorie (parentId null = premier niveau). */
    public Categorie creerCategorie(Utilisateur admin, String nom, String description,
                                    Long parentId, BigDecimal taux) {
        Controle.exigerRole(admin, "ADMIN");
        Controle.exigerTexte(nom, "Nom");
        if (taux != null && (taux.signum() < 0 || taux.compareTo(BigDecimal.ONE) > 0)) {
            throw new DonneeInvalideException("Le taux doit être entre 0 et 1 (ex. 0.08 pour 8 %).");
        }
        Categorie c = Transaction.executer(cnx -> {
            if (parentId != null && categorieDao.trouverParId(cnx, parentId).isEmpty()) {
                throw new IntrouvableException("Catégorie parente introuvable.");
            }
            Categorie nouvelle = new Categorie(null, nom.trim(), description, parentId, taux);
            categorieDao.creer(cnx, nouvelle);
            return nouvelle;
        });
        CacheCatalogue.categoriesModifiees();                 // invalidation
        return c;
    }

    /** EF-06 : fiche produit + attributs (couleur, taille…). Vendeur ou admin. */
    public Produit creerProduit(Utilisateur u, Long categorieId, String nom, String description,
                                String marque, Map<String, String> attributs) {
        if (u == null || !("VENDEUR".equals(u.getRole()) || "ADMIN".equals(u.getRole()))) {
            throw new AccesRefuseException("Seul un vendeur ou un administrateur peut créer un produit.");
        }
        Controle.exigerTexte(nom, "Nom du produit");
        return Transaction.executer(cnx -> {
            if (categorieId == null || categorieDao.trouverParId(cnx, categorieId).isEmpty()) {
                throw new IntrouvableException("Catégorie introuvable.");
            }
            Produit p = new Produit(null, categorieId, nom.trim(), description, marque);
            produitDao.creer(cnx, p);
            if (attributs != null) {
                for (Map.Entry<String, String> a : attributs.entrySet()) {
                    if (a.getKey() != null && !a.getKey().isBlank() && a.getValue() != null && !a.getValue().isBlank()) {
                        produitDao.ajouterAttribut(cnx, p.getId(), a.getKey().trim(), a.getValue().trim());
                    }
                }
            }
            return p;
        });
    }

    /** Nom du produit de chaque offre (pour afficher un panier, une commande…), en une requête. */
    public Map<Long, String> nomsProduits(Collection<Long> offreIds) {
        return Transaction.executer(cnx -> offreDao.nomsProduits(cnx, offreIds));
    }

    /** id -> nom de toutes les boutiques (petite liste). */
    public Map<Long, String> nomsBoutiques() {
        return Transaction.executer(cnx -> {
            Map<Long, String> noms = new HashMap<>();
            for (StatutBoutique s : StatutBoutique.values()) {
                for (Boutique b : boutiqueDao.listerParStatut(cnx, s)) {
                    noms.put(b.getId(), b.getNom());
                }
            }
            return noms;
        });
    }

    public List<Produit> listerProduits() {
        return Transaction.executer(produitDao::listerTous);
    }

    /** La catégorie et toutes ses descendantes (Électronique -> Téléphones…). */
    List<Long> avecSousCategories(Long categorieId) {
        List<Categorie> toutes = listerCategories();
        List<Long> resultat = new ArrayList<>();
        resultat.add(categorieId);
        for (int i = 0; i < resultat.size(); i++) {           // parcours en largeur
            Long parent = resultat.get(i);
            for (Categorie c : toutes) {
                if (parent.equals(c.getParentId())) {
                    resultat.add(c.getId());
                }
            }
        }
        return resultat;
    }

    /** Clé du cache : les filtres, sans la page ni le tri. */
    private static String cleFiltres(CritereRecherche c) {
        return String.join("|", String.valueOf(c.getMotCle()), String.valueOf(c.getCategorieId()),
                String.valueOf(c.getPrixMin()), String.valueOf(c.getPrixMax()), String.valueOf(c.getBoutiqueId()),
                String.valueOf(c.getMarque()), String.valueOf(c.getEtat()), String.valueOf(c.isDisponibleUniquement()),
                String.valueOf(c.getAttributs()), String.valueOf(c.getNoteMin()));
    }
}
