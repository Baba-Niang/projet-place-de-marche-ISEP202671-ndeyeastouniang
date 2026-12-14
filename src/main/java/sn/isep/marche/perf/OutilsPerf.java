package sn.isep.marche.perf;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import sn.isep.marche.util.Configuration;

/**
 * Outils communs au peuplement et à l'injecteur.
 * Les mesures se font sur une base À PART : marche_perf (la base « marche » n'est jamais touchée).
 */
final class OutilsPerf {

    static final String BASE = "marche_perf";

    private OutilsPerf() {
    }

    /** Adresse de marche_perf, avec rewriteBatchedStatements (accélère executeBatch avec MySQL). */
    static String urlPerf() {
        String url = Configuration.lire("db.url", null);
        String sansBase = url.replaceFirst("/marche(\\?|$)", "/" + BASE + "$1");
        if (!sansBase.contains(BASE)) {
            throw new IllegalStateException("db.url doit se terminer par /marche");
        }
        return sansBase + (sansBase.contains("?") ? "&" : "?") + "rewriteBatchedStatements=true";
    }

    /** Toutes les connexions de l'application iront vers marche_perf. */
    static void utiliserBasePerf() {
        System.setProperty("db.url", urlPerf());
    }

    static Connection connexionDirecte() throws SQLException {
        return DriverManager.getConnection(urlPerf(), Configuration.lire("db.user", null),
                Configuration.lire("db.password", ""));
    }

    /** Recrée marche_perf à partir de base_marche.sql (tables + petites données de départ). */
    static void recreerBase() throws Exception {
        String script;
        try (InputStream in = OutilsPerf.class.getResourceAsStream("/sql/base_marche.sql")) {
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        script = script.replace("\r", "")
                .replaceAll("(?m)^DROP DATABASE IF EXISTS marche;", "DROP DATABASE IF EXISTS " + BASE + ";")
                .replaceAll("(?m)^CREATE DATABASE marche ", "CREATE DATABASE " + BASE + " ")
                .replaceAll("(?m)^USE marche;", "USE " + BASE + ";")
                .replaceAll(" COLLATE \\w+", "")
                .replaceAll("(?m)^\\s*--.*$", "")
                .replaceAll("(?m)\\s+--\\s.*$", "");
        String urlServeur = urlPerf().replaceFirst("/" + BASE, "/");
        try (Connection cnx = DriverManager.getConnection(urlServeur, Configuration.lire("db.user", null),
                Configuration.lire("db.password", ""));
             Statement st = cnx.createStatement()) {
            for (String requete : script.split(";\\s*\\n")) {
                if (!requete.isBlank()) {
                    st.execute(requete);
                }
            }
        }
    }

    /** Liste d'ids d'une requête « SELECT id ... ». */
    static List<Long> ids(Connection cnx, String sql) throws SQLException {
        List<Long> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(rs.getLong(1));
            }
        }
        return liste;
    }

    static long nombre(Connection cnx, String sql) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
