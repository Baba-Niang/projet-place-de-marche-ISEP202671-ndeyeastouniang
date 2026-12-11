package sn.isep.marche.modele;

import java.time.LocalDateTime;
import java.util.Objects;

public class MouvementStock {
    private Long id;
    private Long offreId;
    private TypeMouvement type;
    private LocalDateTime dateMouvement;
    private int quantite;
    private String motif;

    private Offre offre;

    public MouvementStock() {
    }

    public MouvementStock(Long id, Long offreId, TypeMouvement type,
                        LocalDateTime dateMouvement, int quantite, String motif) {
        this.id = id;
        this.offreId = offreId;
        this.type = type;
        this.dateMouvement = (dateMouvement != null) ? dateMouvement : LocalDateTime.now();
        this.quantite = quantite;
        this.motif = motif;
    }

    // Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOffreId() {
        return offreId;
    }

    public void setOffreId(Long offreId) {
        this.offreId = offreId;
    }

    public TypeMouvement getType() {
        return type;
    }

    public void setType(TypeMouvement type) {
        this.type = type;
    }

    public LocalDateTime getDateMouvement() {
        return dateMouvement;
    }

    public void setDateMouvement(LocalDateTime dateMouvement) {
        this.dateMouvement = dateMouvement;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public Offre getOffre() {
        return offre;
    }

    public void setOffre(Offre offre) {
        this.offre = offre;
        if (offre != null && offre.getId() != null) {
            this.offreId = offre.getId();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MouvementStock that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "MouvementStock{id=" + id + ", offreId=" + offreId +
            ", type=" + type + ", quantite=" + quantite +
            ", dateMouvement=" + dateMouvement + ", motif='" + motif + "'}";
    }
    
}
