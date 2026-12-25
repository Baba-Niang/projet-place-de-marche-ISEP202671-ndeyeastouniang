package sn.isep.marche.ui.vues;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;

/** EF-01 + EF-29 : connexion, inscription d'un client, ou visite sans compte. */
public class VueConnexion extends GridPane {

    private final Fenetre fenetre;
    private final VBox carte = new VBox(12);

    public VueConnexion(Fenetre fenetre) {
        this.fenetre = fenetre;
        getStyleClass().add("ecran-connexion");     // la photo du marché en arrière-plan
        carte.getStyleClass().add("carte-connexion");
        carte.setMaxWidth(420);
        carte.setMaxHeight(VBox.USE_PREF_SIZE);
        StackPane droite = new StackPane(carte);
        droite.setPadding(new Insets(28));
        Button quitter = Ui.bouton("✕  Quitter", Fenetre::quitter);
        StackPane.setAlignment(quitter, Pos.TOP_RIGHT);
        StackPane.setMargin(quitter, new Insets(-12, -12, 0, 0));
        droite.getChildren().add(quitter);

        // Deux colonnes : la couverture (55 %) et le formulaire (45 %)
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(55);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(45);
        getColumnConstraints().addAll(c1, c2);
        RowConstraints ligne = new RowConstraints();
        ligne.setVgrow(Priority.ALWAYS);
        getRowConstraints().add(ligne);
        add(new Couverture(), 0, 0);
        add(droite, 1, 0);
        formulaireConnexion();
    }

    private void formulaireConnexion() {
        TextField email = Ui.champ("ex. fatou@marche.sn");
        PasswordField mdp = new PasswordField();
        Label errEmail = Ui.erreur();
        Label errMdp = Ui.erreur();
        Label errGeneral = Ui.erreur();

        VBox champs = new VBox(4, new Label("E-mail"), email, errEmail,
                new Label("Mot de passe"), mdp, errMdp);
        email.getStyleClass().add("grand-champ");
        mdp.getStyleClass().add("grand-champ");

        Runnable connecter = () -> {
            boolean ok = Ui.exigerTexte(email, errEmail);
            errMdp.setText(mdp.getText().isEmpty() ? "Obligatoire" : "");
            if (!ok || mdp.getText().isEmpty()) {
                return;
            }
            Ui.tache(() -> Services.AUTH.connecter(email.getText(), mdp.getText()),
                    u -> fenetre.ouvrirEspace(), errGeneral);
        };
        mdp.setOnAction(e -> connecter.run());

        Hyperlink inscrire = new Hyperlink("Pas de compte ? Créer un compte client");
        inscrire.setOnAction(e -> formulaireInscription());
        Hyperlink visiter = new Hyperlink("Parcourir le catalogue sans compte");
        visiter.setOnAction(e -> fenetre.ouvrirEspace());

        Button entrer = Ui.boutonPrincipal("Se connecter", connecter);
        entrer.getStyleClass().add("grand-bouton");
        entrer.setMaxWidth(Double.MAX_VALUE);
        Label titre = new Label("Connexion");
        titre.getStyleClass().add("grand-titre");
        carte.getChildren().setAll(titre, champs, errGeneral, entrer, inscrire, visiter);
    }

    private void formulaireInscription() {
        TextField prenom = Ui.champ("Prénom");
        TextField nom = Ui.champ("Nom");
        TextField email = Ui.champ("E-mail");
        TextField tel = Ui.champ("77 000 00 00");
        PasswordField mdp = new PasswordField();
        Label e1 = Ui.erreur(), e2 = Ui.erreur(), e3 = Ui.erreur(), e4 = Ui.erreur();
        Label errGeneral = Ui.erreur();

        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "Prénom", prenom, e1);
        Ui.ajouter(g, "Nom", nom, e2);
        Ui.ajouter(g, "E-mail", email, e3);
        Ui.ajouter(g, "Téléphone", tel, null);
        Ui.ajouter(g, "Mot de passe", mdp, e4);

        Runnable inscrire = () -> {
            boolean ok = Ui.exigerTexte(prenom, e1) & Ui.exigerTexte(nom, e2) & Ui.exigerTexte(email, e3);
            e4.setText(mdp.getText().length() < 6 ? "6 caractères minimum" : "");
            if (!ok || mdp.getText().length() < 6) {
                return;
            }
            Ui.tache(() -> {
                Services.AUTH.inscrireClient(prenom.getText(), nom.getText(), email.getText(), tel.getText(), mdp.getText());
                return Services.AUTH.connecter(email.getText(), mdp.getText());
            }, u -> fenetre.ouvrirEspace(), errGeneral);
        };
        Hyperlink retour = new Hyperlink("J'ai déjà un compte");
        retour.setOnAction(e -> formulaireConnexion());
        carte.getChildren().setAll(Ui.titre("Créer un compte client"), g, errGeneral,
                Ui.boutonPrincipal("Créer mon compte", inscrire), retour);
    }
}
