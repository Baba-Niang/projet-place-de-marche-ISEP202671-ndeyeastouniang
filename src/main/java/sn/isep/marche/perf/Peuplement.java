package sn.isep.marche.perf;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Random;

/**
 * Programme de peuplement (section 7 de l'énoncé) : remplit la base marche_perf avec
 * 50 vendeurs, 20 000 produits, 50 000 offres et 10 000 commandes.
 *
 * executeBatch() : au lieu d'envoyer 50 000 INSERT un par un (50 000 allers-retours),
 * on les empile avec addBatch() et on les envoie par paquets de 1 000.
 *
 * Lancer :  mvn -q compile exec:java -Dexec.mainClass=sn.isep.marche.perf.Peuplement
 */
public class Peuplement {

    static final int VENDEURS = 50;
    static final int CLIENTS = 200;
    static final int PRODUITS = 20_000;
    static final int OFFRES = 50_000;
    static final int COMMANDES = 10_000;
    private static final int PAQUET = 1_000;

    // mêmes haché et sel que les comptes de test : mot de passe passer123
    private static final String HACHE = "m4aXiS/ruIFDsymLjVQe5P6MNiwdYoOz+b9cfuUrS5Q=";
    private static final String SEL = "h1T3TgBDc3kt9UhzccfJ7w==";

    static final String[] TYPES = {"Téléphone", "Sac", "T-shirt", "Chaussure", "Montre", "Casque", "Ordinateur",
        "Robe", "Pantalon", "Chemise", "Tablette", "Enceinte", "Boubou", "Lunettes", "Parfum"};
    static final String[] MARQUES = {"Tecno", "Samsung", "Itel", "Infinix", "Apple", "Xiaomi", "Nike", "Adidas",
        "Puma", "HP", "Dell", "Lenovo", "JBL", "Sony", "Casio", "Zara", "Made in Sénégal", "Artisan de Thiès"};
    static final String[] COULEURS = {"Noir", "Blanc", "Rouge", "Bleu", "Vert", "Jaune", "Gris", "Marron"};
    static final String[] TAILLES = {"S", "M", "L", "XL", "Unique"};
    private static final long[] CATEGORIES = {3, 4, 5};

