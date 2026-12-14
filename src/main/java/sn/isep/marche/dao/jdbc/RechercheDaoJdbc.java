package sn.isep.marche.dao.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.dao.RechercheDao;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.ValeurFacette;

/**
 * Le WHERE est construit morceau par morceau selon les filtres choisis.
 * Les valeurs vont TOUJOURS dans des « ? » (jamais collées dans le texte SQL).
 */
public class RechercheDaoJdbc implements RechercheDao {

    private static final String FROM =
            " FROM offre o JOIN produit p ON p.id = o.produit_id JOIN boutique b ON b.id = o.boutique_id ";

    /** Le texte du WHERE + la liste des valeurs à mettre dans les « ? », dans l'ordre. */
    private record Filtre(String where, List<Object> valeurs) {
    }

    private Filtre filtre(CritereRecherche c, List<Long> categories) {
        StringBuilder w = new StringBuilder(" WHERE o.actif = TRUE AND b.statut = 'VALIDEE' ");
        List<Object> v = new ArrayList<>();
        if (c.aMotCle()) {
            w.append(" AND MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE) ");
            v.add(motCleBooleen(c.getMotCle()));
        }
        if (!categories.isEmpty()) {
            w.append(" AND p.categorie_id IN (").append(points(categories.size())).append(") ");
            v.addAll(categories);
        }
        if (c.getPrixMin() != null) {
            w.append(" AND o.prix >= ? ");
            v.add(c.getPrixMin());
        }
        if (c.getPrixMax() != null) {
            w.append(" AND o.prix <= ? ");
            v.add(c.getPrixMax());
        }
        if (c.getBoutiqueId() != null) {
            w.append(" AND o.boutique_id = ? ");
            v.add(c.getBoutiqueId());
        }
        if (c.getMarque() != null && !c.getMarque().isBlank()) {
            w.append(" AND p.marque = ? ");
            v.add(c.getMarque());
        }
        if (c.getEtat() != null) {
            w.append(" AND o.etat = ? ");
            v.add(c.getEtat().name());
        }
        if (c.isDisponibleUniquement()) {
            w.append(" AND o.stock_physique - o.stock_reserve > 0 ");
        }
        for (Map.Entry<String, List<String>> a : c.getAttributs().entrySet()) {
            // « le produit a l'attribut Couleur = Noir ou Blanc »
            w.append(" AND EXISTS (SELECT 1 FROM attribut_produit ap WHERE ap.produit_id = p.id AND ap.nom = ? AND ap.valeur IN (")
             .append(points(a.getValue().size())).append(")) ");
            v.add(a.getKey());
            v.addAll(a.getValue());
        }
        if (c.getNoteMin() != null) {
            w.append(" AND (SELECT AVG(av.note) FROM avis av JOIN ligne_commande lc ON lc.id = av.ligne_commande_id ")
             .append("WHERE lc.offre_id = o.id) >= ? ");
            v.add(BigDecimal.valueOf(c.getNoteMin()));
        }
        return new Filtre(w.toString(), v);
    }

