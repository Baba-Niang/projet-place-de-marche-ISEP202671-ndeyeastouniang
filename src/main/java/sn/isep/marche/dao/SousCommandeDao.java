package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;

public interface SousCommandeDao {

    void creer(Connection cnx, SousCommande sc) throws SQLException;

    Optional<SousCommande> trouverParId(Connection cnx, Long id) throws SQLException;

    List<SousCommande> listerParCommande(Connection cnx, Long commandeId) throws SQLException;

    List<SousCommande> listerParBoutique(Connection cnx, Long boutiqueId) throws SQLException;

    void changerStatut(Connection cnx, Long id, StatutSousCommande statut) throws SQLException;
}