    public static void main(String[] args) throws Exception {
        long debut = System.nanoTime();
        System.out.println("1/6 Création de la base " + OutilsPerf.BASE + "…");
        OutilsPerf.recreerBase();
        Random hasard = new Random(42);                    // même graine = mêmes données à chaque fois

        try (Connection cnx = OutilsPerf.connexionDirecte()) {
            cnx.setAutoCommit(false);
            long idDepartUtilisateurs = OutilsPerf.nombre(cnx, "SELECT MAX(id) FROM utilisateur") + 1;

            System.out.println("2/6 " + VENDEURS + " vendeurs, leurs boutiques, " + CLIENTS + " clients…");
            try (PreparedStatement u = cnx.prepareStatement("INSERT INTO utilisateur (id, prenom, nom, email, telephone, "
                    + "mot_de_passe_hache, sel, role) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                for (int i = 0; i < VENDEURS + CLIENTS; i++) {
                    boolean vendeur = i < VENDEURS;
                    u.setLong(1, idDepartUtilisateurs + i);
                    u.setString(2, vendeur ? "Vendeur" : "Client");
                    u.setString(3, "N" + i);
                    u.setString(4, (vendeur ? "vendeur" : "client") + i + "@perf.sn");
                    u.setString(5, "7700" + String.format("%05d", i));
                    u.setString(6, HACHE);
                    u.setString(7, SEL);
                    u.setString(8, vendeur ? "VENDEUR" : "CLIENT");
                    u.addBatch();
                }
                u.executeBatch();
            }
            long idDepartBoutiques = OutilsPerf.nombre(cnx, "SELECT MAX(id) FROM boutique") + 1;
            try (PreparedStatement b = cnx.prepareStatement("INSERT INTO boutique (id, vendeur_id, nom, description, "
                    + "type_reversement, coordonnees_reversement, statut, taux_commission) VALUES (?, ?, ?, ?, 'Wave', ?, 'VALIDEE', ?)")) {
                for (int i = 0; i < VENDEURS; i++) {
                    b.setLong(1, idDepartBoutiques + i);
                    b.setLong(2, idDepartUtilisateurs + i);
                    b.setString(3, "Boutique " + i);
                    b.setString(4, "Boutique de test n° " + i);
                    b.setString(5, "7700" + String.format("%05d", i));
                    b.setBigDecimal(6, i % 5 == 0 ? new BigDecimal("0.0700") : null);   // 1 sur 5 a son propre taux
                    b.addBatch();
                }
                b.executeBatch();
            }
            try (PreparedStatement a = cnx.prepareStatement("INSERT INTO adresse (utilisateur_id, pays, ville, rue, par_defaut) "
                    + "VALUES (?, 'Sénégal', 'Dakar', ?, TRUE)");
                 PreparedStatement p = cnx.prepareStatement("INSERT INTO panier (client_id) VALUES (?)")) {
                for (int i = 0; i < CLIENTS; i++) {
                    long clientId = idDepartUtilisateurs + VENDEURS + i;
                    a.setLong(1, clientId);
                    a.setString(2, "Rue " + i);
                    a.addBatch();
                    p.setLong(1, clientId);
                    p.addBatch();
                }
                a.executeBatch();
                p.executeBatch();
            }
            cnx.commit();

            System.out.println("3/6 " + PRODUITS + " produits et leurs attributs…");
            long idDepartProduits = OutilsPerf.nombre(cnx, "SELECT MAX(id) FROM produit") + 1;
            try (PreparedStatement p = cnx.prepareStatement(
                    "INSERT INTO produit (id, categorie_id, nom, description, marque) VALUES (?, ?, ?, ?, ?)");
                 PreparedStatement at = cnx.prepareStatement(
                    "INSERT INTO attribut_produit (produit_id, nom, valeur) VALUES (?, ?, ?)")) {
                for (int i = 0; i < PRODUITS; i++) {
                    long id = idDepartProduits + i;
                    String type = TYPES[hasard.nextInt(TYPES.length)];
                    String marque = MARQUES[hasard.nextInt(MARQUES.length)];
                    String couleur = COULEURS[hasard.nextInt(COULEURS.length)];
                    p.setLong(1, id);
                    p.setLong(2, CATEGORIES[hasard.nextInt(CATEGORIES.length)]);
                    p.setString(3, type + " " + marque + " modèle " + i);
                    p.setString(4, type + " " + couleur.toLowerCase() + " de la marque " + marque + ", qualité garantie");
                    p.setString(5, marque);
                    p.addBatch();
                    at.setLong(1, id);
                    at.setString(2, "Couleur");
                    at.setString(3, couleur);
                    at.addBatch();
                    at.setLong(1, id);
                    at.setString(2, "Taille");
                    at.setString(3, TAILLES[hasard.nextInt(TAILLES.length)]);
                    at.addBatch();
                    if (i % PAQUET == 0) {
                        p.executeBatch();
                        at.executeBatch();
                    }
                }
                p.executeBatch();
                at.executeBatch();
            }
            cnx.commit();

            System.out.println("4/6 " + OFFRES + " offres et leur stock initial…");
            long idDepartOffres = OutilsPerf.nombre(cnx, "SELECT MAX(id) FROM offre") + 1;
            try (PreparedStatement o = cnx.prepareStatement("INSERT INTO offre (id, produit_id, boutique_id, prix, "
                    + "stock_physique, seuil_alerte, etat, date_creation) VALUES (?, ?, ?, ?, ?, 5, ?, ?)");
                 PreparedStatement m = cnx.prepareStatement(
                    "INSERT INTO mouvement_stock (offre_id, type, quantite, motif) VALUES (?, 'ENTREE', ?, 'Stock initial')")) {
                // offre n° k : produit k % PRODUITS, boutique différente à chaque « tour »
                // -> jamais deux offres identiques (même boutique, même produit, même état), RG-02
                for (int k = 0; k < OFFRES; k++) {
                    long id = idDepartOffres + k;
                    int tour = k / PRODUITS;
                    int stock = hasard.nextInt(100);
                    o.setLong(1, id);
                    o.setLong(2, idDepartProduits + (k % PRODUITS));
                    o.setLong(3, idDepartBoutiques + ((k % PRODUITS + tour * 17) % VENDEURS));
                    o.setBigDecimal(4, BigDecimal.valueOf(1_000 + hasard.nextInt(300) * 500L));
                    o.setInt(5, stock);
                    o.setString(6, hasard.nextInt(5) == 0 ? "OCCASION" : "NEUF");
                    o.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now().minusMinutes(hasard.nextInt(500_000))));
                    o.addBatch();
                    m.setLong(1, id);
                    m.setInt(2, Math.max(stock, 1));
                    m.addBatch();
                    if (k % PAQUET == 0) {
                        o.executeBatch();
                        m.executeBatch();
                    }
                }
                o.executeBatch();
                m.executeBatch();
            }
            cnx.commit();

