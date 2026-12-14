package sn.isep.marche.ui.vues;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.dao.OffreVue;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.modele.EtatOffre;
import sn.isep.marche.modele.MouvementStock;
import sn.isep.marche.modele.Produit;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-06, EF-07, EF-08, EF-13 : produits, offres, stock et historique du vendeur. */
public class VueVendeurOffres extends VBox {

    private final TableView<OffreVue> table = Ui.tableau();
    private final Label erreur = Ui.erreur();
    private final ComboBox<Produit> produits = new ComboBox<>();
    private final ComboBox<Categorie> categories = new ComboBox<>();

    public VueVendeurOffres(Fenetre fenetre) {
        table.getColumns().add(Ui.colonne("Produit", OffreVue::nomProduit));
        table.getColumns().add(Ui.colonne("État", v -> v.offre().getEtat()));
        table.getColumns().add(Ui.colonneMontant("Prix", v -> v.offre().getPrix()));
        table.getColumns().add(Ui.colonne("Stock physique", v -> v.offre().getStockPhysique()));
        table.getColumns().add(Ui.colonne("Réservé", v -> v.offre().getStockReserve()));
        table.getColumns().add(Ui.colonne("Disponible", v -> v.offre().calculerStockDisponible()));
        table.getColumns().add(Ui.colonne("Seuil", v -> v.offre().getSeuilAlerte()));
        table.getColumns().add(Ui.colonne("Active", v -> v.offre().isActif() ? "Oui" : "Non"));
        table.setRowFactory(t -> new TableRow<>() {          // ligne rouge = sous le seuil
            @Override
            protected void updateItem(OffreVue v, boolean vide) {
                super.updateItem(v, vide);
                getStyleClass().remove("alerte");
                if (!vide && v != null && v.offre().estSousSeuil()) {
                    getStyleClass().add("alerte");
                }
            }
        });

        HBox actions = Ui.ligne(
                Ui.bouton("± Ajuster le stock", this::ajusterStock),
                Ui.bouton("Changer le prix", this::changerPrix),
                Ui.bouton("Activer / Désactiver", this::basculer),
                Ui.bouton("Historique du stock", this::historique));

        HBox formulaires = new HBox(20, formulaireOffre(), formulaireProduit());
        VBox page = Ui.page("Mes offres", table, actions, erreur, formulaires);
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        charger();
    }

    private void charger() {
        Ui.tache(() -> Services.OFFRES.mesOffres(Session.getUtilisateur()),
                l -> table.setItems(FXCollections.observableArrayList(l)), erreur);
        Ui.tache(Services.CATALOGUE::listerProduits, l -> produits.setItems(FXCollections.observableArrayList(l)));
        Ui.tache(Services.CATALOGUE::listerCategories, l -> categories.setItems(FXCollections.observableArrayList(l)));
    }

    private OffreVue choisie() {
        OffreVue v = table.getSelectionModel().getSelectedItem();
        erreur.setText(v == null ? "Choisissez une offre dans le tableau." : "");
        return v;
    }

    private void ajusterStock() {
        OffreVue v = choisie();
        if (v == null) {
            return;
        }
        TextInputDialog d = new TextInputDialog("1");
        d.setHeaderText("Unités à ajouter (ou à retirer avec un « - », ex. -2)");
        d.showAndWait().ifPresent(t -> {
            try {
                int delta = Integer.parseInt(t.trim());
                Ui.tache(() -> Services.OFFRES.ajusterStock(Session.getUtilisateur(), v.offre().getId(), delta,
                        delta > 0 ? "Réapprovisionnement" : "Ajustement manuel"), o -> charger(), erreur);
            } catch (NumberFormatException e) {
                erreur.setText("Nombre entier attendu.");
            }
        });
    }

    private void changerPrix() {
        OffreVue v = choisie();
        if (v == null) {
            return;
        }
        TextInputDialog d = new TextInputDialog(v.offre().getPrix().toPlainString());
        d.setHeaderText("Nouveau prix en FCFA (les commandes déjà passées gardent l'ancien prix)");
        d.showAndWait().ifPresent(t -> {
            try {
                BigDecimal prix = new BigDecimal(t.trim().replace(" ", ""));
                Ui.tache(() -> {
                    Services.OFFRES.changerPrix(Session.getUtilisateur(), v.offre().getId(), prix);
                    return null;
                }, r -> charger(), erreur);
            } catch (NumberFormatException e) {
                erreur.setText("Prix invalide.");
            }
        });
    }

    private void basculer() {
        OffreVue v = choisie();
        if (v != null) {
            Ui.tache(() -> {
                Services.OFFRES.changerActivation(Session.getUtilisateur(), v.offre().getId(), !v.offre().isActif());
                return null;
            }, r -> charger(), erreur);
        }
    }

