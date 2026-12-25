package sn.isep.marche.service;

import java.time.LocalDateTime;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.PaiementDao;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.jdbc.CommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.LigneCommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.MouvementStockDaoJdbc;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.PaiementDaoJdbc;
import sn.isep.marche.dao.jdbc.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;

/** Module F : paiement via la passerelle (EF-20, EF-21) ; RG-10 et EF-14. */
public class PaiementService {

    private final PasserellePaiement passerelle;

    private final CommandeDao commandeDao = new CommandeDaoJdbc();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final LigneCommandeDao ligneDao = new LigneCommandeDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final MouvementStockDao mouvementDao = new MouvementStockDaoJdbc();
    private final PaiementDao paiementDao = new PaiementDaoJdbc();

    /** On donne la passerelle (simulée ou mode test) : le service ne sait pas laquelle c'est. */
    public PaiementService(PasserellePaiement passerelle) {
        this.passerelle = passerelle;
    }

    /** Le client paie : 1) on demande une transaction à la passerelle, 2) on confirme. */
    public Paiement payer(Utilisateur client, Long commandeId) {
        Controle.exigerRole(client, "CLIENT");

        Paiement paiement = Transaction.executer(cnx -> {
            Commande c = commandeDao.trouverParId(cnx, commandeId)
                    .orElseThrow(() -> new IntrouvableException("Commande introuvable."));
            if (!client.getId().equals(c.getClientId())) {
                throw new AccesRefuseException("Cette commande ne vous appartient pas.");
            }
            if (c.getStatut() != StatutCommande.EN_ATTENTE) {
                throw new TransitionInterditeException("Cette commande n'attend pas de paiement (statut " + c.getStatut() + ").");
            }
            if (c.estExpiree()) {
                throw new TransitionInterditeException("Délai de 15 minutes dépassé : la commande a expiré.");
            }
            String reference = passerelle.initierPaiement(c.getId(), c.getMontantTotal());   // EF-20
            Paiement p = new Paiement(null, c.getId(), c.getMontantTotal(), StatutPaiement.EN_ATTENTE,
                    reference, LocalDateTime.now());
            paiementDao.creer(cnx, p);
            return p;
        });
        return confirmer(paiement.getReferenceTransaction());
    }

    /**
     * EF-21 : on demande à la passerelle le résultat, puis on met à jour la base.
     * RG-10 : appelée deux fois avec la même référence, elle n'agit qu'une seule fois.
     */
    public Paiement confirmer(String reference) {
        return Transaction.executer(cnx -> {
            Paiement p = paiementDao.trouverParReference(cnx, reference)
                    .orElseThrow(() -> new IntrouvableException("Paiement inconnu : " + reference));
            StatutPaiement resultat = passerelle.verifierStatut(reference);
            if (resultat == StatutPaiement.EN_ATTENTE) {
                return p;                               // la passerelle n'a pas encore répondu
            }
            // L'UPDATE ne marche que si le paiement est encore EN_ATTENTE :
            // la 2e confirmation trouve REUSSI et ne fait donc rien (RG-10).
            if (!paiementDao.changerStatutSiEnAttente(cnx, p.getId(), resultat)) {
                return paiementDao.trouverParReference(cnx, reference).orElseThrow();
            }
            p.setStatut(resultat);
            if (resultat != StatutPaiement.REUSSI) {
                return p;                               // échec : la commande reste EN_ATTENTE, on peut réessayer
            }

            // Paiement réussi, mais la commande a pu expirer juste avant -> on rembourse
            if (!commandeDao.changerStatutSi(cnx, p.getCommandeId(), StatutCommande.EN_ATTENTE, StatutCommande.PAYEE)) {
                passerelle.rembourser(reference, p.getMontant());
                paiementDao.changerStatut(cnx, p.getId(), StatutPaiement.REMBOURSE);
                p.setStatut(StatutPaiement.REMBOURSE);
                return p;
            }

            // EF-14 : le stock réservé sort définitivement
            for (SousCommande sc : sousCommandeDao.listerParCommande(cnx, p.getCommandeId())) {
                sousCommandeDao.changerStatut(cnx, sc.getId(), StatutSousCommande.PAYEE);
                for (LigneCommande l : ligneDao.listerParSousCommande(cnx, sc.getId())) {
                    offreDao.confirmerSortie(cnx, l.getOffreId(), l.getQuantite());
                    mouvementDao.enregistrer(cnx, l.getOffreId(), TypeMouvement.SORTIE, l.getQuantite(),
                            "Paiement " + reference);
                    OffreService.alerterSiSousSeuil(offreDao.trouverParId(cnx, l.getOffreId()).orElseThrow());
                }
            }
            return p;
        });
    }
}
