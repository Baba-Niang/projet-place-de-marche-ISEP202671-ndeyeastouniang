package sn.isep.marche.service;

import sn.isep.marche.dao.UtilisateurDao;
import sn.isep.marche.dao.jdbc.UtilisateurDaoJdbc;
import sn.isep.marche.modele.Client;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.MotDePasseUtil;
import sn.isep.marche.util.Session;

/** EF-01 : inscription d'un client et connexion. */
public class AuthService {

    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();

    public Client inscrireClient(String prenom, String nom, String email, String telephone, String motDePasse) {
        Controle.exigerTexte(prenom, "Prénom");
        Controle.exigerTexte(nom, "Nom");
        Controle.exigerTexte(email, "E-mail");
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new DonneeInvalideException("Adresse e-mail invalide.");
        }
        if (motDePasse == null || motDePasse.length() < 6) {
            throw new DonneeInvalideException("Le mot de passe doit faire au moins 6 caractères.");
        }
        String emailPropre = email.trim().toLowerCase();

        return Transaction.executer(cnx -> {
            if (utilisateurDao.trouverParEmail(cnx, emailPropre).isPresent()) {
                throw new ServiceException("Cet e-mail est déjà utilisé.");
            }
            String sel = MotDePasseUtil.genererSel();
            Client c = new Client(prenom.trim(), nom.trim(), emailPropre, telephone,
                    MotDePasseUtil.hacher(motDePasse, sel), sel);
            utilisateurDao.creer(cnx, c);    // c reçoit son id ici
            return c;
        });
    }

    /** Vérifie e-mail + mot de passe, puis ouvre la session. */
    public Utilisateur connecter(String email, String motDePasse) {
        Controle.exigerTexte(email, "E-mail");
        Controle.exigerTexte(motDePasse, "Mot de passe");

        Utilisateur u = Transaction.executer(cnx ->
                utilisateurDao.trouverParEmail(cnx, email.trim().toLowerCase()).orElse(null));

        // même message dans les deux cas : on ne dit pas si l'e-mail existe
        if (u == null || !MotDePasseUtil.verifier(motDePasse, u.getSel(), u.getMotDePasseHache())) {
            throw new AccesRefuseException("E-mail ou mot de passe incorrect.");
        }
        Session.ouvrir(u);
        return u;
    }

    public void deconnecter() {
        Session.fermer();
    }
}
