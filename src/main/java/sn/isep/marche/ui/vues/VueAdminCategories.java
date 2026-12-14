package sn.isep.marche.ui.vues;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Categorie;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-05 : l'arbre des catégories (avec leur taux de commission) et l'ajout d'une catégorie. */
public class VueAdminCategories extends VBox {

    private final TreeView<String> arbre = new TreeView<>();
    private final ComboBox<Categorie> parent = new ComboBox<>();

    public VueAdminCategories(Fenetre fenetre) {
        arbre.setShowRoot(false);
        VBox.setVgrow(arbre, Priority.ALWAYS);
        Ui.afficherAvec(parent, Categorie::getNom);
        parent.setPromptText("(aucune : premier niveau)");

        TextField nom = Ui.champ("Nom"), desc = Ui.champ("Description"), taux = Ui.champ("ex. 5 (vide = taux par défaut)");
        Label e1 = Ui.erreur(), e2 = Ui.erreur(), err = Ui.erreur();
        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "Nom", nom, e1);
        Ui.ajouter(g, "Description", desc, null);
        Ui.ajouter(g, "Catégorie parente", parent, null);
        Ui.ajouter(g, "Commission (%)", taux, e2);
        var ajouter = Ui.boutonPrincipal("Ajouter la catégorie", () -> {
            BigDecimal pourcent = Ui.lireMontant(taux, e2, false);
            if (!Ui.exigerTexte(nom, e1) || !e2.getText().isEmpty()) {
                return;
            }
            BigDecimal t = pourcent == null ? null : pourcent.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            Long parentId = parent.getValue() == null ? null : parent.getValue().getId();
            Ui.tache(() -> Services.CATALOGUE.creerCategorie(Session.getUtilisateur(), nom.getText(), desc.getText(),
                    parentId, t), c -> {
                        nom.clear();
                        desc.clear();
                        taux.clear();
                        charger();
                    }, err);
        });
        VBox formulaire = new VBox(8, Ui.sousTitre("Nouvelle catégorie"), g, ajouter, err);
        formulaire.getStyleClass().add("panneau");
        VBox page = Ui.page("Catégories", arbre, formulaire);
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        charger();
    }

    private void charger() {
        Ui.tache(Services.CATALOGUE::listerCategories, this::afficher);
    }

    /** Construit l'arbre : chaque catégorie est rangée sous sa parente. */
    private void afficher(List<Categorie> toutes) {
        parent.setItems(FXCollections.observableArrayList(toutes));
        TreeItem<String> racine = new TreeItem<>("Catégories");
        Map<Long, TreeItem<String>> noeuds = new HashMap<>();
        for (Categorie c : toutes) {
            String taux = c.getTauxCommission() == null ? "" : "   (commission " + Format.pourcent(c.getTauxCommission()) + ")";
            TreeItem<String> n = new TreeItem<>(c.getNom() + taux);
            n.setExpanded(true);
            noeuds.put(c.getId(), n);
        }
        for (Categorie c : toutes) {
            TreeItem<String> pere = c.getParentId() == null ? racine : noeuds.getOrDefault(c.getParentId(), racine);
            pere.getChildren().add(noeuds.get(c.getId()));
        }
        arbre.setRoot(racine);
    }
}
