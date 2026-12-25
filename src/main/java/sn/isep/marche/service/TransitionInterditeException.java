package sn.isep.marche.service;

/**
 * Le changement de statut demandé n'est pas permis (RG-06, RG-11, RG-13).
 *
 * Exemples : sauter une étape (PAYEE -> EXPEDIEE), annuler un colis déjà expédié,
 * payer une commande expirée, suspendre une boutique qui n'est pas validée.
 *
 * Elle hérite de ServiceException : l'interface l'attrape comme les autres erreurs
 * métier et affiche son message à l'utilisateur.
 */
public class TransitionInterditeException extends ServiceException {

    public TransitionInterditeException(String message) {
        super(message);
    }
}
