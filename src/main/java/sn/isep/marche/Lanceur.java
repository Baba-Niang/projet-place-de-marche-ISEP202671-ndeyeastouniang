package sn.isep.marche;

/**
 * Point d'entrée du jar exécutable (java -jar place-de-marche.jar).
 *
 * Pourquoi pas directement App ? Quand JavaFX est DANS le jar (et non installé à part),
 * Java refuse de démarrer une classe qui hérite de Application. On passe donc par
 * cette petite classe « normale » qui appelle App.main.
 */
public class Lanceur {

    public static void main(String[] args) {
        App.main(args);
    }
}
