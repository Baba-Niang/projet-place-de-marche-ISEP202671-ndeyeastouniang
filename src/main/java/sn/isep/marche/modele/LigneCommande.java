package sn.isep.marche.modele;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
public class LigneCommande {
    private Long id;
    private Long sousCommandeId;
    private Long offreId;
    private BigDecimal prixUnitaire;
    private int quantite;
    private BigDecimal sousTotal;
    private BigDecimal tauxCommission;
    private BigDecimal montantCommission;
    private BigDecimal montantNet;

    private SousCommande sousCommande;
    private Offre offre;
    private Avis avis;

    public LigneCommande() {
    }

    public LigneCommande(Long id, Long sousCommandeId, Long offreId,
                        BigDecimal prixUnitaire, int quantite, BigDecimal tauxCommission) {
        this();
        this.id = id;
        this.sousCommandeId = sousCommandeId;
        this.offreId = offreId;
        this.prixUnitaire = (prixUnitaire != null) ? prixUnitaire : BigDecimal.ZERO;
        this.quantite = quantite;
        this.tauxCommission = (tauxCommission != null) ? tauxCommission : BigDecimal.ZERO;
        calculerSousTotal();
        calculerCommission();
    }
     //Méthodes métier du diagramme de classes


    //   Calcule le sous-total de la ligne (prix_unitaire * quantite)(RG-05 & RG-09 :)
    public BigDecimal calculerSousTotal() {
        if (this.prixUnitaire == null || this.quantite <= 0) {
            this.sousTotal = BigDecimal.ZERO;
        } else {
            this.sousTotal = this.prixUnitaire
                    .multiply(BigDecimal.valueOf(this.quantite))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        return this.sousTotal;
    }

    /**
     * Calcule la commission (sous_total * taux_commission)
     * et met à jour le montant net revenant au vendeur (sous_total - montant_commission)(RG-09 & EF-22)
     */
    public BigDecimal calculerCommission() {
        if (this.sousTotal == null || this.sousTotal.compareTo(BigDecimal.ZERO) == 0) {
            calculerSousTotal();
        }
        if (this.tauxCommission == null) {
            this.montantCommission = BigDecimal.ZERO;
        } else {
            this.montantCommission = this.sousTotal
                    .multiply(this.tauxCommission)
                    .setScale(2, RoundingMode.HALF_UP);
        }
        this.montantNet = this.sousTotal
                .subtract(this.montantCommission)
                .setScale(2, RoundingMode.HALF_UP);
        return this.montantCommission;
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

    public Long getOffreId() {
        return offreId;
    }

    public void setOffreId(Long offreId) {
        this.offreId = offreId;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getSousTotal() {
        return sousTotal;
    }

    public void setSousTotal(BigDecimal sousTotal) {
        this.sousTotal = sousTotal;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }

    public BigDecimal getMontantCommission() {
        return montantCommission;
    }

    public void setMontantCommission(BigDecimal montantCommission) {
        this.montantCommission = montantCommission;
    }

    public BigDecimal getMontantNet() {
        return montantNet;
    }

    public void setMontantNet(BigDecimal montantNet) {
        this.montantNet = montantNet;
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

    public Offre getOffre() {
        return offre;
    }

    public void setOffre(Offre offre) {
        this.offre = offre;
        if (offre != null && offre.getId() != null) {
            this.offreId = offre.getId();
        }
    }

    public Avis getAvis() {
        return avis;
    }

    public void setAvis(Avis avis) {
        this.avis = avis;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LigneCommande that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "LigneCommande{id=" + id + ", offreId=" + offreId +
            ", quantite=" + quantite + ", sousTotal=" + sousTotal +
            ", commission=" + montantCommission + ", net=" + montantNet + "}";
    }
    
}
