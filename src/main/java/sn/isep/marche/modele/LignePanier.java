package sn.isep.marche.modele;

import java.math.BigDecimal;
import java.util.Objects;

public class LignePanier {
    private Long id;
    private Long panierId;
    private Long offreId;
    private int quantite;

    private Offre offre;
    private Panier panier;

    public LignePanier() {
    }

    public LignePanier(Long id, Long panierId, Long offreId, int quantite) {
        this.id = id;
        this.panierId = panierId;
        this.offreId = offreId;
        setQuantite(quantite);
    }

    // Méthode utilitaire métier

    
    //  Calcule le sous-total estimé de cette ligne du panier (prix actuel de l'offre * quantité).
    
    public BigDecimal calculerSousTotal() {
        if (this.offre == null || this.offre.getPrix() == null || this.quantite <= 0) {
            return BigDecimal.ZERO;
        }
        return this.offre.getPrix().multiply(BigDecimal.valueOf(this.quantite));
    }

    // --- Getters et Setters ---

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPanierId() {
        return panierId;
    }

    public void setPanierId(Long panierId) {
        this.panierId = panierId;
    }

    public Long getOffreId() {
        return offreId;
    }

    public void setOffreId(Long offreId) {
        this.offreId = offreId;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité dans le panier doit être strictement positive.");
        }
        this.quantite = quantite;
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

    public Panier getPanier() {
        return panier;
    }

    public void setPanier(Panier panier) {
        this.panier = panier;
        if (panier != null && panier.getId() != null) {
            this.panierId = panier.getId();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LignePanier that)) return false;
        if (id != null && that.id != null) {
            return Objects.equals(id, that.id);
        }
        return Objects.equals(panierId, that.panierId) && Objects.equals(offreId, that.offreId);
    }

    @Override
    public int hashCode() {
        return (id != null) ? Objects.hash(id) : Objects.hash(panierId, offreId);
    }

    @Override
    public String toString() {
        return "LignePanier{id=" + id + ", panierId=" + panierId +
            ", offreId=" + offreId + ", quantite=" + quantite + "}";
    }
    
}
