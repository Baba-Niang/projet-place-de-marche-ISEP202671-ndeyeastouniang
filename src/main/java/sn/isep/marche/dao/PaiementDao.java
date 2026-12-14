package sn.isep.marche.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutPaiement;

public interface PaiementDao {

    void creer(Connection cnx, Paiement p) throws SQLException;

    /** Sert à l'idempotence (RG-10) : a-t-on déjà vu cette référence ? */
    Optional<Paiement> trouverParReference(Connection cnx, String reference) throws SQLException;

    /** Dernier paiement d'une commande. */
    Optional<Paiement> trouverParCommande(Connection cnx, Long commandeId) throws SQLException;

    /**
     * Change le statut SEULEMENT s'il est encore EN_ATTENTE.
     * Vrai la première fois, faux les fois suivantes : c'est ce qui rend
     * la confirmation idempotente (RG-10).
     */
    boolean changerStatutSiEnAttente(Connection cnx, Long id, StatutPaiement statut) throws SQLException;

    void changerStatut(Connection cnx, Long id, StatutPaiement statut) throws SQLException;
}
