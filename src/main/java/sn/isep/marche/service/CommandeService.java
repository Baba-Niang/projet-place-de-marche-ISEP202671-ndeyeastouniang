package sn.isep.marche.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.AdresseDao;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.CategorieDao;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.MouvementStockDao;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.PaiementDao;
import sn.isep.marche.dao.PanierDao;
import sn.isep.marche.dao.ParametreDao;
import sn.isep.marche.dao.ProduitDao;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.jdbc.AdresseDaoJdbc;
import sn.isep.marche.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marche.dao.jdbc.CategorieDaoJdbc;
import sn.isep.marche.dao.jdbc.CommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.LigneCommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.MouvementStockDaoJdbc;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.PaiementDaoJdbc;
import sn.isep.marche.dao.jdbc.PanierDaoJdbc;
import sn.isep.marche.dao.jdbc.ParametreDaoJdbc;
import sn.isep.marche.dao.jdbc.ProduitDaoJdbc;
import sn.isep.marche.dao.jdbc.SousCommandeDaoJdbc;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.LignePanier;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.TypeMouvement;
import sn.isep.marche.modele.Utilisateur;

/** Module E : passer, consulter, annuler, faire expirer une commande. */
public class CommandeService {

    private final PasserellePaiement passerelle;

    private final AdresseDao adresseDao = new AdresseDaoJdbc();
    private final PanierDao panierDao = new PanierDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final ProduitDao produitDao = new ProduitDaoJdbc();
    private final CategorieDao categorieDao = new CategorieDaoJdbc();
    private final ParametreDao parametreDao = new ParametreDaoJdbc();
    private final CommandeDao commandeDao = new CommandeDaoJdbc();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final LigneCommandeDao ligneDao = new LigneCommandeDaoJdbc();
    private final MouvementStockDao mouvementDao = new MouvementStockDaoJdbc();
    private final PaiementDao paiementDao = new PaiementDaoJdbc();

    /** La passerelle sert au remboursement (EF-24) : utiliser la MÊME que PaiementService. */
    public CommandeService(PasserellePaiement passerelle) {
        this.passerelle = passerelle;
    }

    /**
     * EF-17 : le panier devient UNE commande, découpée en sous-commandes (une par boutique).
     * Tout se fait dans UNE transaction : si une seule offre n'a plus assez de stock,
     * rien n'est enregistré (ROLLBACK) et le panier reste intact.
     */
    public Commande passerCommande(Utilisateur client, Long adresseId) {
        Controle.exigerRole(client, "CLIENT");

        return Transaction.executer(cnx -> {
            // 1. Vérifications
            Adresse adresse = adresseDao.trouverParId(cnx, adresseId)
                    .orElseThrow(() -> new IntrouvableException("Adresse introuvable."));
            if (!client.getId().equals(adresse.getClientId())) {
                throw new AccesRefuseException("Cette adresse ne vous appartient pas.");
            }
            Long panierId = panierDao.idPanierDuClient(cnx, client.getId());
            List<LignePanier> lignes = panierDao.listerLignes(cnx, panierId);
            if (lignes.isEmpty()) {
                throw new ServiceException("Votre panier est vide.");
            }

            // 2. Regrouper les lignes du panier par boutique
            Map<Long, List<LignePanier>> parBoutique = new LinkedHashMap<>();
            BigDecimal totalCommande = BigDecimal.ZERO;
            for (LignePanier lp : lignes) {
                parBoutique.computeIfAbsent(lp.getOffre().getBoutiqueId(), k -> new ArrayList<>()).add(lp);
                totalCommande = totalCommande.add(sousTotal(lp.getOffre().getPrix(), lp.getQuantite()));
            }

            // 3. La commande
            Commande commande = new Commande(null, null, client.getId(), adresseId,
                    StatutCommande.EN_ATTENTE, totalCommande, LocalDateTime.now());
            commandeDao.creer(cnx, commande);

            // 4. Une sous-commande par boutique, avec ses lignes
            BigDecimal tauxDefaut = parametreDao.tauxParDefaut(cnx);
            for (Map.Entry<Long, List<LignePanier>> groupe : parBoutique.entrySet()) {
                Boutique boutique = boutiqueDao.trouverParId(cnx, groupe.getKey()).orElseThrow();
                if (!boutique.peutPublierOffres()) {
                    throw new ServiceException("La boutique « " + boutique.getNom() + " » ne vend plus pour le moment.");
                }
                BigDecimal totalBoutique = BigDecimal.ZERO;
                for (LignePanier lp : groupe.getValue()) {
                    totalBoutique = totalBoutique.add(sousTotal(lp.getOffre().getPrix(), lp.getQuantite()));
                }
                SousCommande sc = new SousCommande(null, commande.getId(), boutique.getId(),
                        StatutSousCommande.EN_ATTENTE, totalBoutique);
                sousCommandeDao.creer(cnx, sc);

                for (LignePanier lp : groupe.getValue()) {
                    Offre offre = lp.getOffre();
                    if (!offre.isActif()) {
                        throw new ServiceException("L'offre n°" + offre.getId() + " n'est plus disponible.");
                    }
                    // RG-07 : réservation avec la version lue ; échoue si un autre client est passé avant
                    if (!offreDao.reserver(cnx, offre.getId(), offre.getVersion(), lp.getQuantite())) {
                        throw new StockInsuffisantException("Stock insuffisant pour l'offre n°" + offre.getId()
                                + " (un autre client vient peut-être de l'acheter). Votre panier est conservé.");
                    }
                    mouvementDao.enregistrer(cnx, offre.getId(), TypeMouvement.RESERVATION, lp.getQuantite(),
                            "Commande " + commande.getNumero());

                    // RG-05 : prix copié tel quel ; RG-08 : taux ; RG-09 : calcul fait par LigneCommande
                    BigDecimal taux = tauxApplicable(cnx, boutique, offre.getProduitId(), tauxDefaut);
                    LigneCommande ligne = new LigneCommande(null, sc.getId(), offre.getId(),
                            offre.getPrix(), lp.getQuantite(), taux);
                    ligneDao.creer(cnx, ligne);
                }
            }

            // 5. Le panier est vidé
            panierDao.vider(cnx, panierId);
            return commande;
        });
    }

