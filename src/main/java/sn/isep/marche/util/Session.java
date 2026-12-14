package sn.isep.marche.util;

import sn.isep.marche.modele.Utilisateur;

/**
 * La session de l'application : qui est connecté en ce moment.
 * L'écran de connexion la remplit, le bouton « Déconnexion » la vide.
 */
public final class Session {

    private static Utilisateur utilisateurConnecte;

    private Session() {
    }

    public static Utilisateur getUtilisateur() {
        return utilisateurConnecte;
    }

    public static void ouvrir(Utilisateur utilisateur) {
        utilisateurConnecte = utilisateur;
    }

    public static void fermer() {
        utilisateurConnecte = null;
    }

    public static boolean estConnecte() {
        return utilisateurConnecte != null;
    }
}
