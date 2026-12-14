package sn.isep.marche.dao.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sn.isep.marche.dao.ExpeditionDao;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.Expedition;
import sn.isep.marche.modele.TypeEvenement;

public class ExpeditionDaoJdbc implements ExpeditionDao {

    @Override
    public void creer(Connection cnx, Expedition e) throws SQLException {
        String sql = "INSERT INTO expedition (sous_commande_id, transporteur, numero_suivi) VALUES (?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, e.getSousCommandeId());
            ps.setString(2, e.getTransporteur());
            ps.setString(3, e.getNumeroSuivi());
            ps.executeUpdate();
            e.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public Optional<Expedition> trouverParSousCommande(Connection cnx, Long sousCommandeId) throws SQLException {
        try (PreparedStatement ps = cnx.prepareStatement("SELECT * FROM expedition WHERE sous_commande_id = ?")) {
            ps.setLong(1, sousCommandeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Expedition(rs.getLong("id"), rs.getLong("sous_commande_id"),
                        rs.getString("transporteur"), rs.getString("numero_suivi"),
                        Outils.date(rs, "date_creation")));
            }
        }
    }

    @Override
    public void ajouterEvenement(Connection cnx, EvenementSuivi ev) throws SQLException {
        String sql = "INSERT INTO evenement_suivi (expedition_id, type, date, lieu, description) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, ev.getExpeditionId());
            ps.setString(2, ev.getType().name());
            ps.setTimestamp(3, Timestamp.valueOf(ev.getDate()));
            ps.setString(4, ev.getLieu());
            ps.setString(5, ev.getDescription());
            ps.executeUpdate();
            ev.setId(Outils.idGenere(ps));
        }
    }

    @Override
    public List<EvenementSuivi> listerEvenements(Connection cnx, Long expeditionId) throws SQLException {
        List<EvenementSuivi> liste = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(
                "SELECT * FROM evenement_suivi WHERE expedition_id = ? ORDER BY date, id")) {
            ps.setLong(1, expeditionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new EvenementSuivi(rs.getLong("id"), rs.getLong("expedition_id"),
                            TypeEvenement.valueOf(rs.getString("type")), Outils.date(rs, "date"),
                            rs.getString("lieu"), rs.getString("description")));
                }
            }
        }
        return liste;
    }
}
