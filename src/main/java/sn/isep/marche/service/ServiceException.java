package sn.isep.marche.service;

/**
 * Erreur métier : une règle n'est pas respectée (stock insuffisant, mauvais rôle…).
 * Le message est en français, prêt à être affiché à l'utilisateur dans l'interface.
 */
public class ServiceException extends RuntimeException {

    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
