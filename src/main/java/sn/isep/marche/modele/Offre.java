package sn.isep.marche.modele;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
public class Offre {

    private Long id;
    private Long produitId;
    private Long boutiqueId;
    private BigDecimal prix;
    private int stockPhysique;
    private int stockReserve;
    private int seuilAlerte;
    private EtatOffre etat;
    private boolean actif;
    private int version;
    private LocalDateTime dateCreation;
    // relations avec les autres classes
    private Collection<LigneCommande> lignesCommande;
    private Collection<MouvementStock> mouvementsStock;

    public Offre() {
    }

    public Offre(Long id, Long produitId, Long boutiqueId, BigDecimal prix,
                int stockPhysique, int stockReserve, int seuilAlerte,
                EtatOffre etat, boolean actif, int version, LocalDateTime dateCreation) {
        this();
        this.id = id;
        this.produitId = produitId;
        this.boutiqueId = boutiqueId;
        this.prix = prix;
        this.stockPhysique = stockPhysique;
        this.stockReserve = stockReserve;
        this.seuilAlerte = seuilAlerte;
        this.etat = (etat != null) ? etat : EtatOffre.NEUF;
        this.actif = actif;
        this.version = version;
        this.dateCreation = (dateCreation != null) ? dateCreation : LocalDateTime.now();
    }

    // Méthodes métier du diagramme de classes 

    
    //Le stock disponible est égal au stock physique moins le stock réservé(RG-03)
    
    public int calculerStockDisponible() {
        return this.stockPhysique - this.stockReserve;
    }

    
    //Réserve une quantité à la création de la commande(EF-14)
    
    public void reserverStock(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité à réserver doit être strictement positive.");
        }
        if (quantite > calculerStockDisponible()) {
            throw new IllegalStateException("Stock disponible insuffisant pour l'offre id=" + id);
        }
        this.stockReserve += quantite;
    }

    
    // RG-06 : Libère une quantité réservée (commande expirée ou annulée RG-06)
    
    public void libererStock(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité à libérer doit être strictement positive.");
        }
        this.stockReserve = Math.max(0, this.stockReserve - quantite);
    }

    
    // Décrémente définitivement le stock physique et le stock réservé au paiement(EF-14)
    
    public void decrementerStock(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité à décrémenter doit être strictement positive.");
        }
        if (quantite > this.stockReserve || quantite > this.stockPhysique) {
            throw new IllegalStateException("Stock réservé ou physique insuffisant pour valider la sortie.");
        }
        this.stockReserve -= quantite;
        this.stockPhysique -= quantite;
    }

    
    //Active l'offre pour la rendre visible aux clients(EF-08)
    public void activer() {
        this.actif = true;
    }

    
    // Désactive l'offre(EF-08)
    
    public void desactiver() {
        this.actif = false;
    }

    
    // Vérifie si le stock disponible est inférieur ou égal au seuil d'alerte(EF-15)
    
    public boolean estSousSeuil() {
        return calculerStockDisponible() <= this.seuilAlerte;
    }

    // Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProduitId() {
        return produitId;
    }

    public void setProduitId(Long produitId) {
        this.produitId = produitId;
    }

    public Long getBoutiqueId() {
        return boutiqueId;
    }

    public void setBoutiqueId(Long boutiqueId) {
        this.boutiqueId = boutiqueId;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public int getStockPhysique() {
        return stockPhysique;
    }

    public void setStockPhysique(int stockPhysique) {
        this.stockPhysique = stockPhysique;
    }

    public int getStockReserve() {
        return stockReserve;
    }

    public void setStockReserve(int stockReserve) {
        this.stockReserve = stockReserve;
    }

    public int getSeuilAlerte() {
        return seuilAlerte;
    }

    public void setSeuilAlerte(int seuilAlerte) {
        this.seuilAlerte = seuilAlerte;
    }

    public EtatOffre getEtat() {
        return etat;
    }

    public void setEtat(EtatOffre etat) {
        this.etat = etat;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public Collection<LigneCommande> getLignesCommande() {
        if (lignesCommande == null) {
            lignesCommande = new HashSet<>();
        }
        return lignesCommande;
    }

    public void setLignesCommande(Collection<LigneCommande> lignesCommande) {
        this.lignesCommande = (lignesCommande != null) ? lignesCommande : new HashSet<>();
    }

    public Collection<MouvementStock> getMouvementsStock() {
        if (mouvementsStock == null) {
            mouvementsStock = new HashSet<>();
        }
        return mouvementsStock;
    }

    public void setMouvementsStock(Collection<MouvementStock> mouvementsStock) {
        this.mouvementsStock = (mouvementsStock != null) ? mouvementsStock : new HashSet<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Offre offre)) return false;
        return Objects.equals(id, offre.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Offre{id=" + id + ", produitId=" + produitId + ", boutiqueId=" + boutiqueId +
            ", prix=" + prix + ", dispo=" + calculerStockDisponible() + ", etat=" + etat + "}";
    }
    
}
