package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.Adresse;

/** Adresses de livraison d'un client (EF-04). */
public interface AdresseDao {

    void creer(Connection cnx, Adresse a) throws SQLException;

    Optional<Adresse> trouverParId(Connection cnx, Long id) throws SQLException;

    List<Adresse> listerParClient(Connection cnx, Long clientId) throws SQLException;

    /** Met cette adresse par défaut et enlève le « par défaut » des autres. */
    void definirParDefaut(Connection cnx, Long clientId, Long adresseId) throws SQLException;
}
