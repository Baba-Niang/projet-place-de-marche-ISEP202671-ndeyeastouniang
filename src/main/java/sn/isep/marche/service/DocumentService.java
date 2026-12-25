package sn.isep.marche.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.AdresseDao;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.dao.ExpeditionDao;
import sn.isep.marche.dao.LigneCommandeDao;
import sn.isep.marche.dao.LigneReleve;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.SousCommandeDao;
import sn.isep.marche.dao.UtilisateurDao;
import sn.isep.marche.dao.jdbc.AdresseDaoJdbc;
import sn.isep.marche.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marche.dao.jdbc.CommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.ExpeditionDaoJdbc;
import sn.isep.marche.dao.jdbc.LigneCommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.SousCommandeDaoJdbc;
import sn.isep.marche.dao.jdbc.UtilisateurDaoJdbc;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.Format;

/** EF-32 : prépare le contenu des 4 documents imprimables. */
public class DocumentService {

    private final CommandeDao commandeDao = new CommandeDaoJdbc();
    private final SousCommandeDao sousCommandeDao = new SousCommandeDaoJdbc();
    private final LigneCommandeDao ligneDao = new LigneCommandeDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();
    private final AdresseDao adresseDao = new AdresseDaoJdbc();
    private final ExpeditionDao expeditionDao = new ExpeditionDaoJdbc();

