package sn.isep.marche.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.TriRecherche;
import sn.isep.marche.util.Cache;
import sn.isep.marche.util.ConnexionBD;

/** Recherche à facettes (EF-09 à EF-12), pool de connexions et cache. */
class CatalogueEtPerformanceTest {

    private final CatalogueService catalogue = new CatalogueService();

    @BeforeEach
    void preparer() throws Exception {
        BaseDeTest.reinitialiser();
        CacheCatalogue.offresModifiees();
        CacheCatalogue.categoriesModifiees();
    }

    @Test
    void ef09_rechercheTexte() {
        assertEquals(2, catalogue.rechercher("tecno", 1).total());   // vendu par Awa et Modou
        assertEquals(1, catalogue.rechercher("sac", 1).total());
    }

    @Test
    void ef10_filtresCombines_categorieParenteEtPrix() {
        CritereRecherche c = new CritereRecherche();
        c.setCategorieId(1L);                         // Électronique : inclut la sous-catégorie Téléphones
        c.setPrixMax(new BigDecimal("83000"));
        CatalogueService.PageCatalogue p = catalogue.rechercher(c);
        assertEquals(1, p.total());                   // seul le Tecno de Modou à 82 000
        assertEquals("Boutique Modou", p.offres().get(0).nomBoutique());
    }

    @Test
    void ef10_filtreAttribut() {
        CritereRecherche c = new CritereRecherche();
        c.ajouterFiltreAttribut("Couleur", "Noir");
        assertEquals(2, catalogue.rechercher(c).total());   // le Tecno noir, chez 2 vendeurs
    }

    @Test
    void ef11_facettesAvecNombres() {
        CatalogueService.PageCatalogue p = catalogue.rechercher(new CritereRecherche());
        Facette vendeur = p.facettes().stream().filter(f -> f.getNom().equals("Vendeur")).findFirst().orElseThrow();
        long totalVendeurs = vendeur.getValeurs().stream().mapToLong(v -> v.getNombre()).sum();
        assertEquals(4, totalVendeurs);                     // 4 offres réparties entre les 2 boutiques
        assertTrue(p.facettes().stream().anyMatch(f -> f.getNom().equals("Couleur")));
    }

    @Test
    void ef12_triEtPagination() {
        CritereRecherche c = new CritereRecherche();
        c.setCritereTri(TriRecherche.PRIX_CROISSANT);
        c.setTaillePage(3);
        CatalogueService.PageCatalogue p1 = catalogue.rechercher(c);
        assertEquals(3, p1.offres().size());
        assertEquals(2, p1.nombrePages());
        assertEquals(0, new BigDecimal("5000").compareTo(p1.offres().get(0).offre().getPrix()));
        c.setPage(2);
        assertEquals(1, catalogue.rechercher(c).offres().size());
        c.setTaillePage(500);
        assertEquals(50, c.getTaillePage());                // taille maximale 50
    }

    @Test
    void ficheProduit_plusieursVendeurs() {
        CatalogueService.FicheProduit f = catalogue.ficheProduit(1L);
        assertEquals("Tecno Spark 20", f.produit().getNom());
        assertEquals(2, f.offres().size());                 // EF-07
        assertEquals("Téléphones", f.nomCategorie());
    }

    @Test
    void pool_lesConnexionsSontRendues() throws Exception {
        for (int i = 0; i < 50; i++) {                       // bien plus que la taille du pool (10)
            catalogue.rechercher("tecno", 1);
        }
        try (Connection cnx = ConnexionBD.getConnection()) {
            assertTrue(cnx.isValid(2));
        }
        // aucune connexion perdue : toutes sont revenues dans le pool
        assertEquals(sn.isep.marche.util.Configuration.taillePool(), ConnexionBD.connexionsLibres());
    }

    @Test
    void cache_secondAppelSansRecalcul() {
        Cache<String, Integer> cache = new Cache<>(java.time.Duration.ofMinutes(1));
        int[] calculs = {0};
        cache.obtenir("a", () -> ++calculs[0]);
        cache.obtenir("a", () -> ++calculs[0]);
        assertEquals(1, calculs[0]);                         // le 2e appel vient de la mémoire
        cache.vider();
        cache.obtenir("a", () -> ++calculs[0]);
        assertEquals(2, calculs[0]);                         // après invalidation : recalcul
    }
}
