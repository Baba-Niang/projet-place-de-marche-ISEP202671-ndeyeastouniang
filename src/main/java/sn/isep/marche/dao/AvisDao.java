package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import sn.isep.marche.modele.Avis;

public interface AvisDao {

    void creer(Connection cnx, Avis a) throws SQLException;

    /** RG-14 : un seul avis par ligne de commande. */
    boolean existePourLigne(Connection cnx, Long ligneCommandeId) throws SQLException;
}
