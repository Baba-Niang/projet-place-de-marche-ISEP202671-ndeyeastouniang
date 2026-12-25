package sn.isep.marche.service;

/**
 * L'utilisateur n'a pas le droit de faire cette action (RG-15).
 *
 * Exemples : pas connecté, mauvais rôle, ou il touche à la commande, l'offre ou
 * la sous-commande d'un autre.
 *
 * Elle hérite de ServiceException : l'interface l'attrape comme les autres erreurs
 * métier et affiche son message à l'utilisateur.
 */
public class AccesRefuseException extends ServiceException {

    public AccesRefuseException(String message) {
        super(message);
    }
}
