package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import sn.isep.marche.dao.AvisDao;
import sn.isep.marche.modele.Avis;

public class AvisDaoJdbc implements AvisDao {

    @Override
    public void creer(Connection cnx, Avis a) throws SQLException {
        String sql = "INSERT INTO avis (ligne_commande_id, client_id, note, commentaire) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, a.getLigneCommandeId());
            ps.setLong(2, a.getClientId());
            ps.setInt(3, a.getNote());
            ps.setString(4, a.getCommentaire());
            ps.executeUpdate();
            a.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public boolean existePourLigne(Connection cnx, Long ligneCommandeId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT 1 FROM avis WHERE ligne_commande_id = ?")) {
            ps.setLong(1, ligneCommandeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
