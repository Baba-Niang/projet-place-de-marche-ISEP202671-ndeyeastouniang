package sn.isep.marche.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Offre;

public interface OffreDao {

    void creer(Connection cnx, Offre o) throws SQLException;

    Optional<Offre> trouverParId(Connection cnx, Long id) throws SQLException;

    /** Vrai si la boutique a déjà une offre pour ce produit dans cet état (RG-02). */
    boolean existe(Connection cnx, Long boutiqueId, Long produitId, EtatOffre etat) throws SQLException;

    List<OffreVue> listerParBoutique(Connection cnx, Long boutiqueId) throws SQLException;

    /** Offres visibles au catalogue : actives, boutique VALIDEE ; motCle peut être null. */
    List<OffreVue> rechercher(Connection cnx, String motCle, int page, int taillePage) throws SQLException;

    /** Offres visibles d'un produit (fiche produit : « vendu par 3 vendeurs »). */
    List<OffreVue> listerParProduit(Connection cnx, Long produitId) throws SQLException;

    /** Nom du produit de chaque offre, en UNE requête (factures, bons de préparation). */
    Map<Long, String> nomsProduits(Connection cnx, Collection<Long> offreIds) throws SQLException;

    /** Pagination par curseur (keyset) : les offres d'id > dernierId. */
    List<OffreVue> listerApres(Connection cnx, long dernierId, int taille) throws SQLException;

    /** Pagination classique LIMIT/OFFSET, pour comparer avec le curseur. */
    List<OffreVue> listerPage(Connection cnx, int offset, int taille) throws SQLException;

    void changerActif(Connection cnx, Long id, boolean actif) throws SQLException;

    /** RG-01 : quand une boutique est suspendue, toutes ses offres sont désactivées. */
    void desactiverToutes(Connection cnx, Long boutiqueId) throws SQLException;

    void changerPrix(Connection cnx, Long id, BigDecimal prix) throws SQLException;

    /** Ajoute (ou enlève si négatif) des unités au stock physique. Faux si le stock deviendrait trop bas. */
    boolean ajusterStockPhysique(Connection cnx, Long id, int delta) throws SQLException;

    /**
     * Réserve des unités avec verrouillage optimiste (RG-07).
     * Faux si quelqu'un a modifié l'offre entre-temps ou si le stock ne suffit plus.
     */
    boolean reserver(Connection cnx, Long id, int versionLue, int quantite) throws SQLException;

    /** Rend des unités réservées (annulation, expiration). */
    void liberer(Connection cnx, Long id, int quantite) throws SQLException;

    /** Paiement : les unités réservées sortent pour de bon du stock physique. */
    void confirmerSortie(Connection cnx, Long id, int quantite) throws SQLException;
}
