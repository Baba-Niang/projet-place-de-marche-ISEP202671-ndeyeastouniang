package sn.isep.marche.ui.vues;

import java.math.BigDecimal;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.Offre;
import sn.isep.marche.modele.TriRecherche;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.modele.ValeurFacette;
import sn.isep.marche.service.CatalogueService.PageCatalogue;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Photos;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/**
 * EF-30 : la boutique. Une grande recherche, un bouton par catégorie, une carte par offre.
 * Les autres filtres (prix, marque, vendeur…) s'ouvrent avec le bouton « Filtres ».
 */
public class VueCatalogue extends StackPane {

    private static final double LARGEUR_CARTE = 224;

    private final Fenetre fenetre;
    private final CritereRecherche critere = new CritereRecherche();
    private final BorderPane liste = new BorderPane();
    private final FlowPane cartes = new FlowPane(16, 16);
    private final HBox categories = new HBox(8);
    private final VBox panneauFacettes = new VBox(4);
    private final Label infoPage = new Label();
    private final Button precedent = Ui.bouton("Précédent", () -> changerPage(-1));
    private final Button suivant = Ui.bouton("Suivant", () -> changerPage(1));
    private final HBox pages = Ui.ligne(precedent, infoPage, suivant);
    private final Label texteMessage = new Label();
    private final HBox message = new HBox(16);
    private final PauseTransition cacher = new PauseTransition(Duration.seconds(4));

    public VueCatalogue(Fenetre fenetre) {
        this.fenetre = fenetre;
        // ----- recherche, tri, filtres -----
        TextField motCle = Ui.champ("Que cherchez-vous ? (ex. sac, montre, robe)");
        motCle.getStyleClass().add("grande-recherche");
        HBox.setHgrow(motCle, Priority.ALWAYS);
        ComboBox<TriRecherche> tri = new ComboBox<>(FXCollections.observableArrayList(TriRecherche.values()));
        Ui.afficherAvec(tri, VueCatalogue::libelleTri);
        tri.setValue(TriRecherche.PERTINENCE);
        Runnable chercher = () -> {
            critere.setMotCle(motCle.getText().isBlank() ? null : motCle.getText());
            critere.setCritereTri(tri.getValue());
            critere.setPage(1);
            charger();
        };
        motCle.setOnAction(e -> chercher.run());
        tri.setOnAction(e -> chercher.run());
        ToggleButton filtres = new ToggleButton("Filtres");

        HBox recherche = Ui.ligne(motCle, Ui.boutonPrincipal("Rechercher", chercher), tri, filtres);
        recherche.getStyleClass().add("barre-recherche");
        categories.setPadding(new Insets(0, 28, 4, 28));
        liste.setTop(new VBox(recherche, categories));

        // ----- les cartes -----
        pages.setAlignment(Pos.CENTER);
        VBox centre = new VBox(18, cartes, pages);
        centre.setPadding(new Insets(14, 20, 24, 28));
        ScrollPane defile = new ScrollPane(centre);
        defile.setFitToWidth(true);
        defile.getStyleClass().add("page-defilante");
        liste.setCenter(defile);

        // ----- les filtres, cachés au départ -----
        panneauFacettes.setPadding(new Insets(14, 16, 20, 28));
        ScrollPane gauche = new ScrollPane(panneauFacettes);
        gauche.setFitToWidth(true);
        gauche.setPrefWidth(270);
        gauche.getStyleClass().add("page-defilante");
        filtres.setOnAction(e -> liste.setLeft(filtres.isSelected() ? gauche : null));

        // ----- le message « ajouté au panier » -----
        Button voir = Ui.bouton("Voir mon panier", () -> fenetre.ouvrirEntree(1));
        message.getChildren().addAll(texteMessage, voir);
        message.setAlignment(Pos.CENTER);
        message.getStyleClass().add("message");
        message.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        message.setVisible(false);
        setAlignment(message, Pos.BOTTOM_CENTER);
        setMargin(message, new Insets(0, 0, 24, 0));
        cacher.setOnFinished(e -> message.setVisible(false));

        getChildren().addAll(liste, message);
        charger();
    }

    private static String libelleTri(TriRecherche t) {
        return switch (t) {
            case PERTINENCE -> "Trier : au choix";
            case PRIX_CROISSANT -> "Moins cher d'abord";
            case PRIX_DECROISSANT -> "Plus cher d'abord";
            case NOUVEAUTE -> "Nouveautés";
        };
    }

    private static boolean peutAcheter() {
        Utilisateur u = Session.getUtilisateur();
        return u != null && "CLIENT".equals(u.getRole());
    }

