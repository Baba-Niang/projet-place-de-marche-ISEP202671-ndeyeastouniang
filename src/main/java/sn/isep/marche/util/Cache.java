package sn.isep.marche.util;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Cache en mémoire écrit à la main, avec durée de vie.
 *
 * Idée : une réponse déjà calculée (ex. l'arbre des catégories) est gardée en mémoire.
 * La prochaine fois, on la rend directement, sans aller dans MySQL.
 * Elle « périme » après une durée : on la recalcule alors.
 *
 * ConcurrentHashMap = un HashMap que 100 threads peuvent utiliser en même temps sans le casser.
 */
public class Cache<K, V> {

    /** Une valeur + l'heure où elle périme. */
    private record Entree<V>(V valeur, long expireA) {
    }

    private final ConcurrentHashMap<K, Entree<V>> donnees = new ConcurrentHashMap<>();
    private final long dureeNanos;

    public Cache(Duration dureeDeVie) {
        this.dureeNanos = dureeDeVie.toNanos();
    }

    /**
     * Rend la valeur en mémoire si elle est encore fraîche ;
     * sinon appelle « calcul » (la requête SQL), garde le résultat et le rend.
     */
    public V obtenir(K cle, Supplier<V> calcul) {
        if (!Configuration.cacheActif()) {
            return calcul.get();                  // mode « sans optimisation » des mesures
        }
        long maintenant = System.nanoTime();
        Entree<V> e = donnees.get(cle);
        if (e != null && e.expireA() > maintenant) {
            return e.valeur();                    // trouvé et frais : pas de SQL
        }
        V valeur = calcul.get();
        donnees.put(cle, new Entree<>(valeur, maintenant + dureeNanos));
        return valeur;
    }

    /** Invalidation : on jette tout (les données ont changé en base). */
    public void vider() {
        donnees.clear();
    }

    public int taille() {
        return donnees.size();
    }
}
