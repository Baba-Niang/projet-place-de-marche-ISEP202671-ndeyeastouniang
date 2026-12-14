package sn.isep.marche.dao.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.LigneReleve;
import sn.isep.marche.modele.LigneCommande;

public class LigneCommandeDaoJdbc implements LigneCommandeDao {

    @Override
    public void creer(Connection cnx, LigneCommande l) throws SQLException {
        String sql = "INSERT INTO ligne_commande (sous_commande_id, offre_id, prix_unitaire, quantite, sous_total, "
                   + "taux_commission, montant_commission, montant_net) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, l.getSousCommandeId());
            ps.setLong(2, l.getOffreId());
            ps.setBigDecimal(3, l.getPrixUnitaire());     // prix figé (RG-05)
            ps.setInt(4, l.getQuantite());
            ps.setBigDecimal(5, l.getSousTotal());
            ps.setBigDecimal(6, l.getTauxCommission());
            ps.setBigDecimal(7, l.getMontantCommission());
            ps.setBigDecimal(8, l.getMontantNet());
            ps.executeUpdate();
            l.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<LigneCommande> trouverParId(Connection cnx, Long id) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM ligne_commande WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<LigneCommande> listerParSousCommande(Connection cnx, Long sousCommandeId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "SELECT * FROM ligne_commande WHERE sous_commande_id = ? ORDER BY id")) {
            ps.setLong(1, sousCommandeId);
            return lireListe(ps);
        }
    }

    @Override
    public List<LigneCommande> listerParCommande(Connection cnx, Long commandeId) throws SQLException {
        String sql = "SELECT lc.* FROM ligne_commande lc "
                   + "JOIN sous_commande sc ON sc.id = lc.sous_commande_id "
                   + "WHERE sc.commande_id = ? ORDER BY lc.id";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, commandeId);
            return lireListe(ps);
        }
    }

    @Override
    public BigDecimal[] totauxBoutique(Connection cnx, Long boutiqueId, LocalDate debut, LocalDate fin)
            throws SQLException {
        // SUM fait l'addition côté MySQL ; COALESCE remplace NULL (aucune vente) par 0
        String sql = "SELECT COALESCE(SUM(lc.sous_total), 0)         AS brut, "
                   + "       COALESCE(SUM(lc.montant_commission), 0) AS commissions, "
                   + "       COALESCE(SUM(lc.montant_net), 0)        AS net "
                   + "FROM ligne_commande lc "
                   + "JOIN sous_commande sc ON sc.id = lc.sous_commande_id "
                   + "JOIN commande c       ON c.id = sc.commande_id "
                   + "WHERE sc.boutique_id = ? AND c.statut IN ('PAYEE', 'LIVREE') "
                   + "  AND sc.statut <> 'ANNULEE' "
                   + "  AND DATE(c.date_creation) BETWEEN ? AND ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            ps.setDate(2, Date.valueOf(debut));
            ps.setDate(3, Date.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new BigDecimal[] {
                    rs.getBigDecimal("brut"), rs.getBigDecimal("commissions"), rs.getBigDecimal("net")
                };
            }
        }
    }

    /** Partie commune : lignes vendues (commande payée ou livrée, sous-commande non annulée). */
    private static final String VENDUES =
            "FROM ligne_commande lc "
          + "JOIN sous_commande sc ON sc.id = lc.sous_commande_id "
          + "JOIN commande c       ON c.id = sc.commande_id "
          + "WHERE c.statut IN ('PAYEE', 'LIVREE') AND sc.statut <> 'ANNULEE' "
          + "  AND DATE(c.date_creation) BETWEEN ? AND ? ";

    @Override
    public List<LigneReleve> lignesBoutique(Connection cnx, Long boutiqueId, LocalDate debut, LocalDate fin)
            throws SQLException {
        String sql = "SELECT c.numero, c.date_creation, p.nom AS produit, lc.quantite, lc.sous_total, "
                   + "lc.montant_commission, lc.montant_net "
                   + VENDUES.replace("FROM ligne_commande lc ",
                        "FROM ligne_commande lc JOIN offre o ON o.id = lc.offre_id JOIN produit p ON p.id = o.produit_id ")
                   + "AND sc.boutique_id = ? ORDER BY c.date_creation, lc.id";
        List<LigneReleve> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(debut));
            ps.setDate(2, Date.valueOf(fin));
            ps.setLong(3, boutiqueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new LigneReleve(rs.getString("numero"), Outils.date(rs, "date_creation"),
                            rs.getString("produit"), rs.getInt("quantite"), rs.getBigDecimal("sous_total"),
                            rs.getBigDecimal("montant_commission"), rs.getBigDecimal("montant_net")));
                }
            }
        }
        return liste;
    }

    @Override
    public BigDecimal commissionsPlateforme(Connection cnx, LocalDate debut, LocalDate fin) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT COALESCE(SUM(lc.montant_commission), 0) " + VENDUES)) {
            ps.setDate(1, Date.valueOf(debut));
            ps.setDate(2, Date.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    private List<LigneCommande> lireListe(PreparedStatement ps) throws SQLException {
        List<LigneCommande> liste = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(lire(rs));
            }
        }
        return liste;
    }

    private LigneCommande lire(ResultSet rs) throws SQLException {
        LigneCommande l = new LigneCommande(rs.getLong("id"), rs.getLong("sous_commande_id"),
                rs.getLong("offre_id"), rs.getBigDecimal("prix_unitaire"), rs.getInt("quantite"),
                rs.getBigDecimal("taux_commission"));
        // on garde les montants enregistrés (ceux de la facture), pas un nouveau calcul
        l.setSousTotal(rs.getBigDecimal("sous_total"));
        l.setMontantCommission(rs.getBigDecimal("montant_commission"));
        l.setMontantNet(rs.getBigDecimal("montant_net"));
        return l;
    }
}
