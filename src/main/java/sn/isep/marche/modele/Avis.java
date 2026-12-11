package sn.isep.marche.modele;
import java.time.LocalDateTime;
import java.util.Objects;
public class Avis {
    private Long id;
    private Long ligneCommandeId;
    private Long clientId;
    private int note;
    private String commentaire;
    private LocalDateTime dateAvis;

    private LigneCommande ligneCommande;
    private Client client;

    public Avis() {
    }

    public Avis(Long id, Long ligneCommandeId, Long clientId,
                int note, String commentaire, LocalDateTime dateAvis) {
        this.id = id;
        this.ligneCommandeId = ligneCommandeId;
        this.clientId = clientId;
        this.note = note;
        this.commentaire = commentaire;
        this.dateAvis = (dateAvis != null) ? dateAvis : LocalDateTime.now();
    }

    // Méthode métier du diagramme de classes

    /**
     * EF-28 & contrainte SQL CHECK (note BETWEEN 1 AND 5) :
     * Vérifie que la note attribuée est comprise entre 1 et 5.
     */
    public boolean estNoteValide() {
        return this.note >= 1 && this.note <= 5;
    }

    // Getters et Setters 

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getLigneCommandeId() {
        return ligneCommandeId;
    }

    public void setLigneCommandeId(Long ligneCommandeId) {
        this.ligneCommandeId = ligneCommandeId;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public int getNote() {
        return note;
    }

    public void setNote(int note) {
        this.note = note;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public LocalDateTime getDateAvis() {
        return dateAvis;
    }

    public void setDateAvis(LocalDateTime dateAvis) {
        this.dateAvis = dateAvis;
    }

    public LigneCommande getLigneCommande() {
        return ligneCommande;
    }

    public void setLigneCommande(LigneCommande ligneCommande) {
        this.ligneCommande = ligneCommande;
        if (ligneCommande != null && ligneCommande.getId() != null) {
            this.ligneCommandeId = ligneCommande.getId();
        }
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
        if (client != null && client.getId() != null) {
            this.clientId = client.getId();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Avis avis)) return false;
        return Objects.equals(id, avis.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Avis{id=" + id + ", ligneCommandeId=" + ligneCommandeId +
            ", clientId=" + clientId + ", note=" + note + "}";
    }
    
}
