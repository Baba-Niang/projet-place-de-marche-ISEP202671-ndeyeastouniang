package sn.isep.marche.service;

import java.time.Duration;
import java.util.List;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.util.Cache;

/**
 * Les 3 caches du catalogue et QUAND on les vide (stratégie d'invalidation).
 *
 * | Cache            | Durée de vie | Vidé quand…                                         |
 * |------------------|--------------|-----------------------------------------------------|
 * | catégories       | 10 min       | l'admin crée une catégorie                          |
 * | fiches produit   | 5 min        | un produit ou une offre change                      |
 * | comptages        | 1 min        | une offre est publiée, activée, désactivée, change  |
 *   de facettes                       de prix ; une boutique est suspendue / réactivée
 * | pages de         | 30 s         | mêmes cas que les comptages                         |
 *   résultats
 *
 * Le stock qui bouge à chaque commande n'efface PAS les caches (sinon ils ne servent à
 * rien en période de forte charge) : la courte durée de vie (1 min) suffit.
 * Un stock affiché avec 30 s de retard ne crée pas de survente : la commande revérifie
 * le stock en base au moment de réserver (verrouillage optimiste).
 */
final class CacheCatalogue {

    static final Cache<String, List<Categorie>> CATEGORIES = new Cache<>(Duration.ofMinutes(10));
    static final Cache<Long, CatalogueService.FicheProduit> FICHES = new Cache<>(Duration.ofMinutes(5));
    static final Cache<String, Object> FACETTES = new Cache<>(Duration.ofMinutes(1));
    static final Cache<String, List<OffreVue>> RESULTATS = new Cache<>(Duration.ofSeconds(30));

    private CacheCatalogue() {
    }

    /** Une offre ou une boutique a changé : fiches et comptages ne sont plus justes. */
    static void offresModifiees() {
        FICHES.vider();
        FACETTES.vider();
        RESULTATS.vider();
    }

    static void categoriesModifiees() {
        CATEGORIES.vider();
        FACETTES.vider();
        RESULTATS.vider();
    }
}
