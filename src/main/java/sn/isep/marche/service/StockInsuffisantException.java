package sn.isep.marche.service;

/**
 * Le stock disponible d'une offre ne suffit pas (RG-03, RG-04, RG-07).
 *
 * Exemples : on veut réserver, ajouter au panier ou retirer plus que ce qui reste.
 *
 * Elle hérite de ServiceException : l'interface l'attrape comme les autres erreurs
 * métier et affiche son message à l'utilisateur.
 */
public class StockInsuffisantException extends ServiceException {

    public StockInsuffisantException(String message) {
        super(message);
    }
}
