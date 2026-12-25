package sn.isep.marche.service;

/**
 * Une donnée saisie n'est pas valide.
 *
 * Exemples : champ vide, prix ou quantité négatifs, note hors de 1 à 5, e-mail mal écrit.
 *
 * Elle hérite de ServiceException : l'interface l'attrape comme les autres erreurs
 * métier et affiche son message à l'utilisateur.
 */
public class DonneeInvalideException extends ServiceException {

    public DonneeInvalideException(String message) {
        super(message);
    }
}
