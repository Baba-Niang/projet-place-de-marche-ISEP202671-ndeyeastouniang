package sn.isep.marche.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Lit config.properties une seule fois (fichier externe d'abord, voir charger()).
 * Une valeur peut être remplacée au lancement par -Dnom=valeur
 * (c'est ce que font les tests et les mesures de performance).
 */
public final class Configuration {

    private static final Properties FICHIER = charger();

    private Configuration() {
    }

    /**
     * Où chercher config.properties, dans cet ordre :
     *   1. le fichier donné au lancement : java -Dconfig=C:\chemin\config.properties -jar ...
     *   2. config.properties dans le dossier d'où on lance l'application (déploiement)
     *   3. config.properties dans src/main/resources (développement)
     */
    private static Properties charger() {
        Properties props = new Properties();
        Path externe = Path.of(System.getProperty("config", "config.properties"));
        try (InputStream in = Files.exists(externe)
                ? Files.newInputStream(externe)
                : Configuration.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                throw new IllegalStateException("Fichier config.properties introuvable ! "
                        + "Placez-le à côté du jar ou dans src/main/resources.");
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Erreur de lecture du fichier config.properties", e);
        }
        return props;
    }

    /** Valeur de -Dnom=... si elle existe, sinon celle du fichier, sinon la valeur par défaut. */
    public static String lire(String nom, String parDefaut) {
        return System.getProperty(nom, FICHIER.getProperty(nom, parDefaut));
    }

    public static boolean poolActif() {
        return Boolean.parseBoolean(lire("pool.actif", "true"));
    }

    public static boolean cacheActif() {
        return Boolean.parseBoolean(lire("cache.actif", "true"));
    }

    public static int taillePool() {
        return Integer.parseInt(lire("pool.taille", "10").trim());
    }
}
