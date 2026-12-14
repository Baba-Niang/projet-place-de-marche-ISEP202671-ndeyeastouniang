package sn.isep.marche.service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Properties;
import sn.isep.marche.modele.Utilisateur;

/**
 * Prépare une base À PART pour les tests : marche_test.
 * Avant chaque test, on rejoue base_marche.sql dans marche_test :
 * chaque test part des mêmes données (Awa, Modou, Fatou…) et
 * la vraie base « marche » n'est jamais touchée.
 */
final class BaseDeTest {

    private static final String NOM_BASE_TEST = "marche_test";

    private BaseDeTest() {
    }

    static void reinitialiser() throws Exception {
        Properties config = new Properties();
        try (InputStream in = BaseDeTest.class.getResourceAsStream("/config.properties")) {
            config.load(in);
        }
        // jdbc:mysql://localhost:3306/marche?...  ->  jdbc:mysql://localhost:3306/marche_test?...
        String urlTest = config.getProperty("db.url").replaceFirst("/marche(\\?|$)", "/" + NOM_BASE_TEST + "$1");
        if (!urlTest.contains(NOM_BASE_TEST)) {
            throw new IllegalStateException("db.url doit se terminer par /marche pour lancer les tests");
        }
        String urlServeur = urlTest.replaceFirst("/" + NOM_BASE_TEST, "/");

        String script;
        try (InputStream in = BaseDeTest.class.getResourceAsStream("/sql/base_marche.sql")) {
            script = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        script = script.replace("\r", "")
                .replaceAll("(?m)^DROP DATABASE IF EXISTS marche;", "DROP DATABASE IF EXISTS " + NOM_BASE_TEST + ";")
                .replaceAll("(?m)^CREATE DATABASE marche ", "CREATE DATABASE " + NOM_BASE_TEST + " ")
                .replaceAll("(?m)^USE marche;", "USE " + NOM_BASE_TEST + ";")
                .replaceAll(" COLLATE \\w+", "")                 // collation par défaut du serveur
                .replaceAll("(?m)^\\s*--.*$", "")                // lignes de commentaire
                .replaceAll("(?m)\\s+--\\s.*$", "");             // commentaires en fin de ligne

        try (Connection cnx = DriverManager.getConnection(urlServeur,
                config.getProperty("db.user"), config.getProperty("db.password"));
             Statement st = cnx.createStatement()) {
            for (String requete : script.split(";\\s*\\n")) {
                if (!requete.isBlank()) {
                    st.execute(requete);
                }
            }
        }
        // à partir d'ici, ConnexionBD.getConnection() ouvre marche_test
        System.setProperty("db.url", urlTest);
    }

    /** Raccourci : se connecter avec un compte de test (mot de passe passer123). */
    static Utilisateur compte(String email) {
        return new AuthService().connecter(email, "passer123");
    }
}
