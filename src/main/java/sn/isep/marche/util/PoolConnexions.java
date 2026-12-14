package sn.isep.marche.util;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pool de connexions écrit à la main.
 *
 * Sans pool : chaque action ouvre une connexion MySQL (lent : réseau + mot de passe)
 *             puis la ferme.
 * Avec pool : on ouvre N connexions UNE fois au démarrage, on les range dans une file.
 *             Une action en EMPRUNTE une, puis la REND. Personne ne la ferme.
 *
 * BlockingQueue = une file qui sait faire attendre : si les N connexions sont prises,
 * le thread suivant attend qu'une soit rendue (au lieu de planter).
 */
public class PoolConnexions {

    private static final int ATTENTE_MAX_SECONDES = 10;

    private final BlockingQueue<Connection> file;
    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public PoolConnexions(String url, String utilisateur, String motDePasse, int taille) throws SQLException {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
        this.file = new ArrayBlockingQueue<>(taille);
        for (int i = 0; i < taille; i++) {
            file.add(nouvelleConnexion());
        }
    }

    /**
     * Prend une connexion libre (attend si toutes sont occupées).
     * On rend une « enveloppe » : tout passe à la vraie connexion, SAUF close()
     * qui la remet dans le pool au lieu de la fermer. Ainsi un simple
     * try (Connection cnx = ...) { } rend toujours la connexion, même en cas d'erreur.
     */
    public Connection emprunter() throws SQLException {
        Connection vraie = prendreDansLaFile();
        AtomicBoolean rendue = new AtomicBoolean(false);
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class}, (enveloppe, methode, arguments) -> {
                    if (methode.getName().equals("close")) {
                        if (rendue.compareAndSet(false, true)) {   // rendue une seule fois
                            rendre(vraie);
                        }
                        return null;
                    }
                    if (methode.getName().equals("isClosed") && rendue.get()) {
                        return true;
                    }
                    try {
                        return methode.invoke(vraie, arguments);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();                         // l'erreur SQL d'origine
                    }
                });
    }

    private Connection prendreDansLaFile() throws SQLException {
        try {
            Connection cnx = file.poll(ATTENTE_MAX_SECONDES, TimeUnit.SECONDS);
            if (cnx == null) {
                throw new SQLException("Aucune connexion libre après " + ATTENTE_MAX_SECONDES + " s");
            }
            if (!cnx.isValid(2)) {                 // connexion coupée par MySQL : on la remplace
                cnx = nouvelleConnexion();
            }
            return cnx;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Attente interrompue", e);
        }
    }

    /** Remet la connexion dans la file, propre, pour le suivant. */
    private void rendre(Connection cnx) {
        try {
            if (cnx.isClosed()) {
                cnx = nouvelleConnexion();          // quelqu'un l'a fermée : on en refait une
            } else if (!cnx.getAutoCommit()) {
                cnx.rollback();                    // rien ne doit traîner d'une transaction
                cnx.setAutoCommit(true);
            }
            file.offer(cnx);
        } catch (SQLException e) {
            // connexion inutilisable : on tente d'en remettre une neuve
            try {
                file.offer(nouvelleConnexion());
            } catch (SQLException ignore) {
                // le pool aura une connexion de moins
            }
        }
    }

    public String getUrl() {
        return url;
    }

    public int connexionsLibres() {
        return file.size();
    }

    /** Ferme tout (fin de programme ou changement de base). */
    public void fermer() {
        Connection cnx;
        while ((cnx = file.poll()) != null) {
            try {
                cnx.close();
            } catch (SQLException ignore) {
                // déjà fermée
            }
        }
    }

    private Connection nouvelleConnexion() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }
}
