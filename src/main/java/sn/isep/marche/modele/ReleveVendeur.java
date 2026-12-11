package sn.isep.marche.modele;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

public class ReleveVendeur {
    private Long id;
    private Long boutiqueId;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private BigDecimal chiffreAffairesBrut;
    private BigDecimal totalCommissions;
    private BigDecimal montantNet;

    private Boutique boutique;

    public ReleveVendeur() {
    }

    public ReleveVendeur(Long id, Long boutiqueId, LocalDate dateDebut, LocalDate dateFin,
                        BigDecimal chiffreAffairesBrut, BigDecimal totalCommissions) {
        this();
        if (dateDebut != null && dateFin != null && dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début.");
        }
        this.id = id;
        this.boutiqueId = boutiqueId;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.chiffreAffairesBrut = (chiffreAffairesBrut != null) ? chiffreAffairesBrut : BigDecimal.ZERO;
        this.totalCommissions = (totalCommissions != null) ? totalCommissions : BigDecimal.ZERO;
        calculerMontant();
    }

    // Méthode métier du diagramme de classes (EF-23, RG-09)

    
    // Calcule le montant net à reverser au vendeur : chiffreAffairesBrut - totalCommissions.
    
    public BigDecimal calculerMontant() {
        BigDecimal brut = (this.chiffreAffairesBrut != null) ? this.chiffreAffairesBrut : BigDecimal.ZERO;
        BigDecimal commissions = (this.totalCommissions != null) ? this.totalCommissions : BigDecimal.ZERO;

        this.montantNet = brut.subtract(commissions).setScale(2, RoundingMode.HALF_UP);
        return this.montantNet;
    }

    // Getters et Setters 

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBoutiqueId() {
        return boutiqueId;
    }

    public void setBoutiqueId(Long boutiqueId) {
        this.boutiqueId = boutiqueId;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        if (dateDebut != null && this.dateFin != null && this.dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException("La date de début ne peut pas être postérieure à la date de fin.");
        }
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        if (dateFin != null && this.dateDebut != null && dateFin.isBefore(this.dateDebut)) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début.");
        }
        this.dateFin = dateFin;
    }

    public BigDecimal getChiffreAffairesBrut() {
        return chiffreAffairesBrut;
    }

    public void setChiffreAffairesBrut(BigDecimal chiffreAffairesBrut) {
        this.chiffreAffairesBrut = chiffreAffairesBrut;
    }

    public BigDecimal getTotalCommissions() {
        return totalCommissions;
    }

    public void setTotalCommissions(BigDecimal totalCommissions) {
        this.totalCommissions = totalCommissions;
    }

    public BigDecimal getMontantNet() {
        return montantNet;
    }

    public void setMontantNet(BigDecimal montantNet) {
        this.montantNet = montantNet;
    }

    public Boutique getBoutique() {
        return boutique;
    }

    public void setBoutique(Boutique boutique) {
        this.boutique = boutique;
        if (boutique != null && boutique.getId() != null) {
            this.boutiqueId = boutique.getId();
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ReleveVendeur that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ReleveVendeur{id=" + id + ", boutiqueId=" + boutiqueId +
            ", periode=" + dateDebut + " au " + dateFin +
            ", brut=" + chiffreAffairesBrut + ", commissions=" + totalCommissions +
            ", net=" + montantNet + "}";
    
}

}
