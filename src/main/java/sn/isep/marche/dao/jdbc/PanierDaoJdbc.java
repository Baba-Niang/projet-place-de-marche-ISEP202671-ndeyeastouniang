package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.PanierDao;
import sn.isep.marche.modele.LignePanier;

public class PanierDaoJdbc implements PanierDao {

    @Override
    public Long idPanierDuClient(Connection cnx, Long clientId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT id FROM panier WHERE client_id = ?")) {
            ps.setLong(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id");
                }
            }
        }
        // pas encore de panier : on le crée
        try (PreparedStatement ps = cnx.prepareStatement("INSERT INTO panier (client_id) VALUES (?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, clientId);
            ps.executeUpdate();
            return Outils.idGenere(ps);
        }
    }

    @Override
    public List<LignePanier> listerLignes(Connection cnx, Long panierId) throws SQLException {
        // jointure : chaque ligne arrive avec son offre, en une seule requête
        String sql = "SELECT lp.id AS ligne_id, lp.panier_id, lp.quantite, o.* "
                   + "FROM ligne_panier lp JOIN offre o ON o.id = lp.offre_id "
                   + "WHERE lp.panier_id = ? ORDER BY lp.id";
        List<LignePanier> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LignePanier lp = new LignePanier(rs.getLong("ligne_id"), rs.getLong("panier_id"),
                            rs.getLong("id"), rs.getInt("quantite"));
                    lp.setOffre(OffreDaoJdbc.lire(rs));
                    liste.add(lp);
                }
            }
        }
        return liste;
    }

    @Override
    public Optional<LignePanier> trouverLigne(Connection cnx, Long panierId, Long offreId) throws SQLException {
        String sql = "SELECT * FROM ligne_panier WHERE panier_id = ? AND offre_id = ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            ps.setLong(2, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new LignePanier(rs.getLong("id"), rs.getLong("panier_id"),
                        rs.getLong("offre_id"), rs.getInt("quantite")));
            }
        }
    }

    @Override
    public void ajouterLigne(Connection cnx, Long panierId, Long offreId, int quantite) throws SQLException {
        String sql = "INSERT INTO ligne_panier (panier_id, offre_id, quantite) VALUES (?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            ps.setLong(2, offreId);
            ps.setInt(3, quantite);
            ps.executeUpdate();
        }
    }

    @Override
    public void changerQuantite(Connection cnx, Long ligneId, int quantite) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE ligne_panier SET quantite = ? WHERE id = ?")) {
            ps.setInt(1, quantite);
            ps.setLong(2, ligneId);
            ps.executeUpdate();
        }
    }

    @Override
    public void supprimerLigne(Connection cnx, Long panierId, Long offreId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "DELETE FROM ligne_panier WHERE panier_id = ? AND offre_id = ?")) {
            ps.setLong(1, panierId);
            ps.setLong(2, offreId);
            ps.executeUpdate();
        }
    }

    @Override
    public void vider(Connection cnx, Long panierId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("DELETE FROM ligne_panier WHERE panier_id = ?")) {
            ps.setLong(1, panierId);
            ps.executeUpdate();
        }
    }
}
