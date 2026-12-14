package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;

public class BoutiqueDaoJdbc implements BoutiqueDao {

    @Override
    public void creer(Connection cnx, Boutique b) throws SQLException {
        String sql = "INSERT INTO boutique (vendeur_id, nom, description, type_reversement, "
                   + "coordonnees_reversement, statut, taux_commission) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, b.getVendeurId());
            ps.setString(2, b.getNom());
            ps.setString(3, b.getDescription());
            ps.setString(4, b.getTypeReversement());
            ps.setString(5, b.getCoordonneesReversement());
            ps.setString(6, b.getStatut().name());
            ps.setBigDecimal(7, b.getTauxCommission());   // peut être null
            ps.executeUpdate();
            b.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<Boutique> trouverParId(Connection cnx, Long id) throws SQLException {
        return trouverUne(cnx, "SELECT * FROM boutique WHERE id = ?", id);
    }

    @Override
    public Optional<Boutique> trouverParVendeur(Connection cnx, Long vendeurId) throws SQLException {
        return trouverUne(cnx, "SELECT * FROM boutique WHERE vendeur_id = ?", vendeurId);
    }

    @Override
    public List<Boutique> listerParStatut(Connection cnx, StatutBoutique statut) throws SQLException {
        List<Boutique> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM boutique WHERE statut = ? ORDER BY nom")) {
            ps.setString(1, statut.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public void changerStatut(Connection cnx, Long id, StatutBoutique statut) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE boutique SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Optional<Boutique> trouverUne(Connection cnx, String sql, Long valeur) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, valeur);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    private Boutique lire(ResultSet rs) throws SQLException {
        return new Boutique(rs.getLong("id"), rs.getLong("vendeur_id"), rs.getString("nom"),
                rs.getString("description"), rs.getString("type_reversement"),
                rs.getString("coordonnees_reversement"),
                StatutBoutique.valueOf(rs.getString("statut")),
                rs.getBigDecimal("taux_commission"));   // null si pas de taux propre
    }
}
