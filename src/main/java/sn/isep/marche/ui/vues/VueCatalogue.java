package sn.isep.marche.ui.vues;

import java.math.BigDecimal;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.modele.AttributProduit;
import sn.isep.marche.modele.CritereRecherche;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.Facette;
import sn.isep.marche.modele.TriRecherche;
import sn.isep.marche.modele.Utilisateur;
import sn.isep.marche.modele.ValeurFacette;
import sn.isep.marche.service.CatalogueService.FicheProduit;
import sn.isep.marche.service.CatalogueService.PageCatalogue;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/**
 * EF-30 : recherche à facettes. Filtres à gauche (cases à cocher avec le nombre de résultats),
 * résultats paginés au centre. Ouvert aux visiteurs ; le client peut ajouter au panier.
 */
public class VueCatalogue extends BorderPane {

    private final CritereRecherche critere = new CritereRecherche();
    private final TableView<OffreVue> table = Ui.tableau();
    private final VBox panneauFacettes = new VBox(2);
    private final Label infoPage = new Label();
    private final Button precedent = Ui.bouton("◀ Précédent", () -> changerPage(-1));
    private final Button suivant = Ui.bouton("Suivant ▶", () -> changerPage(1));
    private final Spinner<Integer> quantite = new Spinner<>(1, 99, 1);
    private final Label message = new Label();
    private int nombrePages = 1;

