package sn.isep.marche.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.BoutiqueDao;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.UtilisateurDao;
import sn.isep.marche.dao.jdbc.BoutiqueDaoJdbc;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.dao.jdbc.UtilisateurDaoJdbc;
import sn.isep.marche.modele.Boutique;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.modele.Utilisateur;

/** EF-02, EF-03 et RG-01 : vie d'une boutique. */
public class BoutiqueService {

    private final BoutiqueDao boutiqueDao = new BoutiqueDaoJdbc();
    private final OffreDao offreDao = new OffreDaoJdbc();
    private final UtilisateurDao utilisateurDao = new UtilisateurDaoJdbc();

    /** EF-02 : un utilisateur demande l'ouverture de sa boutique (statut EN_ATTENTE). */
    public Boutique demanderOuverture(Utilisateur u, String nom, String description,
                                      String typeReversement, String coordonnees) {
        if (u == null || u.getId() == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        if ("ADMIN".equals(u.getRole())) {
            throw new AccesRefuseException("Un administrateur ne peut pas ouvrir de boutique.");
        }
        Controle.exigerTexte(nom, "Nom de la boutique");
        Controle.exigerTexte(typeReversement, "Moyen de reversement");
        Controle.exigerTexte(coordonnees, "Coordonnées de reversement");

        return Transaction.executer(cnx -> {
            if (boutiqueDao.trouverParVendeur(cnx, u.getId()).isPresent()) {
                throw new ServiceException("Vous avez déjà une boutique.");
            }
            Boutique b = new Boutique(null, u.getId(), nom.trim(), description, typeReversement.trim(),
                    coordonnees.trim(), StatutBoutique.EN_ATTENTE, null);
            boutiqueDao.creer(cnx, b);
            return b;
        });
    }

    /** EF-03 : l'admin valide ; le propriétaire devient VENDEUR. */
    public void valider(Utilisateur admin, Long boutiqueId) {
        Controle.exigerRole(admin, "ADMIN");
        Transaction.executer(cnx -> {
            Boutique b = charger(cnx, boutiqueId);
            if (b.getStatut() != StatutBoutique.EN_ATTENTE) {
                throw new TransitionInterditeException("Seule une boutique en attente peut être validée.");
            }
            boutiqueDao.changerStatut(cnx, boutiqueId, StatutBoutique.VALIDEE);
            utilisateurDao.changerRole(cnx, b.getVendeurId(), "VENDEUR");
            return null;
        });
    }

    /** EF-03 + RG-01 : suspendre une boutique désactive toutes ses offres. */
    public void suspendre(Utilisateur admin, Long boutiqueId) {
        Controle.exigerRole(admin, "ADMIN");
        Transaction.executer(cnx -> {
            Boutique b = charger(cnx, boutiqueId);
            if (b.getStatut() != StatutBoutique.VALIDEE) {
                throw new TransitionInterditeException("Seule une boutique validée peut être suspendue.");
            }
            boutiqueDao.changerStatut(cnx, boutiqueId, StatutBoutique.SUSPENDUE);
            offreDao.desactiverToutes(cnx, boutiqueId);
            CacheCatalogue.offresModifiees();
            return null;
        });
    }

    /** EF-03 : réactivation. Les offres restent désactivées : le vendeur les réactive lui-même. */
    public void reactiver(Utilisateur admin, Long boutiqueId) {
        Controle.exigerRole(admin, "ADMIN");
        Transaction.executer(cnx -> {
            Boutique b = charger(cnx, boutiqueId);
            if (b.getStatut() != StatutBoutique.SUSPENDUE) {
                throw new TransitionInterditeException("Seule une boutique suspendue peut être réactivée.");
            }
            boutiqueDao.changerStatut(cnx, boutiqueId, StatutBoutique.VALIDEE);
            CacheCatalogue.offresModifiees();
            return null;
        });
    }

    public List<Boutique> listerParStatut(Utilisateur admin, StatutBoutique statut) {
        Controle.exigerRole(admin, "ADMIN");
        return Transaction.executer(cnx -> boutiqueDao.listerParStatut(cnx, statut));
    }

    /** La boutique de l'utilisateur connecté (vide s'il n'en a pas). */
    public Optional<Boutique> maBoutique(Utilisateur u) {
        if (u == null || u.getId() == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        return Transaction.executer(cnx -> boutiqueDao.trouverParVendeur(cnx, u.getId()));
    }

    private Boutique charger(Connection cnx, Long id) throws SQLException {
        return boutiqueDao.trouverParId(cnx, id).orElseThrow(() -> new IntrouvableException("Boutique introuvable."));
    }
}
