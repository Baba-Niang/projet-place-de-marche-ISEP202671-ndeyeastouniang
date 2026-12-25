package sn.isep.marche.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.modele.Adresse;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutPaiement;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.util.ConnexionBD;

/**
 * Un test (au moins) par règle de gestion, sur la base marche_test.
 * Données de départ (base_marche.sql) :
 *   offre 1 = Tecno chez Awa   85 000, stock 12  (catégorie Téléphones 5 %)
 *   offre 2 = Tecno chez Modou 82 000, stock 3   (boutique Modou 8 %)
 *   offre 3 = T-shirt chez Awa  5 000, stock 40  (pas de taux -> 10 %)
 *   offre 4 = Sac chez Modou   15 000, stock 4
 *   adresse 1 = adresse de Fatou
 */
class ReglesDeGestionTest {

    private final PasserelleSimule passerelle = new PasserelleSimule();
    private final PanierService panier = new PanierService();
    private final CommandeService commandes = new CommandeService(passerelle);
    private final PaiementService paiements = new PaiementService(passerelle);
    private final OffreService offres = new OffreService();
    private final BoutiqueService boutiques = new BoutiqueService();
    private final LivraisonService livraison = new LivraisonService(new TransporteurSimule());
    private final AvisService avis = new AvisService();

    private Utilisateur fatou;
    private Utilisateur awa;
    private Utilisateur modou;
    private Utilisateur admin;

    @BeforeEach
    void preparer() throws Exception {
        BaseDeTest.reinitialiser();
        fatou = BaseDeTest.compte("fatou@marche.sn");
        awa = BaseDeTest.compte("awa@marche.sn");
        modou = BaseDeTest.compte("modou@marche.sn");
        admin = BaseDeTest.compte("admin@marche.sn");
    }

    // ---------- petites aides ----------

    private Offre offre(long id) throws Exception {
        try (Connection cnx = ConnexionBD.getConnection()) {
            return new OffreDaoJdbc().trouverParId(cnx, id).orElseThrow();
        }
    }

    /** Fatou commande 1 Tecno chez Awa (offre 1) et 1 Tecno chez Modou (offre 2). */
    private Commande commandeDeuxVendeurs() {
        panier.ajouter(fatou, 1L, 1);
        panier.ajouter(fatou, 2L, 1);
        return commandes.passerCommande(fatou, 1L);
    }

