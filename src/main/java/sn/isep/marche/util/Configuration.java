package sn.isep.marche.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Lit config.properties une seule fois.
 * Une valeur peut être remplacée au lancement par -Dnom=valeur
 * (c'est ce que font les tests et les mesures de performance).
 */
public final class Configuration {

    private static final Properties FICHIER = charger();

    private Configuration() {
    }

    private static Properties charger() {
        Properties props = new Properties();
        try (InputStream in = Configuration.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                throw new IllegalStateException("Fichier config.properties introuvable !");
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
