package sn.isep.marche.ui.vues;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;

/** EF-01 + EF-29 : connexion, inscription d'un client, ou visite sans compte. */
public class VueConnexion extends StackPane {

    private final Fenetre fenetre;
    private final VBox carte = new VBox(12);

    public VueConnexion(Fenetre fenetre) {
        this.fenetre = fenetre;
        carte.getStyleClass().add("panneau");
        carte.setMaxWidth(440);
        carte.setMaxHeight(VBox.USE_PREF_SIZE);
        carte.setPadding(new Insets(28));
        getChildren().add(carte);
        setAlignment(Pos.CENTER);
        formulaireConnexion();
    }

    private void formulaireConnexion() {
        TextField email = Ui.champ("ex. fatou@marche.sn");
        PasswordField mdp = new PasswordField();
        Label errEmail = Ui.erreur();
        Label errMdp = Ui.erreur();
        Label errGeneral = Ui.erreur();

        GridPane g = Ui.formulaire();
        Ui.ajouter(g, "E-mail", email, errEmail);
        Ui.ajouter(g, "Mot de passe", mdp, errMdp);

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

        carte.getChildren().setAll(Ui.titre("Connexion"), new Label("Place de marché multi-vendeurs — ISEP"),
                g, errGeneral, Ui.boutonPrincipal("Se connecter", connecter), inscrire, visiter);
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
