package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutSousCommande;

public class SousCommandeDaoJdbc implements SousCommandeDao {

    @Override
    public void creer(Connection cnx, SousCommande sc) throws SQLException {
        String sql = "INSERT INTO sous_commande (commande_id, boutique_id, statut, montant_total) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, sc.getCommandeId());
            ps.setLong(2, sc.getBoutiqueId());
            ps.setString(3, sc.getStatut().name());
            ps.setBigDecimal(4, sc.getMontantTotal());
            ps.executeUpdate();
            sc.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<SousCommande> trouverParId(Connection cnx, Long id) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM sous_commande WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<SousCommande> listerParCommande(Connection cnx, Long commandeId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "SELECT * FROM sous_commande WHERE commande_id = ? ORDER BY id")) {
            ps.setLong(1, commandeId);
            return lireListe(ps);
        }
    }

    @Override
    public List<SousCommande> listerParBoutique(Connection cnx, Long boutiqueId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "SELECT * FROM sous_commande WHERE boutique_id = ? ORDER BY id DESC")) {
            ps.setLong(1, boutiqueId);
            return lireListe(ps);
        }
    }

    @Override
    public void changerStatut(Connection cnx, Long id, StatutSousCommande statut) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE sous_commande SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private List<SousCommande> lireListe(PreparedStatement ps) throws SQLException {
        List<SousCommande> liste = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(lire(rs));
            }
        }
        return liste;
    }

    private SousCommande lire(ResultSet rs) throws SQLException {
        return new SousCommande(rs.getLong("id"), rs.getLong("commande_id"), rs.getLong("boutique_id"),
                StatutSousCommande.valueOf(rs.getString("statut")), rs.getBigDecimal("montant_total"));
    }
}
