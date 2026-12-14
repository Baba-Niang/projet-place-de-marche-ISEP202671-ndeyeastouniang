package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.LignePanier;

public interface PanierDao {

    /** Renvoie l'id du panier du client ; le crée s'il n'existe pas encore. */
    Long idPanierDuClient(Connection cnx, Long clientId) throws SQLException;

    /** Lignes du panier, chacune avec son offre (prix, stock…) déjà chargée. */
    List<LignePanier> listerLignes(Connection cnx, Long panierId) throws SQLException;

    Optional<LignePanier> trouverLigne(Connection cnx, Long panierId, Long offreId) throws SQLException;

    void ajouterLigne(Connection cnx, Long panierId, Long offreId, int quantite) throws SQLException;

    void changerQuantite(Connection cnx, Long ligneId, int quantite) throws SQLException;

    void supprimerLigne(Connection cnx, Long panierId, Long offreId) throws SQLException;

    void vider(Connection cnx, Long panierId) throws SQLException;
}
