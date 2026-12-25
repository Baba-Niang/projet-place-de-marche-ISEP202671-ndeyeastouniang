package sn.isep.marche.service;

import java.util.List;
import sn.isep.marche.dao.AdresseDao;
import sn.isep.marche.dao.jdbc.AdresseDaoJdbc;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Utilisateur;

/** EF-04 : adresses de livraison du client, une par défaut. */
public class AdresseService {

    private final AdresseDao adresseDao = new AdresseDaoJdbc();

    public Adresse ajouter(Utilisateur client, String pays, String ville, String rue, boolean parDefaut) {
        Controle.exigerRole(client, "CLIENT");
        Controle.exigerTexte(pays, "Pays");
        Controle.exigerTexte(ville, "Ville");
        Controle.exigerTexte(rue, "Rue");

        return Transaction.executer(cnx -> {
            // la toute première adresse devient l'adresse par défaut
            boolean premiere = adresseDao.listerParClient(cnx, client.getId()).isEmpty();
            Adresse a = new Adresse(client.getId(), pays.trim(), ville.trim(), rue.trim(), false);
            adresseDao.creer(cnx, a);
            if (parDefaut || premiere) {
                adresseDao.definirParDefaut(cnx, client.getId(), a.getId());
                a.setParDefaut(true);
            }
            return a;
        });
    }

    public List<Adresse> lister(Utilisateur client) {
        Controle.exigerRole(client, "CLIENT");
        return Transaction.executer(cnx -> adresseDao.listerParClient(cnx, client.getId()));
    }

    public void definirParDefaut(Utilisateur client, Long adresseId) {
        Controle.exigerRole(client, "CLIENT");
        Transaction.executer(cnx -> {
            Adresse a = adresseDao.trouverParId(cnx, adresseId)
                    .orElseThrow(() -> new IntrouvableException("Adresse introuvable."));
            if (!client.getId().equals(a.getClientId())) {
                throw new AccesRefuseException("Cette adresse ne vous appartient pas.");
            }
            adresseDao.definirParDefaut(cnx, client.getId(), adresseId);
            return null;
        });
    }
}
