package sn.isep.marche.service;

import java.sql.Connection;
import java.sql.SQLException;
import sn.isep.marche.util.ConnexionBD;

/**
 * Ouvre une connexion, exécute un travail, puis :
 *   - tout s'est bien passé  -> COMMIT   (tout est enregistré)
 *   - une erreur est arrivée -> ROLLBACK (rien n'est enregistré)
 *
 * Utilisation dans un service :
 *     return Transaction.executer(cnx -> {
 *         ... appels aux DAO avec la même connexion cnx ...
 *         return resultat;
 *     });
 */
final class Transaction {

    /** Le travail à faire avec la connexion (écrit avec une lambda cnx -> { ... }). */
    @FunctionalInterface
    interface Travail<T> {
        T faire(Connection cnx) throws SQLException;
    }

    private Transaction() {
    }

    static <T> T executer(Travail<T> travail) {
        // close() automatique à la fin du try : la connexion retourne au pool
        try (Connection cnx = ConnexionBD.getConnection()) {
            cnx.setAutoCommit(false);               // début de la transaction
            try {
                T resultat = travail.faire(cnx);
                cnx.commit();                       // tout est validé d'un coup
                return resultat;
            } catch (SQLException | RuntimeException e) {
                cnx.rollback();                     // on annule tout
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException("Erreur de base de données : " + e.getMessage(), e);
        }
    }
}
