package sn.isep.marche.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Donne une connexion à MySQL. On l'utilise TOUJOURS avec try ( ... ) :
 *     try (Connection cnx = ConnexionBD.getConnection()) { ... }
 *
 *   pool.actif=true  -> connexion empruntée au pool ; close() la REND au pool (rapide)
 *   pool.actif=false -> connexion neuve à chaque fois ; close() la ferme (pour comparer)
 */
public class ConnexionBD {

    private static PoolConnexions pool;

    public static Connection getConnection() throws SQLException {
        // Les tests peuvent donner une autre adresse (base marche_test) avec System.setProperty("db.url", ...)
        String url = Configuration.lire("db.url", null);
        if (!Configuration.poolActif()) {
            return DriverManager.getConnection(url, Configuration.lire("db.user", null),
                    Configuration.lire("db.password", ""));
        }
        return pool(url).emprunter();
    }

    /** Crée le pool au premier besoin (ou le refait si l'adresse de la base a changé). */
    private static synchronized PoolConnexions pool(String url) throws SQLException {
        if (pool == null || !pool.getUrl().equals(url)) {
            if (pool != null) {
                pool.fermer();
            }
            pool = new PoolConnexions(url, Configuration.lire("db.user", null),
                    Configuration.lire("db.password", ""), Configuration.taillePool());
        }
        return pool;
    }

    /** Nombre de connexions libres (0 si pas de pool) : utile pour vérifier qu'aucune n'est perdue. */
    public static synchronized int connexionsLibres() {
        return pool == null ? 0 : pool.connexionsLibres();
    }

    /** À appeler en fin de programme. */
    public static synchronized void fermerPool() {
        if (pool != null) {
            pool.fermer();
            pool = null;
        }
    }
}
