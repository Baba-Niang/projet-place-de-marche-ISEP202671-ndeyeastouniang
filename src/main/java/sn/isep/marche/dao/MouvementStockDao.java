package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.TypeMouvement;

/** Historique des mouvements de stock (EF-13). */
public interface MouvementStockDao {

    void enregistrer(Connection cnx, Long offreId, TypeMouvement type, int quantite, String motif) throws SQLException;

    List<MouvementStock> listerParOffre(Connection cnx, Long offreId) throws SQLException;
}
