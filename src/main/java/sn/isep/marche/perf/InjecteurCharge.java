package sn.isep.marche.perf;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import sn.isep.marche.dao.jdbc.OffreDaoJdbc;
import sn.isep.marche.modele.Client;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.service.CatalogueService;
import sn.isep.marche.service.CommandeService;
import sn.isep.marche.service.PanierService;
import sn.isep.marche.service.PasserelleSimule;
import sn.isep.marche.service.ServiceException;
import sn.isep.marche.util.ConnexionBD;

/**
 * Injecteur de charge (section 7) : N threads appellent DIRECTEMENT la couche service pendant D secondes.
 *   70 % recherche à facettes · 20 % fiche produit · 10 % passage de commande
 * Temps mesurés avec System.nanoTime() ; le programme calcule lui-même le p95 et le taux d'erreur.
 *
 * Deux campagnes à comparer :
 *   avant : sans pool, sans cache, sans les index de performance
 *   apres : avec pool, cache et index
 *
 * Lancer :
 *   mvn -q compile exec:java -Dexec.mainClass=sn.isep.marche.perf.InjecteurCharge -Dexec.args="avant 100 300"
 *   mvn -q compile exec:java -Dexec.mainClass=sn.isep.marche.perf.InjecteurCharge -Dexec.args="apres 100 300"
 * (avant/apres, nombre de threads, durée en secondes)
 */
public class InjecteurCharge {

    /** Les index ajoutés par l'optimisation (nom, table, colonnes). */
    static final String[][] INDEX = {
        {"idx_offre_catalogue", "offre", "actif, boutique_id, prix"},
        {"idx_offre_produit", "offre", "produit_id, actif"},
        {"idx_produit_categorie_marque", "produit", "categorie_id, marque"},
        {"idx_attribut_nom_valeur", "attribut_produit", "nom, valeur, produit_id"},
        {"idx_commande_statut_date", "commande", "statut, date_creation"},
    };

    private static final String RECHERCHE = "Recherche à facettes";
    private static final String FICHE = "Fiche produit";
    private static final String COMMANDE = "Passage de commande";

    private final Map<String, List<Long>> temps = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> erreurs = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> refus = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> causes = new ConcurrentHashMap<>();   // message d'erreur -> nombre

    private final CatalogueService catalogue = new CatalogueService();
    private final PanierService panier = new PanierService();
    private final CommandeService commandes = new CommandeService(new PasserelleSimule());

