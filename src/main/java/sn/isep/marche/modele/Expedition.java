package sn.isep.marche.modele;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
public class Expedition {
    private Long id;
    private Long sousCommandeId;
    private String transporteur;
    private String numeroSuivi;
    private LocalDateTime dateCreation;

    private SousCommande sousCommande;
    private List<EvenementSuivi> evenementsSuivi;

    public Expedition() {
    }

    public Expedition(Long id, Long sousCommandeId, String transporteur,
                    String numeroSuivi, LocalDateTime dateCreation) {
        this();
        this.id = id;
        this.sousCommandeId = sousCommandeId;
        this.transporteur = transporteur;
        this.numeroSuivi = numeroSuivi;
        this.dateCreation = (dateCreation != null) ? dateCreation : LocalDateTime.now();
    }

    // Méthodes métier du diagramme de classes

    
    // Ajoute un nouvel événement horodaté à l'historique de suivi du colis(EF-26)
    public void ajouterEvenement(EvenementSuivi evenement) {
        if (evenement == null) {
            return;
        }
        getEvenementsSuivi().add(evenement);
        evenement.setExpedition(this);
    }

    // Retourne le dernier événement de suivi enregistré pour ce colis( EF-27)
    public EvenementSuivi dernierEvenement() {
        if (evenementsSuivi == null || evenementsSuivi.isEmpty()) {
            return null;
        }
        return evenementsSuivi.get(evenementsSuivi.size() - 1);
    }

    // Vérifie si le colis a atteint le statut LIVREE( EF-26 & EF-28)
    public boolean estLivree() {
        EvenementSuivi dernier = dernierEvenement();
        if (dernier != null && dernier.getType() == TypeEvenement.LIVREE) {
            return true;
        }
        if (evenementsSuivi != null) {
            for (EvenementSuivi ev : evenementsSuivi) {
                if (ev.getType() == TypeEvenement.LIVREE) {
                    return true;
                }
            }
        }
        return false;
    }

    // Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSousCommandeId() {
        return sousCommandeId;
    }

    public void setSousCommandeId(Long sousCommandeId) {
        this.sousCommandeId = sousCommandeId;
    }

    public String getTransporteur() {
        return transporteur;
    }

    public void setTransporteur(String transporteur) {
        this.transporteur = transporteur;
    }

    public String getNumeroSuivi() {
        return numeroSuivi;
    }

    public void setNumeroSuivi(String numeroSuivi) {
        this.numeroSuivi = numeroSuivi;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public SousCommande getSousCommande() {
        return sousCommande;
    }

    public void setSousCommande(SousCommande sousCommande) {
        this.sousCommande = sousCommande;
        if (sousCommande != null && sousCommande.getId() != null) {
            this.sousCommandeId = sousCommande.getId();
        }
    }

    public List<EvenementSuivi> getEvenementsSuivi() {
        if (evenementsSuivi == null) {
            evenementsSuivi = new ArrayList<>();
        }
        return evenementsSuivi;
    }

    public void setEvenementsSuivi(List<EvenementSuivi> evenementsSuivi) {
        this.evenementsSuivi = (evenementsSuivi != null) ? evenementsSuivi : new ArrayList<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Expedition that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Expedition{id=" + id + ", sousCommandeId=" + sousCommandeId +
            ", transporteur='" + transporteur + "', numeroSuivi='" + numeroSuivi + "'}";
    }
}