    // ---------- chargement ----------

    private void changerPage(int sens) {
        critere.setPage(critere.getPage() + sens);
        charger();
    }

    /** Recherche en arrière-plan, puis mise à jour des cartes et des filtres. */
    private void charger() {
        Ui.tache(() -> Services.CATALOGUE.rechercher(critere), this::afficher);
    }

    private void afficher(PageCatalogue p) {
        cartes.getChildren().clear();
        p.offres().forEach(v -> cartes.getChildren().add(carte(v)));
        if (p.offres().isEmpty()) {
            cartes.getChildren().add(new Label("Aucun produit trouvé. Essayez un autre mot ou retirez un filtre."));
        }
        infoPage.setText("Page " + p.page() + " sur " + p.nombrePages());
        precedent.setDisable(p.page() <= 1);
        suivant.setDisable(p.page() >= p.nombrePages());
        pages.setVisible(p.nombrePages() > 1);
        if (categories.getChildren().isEmpty()) {            // une seule fois, sans filtre
            dessinerCategories(p.facettes().get(0));
        }
        dessinerFacettes(p.facettes());
    }

    /** Un bouton par catégorie qui contient des produits. */
    private void dessinerCategories(Facette f) {
        ajouterCategorie("Tout", null);
        f.getValeurs().forEach(v -> ajouterCategorie(libelle(v.getValeur()), id(v.getValeur())));
        categories.getChildren().get(0).getStyleClass().add("choisie");
    }

    private void ajouterCategorie(String nom, Long categorieId) {
        Button b = Ui.bouton(nom, () -> { });
        b.getStyleClass().add("categorie");
        b.setOnAction(e -> {
            categories.getChildren().forEach(x -> x.getStyleClass().remove("choisie"));
            b.getStyleClass().add("choisie");
            critere.setCategorieId(categorieId);
            critere.setPage(1);
            charger();
        });
        categories.getChildren().add(b);
    }

    // ---------- une carte = une offre ----------

    private VBox carte(OffreVue v) {
        Label nom = new Label(v.nomProduit());
        nom.getStyleClass().add("carte-nom");
        Label boutique = new Label(v.nomBoutique());
        boutique.getStyleClass().add("discret");
        Label prix = new Label(Format.fcfa(v.offre().getPrix()));
        prix.getStyleClass().add("carte-prix");
        VBox c = new VBox(5, Photos.carree(v.offre().getProduitId(), LARGEUR_CARTE - 20), nom, boutique, prix,
                stock(v.offre()));
        if (peutAcheter()) {
            Button b = Ui.boutonPrincipal("Ajouter au panier", () -> ajouterAuPanier(v));
            b.setMaxWidth(Double.MAX_VALUE);
            b.setDisable(v.offre().calculerStockDisponible() <= 0);
            VBox.setMargin(b, new Insets(5, 0, 0, 0));
            c.getChildren().add(b);
        }
        c.setPrefWidth(LARGEUR_CARTE);
        c.getStyleClass().add("carte");
        c.setOnMouseClicked(e -> ouvrirFiche(v.offre().getProduitId()));
        return c;
    }

    /** « En stock », « Plus que 2 » ou « Épuisé ». */
    static Label stock(Offre o) {
        int n = o.calculerStockDisponible();
        Label l = new Label(n <= 0 ? "Épuisé" : n <= 3 ? "Plus que " + n : "En stock");
        l.getStyleClass().add(n <= 0 ? "stock-vide" : n <= 3 ? "stock-bas" : "stock-ok");
        return l;
    }

    private void ajouterAuPanier(OffreVue v) {
        Ui.tache(() -> {
            Services.PANIER.ajouter(Session.getUtilisateur(), v.offre().getId(), 1);
            return null;
        }, r -> {
            texteMessage.setText(v.nomProduit() + " ajouté au panier");
            message.setVisible(true);
            cacher.playFromStart();
            fenetre.actualiserPanier();
        });
    }

    private void ouvrirFiche(Long produitId) {
        Ui.tache(() -> Services.CATALOGUE.ficheProduit(produitId), f -> getChildren().set(0,
                new VueFiche(f, () -> getChildren().set(0, liste), peutAcheter() ? this::ajouterAuPanier : null)));
    }

    // ---------- facettes ----------

