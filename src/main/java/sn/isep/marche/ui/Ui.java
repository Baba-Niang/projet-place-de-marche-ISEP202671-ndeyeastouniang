package sn.isep.marche.ui;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.property.SimpleObjectProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.StatutBoutique;
import sn.isep.marche.service.ServiceException;
import sn.isep.marche.util.Format;

/** Petites briques réutilisées par tous les écrans (même style partout). */
public final class Ui {

    /** Les traitements longs (accès base) tournent ici, jamais dans le thread de l'écran. */
    private static final ExecutorService FOND = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "traitement-fond");
        t.setDaemon(true);                       // ne bloque pas la fermeture de l'application
        return t;
    });

    private Ui() {
    }

    // ---------- traitements hors du thread graphique ----------

    /**
     * Lance « travail » en arrière-plan (javafx.concurrent.Task) : l'écran ne se fige jamais.
     * Ensuite, dans le thread de l'écran : « ensuite » si tout va bien,
     * sinon le message d'erreur dans « zoneErreur » (ou une boîte de dialogue).
     */
    public static <T> void tache(Callable<T> travail, Consumer<T> ensuite, Label zoneErreur) {
        Task<T> t = new Task<>() {
            @Override
            protected T call() throws Exception {
                return travail.call();
            }
        };
        t.setOnSucceeded(e -> {
            if (zoneErreur != null) {
                zoneErreur.setText("");
            }
            ensuite.accept(t.getValue());
        });
        t.setOnFailed(e -> {
            String message = message(t.getException());
            if (zoneErreur != null) {
                zoneErreur.setText(message);
            } else {
                alerte(message);
            }
        });
        FOND.submit(t);
    }

    public static <T> void tache(Callable<T> travail, Consumer<T> ensuite) {
        tache(travail, ensuite, null);
    }

    static String message(Throwable e) {
        if (e instanceof ServiceException) {
            return e.getMessage();
        }
        return "Erreur inattendue : " + e.getMessage();
    }

    // ---------- boîtes de dialogue ----------

    public static void alerte(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        a.setHeaderText("Action impossible");
        a.showAndWait();
    }

    public static void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    /** Confirmation avant une action irréversible (annuler, suspendre…). */
    public static boolean confirmer(String question) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        a.setHeaderText("Confirmer ?");
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == ButtonType.YES;
    }

    // ---------- statuts lisibles ----------

    /** Un statut du code (EN_ATTENTE) -> un mot simple pour l'utilisateur (À payer). */
    public static String libelle(Object statut) {
        if (statut == StatutBoutique.EN_ATTENTE) {
            return "À valider";
        }
        String nom = String.valueOf(statut);
        return switch (nom) {
            case "EN_ATTENTE" -> "À payer";
            case "PAYEE" -> "Payée";
            case "EN_PREPARATION" -> "En préparation";
            case "EXPEDIEE" -> "Expédiée";
            case "LIVREE" -> "Livrée";
            case "ANNULEE" -> "Annulée";
            case "EXPIREE" -> "Expirée";
            case "VALIDEE" -> "Validée";
            case "PREPAREE" -> "Préparée";
            case "ECHEC" -> "Échec";
            case "REUSSI" -> "Réussi";
            case "ECHOUE" -> "Échoué";
            case "REMBOURSE" -> "Remboursé";
            case "ENTREE" -> "Entrée";
            case "RESERVATION" -> "Réservation";
            case "LIBERATION" -> "Libération";
            default -> nom.charAt(0) + nom.substring(1).toLowerCase().replace('_', ' ');
        };
    }

    private static Object lisible(Object valeur) {
        return valeur instanceof Enum<?> ? libelle(valeur) : valeur;
    }

    /** Petite étiquette de statut. */
    public static Label etiquette(Object statut) {
        Label l = new Label(libelle(statut));
        l.getStyleClass().add("etiquette");
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    // ---------- tableaux (triables : clic sur l'en-tête) ----------

    public static <T> TableColumn<T, Object> colonne(String titre, Function<T, ?> valeur) {
        TableColumn<T, Object> c = new TableColumn<>(titre);
        c.setCellValueFactory(d -> new SimpleObjectProperty<>(lisible(valeur.apply(d.getValue()))));
        return c;
    }

    /** Colonne de montant : triée comme un nombre, affichée « 12 500 FCFA ». */
    public static <T> TableColumn<T, BigDecimal> colonneMontant(String titre, Function<T, BigDecimal> valeur) {
        TableColumn<T, BigDecimal> c = new TableColumn<>(titre);
        c.setCellValueFactory(d -> new SimpleObjectProperty<>(valeur.apply(d.getValue())));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal m, boolean vide) {
                super.updateItem(m, vide);
                setText(vide || m == null ? null : Format.fcfa(m));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        return c;
    }

    public static <T> TableView<T> tableau() {
        TableView<T> t = new TableView<>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        t.setPlaceholder(new Label("Aucune donnée"));
        VBox.setVgrow(t, Priority.ALWAYS);
        return t;
    }

    // ---------- formulaires ----------

    public static Label titre(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("titre");
        return l;
    }

    public static Label sousTitre(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("sous-titre");
        return l;
    }

    public static Label erreur() {
        Label l = new Label();
        l.getStyleClass().add("erreur");
        l.setWrapText(true);
        return l;
    }

    public static TextField champ(String invite) {
        TextField t = new TextField();
        t.setPromptText(invite);
        return t;
    }

    public static Button bouton(String texte, Runnable action) {
        Button b = new Button(texte);
        b.setMinWidth(Region.USE_PREF_SIZE);          // le texte du bouton n'est jamais coupé
        b.setOnAction(e -> action.run());
        return b;
    }

    public static Button boutonPrincipal(String texte, Runnable action) {
        Button b = bouton(texte, action);
        b.getStyleClass().add("principal");
        return b;
    }

    public static HBox ligne(Node... noeuds) {
        HBox h = new HBox(8, noeuds);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    public static GridPane formulaire() {
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        return g;
    }

    /** Une ligne de formulaire : libellé | champ | message d'erreur À CÔTÉ du champ. */
    public static void ajouter(GridPane g, String libelle, Node champ, Label erreur) {
        int ligne = g.getRowCount();
        g.add(new Label(libelle), 0, ligne);
        g.add(champ, 1, ligne);
        if (erreur != null) {
            g.add(erreur, 2, ligne);
        }
    }

    /** Lit un montant ; s'il est faux, écrit l'erreur à côté du champ et rend null. */
    public static BigDecimal lireMontant(TextField champ, Label erreur, boolean obligatoire) {
        String t = champ.getText().trim().replace(" ", "").replace(",", ".");
        erreur.setText("");
        if (t.isEmpty()) {
            if (obligatoire) {
                erreur.setText("Obligatoire");
            }
            return null;
        }
        try {
            BigDecimal v = new BigDecimal(t);
            if (v.signum() < 0) {
                erreur.setText("Doit être positif");
                return null;
            }
            return v;
        } catch (NumberFormatException e) {
            erreur.setText("Nombre invalide");
            return null;
        }
    }

    /** Lit un entier ; s'il est faux, écrit l'erreur à côté du champ et rend null. */
    public static Integer lireEntier(TextField champ, Label erreur) {
        erreur.setText("");
        try {
            return Integer.parseInt(champ.getText().trim());
        } catch (NumberFormatException e) {
            erreur.setText("Nombre entier attendu");
            return null;
        }
    }

    public static boolean exigerTexte(TextField champ, Label erreur) {
        boolean ok = !champ.getText().isBlank();
        erreur.setText(ok ? "" : "Obligatoire");
        return ok;
    }

    /** Une « tuile » de tableau de bord : grand chiffre + libellé. */
    public static VBox tuile(String valeur, String libelle, String classeCouleur) {
        Label v = new Label(valeur);
        v.getStyleClass().add("tuile-valeur");
        Label l = new Label(libelle);
        l.getStyleClass().add("tuile-libelle");
        l.setWrapText(true);
        VBox b = new VBox(4, v, l);
        b.getStyleClass().addAll("tuile", classeCouleur);
        b.setPadding(new Insets(14));
        b.setPrefWidth(230);
        return b;
    }

    /** Ce qu'une liste déroulante affiche pour chaque élément (au lieu de toString()). */
    public static <T> void afficherAvec(javafx.scene.control.ComboBox<T> liste, Function<T, String> texte) {
        javafx.util.Callback<javafx.scene.control.ListView<T>, javafx.scene.control.ListCell<T>> fabrique =
                v -> new javafx.scene.control.ListCell<>() {
                    @Override
                    protected void updateItem(T t, boolean vide) {
                        super.updateItem(t, vide);
                        setText(vide || t == null ? null : texte.apply(t));
                    }
                };
        liste.setCellFactory(fabrique);
        liste.setButtonCell(fabrique.call(null));
    }

    /** Sélecteur de date affiché jj/mm/aaaa, quelle que soit la langue de Windows. */
    public static javafx.scene.control.DatePicker choixDate(java.time.LocalDate valeur) {
        java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        javafx.scene.control.DatePicker d = new javafx.scene.control.DatePicker(valeur);
        d.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(java.time.LocalDate x) {
                return x == null ? "" : x.format(f);
            }

            @Override
            public java.time.LocalDate fromString(String t) {
                return t == null || t.isBlank() ? null : java.time.LocalDate.parse(t.trim(), f);
            }
        });
        d.setPrefWidth(130);
        return d;
    }

    public static Region espace() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    /** Conteneur standard d'une vue : titre en haut, marges identiques partout. */
    public static VBox page(String titre, Node... contenu) {
        VBox v = new VBox(12);
        v.setPadding(new Insets(20, 28, 20, 28));
        v.getChildren().add(titre(titre));
        v.getChildren().addAll(contenu);
        return v;
    }
}
