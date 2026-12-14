package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.Categorie;

/** Arbre des catégories (EF-05). */
public interface CategorieDao {

    void creer(Connection cnx, Categorie c) throws SQLException;

    Optional<Categorie> trouverParId(Connection cnx, Long id) throws SQLException;

    List<Categorie> listerToutes(Connection cnx) throws SQLException;
}