    /** Facture client d'une commande (client propriétaire ou admin). */
    public DocumentImprimable facture(Utilisateur u, Long commandeId) {
        if (u == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        return Transaction.executer(cnx -> {
            Commande c = commandeDao.trouverParId(cnx, commandeId)
                    .orElseThrow(() -> new IntrouvableException("Commande introuvable."));
            if (!"ADMIN".equals(u.getRole()) && !u.getId().equals(c.getClientId())) {
                throw new AccesRefuseException("Cette commande ne vous appartient pas.");
            }
            List<LigneCommande> lignes = ligneDao.listerParCommande(cnx, commandeId);
            Map<Long, String> noms = offreDao.nomsProduits(cnx, lignes.stream().map(LigneCommande::getOffreId).toList());
            List<List<String>> tableau = new ArrayList<>();
            for (SousCommande sc : sousCommandeDao.listerParCommande(cnx, commandeId)) {
                String boutique = boutiqueDao.trouverParId(cnx, sc.getBoutiqueId()).map(Boutique::getNom).orElse("");
                for (LigneCommande l : lignes) {
                    if (l.getSousCommandeId().equals(sc.getId())) {
                        tableau.add(List.of(noms.getOrDefault(l.getOffreId(), "?"), boutique,
                                Format.fcfa(l.getPrixUnitaire()), String.valueOf(l.getQuantite()),
                                Format.fcfa(l.getSousTotal())));
                    }
                }
            }
            return new DocumentImprimable("FACTURE", "FAC-" + c.getNumero(), c.getDateCreation(),
                    clientEtAdresse(cnx, c),
                    List.of("Commande : " + c.getNumero(), "Statut : " + c.getStatut()),
                    List.of("Article", "Vendeur", "Prix unitaire", "Qté", "Sous-total"), tableau,
                    List.<String[]>of(new String[] {"Total à payer", Format.fcfa(c.getMontantTotal())}));
        });
    }

    /** Bon de préparation d'une sous-commande (pour le vendeur). */
    public DocumentImprimable bonPreparation(Utilisateur vendeur, Long sousCommandeId) {
        Controle.exigerRole(vendeur, "VENDEUR");
        return Transaction.executer(cnx -> {
            SousCommande sc = sousCommandeDuVendeur(cnx, vendeur, sousCommandeId);
            Commande c = commandeDao.trouverParId(cnx, sc.getCommandeId()).orElseThrow();
            List<LigneCommande> lignes = ligneDao.listerParSousCommande(cnx, sc.getId());
            Map<Long, String> noms = offreDao.nomsProduits(cnx, lignes.stream().map(LigneCommande::getOffreId).toList());
            List<List<String>> tableau = new ArrayList<>();
            int articles = 0;
            for (LigneCommande l : lignes) {
                tableau.add(List.of(noms.getOrDefault(l.getOffreId(), "?"), "Offre n° " + l.getOffreId(),
                        String.valueOf(l.getQuantite()), "☐"));
                articles += l.getQuantite();
            }
            return new DocumentImprimable("BON DE PRÉPARATION", "BP-" + sc.getId(), LocalDateTime.now(),
                    clientEtAdresse(cnx, c),
                    List.of("Commande : " + c.getNumero(), "Passée le : " + Format.dateHeure(c.getDateCreation())),
                    List.of("Article", "Référence", "Quantité", "Préparé"), tableau,
                    List.<String[]>of(new String[] {"Nombre d'articles", String.valueOf(articles)}));
        });
    }

    /** Étiquette d'expédition (l'expédition doit exister). */
    public DocumentImprimable etiquette(Utilisateur vendeur, Long sousCommandeId) {
        Controle.exigerRole(vendeur, "VENDEUR");
        return Transaction.executer(cnx -> {
            SousCommande sc = sousCommandeDuVendeur(cnx, vendeur, sousCommandeId);
            Expedition e = expeditionDao.trouverParSousCommande(cnx, sousCommandeId)
                    .orElseThrow(() -> new ServiceException("Créez d'abord l'expédition."));
            Commande c = commandeDao.trouverParId(cnx, sc.getCommandeId()).orElseThrow();
            Boutique b = boutiqueDao.trouverParId(cnx, sc.getBoutiqueId()).orElseThrow();
            return new DocumentImprimable("ÉTIQUETTE D'EXPÉDITION", e.getNumeroSuivi(), LocalDateTime.now(),
                    clientEtAdresse(cnx, c),
                    List.of("Expéditeur : " + b.getNom(), "Transporteur : " + e.getTransporteur(),
                            "Commande : " + c.getNumero(), "Colis : " + sc.getId()),
                    List.of(), List.of(), List.of());
        });
    }

    /** Relevé vendeur sur une période. */
    public DocumentImprimable releve(Utilisateur vendeur, LocalDate debut, LocalDate fin) {
        Controle.exigerRole(vendeur, "VENDEUR");
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new DonneeInvalideException("Période invalide.");
        }
        return Transaction.executer(cnx -> {
            Boutique b = boutiqueDao.trouverParVendeur(cnx, vendeur.getId())
                    .orElseThrow(() -> new ServiceException("Vous n'avez pas de boutique."));
            List<List<String>> tableau = new ArrayList<>();
            BigDecimal brut = BigDecimal.ZERO;
            BigDecimal commissions = BigDecimal.ZERO;
            BigDecimal net = BigDecimal.ZERO;
            for (LigneReleve l : ligneDao.lignesBoutique(cnx, b.getId(), debut, fin)) {
                tableau.add(List.of(l.numeroCommande(), Format.date(l.date()), l.produit(),
                        String.valueOf(l.quantite()), Format.fcfa(l.sousTotal()),
                        Format.fcfa(l.commission()), Format.fcfa(l.net())));
                brut = brut.add(l.sousTotal());
                commissions = commissions.add(l.commission());
                net = net.add(l.net());
            }
            return new DocumentImprimable("RELEVÉ VENDEUR",
                    "REL-" + b.getId() + "-" + debut.toString().replace("-", ""), LocalDateTime.now(),
                    List.of(b.getNom(), "Reversement : " + b.getTypeReversement() + " " + b.getCoordonneesReversement()),
                    List.of("Période : du " + Format.date(debut) + " au " + Format.date(fin)),
                    List.of("Commande", "Date", "Article", "Qté", "Brut", "Commission", "Net"), tableau,
                    List.of(new String[] {"Chiffre d'affaires brut", Format.fcfa(brut)},
                            new String[] {"Commissions plateforme", Format.fcfa(commissions)},
                            new String[] {"Net à reverser", Format.fcfa(net)}));
        });
    }

    private List<String> clientEtAdresse(Connection cnx, Commande c) throws SQLException {
        Utilisateur client = utilisateurDao.trouverParId(cnx, c.getClientId()).orElseThrow();
        List<String> bloc = new ArrayList<>();
        bloc.add(client.getNomComplet());
        adresseDao.trouverParId(cnx, c.getAdresseId()).ifPresent((Adresse a) -> {
            bloc.add(a.getRue());
            bloc.add(a.getVille() + ", " + a.getPays());
        });
        if (client.getTelephone() != null) {
            bloc.add("Tél. " + client.getTelephone());
        }
        return bloc;
    }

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