    private void executerSql(String sql, Object... valeurs) throws Exception {
        try (Connection cnx = ConnexionBD.getConnection(); PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                ps.setObject(i + 1, valeurs[i]);
            }
            ps.executeUpdate();
        }
    }

    // ---------- les règles ----------

    @Test
    void rg01_boutiqueSuspendue_offresDesactiveesEtPublicationRefusee() throws Exception {
        boutiques.suspendre(admin, 1L);
        assertFalse(offre(1).isActif());
        assertFalse(offre(3).isActif());
        assertThrows(ServiceException.class,
                () -> offres.publier(awa, 3L, new BigDecimal("14000"), 5, 1, EtatOffre.NEUF));
    }

    @Test
    void rg02_uneSeuleOffreParProduitEtParEtat() {
        // Awa vend déjà le Tecno neuf (offre 1)
        assertThrows(ServiceException.class,
                () -> offres.publier(awa, 1L, new BigDecimal("80000"), 2, 1, EtatOffre.NEUF));
        // en occasion, c'est permis
        Offre occasion = offres.publier(awa, 1L, new BigDecimal("50000"), 2, 1, EtatOffre.OCCASION);
        assertTrue(occasion.getId() > 0);
    }

    @Test
    void rg03_leStockDisponibleNeDevientJamaisNegatif() throws Exception {
        panier.ajouter(fatou, 2L, 3);
        commandes.passerCommande(fatou, 1L);              // les 3 Tecno de Modou sont réservés
        assertEquals(0, offre(2).calculerStockDisponible());
        assertThrows(StockInsuffisantException.class, () -> offres.ajusterStock(modou, 2L, -1, "casse"));
    }

    @Test
    void rg04_onNePeutPasMettreAuPanierPlusQueLeStockDisponible() {
        assertThrows(StockInsuffisantException.class, () -> panier.ajouter(fatou, 2L, 4));   // stock 3
        panier.ajouter(fatou, 2L, 2);
        assertThrows(StockInsuffisantException.class, () -> panier.ajouter(fatou, 2L, 2));   // 2 + 2 > 3
    }

    @Test
    void rg05_lePrixEstFigeDansLaCommande() {
        Commande c = commandeDeuxVendeurs();
        offres.changerPrix(awa, 1L, new BigDecimal("99000"));
        LigneCommande ligneAwa = commandes.detail(fatou, c.getId()).getSousCommandes().stream()
                .flatMap(sc -> sc.getLignesCommande().stream())
                .filter(l -> l.getOffreId() == 1L).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("85000").compareTo(ligneAwa.getPrixUnitaire()));
    }

    @Test
    void rg06_commandeNonPayeeApres15MinutesExpireEtLibereLeStock() throws Exception {
        Commande c = commandeDeuxVendeurs();
        assertEquals(1, offre(1).getStockReserve());
        executerSql("UPDATE commande SET date_creation = NOW() - INTERVAL 16 MINUTE WHERE id = ?", c.getId());

        assertEquals(1, commandes.expirerCommandesEnRetard());
        assertEquals(StatutCommande.EXPIREE, commandes.detail(fatou, c.getId()).getStatut());
        assertEquals(0, offre(1).getStockReserve());
        assertEquals(0, offre(2).getStockReserve());
    }

    @Test
    void rg07_dixClientsPourLaDerniereUnite_unSeulLObtient() throws Exception {
        offres.ajusterStock(modou, 4L, -3, "il n'en reste qu'un");      // le sac : stock 4 -> 1
        AuthService auth = new AuthService();
        AdresseService adresses = new AdresseService();

        // 10 clients ont chacun le dernier sac dans leur panier
        List<Utilisateur> clients = new ArrayList<>();
        List<Long> adressesIds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            auth.inscrireClient("Client", "N" + i, "client" + i + "@test.sn", null, "passer123");
            Utilisateur c = BaseDeTest.compte("client" + i + "@test.sn");
            Adresse a = adresses.ajouter(c, "Sénégal", "Dakar", "Rue " + i, true);
            panier.ajouter(c, 4L, 1);
            clients.add(c);
            adressesIds.add(a.getId());
        }

        // ils valident tous EN MÊME TEMPS
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Boolean>> resultats = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Utilisateur c = clients.get(i);
            Long adresseId = adressesIds.get(i);
            resultats.add(pool.submit(() -> {
                depart.await();                                   // tout le monde attend le top départ
                try {
                    commandes.passerCommande(c, adresseId);
                    return true;
                } catch (ServiceException e) {
                    return false;
                }
            }));
        }
        depart.countDown();
        int reussites = 0;
        for (Future<Boolean> r : resultats) {
            if (r.get(30, TimeUnit.SECONDS)) {
                reussites++;
            }
        }
        pool.shutdown();

        assertEquals(1, reussites);
        assertEquals(1, offre(4).getStockReserve());
        assertEquals(0, offre(4).calculerStockDisponible());
    }

    @Test
    void rg08_rg09_tauxEtCommissionDeChaqueLigne() {
        panier.ajouter(fatou, 1L, 1);   // Awa, pas de taux propre, catégorie Téléphones 5 %
        panier.ajouter(fatou, 2L, 1);   // Modou, taux propre 8 %
        panier.ajouter(fatou, 3L, 2);   // Awa, catégorie Vêtements sans taux -> 10 %
        Commande c = commandes.detail(fatou, commandes.passerCommande(fatou, 1L).getId());

        for (SousCommande sc : c.getSousCommandes()) {
            for (LigneCommande l : sc.getLignesCommande()) {
                if (l.getOffreId() == 1L) {
                    assertEquals(0, new BigDecimal("0.05").compareTo(l.getTauxCommission()));
                    assertEquals(0, new BigDecimal("4250.00").compareTo(l.getMontantCommission()));
                    assertEquals(0, new BigDecimal("80750.00").compareTo(l.getMontantNet()));
                } else if (l.getOffreId() == 2L) {
                    assertEquals(0, new BigDecimal("0.08").compareTo(l.getTauxCommission()));
                    assertEquals(0, new BigDecimal("6560.00").compareTo(l.getMontantCommission()));
                } else {
                    assertEquals(0, new BigDecimal("0.10").compareTo(l.getTauxCommission()));
                    assertEquals(0, new BigDecimal("1000.00").compareTo(l.getMontantCommission()));
                }
            }
        }
        assertEquals(2, c.getSousCommandes().size());       // EF-17 : une sous-commande par vendeur
    }

    @Test
    void rg10_laMemeConfirmationRecueDeuxFoisNAgitQuUneFois() throws Exception {
        Commande c = commandeDeuxVendeurs();
        Paiement p = paiements.payer(fatou, c.getId());
        assertEquals(StatutPaiement.REUSSI, p.getStatut());
        assertEquals(11, offre(1).getStockPhysique());

        paiements.confirmer(p.getReferenceTransaction());     // la passerelle renvoie la même réponse
        assertEquals(11, offre(1).getStockPhysique());         // pas de 2e sortie de stock
        assertEquals(StatutCommande.PAYEE, commandes.detail(fatou, c.getId()).getStatut());
    }

    @Test
    void rg11_annulationPayeeRembourseeMaisRefuseeApresExpedition() throws Exception {
        Commande c = commandeDeuxVendeurs();
        paiements.payer(fatou, c.getId());
        commandes.annuler(fatou, c.getId());
        assertEquals(StatutCommande.ANNULEE, commandes.detail(fatou, c.getId()).getStatut());
        assertEquals(12, offre(1).getStockPhysique());          // l'article est revenu en stock
        try (Connection cnx = ConnexionBD.getConnection()) {
            assertEquals(StatutPaiement.REMBOURSE, new sn.isep.marche.dao.jdbc.PaiementDaoJdbc()
                    .trouverParCommande(cnx, c.getId()).orElseThrow().getStatut());
        }

        Commande c2 = commandeDeuxVendeurs();
        paiements.payer(fatou, c2.getId());
        Long scAwa = sousCommandeDe(c2, 1L);
        livraison.commencerPreparation(awa, scAwa);
        livraison.expedier(awa, scAwa, "DHL", "DHL-001");
        assertThrows(TransitionInterditeException.class, () -> commandes.annuler(fatou, c2.getId()));
    }

    @Test
    void rg12_commandeLivreeSeulementQuandToutesLesSousCommandesLeSont() {
        Commande c = commandeDeuxVendeurs();
        paiements.payer(fatou, c.getId());
        Long scAwa = sousCommandeDe(c, 1L);
        Long scModou = sousCommandeDe(c, 2L);

        livrer(awa, scAwa);
        assertEquals(StatutCommande.PAYEE, commandes.detail(fatou, c.getId()).getStatut());
        livrer(modou, scModou);
        assertEquals(StatutCommande.LIVREE, commandes.detail(fatou, c.getId()).getStatut());
    }

    @Test
    void rg13_onNeSautePasDEtape() {
        Commande c = commandeDeuxVendeurs();
        Long scAwa = sousCommandeDe(c, 1L);
        // pas encore payée : on ne peut pas préparer
        assertThrows(TransitionInterditeException.class, () -> livraison.commencerPreparation(awa, scAwa));
        paiements.payer(fatou, c.getId());
        // payée mais pas préparée : on ne peut pas expédier
        assertThrows(TransitionInterditeException.class, () -> livraison.expedier(awa, scAwa, "DHL", "X1"));
    }

    @Test
    void rg14_unAvisSeulementApresLivraisonEtUneSeuleFois() {
        Commande c = commandeDeuxVendeurs();
        paiements.payer(fatou, c.getId());
        Long scAwa = sousCommandeDe(c, 1L);
        Long ligne = commandes.detail(fatou, c.getId()).getSousCommandes().stream()
                .filter(sc -> sc.getId().equals(scAwa)).findFirst().orElseThrow()
                .getLignesCommande().iterator().next().getId();

        assertThrows(TransitionInterditeException.class, () -> avis.laisserAvis(fatou, ligne, 5, "Top"));
        livrer(awa, scAwa);
        avis.laisserAvis(fatou, ligne, 5, "Top");
        assertThrows(ServiceException.class, () -> avis.laisserAvis(fatou, ligne, 4, "Encore"));
    }

    @Test
    void rg15_mauvaisMotDePasseEtVendeurQuiToucheLOffreDUnAutre() {
        assertThrows(ServiceException.class, () -> new AuthService().connecter("fatou@marche.sn", "faux"));
        // l'offre 2 est à Modou, pas à Awa
        assertThrows(ServiceException.class, () -> offres.ajusterStock(awa, 2L, 5, "triche"));
        // un client ne peut pas valider une boutique
        assertThrows(ServiceException.class, () -> boutiques.valider(fatou, 1L));
    }

    @Test
    void ef23_releveVendeur() {
        Commande c = commandeDeuxVendeurs();
        paiements.payer(fatou, c.getId());
        ReleveService.Releve r = new ReleveService().monReleve(awa, LocalDate.now(), LocalDate.now());
        assertEquals(0, new BigDecimal("85000.00").compareTo(r.chiffreAffairesBrut()));
        assertEquals(0, new BigDecimal("4250.00").compareTo(r.commissions()));
        assertEquals(0, new BigDecimal("80750.00").compareTo(r.netAReverser()));
    }

    // ---------- aides pour la livraison ----------

    private Long sousCommandeDe(Commande c, Long boutiqueId) {
        return commandes.detail(fatou, c.getId()).getSousCommandes().stream()
                .filter(sc -> sc.getBoutiqueId().equals(boutiqueId))
                .findFirst().orElseThrow().getId();
    }

    private void livrer(Utilisateur vendeur, Long sousCommandeId) {
        livraison.commencerPreparation(vendeur, sousCommandeId);
        livraison.expedier(vendeur, sousCommandeId, "DHL", "DHL-" + sousCommandeId);
        livraison.simulerSuiteDuTrajet(vendeur, sousCommandeId);
    }
}
