package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.Produit;

/** Fiches produit et leurs attributs (EF-06). */
public interface ProduitDao {

    void creer(Connection cnx, Produit p) throws SQLException;

    Optional<Produit> trouverParId(Connection cnx, Long id) throws SQLException;

    List<Produit> listerTous(Connection cnx) throws SQLException;

    void ajouterAttribut(Connection cnx, Long produitId, String nom, String valeur) throws SQLException;

    List<AttributProduit> listerAttributs(Connection cnx, Long produitId) throws SQLException;
}