            System.out.println("5/6 " + COMMANDES + " commandes (déjà payées ou livrées)…");
            long idDepartAdresses = OutilsPerf.nombre(cnx, "SELECT MIN(id) FROM adresse WHERE utilisateur_id >= "
                    + (idDepartUtilisateurs + VENDEURS));
            try (PreparedStatement c = cnx.prepareStatement("INSERT INTO commande (id, numero, client_id, adresse_id, "
                    + "statut, montant_total, date_creation) VALUES (?, ?, ?, ?, ?, ?, ?)");
                 PreparedStatement sc = cnx.prepareStatement("INSERT INTO sous_commande (id, commande_id, boutique_id, "
                    + "statut, montant_total) VALUES (?, ?, ?, ?, ?)");
                 PreparedStatement l = cnx.prepareStatement("INSERT INTO ligne_commande (sous_commande_id, offre_id, "
                    + "prix_unitaire, quantite, sous_total, taux_commission, montant_commission, montant_net) "
                    + "VALUES (?, ?, ?, ?, ?, 0.1000, ?, ?)")) {
                for (int i = 1; i <= COMMANDES; i++) {
                    int client = hasard.nextInt(CLIENTS);
                    int k = hasard.nextInt(OFFRES);
                    long boutique = idDepartBoutiques + ((k % PRODUITS + (k / PRODUITS) * 17) % VENDEURS);
                    BigDecimal prix = BigDecimal.valueOf(1_000 + hasard.nextInt(300) * 500L);
                    int qte = 1 + hasard.nextInt(3);
                    BigDecimal total = prix.multiply(BigDecimal.valueOf(qte));
                    BigDecimal commission = total.multiply(new BigDecimal("0.10")).setScale(2);
                    boolean livree = hasard.nextBoolean();
                    LocalDateTime date = LocalDateTime.now().minusDays(hasard.nextInt(365));
                    c.setLong(1, i);
                    c.setString(2, String.format("CMD-%d-%06d", date.getYear(), i));
                    c.setLong(3, idDepartUtilisateurs + VENDEURS + client);
                    c.setLong(4, idDepartAdresses + client);
                    c.setString(5, livree ? "LIVREE" : "PAYEE");
                    c.setBigDecimal(6, total);
                    c.setTimestamp(7, Timestamp.valueOf(date));
                    c.addBatch();
                    sc.setLong(1, i);
                    sc.setLong(2, i);
                    sc.setLong(3, boutique);
                    sc.setString(4, livree ? "LIVREE" : "PAYEE");
                    sc.setBigDecimal(5, total);
                    sc.addBatch();
                    l.setLong(1, i);
                    l.setLong(2, idDepartOffres + k);
                    l.setBigDecimal(3, prix);
                    l.setInt(4, qte);
                    l.setBigDecimal(5, total);
                    l.setBigDecimal(6, commission);
                    l.setBigDecimal(7, total.subtract(commission));
                    l.addBatch();
                    if (i % PAQUET == 0) {
                        c.executeBatch();
                        sc.executeBatch();
                        l.executeBatch();
                    }
                }
                c.executeBatch();
                sc.executeBatch();
                l.executeBatch();
            }
            cnx.commit();

            System.out.println("6/6 Vérification :");
            for (String t : new String[] {"utilisateur", "boutique", "produit", "attribut_produit", "offre", "commande"}) {
                System.out.printf("   %-17s %,d lignes%n", t, OutilsPerf.nombre(cnx, "SELECT COUNT(*) FROM " + t));
            }
        }
        System.out.printf("Terminé en %.1f s.%n", (System.nanoTime() - debut) / 1e9);
    }
}
