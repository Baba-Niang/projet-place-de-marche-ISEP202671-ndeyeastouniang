package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.modele.LigneCommande;

public interface LigneCommandeDao {

    void creer(Connection cnx, LigneCommande l) throws SQLException;

    Optional<LigneCommande> trouverParId(Connection cnx, Long id) throws SQLException;

    List<LigneCommande> listerParSousCommande(Connection cnx, Long sousCommandeId) throws SQLException;

    /** Toutes les lignes d'une commande (toutes boutiques confondues). */
    List<LigneCommande> listerParCommande(Connection cnx, Long commandeId) throws SQLException;

    /**
     * Totaux d'une boutique sur une période, commandes payées ou livrées (EF-23).
     * Renvoie [brut, commissions, net].
     */
    BigDecimal[] totauxBoutique(Connection cnx, Long boutiqueId, LocalDate debut, LocalDate fin) throws SQLException;
}
