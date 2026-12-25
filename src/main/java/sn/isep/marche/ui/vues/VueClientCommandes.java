package sn.isep.marche.ui.vues;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.scene.Node;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sn.isep.marche.modele.Commande;
import sn.isep.marche.modele.EvenementSuivi;
import sn.isep.marche.modele.LigneCommande;
import sn.isep.marche.modele.SousCommande;
import sn.isep.marche.modele.StatutCommande;
import sn.isep.marche.modele.StatutSousCommande;
import sn.isep.marche.ui.ApercuImpression;
import sn.isep.marche.ui.Fenetre;
import sn.isep.marche.ui.Services;
import sn.isep.marche.ui.Ui;
import sn.isep.marche.util.Format;
import sn.isep.marche.util.Session;

/** EF-18, EF-19, EF-27, EF-28 : historique, détail, paiement, annulation, suivi, avis, facture. */
public class VueClientCommandes extends VBox {

    private final Fenetre fenetre;
    private final VBox liste = new VBox(10);
    private final VBox detail = new VBox(12);
    private final Label erreur = Ui.erreur();

    public VueClientCommandes(Fenetre fenetre) {
        this.fenetre = fenetre;
        ScrollPane gauche = defilant(liste);
        gauche.setMinWidth(320);
        gauche.setMaxWidth(320);
        ScrollPane droite = defilant(detail);
        HBox.setHgrow(droite, Priority.ALWAYS);
        HBox colonnes = new HBox(24, gauche, droite);
        VBox.setVgrow(colonnes, Priority.ALWAYS);
        VBox page = Ui.page("Mes commandes", erreur, colonnes);
        VBox.setVgrow(page, Priority.ALWAYS);
        getChildren().add(page);
        Ui.tache(() -> Services.COMMANDES.mesCommandes(Session.getUtilisateur()), this::afficherListe, erreur);
    }

    private static ScrollPane defilant(VBox contenu) {
        ScrollPane s = new ScrollPane(contenu);
        s.setFitToWidth(true);
        s.getStyleClass().add("page-defilante");
        return s;
    }

    /** À gauche : une carte par commande. La première est ouverte. */
    private void afficherListe(List<Commande> commandes) {
        if (commandes.isEmpty()) {
            liste.getChildren().addAll(new Label("Vous n'avez pas encore de commande."),
                    Ui.boutonPrincipal("Voir les produits", () -> fenetre.ouvrirEntree(0)));
            return;
        }
        for (Commande c : commandes) {
            Label date = new Label(Format.dateHeure(c.getDateCreation()));
            date.getStyleClass().add("discret");
            Label montant = new Label(Format.fcfa(c.getMontantTotal()));
            montant.getStyleClass().add("carte-prix");
            Label numero = new Label(c.getNumero());
            numero.getStyleClass().add("carte-nom");
            VBox carte = new VBox(4, numero, date, Ui.ligne(montant, Ui.espace(), Ui.etiquette(c.getStatut())));
            carte.getStyleClass().addAll("bloc", "cliquable");
            carte.setOnMouseClicked(e -> ouvrir(carte, c));
            liste.getChildren().add(carte);
        }
        ouvrir(liste.getChildren().get(0), commandes.get(0));
    }

    private void ouvrir(Node carte, Commande c) {
        liste.getChildren().forEach(x -> x.getStyleClass().remove("ouverte"));
        carte.getStyleClass().add("ouverte");
        chargerDetail(c.getId());
    }

    private void recharger() {
        fenetre.ouvrirEntree(2);
    }

