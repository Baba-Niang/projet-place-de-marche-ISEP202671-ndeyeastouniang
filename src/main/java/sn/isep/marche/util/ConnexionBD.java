package sn.isep.marche.util;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.InputStream;
import java.io.IOException;
import java.util.Properties;
public class ConnexionBD {
    public static Connection getConnection() throws SQLException {
// creation d'un objet properties et récupération du fichier depuis les ressources du projet
        Properties props = new Properties();
        try (InputStream input = ConnexionBD.class.getResourceAsStream("/config.properties")) {

            if (input == null) {
                throw new IllegalStateException("Fichier config.properties introuvable !");
            }

            props.load(input);

        } catch (IOException e) {
            throw new IllegalStateException("Erreur de lecture du fichier config.properties", e);
        }

        // Récupération des infos neccessaire à la connexion
        String url = props.getProperty("config.url");
        String utilisateur = props.getProperty("config.username");
        String motDePasse = props.getProperty("config.password");

        // Établissement de la connexion
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    // tester dans le main
    public static void main(String[] args) {

        try (Connection conn = getConnection()) {

            System.out.println("Connexion à la base de données réussie !");

        } catch (SQLException | IllegalStateException e) {

            System.err.println("Erreur : " + e.getMessage());
        }
    }
    
}
