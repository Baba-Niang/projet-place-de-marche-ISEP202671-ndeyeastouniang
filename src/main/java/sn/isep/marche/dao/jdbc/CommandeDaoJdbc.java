package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import sn.isep.marche.dao.CommandeDao;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.StatutCommande;

public class CommandeDaoJdbc implements CommandeDao {

    @Override
    public void creer(Connection cnx, Commande c) throws SQLException {
        // 1) INSERT avec un numéro provisoire (la colonne numero est NOT NULL UNIQUE)
        String sql = "INSERT INTO commande (numero, client_id, adresse_id, statut, montant_total, date_creation) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "TMP-" + UUID.randomUUID().toString().substring(0, 24));   // 28 caractères, la colonne en accepte 30
            ps.setLong(2, c.getClientId());
            ps.setLong(3, c.getAdresseId());
            ps.setString(4, c.getStatut().name());
            ps.setBigDecimal(5, c.getMontantTotal());
            ps.setTimestamp(6, Timestamp.valueOf(c.getDateCreation()));
            ps.executeUpdate();
            c.setId(Outils.idGenere(ps));
        }
        // 2) Le vrai numéro se fabrique avec l'id : CMD-2026-000007
        c.setNumero(String.format("CMD-%d-%06d", c.getDateCreation().getYear(), c.getId()));
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE commande SET numero = ? WHERE id = ?")) {
            ps.setString(1, c.getNumero());
            ps.setLong(2, c.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Commande> trouverParId(Connection cnx, Long id) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM commande WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Commande> listerParClient(Connection cnx, Long clientId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "SELECT * FROM commande WHERE client_id = ? ORDER BY date_creation DESC, id DESC")) {
            ps.setLong(1, clientId);
            return lireListe(ps);
        }
    }

    @Override
    public List<Commande> listerEnAttenteAvant(Connection cnx, LocalDateTime limite) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "SELECT * FROM commande WHERE statut = 'EN_ATTENTE' AND date_creation < ?")) {
            ps.setTimestamp(1, Timestamp.valueOf(limite));
            return lireListe(ps);
        }
    }

    @Override
    public void changerStatut(Connection cnx, Long id, StatutCommande statut) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE commande SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean changerStatutSi(Connection cnx, Long id, StatutCommande attendu, StatutCommande nouveau)
            throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(
                "UPDATE commande SET statut = ? WHERE id = ? AND statut = ?")) {
            ps.setString(1, nouveau.name());
            ps.setLong(2, id);
            ps.setString(3, attendu.name());
            return ps.executeUpdate() == 1;
        }
    }

    private List<Commande> lireListe(PreparedStatement ps) throws SQLException {
        List<Commande> liste = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(lire(rs));
            }
        }
        return liste;
    }

    private Commande lire(ResultSet rs) throws SQLException {
        return new Commande(rs.getLong("id"), rs.getString("numero"), rs.getLong("client_id"),
                rs.getLong("adresse_id"), StatutCommande.valueOf(rs.getString("statut")),
                rs.getBigDecimal("montant_total"), Outils.date(rs, "date_creation"));
    }
}
