package sn.isep.marche.dao.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.OffreDao;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Offre;

public class OffreDaoJdbc implements OffreDao {

    /** Début commun des requêtes qui affichent une offre avec ses noms (une seule jointure). */
    private static final String SELECT_VUE =
            "SELECT o.*, p.nom AS nom_produit, p.marque, b.nom AS nom_boutique "
          + "FROM offre o "
          + "JOIN produit p  ON p.id = o.produit_id "
          + "JOIN boutique b ON b.id = o.boutique_id ";

    @Override
    public void creer(Connection cnx, Offre o) throws SQLException {
        String sql = "INSERT INTO offre (produit_id, boutique_id, prix, stock_physique, stock_reserve, "
                   + "seuil_alerte, etat, actif) VALUES (?, ?, ?, ?, 0, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, o.getProduitId());
            ps.setLong(2, o.getBoutiqueId());
            ps.setBigDecimal(3, o.getPrix());
            ps.setInt(4, o.getStockPhysique());
            ps.setInt(5, o.getSeuilAlerte());
            ps.setString(6, o.getEtat().name());
            ps.setBoolean(7, o.isActif());
            ps.executeUpdate();
            o.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<Offre> trouverParId(Connection cnx, Long id) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM offre WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public boolean existe(Connection cnx, Long boutiqueId, Long produitId, EtatOffre etat) throws SQLException {
        String sql = "SELECT 1 FROM offre WHERE boutique_id = ? AND produit_id = ? AND etat = ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            ps.setLong(2, produitId);
            ps.setString(3, etat.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<OffreVue> listerParBoutique(Connection cnx, Long boutiqueId) throws SQLException {
        String sql = SELECT_VUE + "WHERE o.boutique_id = ? ORDER BY p.nom";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            return lireVues(ps);
        }
    }

    @Override
    public List<OffreVue> rechercher(Connection cnx, String motCle, int page, int taillePage) throws SQLException {
        boolean avecMot = motCle != null && !motCle.isBlank();
        // MATCH ... AGAINST utilise l'index FULLTEXT de la table produit (EF-09)
        String sql = SELECT_VUE
                + "WHERE o.actif = TRUE AND b.statut = 'VALIDEE' "
                + (avecMot ? "AND MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE) " : "")
                + "ORDER BY o.date_creation DESC, o.id DESC "
                + "LIMIT ? OFFSET ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            int i = 1;
            if (avecMot) {
                ps.setString(i++, motCle.trim() + "*");   // « tec* » trouve « Tecno »
            }
            ps.setInt(i++, taillePage);
            ps.setInt(i, (page - 1) * taillePage);      // page 1 -> on saute 0 ligne
            return lireVues(ps);
        }
    }

    @Override
    public List<OffreVue> listerParProduit(Connection cnx, Long produitId) throws SQLException {
        String sql = SELECT_VUE + "WHERE o.produit_id = ? AND o.actif = TRUE AND b.statut = 'VALIDEE' ORDER BY o.prix";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, produitId);
            return lireVues(ps);
        }
    }

    @Override
    public Map<Long, String> nomsProduits(Connection cnx, Collection<Long> offreIds) throws SQLException {
        Map<Long, String> noms = new HashMap<>();
        if (offreIds.isEmpty()) {
            return noms;
        }
        String points = String.join(",", Collections.nCopies(offreIds.size(), "?"));
        String sql = "SELECT o.id, p.nom FROM offre o JOIN produit p ON p.id = o.produit_id WHERE o.id IN (" + points + ")";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            int i = 1;
            for (Long id : offreIds) {
                ps.setLong(i++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    noms.put(rs.getLong("id"), rs.getString("nom"));
                }
            }
        }
        return noms;
    }

    @Override
    public List<OffreVue> listerApres(Connection cnx, long dernierId, int taille) throws SQLException {
        // Keyset : MySQL saute directement à l'id grâce à la clé primaire (aucune ligne lue pour rien)
        String sql = SELECT_VUE + "WHERE o.id > ? ORDER BY o.id LIMIT ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, dernierId);
            ps.setInt(2, taille);
            return lireVues(ps);
        }
    }

    @Override
    public List<OffreVue> listerPage(Connection cnx, int offset, int taille) throws SQLException {
        // OFFSET : MySQL lit puis jette les « offset » premières lignes (lent sur les dernières pages)
        String sql = SELECT_VUE + "ORDER BY o.id LIMIT ? OFFSET ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, taille);
            ps.setInt(2, offset);
            return lireVues(ps);
        }
    }

    @Override
    public void changerActif(Connection cnx, Long id, boolean actif) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE offre SET actif = ? WHERE id = ?")) {
            ps.setBoolean(1, actif);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public void desactiverToutes(Connection cnx, Long boutiqueId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE offre SET actif = FALSE WHERE boutique_id = ?")) {
            ps.setLong(1, boutiqueId);
            ps.executeUpdate();
        }
    }

    @Override
    public void changerPrix(Connection cnx, Long id, BigDecimal prix) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "UPDATE offre SET prix = ?, version = version + 1 WHERE id = ?")) {
            ps.setBigDecimal(1, prix);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean ajusterStockPhysique(Connection cnx, Long id, int delta) throws SQLException {
        // le WHERE empêche de descendre sous le stock déjà réservé (RG-03)
        String sql = "UPDATE offre SET stock_physique = stock_physique + ?, version = version + 1 "
                   + "WHERE id = ? AND stock_physique + ? >= stock_reserve";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setLong(2, id);
            ps.setInt(3, delta);
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public boolean reserver(Connection cnx, Long id, int versionLue, int quantite) throws SQLException {
        // Verrouillage optimiste (RG-07) :
        //   la ligne n'est modifiée QUE si sa version est encore celle qu'on a lue.
        //   Si un autre client est passé avant, la version a changé -> 0 ligne modifiée.
        String sql = "UPDATE offre "
                   + "SET stock_reserve = stock_reserve + ?, version = version + 1 "
                   + "WHERE id = ? AND version = ? AND stock_physique - stock_reserve >= ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, quantite);
            ps.setLong(2, id);
            ps.setInt(3, versionLue);
            ps.setInt(4, quantite);
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public void liberer(Connection cnx, Long id, int quantite) throws SQLException {
        String sql = "UPDATE offre SET stock_reserve = stock_reserve - ?, version = version + 1 "
                   + "WHERE id = ? AND stock_reserve >= ?";
        executerStock(cnx, sql, id, quantite);
    }

    @Override
    public void confirmerSortie(Connection cnx, Long id, int quantite) throws SQLException {
        String sql = "UPDATE offre SET stock_physique = stock_physique - ?, stock_reserve = stock_reserve - ?, "
                   + "version = version + 1 WHERE id = ? AND stock_reserve >= ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, quantite);
            ps.setInt(2, quantite);
            ps.setLong(3, id);
            ps.setInt(4, quantite);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Stock réservé insuffisant pour l'offre " + id);
            }
        }
    }

    private void executerStock(Connection cnx, String sql, Long id, int quantite) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, quantite);
            ps.setLong(2, id);
            ps.setInt(3, quantite);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Stock réservé insuffisant pour l'offre " + id);
            }
        }
    }

    private List<OffreVue> lireVues(PreparedStatement ps) throws SQLException {
        List<OffreVue> liste = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new OffreVue(lire(rs), rs.getString("nom_produit"),
                        rs.getString("marque"), rs.getString("nom_boutique")));
            }
        }
        return liste;
    }

    /** Une ligne de la table offre -> un objet Offre. */
    static Offre lire(ResultSet rs) throws SQLException {
        return new Offre(rs.getLong("id"), rs.getLong("produit_id"), rs.getLong("boutique_id"),
                rs.getBigDecimal("prix"), rs.getInt("stock_physique"), rs.getInt("stock_reserve"),
                rs.getInt("seuil_alerte"), EtatOffre.valueOf(rs.getString("etat")),
                rs.getBoolean("actif"), rs.getInt("version"), Outils.date(rs, "date_creation"));
    }
}