    private void dessinerFacettes(List<Facette> facettes) {
        panneauFacettes.getChildren().clear();
        panneauFacettes.getChildren().add(filtrePrix());
        for (Facette f : facettes) {
            // les catégories sont déjà dans les boutons du haut
            if (f.getValeurs().isEmpty() || f.getNom().equals("Catégorie")) {
                continue;
            }
            Label titre = new Label(f.getNom());
            titre.getStyleClass().add("facette-titre");
            panneauFacettes.getChildren().add(titre);
            for (ValeurFacette v : f.getValeurs()) {
                CheckBox c = new CheckBox((f.getNom().equals("État") ? Ui.libelle(v.getValeur()) : libelle(v.getValeur())) + " (" + v.getNombre() + ")");
                c.setSelected(estChoisie(f.getNom(), v.getValeur()));
                c.setOnAction(e -> {
                    appliquer(f.getNom(), v.getValeur(), c.isSelected());
                    critere.setPage(1);
                    charger();
                });
                panneauFacettes.getChildren().add(c);
            }
        }
    }

    /** Bornes de prix saisies à la main. */
    private VBox filtrePrix() {
        TextField min = Ui.champ("min");
        TextField max = Ui.champ("max");
        min.setPrefWidth(80);
        max.setPrefWidth(80);
        if (critere.getPrixMin() != null) {
            min.setText(critere.getPrixMin().toPlainString());
        }
        if (critere.getPrixMax() != null) {
            max.setText(critere.getPrixMax().toPlainString());
        }
        Label err = Ui.erreur();
        Button ok = Ui.bouton("OK", () -> {
            BigDecimal a = Ui.lireMontant(min, err, false);
            if (!err.getText().isEmpty()) {
                return;
            }
            BigDecimal b = Ui.lireMontant(max, err, false);
            if (!err.getText().isEmpty()) {
                return;
            }
            critere.setPrixMin(a);
            critere.setPrixMax(b);
            critere.setPage(1);
            charger();
        });
        Label t = new Label("Prix (FCFA)");
        t.getStyleClass().add("facette-titre");
        return new VBox(4, t, Ui.ligne(min, max, ok), err);
    }

    /** « 3:Téléphones » -> « Téléphones » (l'id sert au filtre, le nom à l'affichage). */
    private static String libelle(String valeur) {
        int i = valeur.indexOf(':');
        return (i > 0 && valeur.substring(0, i).chars().allMatch(Character::isDigit)) ? valeur.substring(i + 1) : valeur;
    }

    private static Long id(String valeur) {
        return Long.valueOf(valeur.substring(0, valeur.indexOf(':')));
    }

    private boolean estChoisie(String facette, String valeur) {
        return switch (facette) {
            case "Catégorie" -> id(valeur).equals(critere.getCategorieId());
            case "Vendeur" -> id(valeur).equals(critere.getBoutiqueId());
            case "Marque" -> valeur.equals(critere.getMarque());
            case "État" -> critere.getEtat() != null && critere.getEtat().name().equals(valeur);
            case "Disponibilité" -> critere.isDisponibleUniquement() && valeur.equals("En stock");
            case "Prix" -> false;
            default -> critere.getAttributs().getOrDefault(facette, List.of()).contains(valeur);
        };
    }

    /** Une case cochée / décochée -> le critère de recherche change. */
    private void appliquer(String facette, String valeur, boolean coche) {
        switch (facette) {
            case "Catégorie" -> critere.setCategorieId(coche ? id(valeur) : null);
            case "Vendeur" -> critere.setBoutiqueId(coche ? id(valeur) : null);
            case "Marque" -> critere.setMarque(coche ? valeur : null);
            case "État" -> critere.setEtat(coche ? EtatOffre.valueOf(valeur) : null);
            case "Disponibilité" -> critere.setDisponibleUniquement(coche && valeur.equals("En stock"));
            case "Prix" -> {
                BigDecimal[][] tranches = {{null, b(9999.99)}, {b(10000), b(49999.99)},
                    {b(50000), b(99999.99)}, {b(100000), null}};
                BigDecimal[] t = tranches[Integer.parseInt(valeur.substring(0, 1)) - 1];
                critere.setPrixMin(coche ? t[0] : null);
                critere.setPrixMax(coche ? t[1] : null);
            }
            default -> {
                List<String> choisies = critere.getAttributs().computeIfAbsent(facette, k -> new java.util.ArrayList<>());
                if (coche) {
                    choisies.add(valeur);
                } else {
                    choisies.remove(valeur);
                    if (choisies.isEmpty()) {
                        critere.getAttributs().remove(facette);
                    }
                }
            }
        }
    }

    private static BigDecimal b(double v) {
        return BigDecimal.valueOf(v);
    }
}
