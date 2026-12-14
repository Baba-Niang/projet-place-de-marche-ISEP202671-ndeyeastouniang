package sn.isep.marche.service;

import java.time.Duration;
import java.util.List;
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
 *
 * Le stock qui bouge à chaque commande n'efface PAS les caches (sinon ils ne servent à
 * rien en période de forte charge) : la courte durée de vie (1 min) suffit.
 */
final class CacheCatalogue {

    static final Cache<String, List<Categorie>> CATEGORIES = new Cache<>(Duration.ofMinutes(10));
    static final Cache<Long, CatalogueService.FicheProduit> FICHES = new Cache<>(Duration.ofMinutes(5));
    static final Cache<String, Object> FACETTES = new Cache<>(Duration.ofMinutes(1));

    private CacheCatalogue() {
    }

    /** Une offre ou une boutique a changé : fiches et comptages ne sont plus justes. */
    static void offresModifiees() {
        FICHES.vider();
        FACETTES.vider();
    }

    static void categoriesModifiees() {
        CATEGORIES.vider();
        FACETTES.vider();
    }
}
