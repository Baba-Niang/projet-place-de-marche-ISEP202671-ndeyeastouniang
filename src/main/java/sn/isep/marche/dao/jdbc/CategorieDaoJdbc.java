package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.CategorieDao;
import sn.isep.marche.modele.Categorie;

public class CategorieDaoJdbc implements CategorieDao {

    @Override
    public void creer(Connection cnx, Categorie c) throws SQLException {
        String sql = "INSERT INTO categorie (nom, description, parent_id, taux_commission) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getNom());
            ps.setString(2, c.getDescription());
            if (c.getParentId() == null) {
                ps.setNull(3, Types.BIGINT);          // catégorie de premier niveau
            } else {
                ps.setLong(3, c.getParentId());
            }
            ps.setBigDecimal(4, c.getTauxCommission());
            ps.executeUpdate();
            c.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<Categorie> trouverParId(Connection cnx, Long id) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM categorie WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Categorie> listerToutes(Connection cnx) throws SQLException {
        List<Categorie> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM categorie ORDER BY nom");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(lire(rs));
            }
        }
        return liste;
    }

    private Categorie lire(ResultSet rs) throws SQLException {
        return new Categorie(rs.getLong("id"), rs.getString("nom"), rs.getString("description"),
                Outils.longOuNull(rs, "parent_id"), rs.getBigDecimal("taux_commission"));
    }
}