    /**
     * RG-08 : taux de la boutique s'il existe, sinon celui de la catégorie
     * (en remontant vers la catégorie parente), sinon le taux par défaut.
     */
    BigDecimal tauxApplicable(Connection cnx, Boutique boutique, Long produitId, BigDecimal tauxDefaut)
            throws SQLException {
        if (boutique.getTauxCommission() != null) {
            return boutique.getTauxCommission();
        }
        Long categorieId = produitDao.trouverParId(cnx, produitId).orElseThrow().getCategorieId();
        while (categorieId != null) {
            Categorie cat = categorieDao.trouverParId(cnx, categorieId).orElse(null);
            if (cat == null) {
                break;
            }
            if (cat.getTauxCommission() != null) {
                return cat.getTauxCommission();
            }
            categorieId = cat.getParentId();
        }
        return tauxDefaut;
    }

    /**
     * EF-19 + RG-11 + EF-24 : annulation par le client.
     * Commande non payée -> on libère le stock réservé.
     * Commande payée     -> les articles reviennent en stock et le client est remboursé.
     */
    public void annuler(Utilisateur client, Long commandeId) {
        Controle.exigerRole(client, "CLIENT");
        Transaction.executer(cnx -> {
            Commande c = commandeDuClient(cnx, client, commandeId);
            c.setSousCommandes(sousCommandeDao.listerParCommande(cnx, commandeId));
            if (!c.peutEtreAnnulee()) {                                          // RG-11 (règle du modèle)
                throw new TransitionInterditeException("Annulation impossible : un colis est déjà expédié ou livré.");
            }
            boolean etaitPayee = c.getStatut() == StatutCommande.PAYEE;
            if (!commandeDao.changerStatutSi(cnx, commandeId, c.getStatut(), StatutCommande.ANNULEE)) {
                throw new ServiceException("La commande a changé entre-temps, réessayez.");
            }
            rendreLeStock(cnx, c, etaitPayee, "Annulation " + c.getNumero());

            if (etaitPayee) {                                                    // EF-24
                Paiement p = paiementDao.trouverParCommande(cnx, commandeId).orElseThrow();
                if (!passerelle.rembourser(p.getReferenceTransaction(), p.getMontant())) {
                    throw new ServiceException("Le remboursement a été refusé par la passerelle.");
                }
                paiementDao.changerStatut(cnx, p.getId(), StatutPaiement.REMBOURSE);
            }
            return null;
        });
    }

