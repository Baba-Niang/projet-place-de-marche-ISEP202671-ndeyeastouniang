package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.ProduitDao;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.Produit;

public class ProduitDaoJdbc implements ProduitDao {

    @Override
    public void creer(Connection cnx, Produit p) throws SQLException {
        String sql = "INSERT INTO produit (categorie_id, nom, description, marque) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getCategorieId());
            ps.setString(2, p.getNom());
            ps.setString(3, p.getDescription());
            ps.setString(4, p.getMarque());
            ps.executeUpdate();
            p.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<Produit> trouverParId(Connection cnx, Long id) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM produit WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Produit> listerTous(Connection cnx) throws SQLException {
        List<Produit> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM produit ORDER BY nom");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(lire(rs));
            }
        }
        return liste;
    }

    @Override
    public void ajouterAttribut(Connection cnx, Long produitId, String nom, String valeur) throws SQLException {
        String sql = "INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES (?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, produitId);
            ps.setString(2, nom);
            ps.setString(3, valeur);
            ps.executeUpdate();
        }
    }

    @Override
    public List<AttributProduit> listerAttributs(Connection cnx, Long produitId) throws SQLException {
        List<AttributProduit> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM attribut_produit WHERE produit_id = ?")) {
            ps.setLong(1, produitId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new AttributProduit(rs.getLong("id"), rs.getLong("produit_id"),
                            rs.getString("nom"), rs.getString("valeur")));
                }
            }
        }
        return liste;
    }

    private Produit lire(ResultSet rs) throws SQLException {
        return new Produit(rs.getLong("id"), rs.getLong("categorie_id"), rs.getString("nom"),
                rs.getString("description"), rs.getString("marque"));
    }
}
