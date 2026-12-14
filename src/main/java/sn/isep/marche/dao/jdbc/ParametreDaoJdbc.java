package sn.isep.marche.dao.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import sn.isep.marche.dao.ParametreDao;

public class ParametreDaoJdbc implements ParametreDao {

    /** Taux utilisé si ni la boutique ni la catégorie n'ont de taux (10 %). */
    private static final BigDecimal TAUX_DE_SECOURS = new BigDecimal("0.1000");

    @Override
    public BigDecimal tauxParDefaut(Connection cnx) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "SELECT taux_defaut FROM parametre_plateforme ORDER BY id LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal("taux_defaut") : TAUX_DE_SECOURS;
        }
    }
}