    /**
     * RG-06 : les commandes non payées depuis plus de 15 minutes passent EXPIREE
     * et leur stock réservé est libéré. À appeler régulièrement (ex. toutes les minutes).
     * Renvoie le nombre de commandes expirées.
     */
    public int expirerCommandesEnRetard() {
        return Transaction.executer(cnx -> {
            int nombre = 0;
            for (Commande c : commandeDao.listerEnAttenteAvant(cnx, LocalDateTime.now().minusMinutes(15))) {
                // conditionnel : si le paiement vient d'arriver, on ne touche à rien
                if (commandeDao.changerStatutSi(cnx, c.getId(), StatutCommande.EN_ATTENTE, StatutCommande.EXPIREE)) {
                    c.setSousCommandes(sousCommandeDao.listerParCommande(cnx, c.getId()));
                    rendreLeStock(cnx, c, false, "Expiration " + c.getNumero());
                    nombre++;
                }
            }
            return nombre;
        });
    }

    /**
     * Pour chaque ligne : stock réservé libéré (pas payée) ou articles remis en stock (payée).
     * Les sous-commandes passent ANNULEE.
     */
    private void rendreLeStock(Connection cnx, Commande c, boolean payee, String motif) throws SQLException {
        for (SousCommande sc : c.getSousCommandes()) {
            for (LigneCommande l : ligneDao.listerParSousCommande(cnx, sc.getId())) {
                if (payee) {
                    offreDao.ajusterStockPhysique(cnx, l.getOffreId(), l.getQuantite());
                    mouvementDao.enregistrer(cnx, l.getOffreId(), TypeMouvement.ENTREE, l.getQuantite(), motif);
                } else {
                    offreDao.liberer(cnx, l.getOffreId(), l.getQuantite());
                    mouvementDao.enregistrer(cnx, l.getOffreId(), TypeMouvement.LIBERATION, l.getQuantite(), motif);
                }
            }
            sousCommandeDao.changerStatut(cnx, sc.getId(), StatutSousCommande.ANNULEE);
        }
    }

    /** EF-18 : historique des commandes du client. */
    public List<Commande> mesCommandes(Utilisateur client) {
        Controle.exigerRole(client, "CLIENT");
        return Transaction.executer(cnx -> commandeDao.listerParClient(cnx, client.getId()));
    }

    /** EF-18 : détail complet (sous-commandes + lignes). Pour le client propriétaire ou l'admin. */
    public Commande detail(Utilisateur u, Long commandeId) {
        if (u == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        return Transaction.executer(cnx -> {
            Commande c = commandeDao.trouverParId(cnx, commandeId)
                    .orElseThrow(() -> new IntrouvableException("Commande introuvable."));
            if (!"ADMIN".equals(u.getRole()) && !u.getId().equals(c.getClientId())) {
                throw new AccesRefuseException("Cette commande ne vous appartient pas.");
            }
            List<SousCommande> scs = sousCommandeDao.listerParCommande(cnx, commandeId);
            for (SousCommande sc : scs) {
                sc.setLignesCommande(ligneDao.listerParSousCommande(cnx, sc.getId()));
            }
            c.setSousCommandes(scs);
            return c;
        });
    }

    /** EF-18 (côté vendeur) : les sous-commandes de SA boutique, avec leurs lignes. */
    public List<SousCommande> sousCommandesDeMaBoutique(Utilisateur vendeur) {
        Controle.exigerRole(vendeur, "VENDEUR");
        return Transaction.executer(cnx -> {
            Boutique b = boutiqueDao.trouverParVendeur(cnx, vendeur.getId())
                    .orElseThrow(() -> new ServiceException("Vous n'avez pas de boutique."));
            List<SousCommande> scs = sousCommandeDao.listerParBoutique(cnx, b.getId());
            for (SousCommande sc : scs) {
                sc.setLignesCommande(ligneDao.listerParSousCommande(cnx, sc.getId()));
            }
            return scs;
        });
    }

    private Commande commandeDuClient(Connection cnx, Utilisateur client, Long commandeId) throws SQLException {
        Commande c = commandeDao.trouverParId(cnx, commandeId)
                .orElseThrow(() -> new IntrouvableException("Commande introuvable."));
        if (!client.getId().equals(c.getClientId())) {
            throw new AccesRefuseException("Cette commande ne vous appartient pas.");
        }
        return c;
    }

    private static BigDecimal sousTotal(BigDecimal prix, int quantite) {
        return prix.multiply(BigDecimal.valueOf(quantite)).setScale(2, RoundingMode.HALF_UP);
    }
}