    private void chargerDetail(Long commandeId) {
        Ui.tache(() -> {
            Commande c = Services.COMMANDES.detail(Session.getUtilisateur(), commandeId);
            List<Long> offres = new ArrayList<>();
            c.getSousCommandes().forEach(sc -> sc.getLignesCommande().forEach(l -> offres.add(l.getOffreId())));
            return new Object[] {c, Services.CATALOGUE.nomsProduits(offres), Services.CATALOGUE.nomsBoutiques()};
        }, r -> afficherDetail((Commande) r[0], cast(r[1]), cast(r[2])));
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, String> cast(Object o) {
        return (Map<Long, String>) o;
    }

    private void afficherDetail(Commande c, Map<Long, String> noms, Map<Long, String> boutiques) {
        detail.getChildren().clear();
        detail.getChildren().add(Ui.ligne(Ui.sousTitre("Commande " + c.getNumero()),
                Ui.etiquette(c.getStatut())));

        var actions = Ui.ligne(Ui.bouton("Imprimer la facture", () -> Ui.tache(
                () -> Services.DOCUMENTS.facture(Session.getUtilisateur(), c.getId()), ApercuImpression::ouvrir)));
        if (c.getStatut() == StatutCommande.EN_ATTENTE) {
            actions.getChildren().add(0, Ui.boutonPrincipal("Payer", () -> VueClientPanier.payer(c.getId(), fenetre)));
        }
        if (c.getStatut() == StatutCommande.EN_ATTENTE || c.getStatut() == StatutCommande.PAYEE) {
            var annuler = Ui.bouton("Annuler la commande", () -> {
                String texte = "Annuler la commande " + c.getNumero() + " ?"
                        + (c.getStatut() == StatutCommande.PAYEE ? "\nVous serez remboursé." : "");
                if (Ui.confirmer(texte)) {
                    Ui.tache(() -> {
                        Services.COMMANDES.annuler(Session.getUtilisateur(), c.getId());
                        return null;
                    }, r -> {
                        Ui.info("Commande annulée.");
                        recharger();
                    }, erreur);
                }
            });
            annuler.getStyleClass().add("danger");
            actions.getChildren().add(annuler);
        }
        detail.getChildren().add(actions);

        for (SousCommande sc : c.getSousCommandes()) {
            VBox bloc = new VBox(10);
            bloc.getStyleClass().add("bloc");
            Label boutique = new Label("Colis de " + boutiques.getOrDefault(sc.getBoutiqueId(), "?"));
            boutique.getStyleClass().add("carte-nom");
            Label montant = new Label(Format.fcfa(sc.getMontantTotal()));
            montant.getStyleClass().add("carte-prix");
            bloc.getChildren().add(Ui.ligne(boutique, Ui.etiquette(sc.getStatut()), Ui.espace(), montant));
            for (LigneCommande l : sc.getLignesCommande()) {
                bloc.getChildren().add(Ui.ligne(
                        new Label(l.getQuantite() + " × " + noms.getOrDefault(l.getOffreId(), "?")),
                        Ui.espace(), new Label(Format.fcfa(l.getSousTotal()))));
            }

            var boutons = Ui.ligne(Ui.bouton("Suivre le colis", () -> suivi(sc.getId())));
            if (sc.getStatut() == StatutSousCommande.LIVREE) {
                boutons.getChildren().add(Ui.bouton("Donner un avis", () -> avis(sc, noms)));
            }
            bloc.getChildren().add(boutons);
            detail.getChildren().add(bloc);
        }
    }

    private void suivi(Long sousCommandeId) {
        Ui.tache(() -> Services.LIVRAISON.suivi(Session.getUtilisateur(), sousCommandeId), evenements -> {
            if (evenements.isEmpty()) {
                Ui.info("Le colis n'a pas encore été expédié.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (EvenementSuivi e : evenements) {
                sb.append(Format.dateHeure(e.getDate())).append("  —  ").append(Ui.libelle(e.getType()))
                  .append("  —  ").append(e.getLieu()).append("\n      ").append(e.getDescription()).append("\n");
            }
            Ui.info(sb.toString());
        });
    }

    /** EF-28 : choisir l'article, la note (1 à 5), puis le commentaire. */
    private void avis(SousCommande sc, Map<Long, String> noms) {
        List<String> articles = new ArrayList<>();
        sc.getLignesCommande().forEach(l -> articles.add(l.getId() + " - " + noms.getOrDefault(l.getOffreId(), "?")));
        ChoiceDialog<String> choix = new ChoiceDialog<>(articles.get(0), articles);
        choix.setHeaderText("Quel article voulez-vous noter ?");
        choix.showAndWait().ifPresent(article -> {
            ChoiceDialog<Integer> note = new ChoiceDialog<>(5, List.of(1, 2, 3, 4, 5));
            note.setHeaderText("Votre note (1 à 5)");
            note.showAndWait().ifPresent(n -> {
                TextInputDialog com = new TextInputDialog();
                com.setHeaderText("Votre commentaire");
                String commentaire = com.showAndWait().orElse("");
                Long ligneId = Long.valueOf(article.substring(0, article.indexOf(" - ")));
                Ui.tache(() -> Services.AVIS.laisserAvis(Session.getUtilisateur(), ligneId, n, commentaire),
                        a -> Ui.info("Merci pour votre avis !"), erreur);
            });
        });
    }
}
