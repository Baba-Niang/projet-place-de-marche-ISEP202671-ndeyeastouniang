package sn.isep.marche.ui;

import sn.isep.marche.service.AdresseService;
import sn.isep.marche.service.AuthService;
import sn.isep.marche.service.AvisService;
import sn.isep.marche.service.BoutiqueService;
import sn.isep.marche.service.CatalogueService;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.service.DocumentService;
import sn.isep.marche.service.LivraisonService;
import sn.isep.marche.service.OffreService;
import sn.isep.marche.service.PaiementService;
import sn.isep.marche.service.PanierService;
import sn.isep.marche.service.PasserellePaiement;
import sn.isep.marche.service.PasserelleSimule;
import sn.isep.marche.service.ReleveService;
import sn.isep.marche.service.TransporteurSimule;

/**
 * Un seul exemplaire de chaque service pour toute l'application.
 * La MÊME passerelle sert au paiement et au remboursement.
 */
public final class Services {

    public static final PasserellePaiement PASSERELLE = new PasserelleSimule();

    public static final AuthService AUTH = new AuthService();
    public static final AdresseService ADRESSES = new AdresseService();
    public static final BoutiqueService BOUTIQUES = new BoutiqueService();
    public static final CatalogueService CATALOGUE = new CatalogueService();
    public static final OffreService OFFRES = new OffreService();
    public static final PanierService PANIER = new PanierService();
    public static final CommandeService COMMANDES = new CommandeService(PASSERELLE);
    public static final PaiementService PAIEMENTS = new PaiementService(PASSERELLE);
    public static final LivraisonService LIVRAISON = new LivraisonService(new TransporteurSimule());
    public static final AvisService AVIS = new AvisService();
    public static final ReleveService RELEVES = new ReleveService();
    public static final DocumentService DOCUMENTS = new DocumentService();

    private Services() {
    }
}
