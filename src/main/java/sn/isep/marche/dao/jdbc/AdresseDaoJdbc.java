package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.AdresseDao;
import sn.isep.marche.modele.Adresse;

public class AdresseDaoJdbc implements AdresseDao {

    @Override
    public void creer(Connection cnx, Adresse a) throws SQLException {
        String sql = "INSERT INTO adresse (utilisateur_id, pays, ville, rue, par_defaut) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, a.getClientId());
            ps.setString(2, a.getPays());
            ps.setString(3, a.getVille());
            ps.setString(4, a.getRue());
            ps.setBoolean(5, a.isParDefaut());
            ps.executeUpdate();
            a.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<Adresse> trouverParId(Connection cnx, Long id) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM adresse WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Adresse> listerParClient(Connection cnx, Long clientId) throws SQLException {
        String sql = "SELECT * FROM adresse WHERE utilisateur_id = ? ORDER BY par_defaut DESC, id";
        List<Adresse> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        }
        return liste;
    }

    @Override
    public void definirParDefaut(Connection cnx, Long clientId, Long adresseId) throws SQLException {
        // une seule requête : vrai pour l'adresse choisie, faux pour toutes les autres
        String sql = "UPDATE adresse SET par_defaut = (id = ?) WHERE utilisateur_id = ?";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, adresseId);
            ps.setLong(2, clientId);
            ps.executeUpdate();
        }
    }

    private Adresse lire(ResultSet rs) throws SQLException {
        Adresse a = new Adresse(rs.getLong("utilisateur_id"), rs.getString("pays"),
                rs.getString("ville"), rs.getString("rue"), rs.getBoolean("par_defaut"));
        a.setId(rs.getLong("id"));
        return a;
    }
}