    @Override
    public List<OffreVue> chercher(Connection cnx, CritereRecherche c, List<Long> categories) throws SQLException {
        Filtre f = filtre(c, categories);
        String ordre = switch (c.getCritereTri()) {
            case PRIX_CROISSANT -> " ORDER BY o.prix ASC, o.id ";
            case PRIX_DECROISSANT -> " ORDER BY o.prix DESC, o.id ";
            case NOUVEAUTE -> " ORDER BY o.date_creation DESC, o.id DESC ";
            default -> c.aMotCle()
                    ? " ORDER BY MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE) DESC, o.id "
                    : " ORDER BY o.date_creation DESC, o.id DESC ";
        };
        String sql = "SELECT o.*, p.nom AS nom_produit, p.marque, b.nom AS nom_boutique" + FROM + f.where()
                + ordre + " LIMIT ? OFFSET ?";
        List<Object> valeurs = new ArrayList<>(f.valeurs());
        if (ordre.contains("MATCH")) {
            valeurs.add(motCleBooleen(c.getMotCle()));
        }
        valeurs.add(c.getTaillePage());     // 50 maximum (voir CritereRecherche)
        valeurs.add(c.getOffset());

        List<OffreVue> liste = new ArrayList<>();
        try (PreparedStatement ps = preparer(cnx, sql, valeurs); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new OffreVue(OffreDaoJdbc.lire(rs), rs.getString("nom_produit"),
                        rs.getString("marque"), rs.getString("nom_boutique")));
            }
        }
        return liste;
    }

    @Override
    public long compter(Connection cnx, CritereRecherche c, List<Long> categories) throws SQLException {
        Filtre f = filtre(c, categories);
        try (PreparedStatement ps = preparer(cnx, "SELECT COUNT(*)" + FROM + f.where(), f.valeurs());
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Override
    public List<Facette> facettes(Connection cnx, CritereRecherche c, List<Long> categories) throws SQLException {
        Filtre f = filtre(c, categories);
        // UNE seule requête regroupe les résultats par (catégorie, marque, vendeur, état, tranche de prix,
        // disponibilité) : quelques centaines de lignes au lieu de 50 000. Java additionne ensuite
        // pour obtenir chaque facette (au lieu de 6 requêtes GROUP BY sur toute la table).
        String sql = "SELECT CONCAT(p.categorie_id, ':', cat.nom) AS categorie, p.marque, "
                + "CONCAT(b.id, ':', b.nom) AS vendeur, o.etat, "
                + "CASE WHEN o.prix < 10000 THEN '1:Moins de 10 000' WHEN o.prix < 50000 THEN '2:10 000 à 50 000' "
                + "     WHEN o.prix < 100000 THEN '3:50 000 à 100 000' ELSE '4:Plus de 100 000' END AS prix, "
                + "CASE WHEN o.stock_physique - o.stock_reserve > 0 THEN 'En stock' ELSE 'Épuisé' END AS dispo, "
                + "COUNT(*) AS nb" + FROM + " JOIN categorie cat ON cat.id = p.categorie_id " + f.where()
                + " GROUP BY categorie, p.marque, vendeur, o.etat, prix, dispo";
        String[] noms = {"Catégorie", "Marque", "Vendeur", "État", "Prix", "Disponibilité"};
        List<Map<String, Long>> comptes = new ArrayList<>();
        for (int i = 0; i < noms.length; i++) {
            comptes.add(new java.util.HashMap<>());
        }
        try (PreparedStatement ps = preparer(cnx, sql, f.valeurs()); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long nb = rs.getLong("nb");
                for (int i = 0; i < noms.length; i++) {
                    String valeur = rs.getString(i + 1);
                    if (valeur != null) {
                        comptes.get(i).merge(valeur, nb, Long::sum);
                    }
                }
            }
        }
        List<Facette> liste = new ArrayList<>();
        for (int i = 0; i < noms.length; i++) {
            Facette facette = new Facette(noms[i]);
            comptes.get(i).entrySet().stream()
                    .sorted(noms[i].equals("Prix") ? Map.Entry.comparingByKey()
                            : Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(30)
                    .forEach(e -> facette.ajouterValeur(new ValeurFacette(facette, e.getKey(), e.getValue())));
            liste.add(facette);
        }

        // Une facette par nom d'attribut (Couleur, Taille…), en UNE requête
        String sqlAttr = "SELECT ap.nom, ap.valeur, COUNT(*) AS nb" + FROM
                + " JOIN attribut_produit ap ON ap.produit_id = p.id " + f.where()
                + " GROUP BY ap.nom, ap.valeur ORDER BY ap.nom, nb DESC";
        try (PreparedStatement ps = preparer(cnx, sqlAttr, f.valeurs()); ResultSet rs = ps.executeQuery()) {
            Facette courante = null;
            while (rs.next()) {
                String nom = rs.getString("nom");
                if (courante == null || !courante.getNom().equals(nom)) {
                    courante = new Facette(nom);
                    liste.add(courante);
                }
                courante.ajouterValeur(new ValeurFacette(courante, rs.getString("valeur"), rs.getLong("nb")));
            }
        }
        return liste;
    }

    private PreparedStatement preparer(Connection cnx, String sql, List<Object> valeurs) throws SQLException {
        PreparedStatement ps = cnx.prepareStatement(sql);
        for (int i = 0; i < valeurs.size(); i++) {
            ps.setObject(i + 1, valeurs.get(i));
        }
        return ps;
    }

    /** « sac cuir » -> « +sac* +cuir* » : tous les mots, début de mot accepté. */
    private static String motCleBooleen(String motCle) {
        StringBuilder sb = new StringBuilder();
        for (String mot : motCle.trim().split("\\s+")) {
            String propre = mot.replaceAll("[^\\p{L}\\p{N}]", "");
            if (!propre.isEmpty()) {
                sb.append('+').append(propre).append("* ");
            }
        }
        return sb.toString().trim();
    }

    private static String points(int n) {
        return String.join(",", java.util.Collections.nCopies(n, "?"));
    }
}
