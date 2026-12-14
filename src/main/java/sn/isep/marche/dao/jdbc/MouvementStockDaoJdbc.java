package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.TypeMouvement;

public class MouvementStockDaoJdbc implements MouvementStockDao {

    @Override
    public void enregistrer(Connection cnx, Long offreId, TypeMouvement type, int quantite, String motif)
            throws SQLException {
        String sql = "INSERT INTO mouvement_stock (offre_id, type, quantite, motif) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            ps.setString(2, type.name());
            ps.setInt(3, quantite);
            ps.setString(4, motif);
            ps.executeUpdate();
        }
    }

    @Override
    public List<MouvementStock> listerParOffre(Connection cnx, Long offreId) throws SQLException {
        String sql = "SELECT * FROM mouvement_stock WHERE offre_id = ? ORDER BY date_mouvement DESC, id DESC";
        List<MouvementStock> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new MouvementStock(rs.getLong("id"), rs.getLong("offre_id"),
                            TypeMouvement.valueOf(rs.getString("type")), Outils.date(rs, "date_mouvement"),
                            rs.getInt("quantite"), rs.getString("motif")));
                }
            }
        }
        return liste;
    }
}
