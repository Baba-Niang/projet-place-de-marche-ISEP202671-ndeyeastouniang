package sn.isep.marche.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.ExpeditionDao;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marche.dao.jdbc.CommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.ExpeditionDaoJdbc;
import sn.isep.marche.dao.jdbc.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.TypeEvenement;
import sn.isep.marche.modele.Utilisateur;

/** Module G : préparation, expédition, suivi du colis ; RG-12 et RG-13. */
public class LivraisonService {

    private final ServiceTransporteur transporteur;

    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final CommandeDao commandeDao = new CommandeDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final ExpeditionDao expeditionDao = new ExpeditionDaoJdbc();

    public LivraisonService(ServiceTransporteur transporteur) {
        this.transporteur = transporteur;
    }

    /** Le vendeur passe sa sous-commande payée « en préparation ». */
    public void commencerPreparation(Utilisateur vendeur, Long sousCommandeId) {
        Controle.exigerRole(vendeur, "VENDEUR");
        Transaction.executer(cnx -> {
            SousCommande sc = sousCommandeDuVendeur(cnx, vendeur, sousCommandeId);
            changerStatut(cnx, sc, StatutSousCommande.EN_PREPARATION);
            return null;
        });
    }

    /**
     * EF-25 : le vendeur crée l'expédition (transporteur + numéro de suivi).
     * La sous-commande passe EXPEDIEE ; on garde les premiers événements du transporteur.
     */
    public Expedition expedier(Utilisateur vendeur, Long sousCommandeId, String nomTransporteur, String numeroSuivi) {
        Controle.exigerRole(vendeur, "VENDEUR");
        Controle.exigerTexte(nomTransporteur, "Transporteur");
        Controle.exigerTexte(numeroSuivi, "Numéro de suivi");
        return Transaction.executer(cnx -> {
            SousCommande sc = sousCommandeDuVendeur(cnx, vendeur, sousCommandeId);
            if (expeditionDao.trouverParSousCommande(cnx, sousCommandeId).isPresent()) {
                throw new ServiceException("Cette sous-commande a déjà une expédition.");
            }
            changerStatut(cnx, sc, StatutSousCommande.EXPEDIEE);       // RG-13 vérifié ici

            Expedition e = new Expedition(null, sousCommandeId, nomTransporteur.trim(), numeroSuivi.trim(), null);
            expeditionDao.creer(cnx, e);
            for (EvenementSuivi ev : transporteur.genererEvenements(e)) {
                if (ev.getType() == TypeEvenement.PREPAREE || ev.getType() == TypeEvenement.EXPEDIEE) {
                    ev.setExpeditionId(e.getId());
                    expeditionDao.ajouterEvenement(cnx, ev);
                }
            }
            return e;
        });
    }

    /**
     * EF-26 : simulation de la suite du trajet (en transit, puis livré ou échec).
     * Si le colis est livré : sous-commande LIVREE, et la commande aussi quand
     * toutes ses sous-commandes le sont (RG-12).
     */
    public List<EvenementSuivi> simulerSuiteDuTrajet(Utilisateur vendeur, Long sousCommandeId) {
        Controle.exigerRole(vendeur, "VENDEUR");
        return Transaction.executer(cnx -> {
            SousCommande sc = sousCommandeDuVendeur(cnx, vendeur, sousCommandeId);
            Expedition e = expeditionDao.trouverParSousCommande(cnx, sousCommandeId)
                    .orElseThrow(() -> new IntrouvableException("Aucune expédition pour cette sous-commande."));
            if (sc.getStatut() != StatutSousCommande.EXPEDIEE) {
                throw new TransitionInterditeException("Le colis n'est pas en cours de livraison.");
            }
            for (EvenementSuivi ev : transporteur.genererEvenements(e)) {
                TypeEvenement t = ev.getType();
                if (t == TypeEvenement.EN_TRANSIT || t == TypeEvenement.LIVREE || t == TypeEvenement.ECHEC) {
                    ev.setExpeditionId(e.getId());
                    expeditionDao.ajouterEvenement(cnx, ev);
                    if (t == TypeEvenement.LIVREE) {
                        changerStatut(cnx, sc, StatutSousCommande.LIVREE);
                        mettreAJourCommande(cnx, sc.getCommandeId());
                    }
                }
            }
            return expeditionDao.listerEvenements(cnx, e.getId());
        });
    }

    /** EF-27 : le client consulte le suivi d'un de ses colis. */
    public List<EvenementSuivi> suivi(Utilisateur client, Long sousCommandeId) {
        Controle.exigerRole(client, "CLIENT");
        return Transaction.executer(cnx -> {
            SousCommande sc = sousCommandeDao.trouverParId(cnx, sousCommandeId)
                    .orElseThrow(() -> new IntrouvableException("Colis introuvable."));
            Commande c = commandeDao.trouverParId(cnx, sc.getCommandeId()).orElseThrow();
            if (!client.getId().equals(c.getClientId())) {
                throw new AccesRefuseException("Ce colis ne vous appartient pas.");
            }
            return expeditionDao.trouverParSousCommande(cnx, sousCommandeId)
                    .map(e -> {
                        try {
                            return expeditionDao.listerEvenements(cnx, e.getId());
                        } catch (SQLException ex) {
                            throw new ServiceException("Erreur de lecture du suivi.", ex);
                        }
                    })
                    .orElse(List.of());
        });
    }

    /** RG-13 : c'est la méthode changerStatut du modèle qui refuse les mauvaises transitions. */
    private void changerStatut(Connection cnx, SousCommande sc, StatutSousCommande nouveau) throws SQLException {
        try {
            sc.changerStatut(nouveau);
        } catch (IllegalStateException e) {
            throw new TransitionInterditeException("Changement de statut refusé : " + sc.getStatut() + " -> " + nouveau);
        }
        sousCommandeDao.changerStatut(cnx, sc.getId(), nouveau);
    }

    /** RG-12 : la commande est LIVREE quand toutes ses sous-commandes le sont. */
    private void mettreAJourCommande(Connection cnx, Long commandeId) throws SQLException {
        Commande c = commandeDao.trouverParId(cnx, commandeId).orElseThrow();
        c.setSousCommandes(sousCommandeDao.listerParCommande(cnx, commandeId));
        c.mettreAJourStatut();                                   // règle écrite dans le modèle
        if (c.getStatut() == StatutCommande.LIVREE) {
            commandeDao.changerStatut(cnx, commandeId, StatutCommande.LIVREE);
        }
    }

    /** RG-15 : un vendeur ne touche qu'aux sous-commandes de SA boutique. */
    private SousCommande sousCommandeDuVendeur(Connection cnx, Utilisateur vendeur, Long id) throws SQLException {
        Boutique b = boutiqueDao.trouverParVendeur(cnx, vendeur.getId())
                .orElseThrow(() -> new ServiceException("Vous n'avez pas de boutique."));
        SousCommande sc = sousCommandeDao.trouverParId(cnx, id)
                .orElseThrow(() -> new IntrouvableException("Sous-commande introuvable."));
        if (!b.getId().equals(sc.getBoutiqueId())) {
            throw new AccesRefuseException("Cette sous-commande n'est pas pour votre boutique.");
        }
        return sc;
    }
}
