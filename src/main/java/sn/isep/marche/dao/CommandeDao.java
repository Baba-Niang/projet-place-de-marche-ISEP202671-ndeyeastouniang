package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.StatutCommande;

public interface CommandeDao {

    /** Insère la commande, lui donne son id puis son numéro (CMD-2026-000001). */
    void creer(Connection cnx, Commande c) throws SQLException;

    Optional<Commande> trouverParId(Connection cnx, Long id) throws SQLException;

    List<Commande> listerParClient(Connection cnx, Long clientId) throws SQLException;

    /** Commandes EN_ATTENTE créées avant cette date (RG-06). */
    List<Commande> listerEnAttenteAvant(Connection cnx, LocalDateTime limite) throws SQLException;

    void changerStatut(Connection cnx, Long id, StatutCommande statut) throws SQLException;

    /**
     * Change le statut SEULEMENT s'il vaut encore « attendu ».
     * Évite qu'une commande soit à la fois payée et expirée.
     */
    boolean changerStatutSi(Connection cnx, Long id, StatutCommande attendu, StatutCommande nouveau)
            throws SQLException;
}
