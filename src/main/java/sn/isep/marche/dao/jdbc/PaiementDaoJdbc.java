package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import sn.isep.marche.dao.PaiementDao;
import sn.isep.marche.modele.Paiement;
import sn.isep.marche.modele.StatutPaiement;

public class PaiementDaoJdbc implements PaiementDao {

    @Override
    public void creer(Connection cnx, Paiement p) throws SQLException {
        String sql = "INSERT INTO paiement (commande_id, montant, statut, reference_transaction) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getCommandeId());
            ps.setBigDecimal(2, p.getMontant());
            ps.setString(3, p.getStatut().name());
            ps.setString(4, p.getReferenceTransaction());
            ps.executeUpdate();
            p.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<Paiement> trouverParReference(Connection cnx, String reference) throws SQLException {
        return trouverUn(cnx, "SELECT * FROM paiement WHERE reference_transaction = ?", reference);
    }

    @Override
    public Optional<Paiement> trouverParCommande(Connection cnx, Long commandeId) throws SQLException {
        String sql = "SELECT * FROM paiement WHERE commande_id = ? ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public boolean changerStatutSiEnAttente(Connection cnx, Long id, StatutPaiement statut) throws SQLException {
        String sql = "UPDATE paiement SET statut = ? WHERE id = ? AND statut = 'EN_ATTENTE'";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public void changerStatut(Connection cnx, Long id, StatutPaiement statut) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("UPDATE paiement SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Optional<Paiement> trouverUn(Connection cnx, String sql, String valeur) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setString(1, valeur);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(lire(rs)) : Optional.empty();
            }
        }
    }

    private Paiement lire(ResultSet rs) throws SQLException {
        return new Paiement(rs.getLong("id"), rs.getLong("commande_id"), rs.getBigDecimal("montant"),
                StatutPaiement.valueOf(rs.getString("statut")), rs.getString("reference_transaction"),
                Outils.date(rs, "date_paiement"));
    }
}
