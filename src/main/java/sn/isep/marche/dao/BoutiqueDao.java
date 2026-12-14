package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;

public interface BoutiqueDao {

    void creer(Connection cnx, Boutique b) throws SQLException;

    Optional<Boutique> trouverParId(Connection cnx, Long id) throws SQLException;

    Optional<Boutique> trouverParVendeur(Connection cnx, Long vendeurId) throws SQLException;

    List<Boutique> listerParStatut(Connection cnx, StatutBoutique statut) throws SQLException;

    void changerStatut(Connection cnx, Long id, StatutBoutique statut) throws SQLException;
}
