package sn.isep.marche.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class ConnexionBD {

    // Le fichier est lu UNE SEULE FOIS, au premier usage de la classe
    private static final Properties CONFIG = chargerConfig();

    private static Properties chargerConfig() {
        Properties props = new Properties();
        try (InputStream input = ConnexionBD.class.getResourceAsStream("/config.properties")) {
            if (input == null) {
                throw new IllegalStateException("Fichier config.properties introuvable !");
            }
            props.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Erreur de lecture du fichier config.properties", e);
        }
        return props;
    }

    public static Connection getConnection() throws SQLException {
        // Les tests peuvent donner une autre adresse (base marche_test) avec System.setProperty("db.url", ...)
        String url = System.getProperty("db.url", CONFIG.getProperty("db.url"));
        return DriverManager.getConnection(
                url,
                CONFIG.getProperty("db.user"),
                CONFIG.getProperty("db.password"));
    }
}