    private List<Long> produits;
    private List<Long> offres;
    private List<long[]> clients;                 // {clientId, adresseId}

    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0] : "apres";
        int threads = args.length > 1 ? Integer.parseInt(args[1]) : 100;
        int secondes = args.length > 2 ? Integer.parseInt(args[2]) : 300;
        new InjecteurCharge().lancer(mode, threads, secondes);
    }

    void lancer(String mode, int threads, int secondes) throws Exception {
        boolean optimise = mode.equalsIgnoreCase("apres");
        OutilsPerf.utiliserBasePerf();
        System.setProperty("pool.actif", String.valueOf(optimise));
        System.setProperty("cache.actif", String.valueOf(optimise));
        if (System.getProperty("pool.taille") == null) {
            System.setProperty("pool.taille", "50");
        }
        try (Connection cnx = OutilsPerf.connexionDirecte()) {
            appliquerIndex(cnx, optimise);
            produits = OutilsPerf.ids(cnx, "SELECT id FROM produit");
            offres = OutilsPerf.ids(cnx, "SELECT id FROM offre WHERE actif = TRUE");
            clients = new ArrayList<>();
            try (PreparedStatement ps = cnx.prepareStatement("SELECT u.id, MIN(a.id) FROM utilisateur u "
                    + "JOIN adresse a ON a.utilisateur_id = u.id WHERE u.role = 'CLIENT' GROUP BY u.id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    clients.add(new long[] {rs.getLong(1), rs.getLong(2)});
                }
            }
            if (produits.size() < 1000) {
                System.out.println("La base marche_perf semble vide : lancez d'abord Peuplement.");
                return;
            }
            System.out.println("=== EXPLAIN de la recherche (" + (optimise ? "avec" : "sans") + " index) ===");
            expliquer(cnx);
        }

        System.out.printf("Campagne « %s » : %d threads pendant %d s (pool=%s, cache=%s)…%n",
                mode, threads, secondes, optimise, optimise);
        for (String t : List.of(RECHERCHE, FICHE, COMMANDE)) {
            temps.put(t, Collections.synchronizedList(new ArrayList<>()));
            erreurs.put(t, new AtomicLong());
            refus.put(t, new AtomicLong());
        }
        long fin = System.nanoTime() + TimeUnit.SECONDS.toNanos(secondes);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            final int numero = i;
            pool.submit(() -> boucle(numero, threads, fin));
        }
        pool.shutdown();
        pool.awaitTermination(secondes + 120L, TimeUnit.SECONDS);

        String rapport = rapport(mode, threads, secondes);
        System.out.println(rapport);
        enregistrer(mode, rapport);
        ConnexionBD.fermerPool();
    }

    /** Ce que fait un « utilisateur virtuel » en boucle jusqu'à la fin. */
    private void boucle(int numero, int threads, long fin) {
        ThreadLocalRandom h = ThreadLocalRandom.current();
        // chaque thread a ses propres clients : deux threads ne touchent jamais le même panier
        List<long[]> mesClients = new ArrayList<>();
        for (int c = numero; c < clients.size(); c += threads) {
            mesClients.add(clients.get(c));
        }
        while (System.nanoTime() < fin) {
            double tirage = h.nextDouble();
            if (tirage < 0.70) {
                mesurer(RECHERCHE, () -> catalogue.rechercher(critereAuHasard(h)));
            } else if (tirage < 0.90) {
                mesurer(FICHE, () -> catalogue.ficheProduit(produits.get(h.nextInt(produits.size()))));
            } else if (!mesClients.isEmpty()) {
                long[] c = mesClients.get(h.nextInt(mesClients.size()));
                Client client = new Client();
                client.setId(c[0]);
                mesurer(COMMANDE, () -> {
                    panier.ajouter(client, offres.get(h.nextInt(offres.size())), 1);
                    return commandes.passerCommande(client, c[1]);
                });
            }
        }
    }

    private interface Operation {
        Object faire();
    }

    private void mesurer(String type, Operation op) {
        long debut = System.nanoTime();
        try {
            op.faire();
            temps.get(type).add(System.nanoTime() - debut);
        } catch (ServiceException e) {
            if (e.getMessage().startsWith("Erreur de base de données")) {
                erreurs.get(type).incrementAndGet();          // vraie panne technique
                noterCause(e);
            } else {
                refus.get(type).incrementAndGet();            // règle métier (stock épuisé…) : normal
                temps.get(type).add(System.nanoTime() - debut);
            }
        } catch (RuntimeException e) {
            erreurs.get(type).incrementAndGet();
            noterCause(e);
        }
    }

    /** Garde le message de chaque erreur pour savoir ce qui a vraiment échoué. */
    private void noterCause(Exception e) {
        String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        if (message.length() > 110) {
            message = message.substring(0, 110) + "…";
        }
        causes.computeIfAbsent(message, m -> new AtomicLong()).incrementAndGet();
    }

    /** Nombre de recherches différentes : comme sur un vrai site, les gens tapent souvent les mêmes. */
    private static final int RECHERCHES_DIFFERENTES = 300;

    /**
     * Une recherche « réaliste » : on tire une des 300 recherches possibles (mot-clé, catégorie,
     * prix, couleur, marque), puis une page de 1 à 5.
     */
    private CritereRecherche critereAuHasard(ThreadLocalRandom tirage) {
        java.util.Random h = new java.util.Random(tirage.nextInt(RECHERCHES_DIFFERENTES));
        CritereRecherche c = new CritereRecherche();
        if (h.nextInt(2) == 0) {
            c.setMotCle(Peuplement.TYPES[h.nextInt(Peuplement.TYPES.length)]);
        }
        if (h.nextInt(3) == 0) {
            c.setCategorieId((long) (1 + h.nextInt(5)));
        }
        if (h.nextInt(3) == 0) {
            c.setPrixMax(BigDecimal.valueOf(10_000L * (1 + h.nextInt(10))));
        }
        if (h.nextInt(5) == 0) {
            c.ajouterFiltreAttribut("Couleur", Peuplement.COULEURS[h.nextInt(Peuplement.COULEURS.length)]);
        }
        if (h.nextInt(5) == 0) {
            c.setMarque(Peuplement.MARQUES[h.nextInt(Peuplement.MARQUES.length)]);
        }
        c.setPage(1 + tirage.nextInt(5));
        c.setTaillePage(20);
        return c;
    }

    // ---------- index ----------

    /** Crée (après) ou supprime (avant) les index de performance. */
    static void appliquerIndex(Connection cnx, boolean creer) throws SQLException {
        for (String[] i : INDEX) {
            boolean existe = OutilsPerf.nombre(cnx, "SELECT COUNT(*) FROM information_schema.statistics "
                    + "WHERE table_schema = DATABASE() AND index_name = '" + i[0] + "'") > 0;
            try (var st = cnx.createStatement()) {
                if (creer && !existe) {
                    st.execute("CREATE INDEX " + i[0] + " ON " + i[1] + " (" + i[2] + ")");
                } else if (!creer && existe) {
                    try {
                        st.execute("DROP INDEX " + i[0] + " ON " + i[1]);
                    } catch (SQLException e) {
                        // MySQL utilisait cet index pour une clé étrangère : on lui en redonne un simple
                        String premiereColonne = i[2].split(",")[0].trim();
                        st.execute("CREATE INDEX fk_" + i[1] + "_" + premiereColonne + " ON " + i[1]
                                + " (" + premiereColonne + ")");
                        st.execute("DROP INDEX " + i[0] + " ON " + i[1]);
                    }
                }
            }
        }
    }

    /** EXPLAIN : quel index MySQL utilise et combien de lignes il pense lire. */
    private static void expliquer(Connection cnx) throws SQLException {
        String[] requetes = {
            "SELECT o.id FROM offre o JOIN produit p ON p.id = o.produit_id WHERE o.actif = TRUE "
                + "AND p.categorie_id IN (3) AND p.marque = 'Tecno' ORDER BY o.prix LIMIT 20",
            "SELECT o.id FROM offre o WHERE o.produit_id = 5000 AND o.actif = TRUE",
            "SELECT o.id FROM offre o JOIN produit p ON p.id = o.produit_id WHERE EXISTS (SELECT 1 FROM "
                + "attribut_produit ap WHERE ap.produit_id = p.id AND ap.nom = 'Couleur' AND ap.valeur = 'Rouge') LIMIT 20"
        };
        for (String sql : requetes) {
            try (PreparedStatement ps = cnx.prepareStatement("EXPLAIN " + sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("   table=%-16s type=%-7s index=%-28s lignes estimées=%s%n",
                            rs.getString("table"), rs.getString("type"), rs.getString("key"), rs.getString("rows"));
                }
            }
            System.out.println("   ---");
        }
    }

    // ---------- résultats ----------

    private String rapport(String mode, int threads, int secondes) throws SQLException {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%n=== Résultats « %s » — %d threads, %d s ===%n", mode, threads, secondes));
        sb.append(String.format("%-22s %9s %9s %9s %9s %9s %8s%n",
                "Opération", "Nombre", "Moy. ms", "p50 ms", "p95 ms", "Max ms", "Erreurs"));
        long total = 0;
        long totalErreurs = 0;
        for (String t : List.of(RECHERCHE, FICHE, COMMANDE)) {
            List<Long> l = new ArrayList<>(temps.get(t));
            Collections.sort(l);
            long n = l.size();
            long e = erreurs.get(t).get();
            total += n + e;
            totalErreurs += e;
            double moyenne = l.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
            sb.append(String.format("%-22s %9d %9.1f %9.1f %9.1f %9.1f %8d%n", t, n, moyenne,
                    centile(l, 50), centile(l, 95), n == 0 ? 0 : l.get(l.size() - 1) / 1e6, e));
        }
        double taux = total == 0 ? 0 : 100.0 * totalErreurs / total;
        sb.append(String.format("Débit : %.1f opérations/s · Taux d'erreur : %.2f %% · Refus métier (stock épuisé) : %d%n",
                total / (double) secondes, taux, refus.get(COMMANDE).get()));
        if (!causes.isEmpty()) {
            sb.append("Causes des erreurs :\n");
            causes.entrySet().stream()
                    .sorted((x, y) -> Long.compare(y.getValue().get(), x.getValue().get()))
                    .forEach(c -> sb.append(String.format("   %5d × %s%n", c.getValue().get(), c.getKey())));
        }
        try (Connection cnx = OutilsPerf.connexionDirecte()) {
            long survente = OutilsPerf.nombre(cnx,
                    "SELECT COUNT(*) FROM offre WHERE stock_reserve > stock_physique OR stock_physique < 0");
            sb.append("Survente (stock négatif) : ").append(survente).append(" cas\n");
            sb.append(comparerPagination(cnx));
        }
        return sb.toString();
    }

    /** p50, p95… : on trie les temps et on prend celui placé à 95 % de la liste. */
    static double centile(List<Long> tries, int pourcent) {
        if (tries.isEmpty()) {
            return 0;
        }
        int rang = (int) Math.ceil(pourcent / 100.0 * tries.size()) - 1;
        return tries.get(Math.max(0, rang)) / 1e6;
    }

    /** Dernières pages d'une grande liste : LIMIT/OFFSET contre curseur (keyset). */
    private static String comparerPagination(Connection cnx) throws SQLException {
        OffreDaoJdbc dao = new OffreDaoJdbc();
        long nb = OutilsPerf.nombre(cnx, "SELECT COUNT(*) FROM offre");
        int offset = (int) Math.max(0, nb - 50);
        long dernierId = OutilsPerf.nombre(cnx, "SELECT id FROM offre ORDER BY id LIMIT 1 OFFSET " + Math.max(0, offset - 1));
        long t1 = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            dao.listerPage(cnx, offset, 50);
        }
        long t2 = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            dao.listerApres(cnx, dernierId, 50);
        }
        long t3 = System.nanoTime();
        return String.format("Dernière page de %d offres : LIMIT/OFFSET %.1f ms · curseur (keyset) %.1f ms%n",
                nb, (t2 - t1) / 20 / 1e6, (t3 - t2) / 20 / 1e6);
    }

    /** Ajoute le rapport dans mesures/resultats.txt pour comparer les campagnes. */
    private static void enregistrer(String mode, String rapport) throws IOException {
        Path dossier = Path.of("mesures");
        Files.createDirectories(dossier);
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        Files.writeString(dossier.resolve("resultats.txt"), "\n# " + date + rapport,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        System.out.println("Rapport ajouté dans mesures/resultats.txt");
    }
}