    private void historique() {
        OffreVue v = choisie();
        if (v == null) {
            return;
        }
        Ui.tache(() -> Services.OFFRES.historique(Session.getUtilisateur(), v.offre().getId()), liste -> {
            StringBuilder sb = new StringBuilder();
            for (MouvementStock m : liste) {
                sb.append(Format.dateHeure(m.getDateMouvement())).append("   ").append(m.getType())
                  .append("   ").append(m.getQuantite()).append("   ").append(m.getMotif() == null ? "" : m.getMotif())
                  .append("\n");
            }
            Ui.info("Historique — " + v.nomProduit() + "\n\n" + sb);
        });
    }

    /** EF-07 : publier une offre sur un produit existant. */
    private VBox formulaireOffre() {
        produits.setPrefWidth(220);
        produits.setCellFactory(c -> cellule());
        produits.setButtonCell(cellule());
        TextField prix = Ui.champ("ex. 85000"), stock = Ui.champ("ex. 10"), seuil = Ui.champ("ex. 3");
        ComboBox<EtatOffre> etat = new ComboBox<>(FXCollections.observableArrayList(EtatOffre.values()));
        etat.setValue(EtatOffre.NEUF);
        Label e0 = Ui.erreur(), e1 = Ui.erreur(), e2 = Ui.erreur(), e3 = Ui.erreur(), err = Ui.erreur();
        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "Produit", produits, e0);
        Ui.ajouter(g, "Prix (FCFA)", prix, e1);
        Ui.ajouter(g, "Stock initial", stock, e2);
        Ui.ajouter(g, "Seuil d'alerte", seuil, e3);
        Ui.ajouter(g, "État", etat, null);
        var publier = Ui.boutonPrincipal("Publier l'offre", () -> {
            e0.setText(produits.getValue() == null ? "Obligatoire" : "");
            BigDecimal p = Ui.lireMontant(prix, e1, true);
            Integer s = Ui.lireEntier(stock, e2);
            Integer a = Ui.lireEntier(seuil, e3);
            if (produits.getValue() == null || p == null || s == null || a == null) {
                return;
            }
            Ui.tache(() -> Services.OFFRES.publier(Session.getUtilisateur(), produits.getValue().getId(), p, s, a,
                    etat.getValue()), o -> {
                        prix.clear();
                        stock.clear();
                        seuil.clear();
                        charger();
                    }, err);
        });
        VBox v = new VBox(8, Ui.sousTitre("Publier une offre"), g, publier, err);
        v.getStyleClass().add("panneau");
        return v;
    }

    /** EF-06 : nouvelle fiche produit (si le produit n'existe pas encore). */
    private VBox formulaireProduit() {
        categories.setPrefWidth(220);
        Ui.afficherAvec(categories, Categorie::getNom);
        TextField nom = Ui.champ("Nom du produit"), marque = Ui.champ("Marque"), desc = Ui.champ("Description");
        TextField a1 = Ui.champ("ex. Couleur"), v1 = Ui.champ("ex. Rouge");
        TextField a2 = Ui.champ("ex. Taille"), v2 = Ui.champ("ex. L");
        a1.setPrefWidth(100);
        a2.setPrefWidth(100);
        Label e1 = Ui.erreur(), e2 = Ui.erreur(), err = Ui.erreur();
        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "Catégorie", categories, e1);
        Ui.ajouter(g, "Nom", nom, e2);
        Ui.ajouter(g, "Marque", marque, null);
        Ui.ajouter(g, "Description", desc, null);
        Ui.ajouter(g, "Attribut 1", Ui.ligne(a1, v1), null);
        Ui.ajouter(g, "Attribut 2", Ui.ligne(a2, v2), null);
        var creer = Ui.bouton("Créer le produit", () -> {
            e1.setText(categories.getValue() == null ? "Obligatoire" : "");
            if (!Ui.exigerTexte(nom, e2) || categories.getValue() == null) {
                return;
            }
            Map<String, String> attributs = new LinkedHashMap<>();
            attributs.put(a1.getText(), v1.getText());
            attributs.put(a2.getText(), v2.getText());
            Ui.tache(() -> Services.CATALOGUE.creerProduit(Session.getUtilisateur(), categories.getValue().getId(),
                    nom.getText(), desc.getText(), marque.getText(), attributs), p -> {
                        Ui.info("Produit « " + p.getNom() + " » créé. Vous pouvez maintenant publier une offre.");
                        charger();
                    }, err);
        });
        VBox v = new VBox(8, Ui.sousTitre("Nouveau produit"), g, creer, err);
        v.getStyleClass().add("panneau");
        return v;
    }

    private static ListCell<Produit> cellule() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Produit p, boolean vide) {
                super.updateItem(p, vide);
                setText(vide || p == null ? null : p.getNom() + (p.getMarque() == null ? "" : " — " + p.getMarque()));
            }
        };
    }
}