    public VueCatalogue(Fenetre fenetre) {
        // ----- barre de recherche -----
        TextField motCle = Ui.champ("Rechercher un produit (ex. tecno, sac)");
        motCle.setPrefWidth(320);
        ComboBox<TriRecherche> tri = new ComboBox<>(FXCollections.observableArrayList(TriRecherche.values()));
        tri.setValue(TriRecherche.PERTINENCE);
        Runnable chercher = () -> {
            critere.setMotCle(motCle.getText().isBlank() ? null : motCle.getText());
            critere.setCritereTri(tri.getValue());
            critere.setPage(1);
            charger();
        };
        motCle.setOnAction(e -> chercher.run());
        tri.setOnAction(e -> chercher.run());
        Button tout = Ui.bouton("Effacer les filtres", () -> {
            critere.reinitialiser();
            motCle.clear();
            tri.setValue(TriRecherche.PERTINENCE);
            charger();
        });

        // ----- tableau des résultats -----
        table.getColumns().add(Ui.colonne("Produit", OffreVue::nomProduit));
        table.getColumns().add(Ui.colonne("Marque", OffreVue::marque));
        table.getColumns().add(Ui.colonne("Vendeur", OffreVue::nomBoutique));
        table.getColumns().add(Ui.colonne("État", v -> v.offre().getEtat()));
        table.getColumns().add(Ui.colonneMontant("Prix", v -> v.offre().getPrix()));
        table.getColumns().add(Ui.colonne("Disponible", v -> v.offre().calculerStockDisponible()));
        table.setRowFactory(t -> {
            var ligne = new javafx.scene.control.TableRow<OffreVue>();
            ligne.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !ligne.isEmpty()) {
                    ouvrirFiche(ligne.getItem().offre().getProduitId());
                }
            });
            return ligne;
        });

        Button fiche = Ui.bouton("Voir la fiche produit", () -> {
            OffreVue v = table.getSelectionModel().getSelectedItem();
            if (v != null) {
                ouvrirFiche(v.offre().getProduitId());
            }
        });
        VBox centre = new VBox(10, Ui.titre("Catalogue"),
                Ui.ligne(motCle, Ui.boutonPrincipal("Rechercher", chercher), new Label("Trier :"), tri, tout),
                table,
                Ui.ligne(precedent, infoPage, suivant, Ui.espace(), fiche, actionsClient()),
                message);
        centre.setPadding(new Insets(20));
        setCenter(centre);

        ScrollPane gauche = new ScrollPane(panneauFacettes);
        gauche.setFitToWidth(true);
        gauche.setPrefWidth(250);
        panneauFacettes.setPadding(new Insets(16));
        setLeft(gauche);
        charger();
    }

    /** Spinner + bouton « Ajouter au panier », seulement pour un client connecté. */
    private javafx.scene.Node actionsClient() {
        Utilisateur u = Session.getUtilisateur();
        if (u == null || !"CLIENT".equals(u.getRole())) {
            return new Label(u == null ? "Connectez-vous pour acheter." : "");
        }
        quantite.setPrefWidth(70);
        return Ui.ligne(new Label("Qté"), quantite, Ui.boutonPrincipal("Ajouter au panier", () -> {
            OffreVue v = table.getSelectionModel().getSelectedItem();
            if (v == null) {
                Ui.alerte("Choisissez d'abord une offre dans le tableau.");
                return;
            }
            ajouterAuPanier(v.offre().getId(), quantite.getValue(), v.nomProduit());
        }));
    }

    private void ajouterAuPanier(Long offreId, int qte, String nom) {
        Ui.tache(() -> {
            Services.PANIER.ajouter(Session.getUtilisateur(), offreId, qte);
            return null;
        }, r -> {
            message.getStyleClass().setAll("succes");
            message.setText("✔ " + qte + " × " + nom + " ajouté(s) au panier.");
        });
    }

    private void changerPage(int sens) {
        critere.setPage(critere.getPage() + sens);
        charger();
    }

    /** Recherche en arrière-plan, puis mise à jour du tableau et des facettes. */
    private void charger() {
        Ui.tache(() -> Services.CATALOGUE.rechercher(critere), this::afficher);
    }

    private void afficher(PageCatalogue p) {
        table.setItems(FXCollections.observableArrayList(p.offres()));
        nombrePages = p.nombrePages();
        infoPage.setText("Page " + p.page() + " / " + nombrePages + "  (" + p.total() + " résultat(s))");
        precedent.setDisable(p.page() <= 1);
        suivant.setDisable(p.page() >= nombrePages);
        dessinerFacettes(p.facettes());
    }

    // ---------- facettes ----------

    private void dessinerFacettes(List<Facette> facettes) {
        panneauFacettes.getChildren().clear();
        panneauFacettes.getChildren().add(Ui.sousTitre("Filtrer"));
        panneauFacettes.getChildren().add(filtrePrix());
        for (Facette f : facettes) {
            if (f.getValeurs().isEmpty()) {
                continue;
            }
            Label titre = new Label(f.getNom());
            titre.getStyleClass().add("facette-titre");
            panneauFacettes.getChildren().add(titre);
            for (ValeurFacette v : f.getValeurs()) {
                CheckBox c = new CheckBox(libelle(v.getValeur()) + " (" + v.getNombre() + ")");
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

    // ---------- fiche produit ----------

    private void ouvrirFiche(Long produitId) {
        Ui.tache(() -> Services.CATALOGUE.ficheProduit(produitId), this::montrerFiche);
    }

    private void montrerFiche(FicheProduit f) {
        Dialog<Void> d = new Dialog<>();
        d.setTitle("Fiche produit");
        VBox contenu = new VBox(8);
        contenu.setPrefWidth(620);
        contenu.getChildren().add(Ui.titre(f.produit().getNom()));
        contenu.getChildren().add(new Label("Marque : " + f.produit().getMarque() + "   ·   Catégorie : " + f.nomCategorie()));
        Label desc = new Label(f.produit().getDescription());
        desc.setWrapText(true);
        contenu.getChildren().add(desc);
        StringBuilder attributs = new StringBuilder();
        for (AttributProduit a : f.attributs()) {
            attributs.append("• ").append(a.getNom()).append(" : ").append(a.getValeur()).append("   ");
        }
        contenu.getChildren().add(new Label(attributs.toString()));
        contenu.getChildren().add(Ui.sousTitre("Vendu par " + f.offres().size() + " vendeur(s)"));

        TableView<OffreVue> offres = Ui.tableau();
        offres.setPrefHeight(180);
        offres.getColumns().add(Ui.colonne("Vendeur", OffreVue::nomBoutique));
        offres.getColumns().add(Ui.colonne("État", v -> v.offre().getEtat()));
        offres.getColumns().add(Ui.colonneMontant("Prix", v -> v.offre().getPrix()));
        offres.getColumns().add(Ui.colonne("Disponible", v -> v.offre().calculerStockDisponible()));
        offres.setItems(FXCollections.observableArrayList(f.offres()));
        contenu.getChildren().add(offres);

        Utilisateur u = Session.getUtilisateur();
        if (u != null && "CLIENT".equals(u.getRole())) {
            Spinner<Integer> q = new Spinner<>(1, 99, 1);
            q.setPrefWidth(70);
            contenu.getChildren().add(Ui.ligne(new Label("Qté"), q, Ui.boutonPrincipal("Ajouter l'offre choisie au panier", () -> {
                OffreVue v = offres.getSelectionModel().getSelectedItem();
                if (v == null) {
                    Ui.alerte("Choisissez un vendeur dans le tableau.");
                    return;
                }
                ajouterAuPanier(v.offre().getId(), q.getValue(), f.produit().getNom());
                d.close();
            })));
        }
        d.getDialogPane().setContent(contenu);
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        d.show();
    }

    static String fcfa(BigDecimal m) {
        return Format.fcfa(m);
    }
}
