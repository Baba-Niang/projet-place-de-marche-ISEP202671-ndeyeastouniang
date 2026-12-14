package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;

/** Expéditions et leurs événements de suivi (EF-25 à EF-27). */
public interface ExpeditionDao {

    void creer(Connection cnx, Expedition e) throws SQLException;

    Optional<Expedition> trouverParSousCommande(Connection cnx, Long sousCommandeId) throws SQLException;

    void ajouterEvenement(Connection cnx, EvenementSuivi ev) throws SQLException;

    List<EvenementSuivi> listerEvenements(Connection cnx, Long expeditionId) throws SQLException;
}
