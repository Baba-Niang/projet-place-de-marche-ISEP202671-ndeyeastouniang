package sn.isep.marche.service;

/**
 * L'élément demandé n'existe pas en base.
 *
 * Exemples : commande, offre, produit, adresse, colis… introuvable.
 *
 * Elle hérite de ServiceException : l'interface l'attrape comme les autres erreurs
 * métier et affiche son message à l'utilisateur.
 */
public class IntrouvableException extends ServiceException {

    public IntrouvableException(String message) {
        super(message);
    }
}
