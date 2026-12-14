package sn.isep.marche.dao.jdbc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/** Petites aides partagées par toutes les classes JDBC. */
final class Outils {

    private Outils() {
    }

    /** Après un INSERT : lit l'id que MySQL a donné (AUTO_INCREMENT). */
    static Long idGenere(PreparedStatement ps) throws SQLException {
        try (ResultSet cles = ps.getGeneratedKeys()) {
            if (cles.next()) {
                return cles.getLong(1);
            }
            throw new SQLException("Aucun id généré");
        }
    }

    /** DATETIME SQL -> LocalDateTime Java (null reste null). */
    static LocalDateTime date(ResultSet rs, String colonne) throws SQLException {
        Timestamp t = rs.getTimestamp(colonne);
        return (t == null) ? null : t.toLocalDateTime();
    }

    /** BIGINT qui peut être NULL -> Long (getLong renverrait 0 au lieu de null). */
    static Long longOuNull(ResultSet rs, String colonne) throws SQLException {
        long v = rs.getLong(colonne);
        return rs.wasNull() ? null : v;
    }
}
