package sn.isep.marche.service;

import sn.isep.marche.modele.Utilisateur;

/**
 * Petites vérifications utilisées au début de chaque méthode de service :
 * « qui demande ? » et « a-t-il le droit ? » (RG-15).
 */
final class Controle {

    private Controle() {
    }

    /** Refuse si personne n'est connecté ou si le rôle n'est pas le bon. */
    static void exigerRole(Utilisateur u, String role) {
        if (u == null || u.getId() == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        if (!role.equals(u.getRole())) {
            throw new AccesRefuseException("Action réservée au rôle " + role + ".");
        }
    }

    /** Refuse un texte vide. */
    static void exigerTexte(String valeur, String nomChamp) {
        if (valeur == null || valeur.isBlank()) {
            throw new DonneeInvalideException("Le champ « " + nomChamp + " » est obligatoire.");
        }
    }

    /** Refuse une quantité nulle ou négative. */
    static void exigerPositif(int valeur, String nomChamp) {
        if (valeur <= 0) {
            throw new DonneeInvalideException("« " + nomChamp + " » doit être supérieur à 0.");
        }
    }
}
