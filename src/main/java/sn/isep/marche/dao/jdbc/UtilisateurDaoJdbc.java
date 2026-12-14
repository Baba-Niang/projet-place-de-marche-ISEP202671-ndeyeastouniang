package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import sn.isep.marche.dao.UtilisateurDao;
import sn.isep.marche.modele.Administrateur;
import sn.isep.marche.modele.Client;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.modele.Vendeur;

public class UtilisateurDaoJdbc implements UtilisateurDao {

    @Override
    public Optional<Utilisateur> trouverParEmail(Connection cnx, String email) throws SQLException {
        String sql = "SELECT * FROM utilisateur WHERE email = ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Utilisateur> trouverParId(Connection cnx, Long id) throws SQLException {
        String sql = "SELECT * FROM utilisateur WHERE id = ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public void creer(Connection cnx, Utilisateur u) throws SQLException {
        String sql = "INSERT INTO utilisateur (prenom, nom, email, telephone, mot_de_passe_hache, sel, role) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getPrenom());
            ps.setString(2, u.getNom());
            ps.setString(3, u.getEmail());
            ps.setString(4, u.getTelephone());
            ps.setString(5, u.getMotDePasseHache());
            ps.setString(6, u.getSel());
            ps.setString(7, u.getRole());
            ps.executeUpdate();
            u.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public void changerRole(Connection cnx, Long id, String role) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE utilisateur SET role = ? WHERE id = ?")) {
            ps.setString(1, role);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    /** Une ligne de la table -> le bon objet Java selon la colonne role. */
    private Utilisateur lire(ResultSet rs) throws SQLException {
        Utilisateur u = switch (rs.getString("role")) {
            case "ADMIN" -> new Administrateur();
            case "VENDEUR" -> new Vendeur();
            default -> new Client();
        };
        u.setId(rs.getLong("id"));
        u.setPrenom(rs.getString("prenom"));
        u.setNom(rs.getString("nom"));
        u.setEmail(rs.getString("email"));
        u.setTelephone(rs.getString("telephone"));
        u.setMotDePasseHache(rs.getString("mot_de_passe_hache"));
        u.setSel(rs.getString("sel"));
        return u;
    }
}
