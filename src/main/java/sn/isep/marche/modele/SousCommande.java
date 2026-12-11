package sn.isep.marche.modele;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
public class SousCommande {
    private Long id;
    private Long commandeId;
    private Long boutiqueId;
    private StatutSousCommande statut;
    private BigDecimal montantTotal;

    private Boutique boutique;
    private Expedition expedition;
    private Collection<LigneCommande> lignesCommande;

    public SousCommande() {
    }

    public SousCommande(Long id, Long commandeId, Long boutiqueId,
                        StatutSousCommande statut, BigDecimal montantTotal) {
        this();
        this.id = id;
        this.commandeId = commandeId;
        this.boutiqueId = boutiqueId;
        this.statut = (statut != null) ? statut : StatutSousCommande.EN_ATTENTE;
        this.montantTotal = (montantTotal != null) ? montantTotal : BigDecimal.ZERO;
    }

      //Méthodes métier


    // Calcule le montant total de la sous-commande à partir de ses lignes (EF-17).
    
    public BigDecimal calculerMontantTotal() {
        BigDecimal total = BigDecimal.ZERO;
        if (lignesCommande != null) {
            for (LigneCommande ligne : lignesCommande) {
                if (ligne.getSousTotal() != null) {
                    total = total.add(ligne.getSousTotal());
                }
            }
        }
        this.montantTotal = total;
        return this.montantTotal;
    }

    /**
     * RG-13 : Valide et applique les transitions de statut autorisées :
     * EN_ATTENTE -> PAYEE -> EN_PREPARATION -> EXPEDIEE -> LIVREE
     * (Annulation autorisée uniquement avant EXPEDIEE selon RG-11).
     */
    public void changerStatut(StatutSousCommande nouveauStatut) {
        if (nouveauStatut == null) {
            throw new IllegalArgumentException("Le nouveau statut ne peut pas être nul.");
        }
        if (this.statut == nouveauStatut) {
            return;
        }

        if (nouveauStatut == StatutSousCommande.ANNULEE) {
            if (!peutEtreAnnulee()) {
                throw new IllegalStateException("Impossible d'annuler une sous-commande déjà expédiée ou livrée (RG-11).");
            }
            this.statut = StatutSousCommande.ANNULEE;
            return;
        }

        boolean transitionValide = switch (this.statut) {
            case EN_ATTENTE -> nouveauStatut == StatutSousCommande.PAYEE;
            case PAYEE -> nouveauStatut == StatutSousCommande.EN_PREPARATION;
            case EN_PREPARATION -> nouveauStatut == StatutSousCommande.EXPEDIEE;
            case EXPEDIEE -> nouveauStatut == StatutSousCommande.LIVREE;
            case LIVREE, ANNULEE -> false;
        };

        if (!transitionValide) {
            throw new IllegalStateException(
                    "Transition de statut interdite (RG-13) : " + this.statut + " -> " + nouveauStatut
            );
        }
        this.statut = nouveauStatut;
    }


    // Vérifie si la sous-commande n'est ni expédiée ni livrée( RG-11)
    
    public boolean peutEtreAnnulee() {
        return this.statut != StatutSousCommande.EXPEDIEE
                && this.statut != StatutSousCommande.LIVREE
                && this.statut != StatutSousCommande.ANNULEE;
    }

    //Getters et Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCommandeId() {
        return commandeId;
    }

    public void setCommandeId(Long commandeId) {
        this.commandeId = commandeId;
    }

    public Long getBoutiqueId() {
        return boutiqueId;
    }

    public void setBoutiqueId(Long boutiqueId) {
        this.boutiqueId = boutiqueId;
    }

    public StatutSousCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutSousCommande statut) {
        this.statut = statut;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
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

    public Expedition getExpedition() {
        return expedition;
    }

    public void setExpedition(Expedition expedition) {
        this.expedition = expedition;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SousCommande that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "SousCommande{id=" + id + ", commandeId=" + commandeId +
            ", boutiqueId=" + boutiqueId + ", statut=" + statut +
            ", montantTotal=" + montantTotal + "}";
    }
    
}
