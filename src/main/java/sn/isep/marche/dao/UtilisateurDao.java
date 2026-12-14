package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import sn.isep.marche.modele.Utilisateur;

/** Ce que l'application peut demander à la table utilisateur. */
public interface UtilisateurDao {

    Optional<Utilisateur> trouverParEmail(Connection cnx, String email) throws SQLException;

    Optional<Utilisateur> trouverParId(Connection cnx, Long id) throws SQLException;

    /** Insère l'utilisateur et lui donne son id. */
    void creer(Connection cnx, Utilisateur u) throws SQLException;

    void changerRole(Connection cnx, Long id, String role) throws SQLException;
}
